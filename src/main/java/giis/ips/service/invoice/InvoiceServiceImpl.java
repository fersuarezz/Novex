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
        return clientDao.findAll();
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
        return listNotGenerated().stream()
                .filter(receipt -> month == null || YearMonth.from(receipt.issueDate()).equals(month))
                .filter(receipt -> clientId == null || receipt.clientId() == clientId)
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
                ReceiptStatus.GENERATED, null, invoices);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_GENERATED, receiptId, AuditDetails.of(
                "clientId", clientId,
                "invoiceIds", invoices.stream().map(InvoiceDto::id).toList(),
                "concepts", invoices.stream().map(InvoiceDto::concept).toList(),
                "valueDate", calculated.valueDate(),
                "total", receipt.total()));
        return receipt;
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
        return new NotGeneratedReceiptDto(clientId, issueDate, valueDate, lines);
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
                            receipt.batchId(), receipt.status(), receipt.returnReason(), entry.getValue());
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
