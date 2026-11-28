package giis.ips.service.pass;


import giis.ips.config.PassTypes;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.client.ClientDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassPurchaseDto;
import giis.ips.domain.model.pass.PassPurchaseDto.Discount;
import giis.ips.domain.model.pass.PassPurchaseDto.PassDetail;
import giis.ips.domain.model.pass.PassTypeDto;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.client.ClientDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.payment.PaymentDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class PassServiceImpl implements PassService{
    private final PassDao passDao;
    private final ClientDao clientDao;
    private final PaymentDao paymentDao;
    private final FacilityDao facilityDao;
    private final PassTypes passTypes;
    private final AuditLog auditLog;

    @Override
    public PassPurchaseDto buyPasses(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException {
        PassPurchaseDto purchase = consultPrice(clientId, passes);

        long paymentId = paymentDao.addPayment(purchase.total());
        for (PassDetail detail : purchase.passes()) {
            NewPassDto pass = detail.pass();
            passDao.addPass(clientId, pass.facilityType(), pass.uses(), detail.price(), paymentId);
        }
        auditLog.record(AuditActor.user(clientId), AuditAction.PASSES_PURCHASED, paymentId, AuditDetails.of(
                "passes", purchase.passes().stream()
                        .map(detail -> detail.pass().facilityType() + " x" + detail.pass().uses())
                        .toList(),
                "subtotal", purchase.subtotal().setScale(2, RoundingMode.HALF_UP),
                "discounts", purchase.discounts().stream()
                        .map(discount -> discount.description().substring(discount.description().lastIndexOf('.') + 1)
                                + " " + discount.percent().movePointRight(2).stripTrailingZeros().toPlainString() + "%")
                        .toList(),
                "total", purchase.total()));
        return purchase;
    }

    @Override
    public PassPurchaseDto consultPrice(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException {
        // Checks
        if (!clientDao.existsActive(clientId)) {
            throw new ForbiddenException("forbidden", clientId);
        }

        if (passes == null || passes.isEmpty()) {
            throw new ValidationException("pass.empty");
        }

        ClientDto client = clientDao.getById(clientId)
                .orElseThrow(() -> new IllegalStateException("Cliente " + clientId + " recién encontrado no existe"));

        // Solo se venden bonos de los tipos de instalación que se reservan
        Set<String> facilityTypes = getPassFacilityTypes().stream()
                .map(FacilityTypeDto::name)
                .collect(Collectors.toSet());
        for (NewPassDto pass : passes) {
            if (!facilityTypes.contains(pass.facilityType())) {
                throw new ValidationException("pass.invalidFacilityType", pass.facilityType());
            }
        }

        // Base price of each pass
        Map<Integer, BigDecimal> priceByUses = passTypes.priceByUses();
        List<PassDetail> details = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (NewPassDto pass : passes) {
            BigDecimal price = priceByUses.get(pass.uses());
            if (price == null) {
                throw new ValidationException("pass.invalidType", pass.uses());
            }
            details.add(new PassDetail(pass, price));
            subtotal = subtotal.add(price);
        }

        // Discounts
        BigDecimal packPercent = switch (passes.size()) {
            case 1 -> BigDecimal.ZERO;
            case 2 -> new BigDecimal("0.20");
            case 3 -> new BigDecimal("0.25");
            default -> new BigDecimal("0.30");
        };
        int age = client.age();
        boolean hasAgeDiscount = age < 18 || age > 65;
        boolean hasFamilyDiscount = clientDao.hasFamily(clientId);

        Map<String, BigDecimal> percentByDescription = new LinkedHashMap<>();
        if (packPercent.signum() > 0) {
            percentByDescription.put("pass.discount.pack", packPercent);
        }
        if (hasAgeDiscount) {
            percentByDescription.put("pass.discount.age", new BigDecimal("0.05"));
        }
        if (hasFamilyDiscount) {
            percentByDescription.put("pass.discount.family", new BigDecimal("0.05"));
        }

        List<Discount> discounts = new ArrayList<>();
        BigDecimal price = subtotal;
        for (Map.Entry<String, BigDecimal> entry : percentByDescription.entrySet()) {
            BigDecimal amount = price.multiply(entry.getValue());
            discounts.add(new Discount(entry.getKey(), entry.getValue(), amount));
            price = price.subtract(amount);
        }

        return new PassPurchaseDto(details, subtotal, discounts, price.setScale(2, RoundingMode.HALF_UP));
    }

    @Override
    public List<PassDto> getPasses(long clientId) throws ForbiddenException {
        if (!clientDao.existsActive(clientId)) {
            throw new ForbiddenException("forbidden", clientId);
        }

        return passDao.getPassesByClientId(clientId);
    }

    @Override
    public List<PassDto> getPasses(long clientId, String facilityType) throws ForbiddenException {
        List<PassDto> passes = getPasses(clientId);
        if (facilityType == null || facilityType.isBlank()) {
            return passes;
        }

        return passes.stream()
                .filter(p -> facilityType.equals(p.facilityType()))
                .toList();
    }

    @Override
    public List<FacilityTypeDto> getPassFacilityTypes() {
        return facilityDao.getAllTypes().stream()
                .filter(FacilityTypeDto::isBookable)
                .toList();
    }

    @Override
    public List<PassTypeDto> getPassTypes() {
        return passTypes.types();
    }
}
