package giis.ips.service.audit;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditExport;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.ExportRequest;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.audit.summary.AuditSummaryDto;
import giis.ips.domain.model.audit.summary.EconomicSummaryDto;
import giis.ips.domain.model.audit.summary.FacilityOccupancyDto;
import giis.ips.domain.model.audit.summary.FeeStatusDto;
import giis.ips.domain.model.audit.summary.MonthlyRevenueDto;
import giis.ips.domain.model.audit.summary.RepairStatsDto;
import giis.ips.domain.model.audit.summary.RepairSummaryDto;
import giis.ips.domain.model.audit.summary.TicketStatsDto;
import giis.ips.domain.model.audit.summary.TicketSummaryDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.PassStatsDao;
import giis.ips.service.dashboard.RentalStatsDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private static final Logger logger = LoggerFactory.getLogger(AuditServiceImpl.class);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AuditDao auditDao;
    private final AuditSummaryDao summaryDao;
    private final PassStatsDao passStatsDao;
    private final CourseStatsDao courseStatsDao;
    private final RentalStatsDao rentalStatsDao;
    private final AuditExporter exporter;
    private final Pseudonymizer pseudonymizer;
    private final AuditLog auditLog;
    private final ClubHours clubHours;
    private final Clock clock;

    @Override
    public Page<AuditEntryDto> search(AuditFilter filter, Pageable pageable) {
        Page<AuditEntryDto> page = auditDao.find(filter, pageable);
        PeopleDirectory people = people();
        return page.map(entry -> AuditEntryProtector.protect(entry, people));
    }

    @Override
    public List<String> actors() {
        return auditDao.findActors().stream()
                .map(user -> pseudonymizer.of(user.id()))
                .sorted()
                .toList();
    }

    @Override
    public Optional<Long> actorId(String pseudonym) {
        return auditDao.findActors().stream()
                .map(UserDto::id)
                .filter(id -> pseudonymizer.of(id).equals(pseudonym))
                .findFirst();
    }

    @Override
    @Transactional
    public AuditExport export(ExportRequest request, Locale locale) throws ValidationException {
        Set<ExportSection> sections = request.exported();
        if (sections.isEmpty()) {
            throw new ValidationException("audit.export.nothing");
        }
        boolean withLog = sections.contains(ExportSection.LOG);
        AuditFilter filter = request.logFilter();
        List<AuditEntryDto> entries = List.of();
        if (withLog) {
            PeopleDirectory people = people();
            entries = auditDao.findAll(filter, request.sort()).stream()
                    .map(entry -> AuditEntryProtector.protect(entry, people))
                    .toList();
        }
        AuditSummaryDto summary = sections.stream().anyMatch(ExportSection::isSummary)
                ? summary(request.range()) : null;

        ExportInfo info = new ExportInfo(LocalDateTime.now(clock), request.range(), sections, filter,
                filter.actorId() == null ? null : pseudonymizer.of(filter.actorId()));
        byte[] content = exporter.export(info, entries, summary, request.format(), locale);
        String fileName = "auditoria-" + ISO.format(request.range().from()) + "_" + ISO.format(request.range().to())
                + "." + request.format().extension();
        logger.info("Exporting {} as {} for {} ({} audit entries)", sections, request.format(), request.range(),
                entries.size());

        auditLog.record(AuditActor.CURRENT_USER, AuditAction.AUDIT_LOG_EXPORTED, null, AuditDetails.of(
                "format", request.format(),
                "sections", List.copyOf(sections),
                "from", request.range().from(),
                "to", request.range().to(),
                "entries", withLog ? entries.size() : null,
                "actorId", withLog ? filter.actorId() : null,
                "role", withLog ? filter.role() : null,
                "module", withLog ? filter.module() : null,
                "action", withLog ? filter.action() : null));
        return new AuditExport(fileName, request.format(), content, entries.size());
    }

    @Override
    public AuditSummaryDto summary(DateRange range) {
        return new AuditSummaryDto(range, economic(range), tickets(range), usage(range), repairs(range));
    }

    @Override
    public DateRange defaultRange() {
        LocalDate today = LocalDate.now(clock);
        return new DateRange(today.withDayOfMonth(1), today);
    }

    /** Las personas del club, para cambiar sus nombres por seudónimos. */
    private PeopleDirectory people() {
        return pseudonymizer.directory(auditDao.findPeople());
    }

    private EconomicSummaryDto economic(DateRange range) {
        PassSalesDto sales = passStatsDao.salesIn(range, DashboardFilter.NONE);
        Map<LocalDate, BigDecimal> passesByDay = passStatsDao.revenueByDay(range, DashboardFilter.NONE);
        Map<LocalDate, BigDecimal> feesByDay = courseStatsDao.collectedRevenueByDay(range, DashboardFilter.NONE);

        Map<YearMonth, BigDecimal> passesByMonth = byMonth(passesByDay);
        Map<YearMonth, BigDecimal> feesByMonth = byMonth(feesByDay);
        Map<LocalDate, BigDecimal> rentalsByDay = rentalRevenueByDay(range);
        Map<YearMonth, BigDecimal> rentalsByMonth = byMonth(rentalsByDay);
        List<MonthlyRevenueDto> months = new ArrayList<>();
        for (YearMonth month = YearMonth.from(range.from()); !month.isAfter(YearMonth.from(range.to())); month = month.plusMonths(1)) {
            months.add(new MonthlyRevenueDto(month,
                    euros(passesByMonth.getOrDefault(month, BigDecimal.ZERO)),
                    euros(feesByMonth.getOrDefault(month, BigDecimal.ZERO)),
                    euros(rentalsByMonth.getOrDefault(month, BigDecimal.ZERO))));
        }

        Map<ReceiptStatus, FeeStatusDto> fees = summaryDao.feesByReceiptStatus(range).stream()
                .collect(Collectors.toMap(FeeStatusDto::status, Function.identity()));
        // NOT_GENERATED no es un recibo guardado: es lo que aún no se ha facturado
        List<FeeStatusDto> allStatuses = Arrays.stream(ReceiptStatus.values())
                .filter(status -> status != ReceiptStatus.NOT_GENERATED)
                .map(status -> fees.getOrDefault(status, new FeeStatusDto(status, 0, BigDecimal.ZERO)))
                .map(fee -> new FeeStatusDto(fee.status(), fee.receipts(), euros(fee.amount())))
                .toList();

        return new EconomicSummaryDto(euros(sum(passesByDay)), sales.purchases(), sales.passes(), euros(sum(rentalsByDay)),
                allStatuses, months);
    }

    /** Como en el dashboard: los días alquilados que ya han pasado y lo descontado de las fianzas, el día que se revisan. */
    private Map<LocalDate, BigDecimal> rentalRevenueByDay(DateRange range) {
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>(
                rentalStatsDao.incomeByDay(range, DashboardFilter.NONE, LocalDate.now(clock)));
        rentalStatsDao.depositDeductionsByDay(range, DashboardFilter.NONE)
                .forEach((day, amount) -> byDay.merge(day, amount, BigDecimal::add));
        return byDay;
    }

    /** Los empleados, por su seudónimo y en su orden. */
    private TicketSummaryDto tickets(DateRange range) {
        List<TicketStatsDto> byEmployee = summaryDao.ticketsByAssignee(range, null).stream()
                .map(stats -> new TicketStatsDto(stats.id(), stats.id() == null ? stats.name() : pseudonymizer.of(stats.id()),
                        stats.opened(), stats.closed(), stats.pending(), stats.averageResolution()))
                .sorted(Comparator.comparing(TicketStatsDto::name))
                .toList();
        return new TicketSummaryDto(
                summaryDao.ticketTotals(range, null),
                summaryDao.ticketsByType(range, null),
                summaryDao.ticketsByFacility(range, null),
                byEmployee);
    }

    /** Las órdenes de reparación, con los empleados por su seudónimo y en su orden. */
    private RepairSummaryDto repairs(DateRange range) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<RepairStatsDto> byEmployee = summaryDao.repairsByEmployee(range, now).stream()
                .map(stats -> new RepairStatsDto(stats.id(), stats.id() == null ? stats.name() : pseudonymizer.of(stats.id()),
                        stats.opened(), stats.estimatedHours(), stats.finished(), stats.cancelledBookings()))
                .sorted(Comparator.comparing(RepairStatsDto::name))
                .toList();
        return RepairSummaryDto.of(summaryDao.repairsByFacility(range, now), byEmployee);
    }

    /**
     * Ocupación: de las horas que abre el club en el rango, las que tienen alguna reserva. Como pidió el PO, la
     * ocupación se mide en reservas, así que no depende del aforo.
     */
    private List<FacilityOccupancyDto> usage(DateRange range) {
        long openDays = range.from().datesUntil(range.to().plusDays(1))
                .filter(day -> clubHours.isOpenOn(day.getDayOfWeek()))
                .count();
        long openHours = openDays * Duration.between(clubHours.opening(), clubHours.closing()).toHours();
        return summaryDao.bookingsByFacility(range).stream()
                .map(facility -> {
                    BigDecimal occupancy = openHours == 0 ? null
                            : BigDecimal.valueOf(facility.bookedHours()).multiply(HUNDRED)
                                    .divide(BigDecimal.valueOf(openHours), 1, RoundingMode.HALF_UP);
                    return new FacilityOccupancyDto(facility.facilityId(), facility.name(), facility.type(),
                            facility.bookType(), facility.capacity(), facility.uses(), facility.bookedHours(), occupancy);
                })
                .toList();
    }

    private static Map<YearMonth, BigDecimal> byMonth(Map<LocalDate, BigDecimal> byDay) {
        return byDay.entrySet().stream()
                .collect(Collectors.groupingBy(entry -> YearMonth.from(entry.getKey()),
                        Collectors.reducing(BigDecimal.ZERO, Map.Entry::getValue, BigDecimal::add)));
    }

    private static BigDecimal sum(Map<LocalDate, BigDecimal> byDay) {
        return byDay.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal euros(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
