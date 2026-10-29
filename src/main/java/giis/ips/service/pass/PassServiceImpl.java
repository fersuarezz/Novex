package giis.ips.service.pass;


import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.client.ClientDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassTypeDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.payment.PaymentDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class PassServiceImpl implements PassService{
    private final PassDao passDao;
    private final ClientDao clientDao;
    private final PaymentDao paymentDao;
    private final FacilityDao facilityDao;

    @Override
    public void buyPasses(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException {
        // Checks
        if (!clientDao.existsActive(clientId)) {
            throw new ForbiddenException("forbidden", clientId);
        }

        if (passes == null || passes.isEmpty()) {
            throw new ValidationException("pass.empty");
        }

        ClientDto client = clientDao.getById(clientId)
                .orElseThrow(() -> new IllegalStateException("Cliente " + clientId + " recién encontrado no existe"));

        Map<String, BookType> bookTypeByFacilityType = facilityDao.getAllTypes().stream()
                .collect(Collectors.toMap(FacilityTypeDto::name, FacilityTypeDto::bookType));
        for (NewPassDto pass : passes) {
            if (bookTypeByFacilityType.get(pass.facilityType()) != BookType.PASS) {
                throw new ValidationException("pass.invalidFacilityType", pass.facilityType());
            }
        }

        // Calculate total price
        int n = passes.size();
        int age = client.age();
        boolean hasAgeDiscount = age < 18 || age > 65;
        boolean hasFamilyDiscount = clientDao.hasFamily(clientId);
        BigDecimal packDiscount = switch (n) {
            case 1 -> BigDecimal.ONE;
            case 2 -> new BigDecimal("0.80");
            case 3 -> new BigDecimal("0.75");
            default -> new BigDecimal("0.70");
        };



        Map<Integer, BigDecimal> priceByUses = passDao.getPriceByUsesMap();
        BigDecimal basePrice = BigDecimal.ZERO;
        for (NewPassDto pass : passes) {
            BigDecimal price = priceByUses.get(pass.uses());
            if (price == null) {
                throw new ValidationException("pass.invalidType", pass.uses());
            }
            basePrice = basePrice.add(price);
        }
        BigDecimal totalDiscount = packDiscount
                .multiply(hasAgeDiscount ? new BigDecimal("0.95") : BigDecimal.ONE)
                .multiply(hasFamilyDiscount ? new BigDecimal("0.95") : BigDecimal.ONE);
        BigDecimal totalPrice = basePrice.multiply(totalDiscount).setScale(2, RoundingMode.HALF_UP);

        // Db insertions
        long paymentId = paymentDao.addPayment(totalPrice);

        for(NewPassDto pass : passes){
            passDao.addPass(clientId, pass.facilityType(), pass.uses(), paymentId);
        }
    }

    @Override
    public List<PassDto> getPasses(long clientId) throws ForbiddenException {
        if (!clientDao.existsActive(clientId)) {
            throw new ForbiddenException("forbidden", clientId);
        }

        return passDao.getPassesByClientId(clientId);
    }

    @Override
    public List<PassTypeDto> getPassTypes() {
        return passDao.getPassTypes();
    }

    @Override
    public long createPassType(int uses, BigDecimal basePrice) throws ValidationException {
        validatePassType(uses, basePrice);
        if (passDao.getPassTypes().stream().anyMatch(t -> t.uses() == uses)) {
            throw new ValidationException("pass.usesTaken", uses);
        }

        return passDao.addPassType(uses, basePrice);
    }

    @Override
    public void updatePassType(long passTypeId, int uses, BigDecimal basePrice) throws ValidationException, NotFoundException {
        validatePassType(uses, basePrice);
        if (passDao.getPassTypes().stream().anyMatch(t -> t.uses() == uses && t.id() != passTypeId)) {
            throw new ValidationException("pass.usesTaken", uses);
        }

        if (passDao.updatePassType(passTypeId, uses, basePrice) == 0) {
            throw new NotFoundException("pass.typeNotFound");
        }
    }

    private void validatePassType(int uses, BigDecimal basePrice) throws ValidationException {
        if (uses <= 0) {
            throw new ValidationException("pass.invalidUses");
        }
        if (basePrice == null || basePrice.signum() < 0) {
            throw new ValidationException("pass.invalidPrice");
        }
    }
}
