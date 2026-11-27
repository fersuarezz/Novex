package giis.ips.service.invoice;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.audit.AuditLog;
import giis.ips.config.InvoiceFees;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.PayerDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.course.CourseSubscriptionDao;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class InvoiceServiceImpl implements InvoiceService {

    private final static Logger logger = LoggerFactory.getLogger(InvoiceServiceImpl.class);

    private static final DateTimeFormatter PERIOD_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es"));
    private static final String RETROACTIVE_PREFIX = "Cuota retroactiva: ";

    private final InvoiceDao invoiceDao;
    private final ReceiptDao receiptDao;
    private final CourseDao courseDao;
    private final CourseSubscriptionDao subscriptionDao;
    private final ClientDao clientDao;
    private final InvoiceFees fees;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptDto> listByClient(long clientId) {
        return toReceipts(invoiceDao.findByClient(clientId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptDto> listByMonth(YearMonth month) {
        return toReceipts(invoiceDao.findByIssueMonth(month));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptDto> search(@Nullable YearMonth month, @Nullable Long clientId) {
        if (clientId == null) {
            return month == null ? List.of() : listByMonth(month);
        }
        return listByClient(clientId).stream()
                .filter(receipt -> month == null || YearMonth.from(receipt.issueDate()).equals(month))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptDto> listByStatus(ReceiptStatus status) {
        return listByIds(receiptDao.findIdsByStatus(status));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptDto> listByIds(Collection<Long> receiptIds) {
        return toReceipts(invoiceDao.findByReceipts(receiptIds));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> listClients() {
        List<UserDto> clients = clientDao.findAll();
        // Los socios dados de baja ya no tienen nombre: sus recibos conservan el que tenían al darse de baja
        Map<Long, PayerDto> payers = receiptDao.findPayers(clients.stream()
                .filter(client -> !client.active()).map(UserDto::id).toList());
        return clients.stream()
                .map(client -> payers.containsKey(client.id())
                        ? new UserDto(client.id(), payers.get(client.id()).name(), "", false)
                        : client)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> listActiveClients() {
        return clientDao.findAll().stream().filter(UserDto::active).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotGeneratedReceiptDto> listNotGenerated() {
        return listActiveClients().stream()
                .map(client -> calculateReceipt(client.id()))
                .filter(receipt -> !receipt.lines().isEmpty())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotGeneratedReceiptDto> searchNotGenerated(@Nullable YearMonth month, @Nullable Long clientId) {
        if (month == null && clientId == null) {
            return List.of();
        }
        return Stream.concat(listNotGenerated().stream(), listPendingReissues().stream())
                .filter(receipt -> month == null || YearMonth.from(receipt.issueDate()).equals(month))
                .filter(receipt -> clientId == null || receipt.clientId() == clientId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotGeneratedReceiptDto> listPendingReissues() {
        List<Receipt> reclaimed = receiptDao.findReclaimedWithoutReissue();
        if (reclaimed.isEmpty()) {
            return List.of();
        }
        Map<Long, List<InvoiceDto>> lines = invoiceDao.findByReceipts(reclaimed.stream().map(Receipt::id).toList())
                .stream()
                .collect(Collectors.groupingBy(InvoiceDto::receiptId));
        return reclaimed.stream()
                .map(receipt -> calculateReissue(receipt, lines.getOrDefault(receipt.id(), List.of())))
                .toList();
    }

    @Override
    public ReceiptDto generateReceipt(long clientId) throws ApplicationException {
        logger.info("Generating receipt for client {}", clientId);

        if (!clientDao.existsActive(clientId))
            throw new NotFoundException("user.notFound");

        NotGeneratedReceiptDto calculated = calculateReceipt(clientId);
        if (calculated.lines().isEmpty())
            throw new ValidationException("invoice.nothingToBill");

        long receiptId = receiptDao.insert(clientId);
        List<InvoiceDto> invoices = calculated.lines().stream()
                .map(line -> new InvoiceDto(invoiceDao.insert(receiptId, line), line.issueDate(), line.valueDate(),
                        line.period(), line.concept(), line.amount(), line.activeDays(), clientId, line.eventId(),
                        receiptId, null))
                .toList();
        ReceiptDto receipt = new ReceiptDto(receiptId, clientId, calculated.issueDate(), calculated.valueDate(), null,
                ReceiptStatus.GENERATED, null, null, 0, null, invoices);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_GENERATED, receiptId, AuditDetails.of(
                "clientId", clientId,
                "invoiceIds", invoices.stream().map(InvoiceDto::id).toList(),
                "concepts", invoices.stream().map(InvoiceDto::concept).toList(),
                "valueDate", calculated.valueDate(),
                "total", receipt.total()));
        return receipt;
    }

    @Override
    public NotGeneratedReceiptDto reclaimReceipt(long receiptId) throws ApplicationException {
        logger.info("Reclaiming returned receipt {}", receiptId);

        Receipt returned = findReceipt(receiptId);
        if (returned.status() != ReceiptStatus.RETURNED)
            throw new ValidationException("receipt.reclaim.notReturned", receiptId);
        // Si otro administrador lo ha reclamado entretanto ya no está devuelto
        if (!receiptDao.reclaim(receiptId))
            throw new ValidationException("receipt.reclaim.notReturned", receiptId);

        NotGeneratedReceiptDto reissue = calculateReissue(returned, invoiceDao.findByReceipts(List.of(receiptId)));
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_RECLAIMED, receiptId, AuditDetails.of(
                "clientId", returned.clientId(),
                "reason", returned.returnReason(),
                "claim", reissue.claim(),
                "surcharge", reissue.surcharge(),
                "total", reissue.total()));
        return reissue;
    }

    @Override
    public ReceiptDto generateReissue(long reclaimedReceiptId) throws ApplicationException {
        logger.info("Generating the reissue of reclaimed receipt {}", reclaimedReceiptId);

        Receipt reclaimed = findReceipt(reclaimedReceiptId);
        if (reclaimed.status() != ReceiptStatus.RECLAIMED)
            throw new ValidationException("receipt.reissue.notReclaimed", reclaimedReceiptId);
        // Si otro administrador la genera a la vez, la restricción única sobre reissue_of_id impide la segunda
        if (receiptDao.existsReissueOf(reclaimedReceiptId))
            throw new ValidationException("receipt.reissue.alreadyGenerated", reclaimedReceiptId);

        NotGeneratedReceiptDto calculated =
                calculateReissue(reclaimed, invoiceDao.findByReceipts(List.of(reclaimedReceiptId)));
        long reissueId = receiptDao.insertReissue(reclaimed.clientId(), reclaimedReceiptId, calculated.claim(),
                calculated.surcharge());
        invoiceDao.copyToReceipt(reclaimedReceiptId, reissueId, calculated.issueDate());
        ReceiptDto reissue = listByIds(List.of(reissueId)).get(0);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_REISSUED, reissueId, AuditDetails.of(
                "clientId", reclaimed.clientId(),
                "reclaimedReceiptId", reclaimedReceiptId,
                "claim", calculated.claim(),
                "invoiceIds", reissue.lines().stream().map(InvoiceDto::id).toList(),
                "concepts", reissue.lines().stream().map(InvoiceDto::concept).toList(),
                "valueDate", reissue.valueDate(),
                "surcharge", calculated.surcharge(),
                "total", reissue.total()));
        return reissue;
    }

    @Override
    public BigDecimal returnSurcharge() {
        return fees.returnSurcharge();
    }

    private NotGeneratedReceiptDto calculateReceipt(long clientId) {
        LocalDate issueDate = LocalDate.now(clock);
        LocalDate valueDate = issueDate.withDayOfMonth(1);
        YearMonth currentMonth = YearMonth.from(issueDate);

        List<CourseSubscriptionDto> subscriptions = subscriptionDao.findCurrentByClient(clientId).stream()
                .filter(subscription -> subscription.status() == SubscriptionStatus.ACTIVE)
                .toList();
        Map<Long, Course> courses = courseDao.findByIds(
                        subscriptions.stream().map(CourseSubscriptionDto::courseId).toList()).stream()
                .collect(Collectors.toMap(Course::id, Function.identity()));
        Map<Long, Set<YearMonth>> billed = invoiceDao.findByClient(clientId).stream()
                .collect(Collectors.groupingBy(InvoiceDto::eventId,
                        Collectors.mapping(InvoiceDto::period, Collectors.toSet())));

        List<NewInvoiceDto> lines = new ArrayList<>();
        for (CourseSubscriptionDto subscription : subscriptions) {
            Course course = courses.get(subscription.courseId());
            Set<YearMonth> alreadyBilled = billed.getOrDefault(course.id(), Set.of());
            for (YearMonth period : unbilledPeriods(subscription, course, currentMonth, alreadyBilled)) {
                lines.add(new NewInvoiceDto(issueDate, valueDate, period,
                        concept(course, period, currentMonth), fees.monthlyFee(),
                        course.schedule().days(), clientId, course.id()));
            }
        }
        return new NotGeneratedReceiptDto(clientId, issueDate, valueDate, null, 0, null, lines);
    }

    /**
     * Reemisión que se generaría hoy de un recibo devuelto o reclamado: sus cuotas con la misma fecha de valor y un
     * recargo del porcentaje configurado sobre el importe devuelto, que se suma al que tuviera.
     */
    private NotGeneratedReceiptDto calculateReissue(Receipt reclaimed, List<InvoiceDto> reclaimedLines) {
        LocalDate issueDate = LocalDate.now(clock);
        BigDecimal previousSurcharge = reclaimed.surcharge() == null ? BigDecimal.ZERO : reclaimed.surcharge();
        BigDecimal returnedAmount = reclaimedLines.stream()
                .map(InvoiceDto::amount)
                .reduce(previousSurcharge, BigDecimal::add);
        BigDecimal surcharge = previousSurcharge.add(
                returnedAmount.multiply(fees.returnSurcharge()).setScale(2, RoundingMode.HALF_UP));
        List<NewInvoiceDto> lines = reclaimedLines.stream()
                .map(line -> new NewInvoiceDto(issueDate, line.valueDate(), line.period(), line.concept(),
                        line.amount(), line.activeDays(), line.clientId(), line.eventId()))
                .toList();
        LocalDate valueDate = reclaimedLines.isEmpty()
                ? issueDate.withDayOfMonth(1)
                : reclaimedLines.get(0).valueDate();
        return new NotGeneratedReceiptDto(reclaimed.clientId(), issueDate, valueDate, reclaimed.id(),
                reclaimed.claim() + 1, surcharge, lines);
    }

    private Receipt findReceipt(long receiptId) throws NotFoundException {
        return receiptDao.findByIds(List.of(receiptId)).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("receipt.reissue.notFound", receiptId));
    }

    private static List<YearMonth> unbilledPeriods(CourseSubscriptionDto subscription, Course course,
                                                   YearMonth currentMonth, Set<YearMonth> alreadyBilled) {
        YearMonth first = max(YearMonth.from(subscription.createdAt()), YearMonth.from(course.schedule().startDate()));
        YearMonth last = min(currentMonth, YearMonth.from(course.schedule().endDate()));
        List<YearMonth> periods = new ArrayList<>();
        for (YearMonth period = first; !period.isAfter(last); period = period.plusMonths(1)) {
            if (!alreadyBilled.contains(period))
                periods.add(period);
        }
        return periods;
    }

    private static String concept(Course course, YearMonth period, YearMonth currentMonth) {
        String concept = course.name() + " - " + PERIOD_FORMAT.format(period);
        return period.isBefore(currentMonth) ? RETROACTIVE_PREFIX + concept : concept;
    }

    private List<ReceiptDto> toReceipts(List<InvoiceDto> invoices) {
        Map<Long, List<InvoiceDto>> lines = invoices.stream()
                .collect(Collectors.groupingBy(InvoiceDto::receiptId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, Receipt> receipts = receiptDao.findByIds(lines.keySet()).stream()
                .collect(Collectors.toMap(Receipt::id, Function.identity()));
        return lines.entrySet().stream()
                .map(entry -> {
                    InvoiceDto first = entry.getValue().get(0);
                    Receipt receipt = receipts.get(entry.getKey());
                    return new ReceiptDto(entry.getKey(), first.clientId(), first.issueDate(), first.valueDate(),
                            receipt.batchId(), receipt.status(), receipt.returnReason(), receipt.reissueOfId(),
                            receipt.claim(), receipt.surcharge(), entry.getValue());
                })
                .toList();
    }

    private static YearMonth max(YearMonth a, YearMonth b) {
        return a.isAfter(b) ? a : b;
    }

    private static YearMonth min(YearMonth a, YearMonth b) {
        return a.isBefore(b) ? a : b;
    }
}
