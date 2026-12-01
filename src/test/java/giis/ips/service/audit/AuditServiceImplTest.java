package giis.ips.service.audit;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditExport;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.ExportFormat;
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
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.PassStatsDao;
import giis.ips.service.dashboard.RentalStatsDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 18);
    private static final Locale ES = Locale.forLanguageTag("es");
    private static final Pseudonymizer PSEUDONYMS = new Pseudonymizer("clave-de-pruebas");
    private static final UserDto CARLA = new UserDto(4, "Carla", "Soto Mora", true);
    private static final UserDto LAURA = new UserDto(1, "Laura", "García López", true);

    @Mock
    private AuditDao auditDao;
    @Mock
    private AuditSummaryDao summaryDao;
    @Mock
    private PassStatsDao passStatsDao;
    @Mock
    private CourseStatsDao courseStatsDao;
    @Mock
    private RentalStatsDao rentalStatsDao;
    @Mock
    private AuditExporter exporter;
    @Mock
    private AuditLog auditLog;

    private AuditServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));
        service = new AuditServiceImpl(auditDao, summaryDao, passStatsDao, courseStatsDao, rentalStatsDao, exporter, PSEUDONYMS,
                auditLog, new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), clock);
    }

    private static AuditEntryDto entry(AuditModule module, AuditAction action, Map<String, String> details) {
        return new AuditEntryDto(1, LocalDateTime.of(2026, 11, 2, 9, 0), 4L, "Carla Soto Mora",
                List.of(ActorRole.CLIENT), module, action, action.entity(), 3L, details);
    }

    private static Map<String, String> reserva() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("facility", "Pistas de Padel");
        details.put("partnerNifs", "12345678Z, X1234567L");
        details.put("comment", "Llamadme al 600123456");
        return details;
    }

    @Nested
    class Registro {

        @BeforeEach
        void personas() {
            lenient().when(auditDao.findPeople()).thenReturn(List.of(LAURA, CARLA));
        }

        @Test
        void loQueVeElAuditorLlevaLosDatosPersonalesOcultosYSeudonimos() {
            Pageable pageable = PageRequest.of(0, 10);
            when(auditDao.find(AuditFilter.NONE, pageable)).thenReturn(new PageImpl<>(
                    List.of(entry(AuditModule.BOOKINGS, AuditAction.BOOKING_CREATED, reserva())), pageable, 1));

            Page<AuditEntryDto> page = service.search(AuditFilter.NONE, pageable);

            AuditEntryDto seen = page.getContent().get(0);
            assertEquals(PSEUDONYMS.of(4), seen.actorName());
            assertEquals(Map.of("facility", "Pistas de Padel", "partnerNifs", "***4567**, ****4567*",
                    "comment", "Llamadme al ******456"), seen.details());
            assertEquals(1, page.getTotalElements());
        }

        @Test
        void seFiltraPorElSeudonimoDeQuienAparece() {
            when(auditDao.findActors()).thenReturn(List.of(LAURA, CARLA));

            assertEquals(Optional.of(4L), service.actorId(PSEUDONYMS.of(4)));
            assertEquals(Optional.empty(), service.actorId(PSEUDONYMS.of(5)));
            assertEquals(List.of(PSEUDONYMS.of(1), PSEUDONYMS.of(4)).stream().sorted().toList(), service.actors());
        }

        @Test
        void exportaLoMarcadoDelPeriodoSinDatosPersonalesYDejaConstancia() throws Exception {
            DateRange noviembre = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
            AuditFilter filter = new AuditFilter(noviembre.from(), noviembre.to(), 4L, ActorRole.CLIENT,
                    AuditModule.BOOKINGS, null);
            Sort sort = Sort.by("actor");
            when(auditDao.findAll(filter, sort)).thenReturn(
                    List.of(entry(AuditModule.BOOKINGS, AuditAction.BOOKING_CREATED, reserva())));
            when(exporter.export(any(), anyList(), any(), eq(ExportFormat.XLSX), eq(ES))).thenReturn(new byte[]{1, 2});

            // El filtro llega sin fechas: las pone el periodo
            AuditExport export = service.export(new ExportRequest(noviembre,
                    new AuditFilter(null, null, 4L, ActorRole.CLIENT, AuditModule.BOOKINGS, null), sort,
                    Set.of(ExportSection.LOG), ExportFormat.XLSX), ES);

            assertEquals("auditoria-2026-11-01_2026-11-30.xlsx", export.fileName());
            assertArrayEquals(new byte[]{1, 2}, export.content());
            assertEquals(1, export.entries());
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<AuditEntryDto>> exported = ArgumentCaptor.forClass(List.class);
            verify(exporter).export(eq(new ExportInfo(TODAY.atTime(12, 0), noviembre, Set.of(ExportSection.LOG),
                    filter, PSEUDONYMS.of(4))), exported.capture(), isNull(), eq(ExportFormat.XLSX), eq(ES));
            assertEquals("***4567**, ****4567*", exported.getValue().get(0).details().get("partnerNifs"));
            assertEquals(PSEUDONYMS.of(4), exported.getValue().get(0).actorName());
            verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.AUDIT_LOG_EXPORTED, null, AuditDetails.of(
                    "format", ExportFormat.XLSX,
                    "sections", List.of(ExportSection.LOG),
                    "from", noviembre.from(),
                    "to", noviembre.to(),
                    "entries", 1,
                    "actorId", 4L,
                    "role", ActorRole.CLIENT,
                    "module", AuditModule.BOOKINGS));
        }

        @Test
        void losResumenesSeExportanSinConsultarElRegistro() throws Exception {
            DateRange semana = new DateRange(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 15));
            sinDatos(semana);
            when(exporter.export(any(), eq(List.of()), any(AuditSummaryDto.class), eq(ExportFormat.PDF), eq(ES)))
                    .thenReturn(new byte[]{9});

            // El PDF no lleva el registro aunque se marque
            AuditExport export = service.export(new ExportRequest(semana, AuditFilter.NONE, Sort.unsorted(),
                    Set.of(ExportSection.LOG, ExportSection.USAGE, ExportSection.ECONOMIC), ExportFormat.PDF), ES);

            assertEquals("auditoria-2026-11-09_2026-11-15.pdf", export.fileName());
            verify(auditDao, never()).findAll(any(), any());
            verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.AUDIT_LOG_EXPORTED, null, AuditDetails.of(
                    "format", ExportFormat.PDF,
                    "sections", List.of(ExportSection.ECONOMIC, ExportSection.USAGE),
                    "from", semana.from(),
                    "to", semana.to()));
        }

        @Test
        void sinNadaQueAdmitaElFormatoNoSeExportaNiSeRegistra() {
            ExportRequest soloResumenEnCsv = new ExportRequest(service.defaultRange(), AuditFilter.NONE,
                    Sort.unsorted(), Set.of(ExportSection.ECONOMIC), ExportFormat.CSV);

            ValidationException e = assertThrows(ValidationException.class, () -> service.export(soloResumenEnCsv, ES));

            assertEquals("audit.export.nothing", e.getKey());
            verifyNoInteractions(exporter, auditLog);
        }

        @Test
        void consultarNoDejaConstancia() {
            Pageable pageable = PageRequest.of(0, 10);
            when(auditDao.find(AuditFilter.NONE, pageable)).thenReturn(Page.empty(pageable));

            service.search(AuditFilter.NONE, pageable);

            verifyNoInteractions(auditLog);
        }
    }

    private void sinDatos(DateRange range) {
        when(passStatsDao.salesIn(range, DashboardFilter.NONE)).thenReturn(PassSalesDto.EMPTY);
        when(passStatsDao.revenueByDay(range, DashboardFilter.NONE)).thenReturn(Map.of());
        when(courseStatsDao.collectedRevenueByDay(range, DashboardFilter.NONE)).thenReturn(Map.of());
        when(summaryDao.feesByReceiptStatus(range)).thenReturn(List.of());
        when(summaryDao.ticketTotals(any(), any())).thenReturn(new TicketStatsDto(null, "", 0, 0, 0, null));
    }

    @Nested
    class Resumen {

        private static final DateRange OTONO = new DateRange(LocalDate.of(2026, 9, 15), LocalDate.of(2026, 11, 10));
        private static final TicketStatsDto NINGUNA = new TicketStatsDto(null, "", 0, 0, 0, null);

        @BeforeEach
        void sinIncidencias() {
            lenient().when(summaryDao.ticketTotals(any(), any())).thenReturn(NINGUNA);
        }

        private void sinIngresos() {
            when(passStatsDao.salesIn(OTONO, DashboardFilter.NONE)).thenReturn(PassSalesDto.EMPTY);
            when(passStatsDao.revenueByDay(OTONO, DashboardFilter.NONE)).thenReturn(Map.of());
            when(courseStatsDao.collectedRevenueByDay(OTONO, DashboardFilter.NONE)).thenReturn(Map.of());
            when(summaryDao.feesByReceiptStatus(OTONO)).thenReturn(List.of());
        }

        @Test
        void elPeriodoPorDefectoEsElMesEnCurso() {
            assertEquals(new DateRange(LocalDate.of(2026, 11, 1), TODAY), service.defaultRange());
        }

        @Test
        void losEmpleadosSalenPorSuSeudonimoYEnSuOrden() {
            sinIngresos();
            when(summaryDao.ticketsByAssignee(OTONO, null)).thenReturn(List.of(
                    new TicketStatsDto(1L, "Laura García López", 0, 2, 1, null),
                    new TicketStatsDto(4L, "Carla Soto Mora", 0, 1, 0, null)));

            List<TicketStatsDto> byEmployee = service.summary(OTONO).incidents().byEmployee();

            assertEquals(List.of(PSEUDONYMS.of(1), PSEUDONYMS.of(4)).stream().sorted().toList(),
                    byEmployee.stream().map(TicketStatsDto::name).toList());
            assertEquals(2, byEmployee.stream().filter(e -> e.id() == 1L).findFirst().orElseThrow().closed());
        }

        @Test
        void losIngresosSeAgrupanPorMesYSaleTodoMesDelRangoAunqueNoTengaNada() {
            when(passStatsDao.salesIn(OTONO, DashboardFilter.NONE)).thenReturn(new PassSalesDto(3, 5));
            when(passStatsDao.revenueByDay(OTONO, DashboardFilter.NONE)).thenReturn(Map.of(
                    LocalDate.of(2026, 9, 20), new BigDecimal("10.00"),
                    LocalDate.of(2026, 9, 30), new BigDecimal("8.5"),
                    LocalDate.of(2026, 11, 2), new BigDecimal("18")));
            when(courseStatsDao.collectedRevenueByDay(OTONO, DashboardFilter.NONE)).thenReturn(Map.of(
                    LocalDate.of(2026, 11, 1), new BigDecimal("30.00")));
            when(summaryDao.feesByReceiptStatus(OTONO)).thenReturn(List.of(
                    new FeeStatusDto(ReceiptStatus.COLLECTED, 1, new BigDecimal("30.00")),
                    new FeeStatusDto(ReceiptStatus.RETURNED, 1, new BigDecimal("25.5"))));

            EconomicSummaryDto economic = service.summary(OTONO).economic();

            assertEquals(new BigDecimal("36.50"), economic.passesRevenue());
            assertEquals(3, economic.passPurchases());
            assertEquals(5, economic.passesSold());
            assertEquals(List.of(
                    new MonthlyRevenueDto(YearMonth.of(2026, 9), new BigDecimal("18.50"), new BigDecimal("0.00"),
                            new BigDecimal("0.00")),
                    new MonthlyRevenueDto(YearMonth.of(2026, 10), new BigDecimal("0.00"), new BigDecimal("0.00"),
                            new BigDecimal("0.00")),
                    new MonthlyRevenueDto(YearMonth.of(2026, 11), new BigDecimal("18.00"), new BigDecimal("30.00"),
                            new BigDecimal("0.00"))),
                    economic.byMonth());
            // Las devueltas no son ingresos
            assertEquals(new BigDecimal("30.00"), economic.collectedFees());
            assertEquals(new BigDecimal("66.50"), economic.totalRevenue());
        }

        @Test
        void losAlquileresSumanLosDiasPasadosYLasFianzasRetenidas() {
            sinIngresos();
            when(rentalStatsDao.incomeByDay(OTONO, DashboardFilter.NONE, TODAY))
                    .thenReturn(Map.of(LocalDate.of(2026, 11, 7), new BigDecimal("480.00")));
            when(rentalStatsDao.depositDeductionsByDay(OTONO, DashboardFilter.NONE))
                    .thenReturn(Map.of(LocalDate.of(2026, 11, 7), new BigDecimal("75.00")));

            EconomicSummaryDto economic = service.summary(OTONO).economic();

            assertEquals(new BigDecimal("555.00"), economic.rentalsRevenue());
            assertEquals(new BigDecimal("555.00"), economic.totalRevenue());
            assertEquals(new BigDecimal("555.00"), economic.byMonth().get(2).rentals());
        }

        @Test
        void salenTodosLosEstadosDeLosRecibosGuardados() {
            sinIngresos();

            List<FeeStatusDto> fees = service.summary(OTONO).economic().fees();

            assertEquals(List.of(ReceiptStatus.GENERATED, ReceiptStatus.ISSUED, ReceiptStatus.COLLECTED,
                    ReceiptStatus.RETURNED, ReceiptStatus.RECLAIMED), fees.stream().map(FeeStatusDto::status).toList());
            fees.forEach(fee -> {
                assertEquals(0, fee.receipts());
                assertEquals(new BigDecimal("0.00"), fee.amount());
            });
        }

        @Test
        void lasReparacionesSumanLasOrdenesDeCadaInstalacionYLlevanSeudonimos() {
            sinIngresos();
            LocalDateTime ahora = TODAY.atTime(12, 0);
            RepairStatsDto piscina = new RepairStatsDto(1L, "Piscina", 2, 10, 1, 3);
            RepairStatsDto padel = new RepairStatsDto(2L, "Padel", 1, 4, 1, 0);
            when(summaryDao.repairsByFacility(OTONO, ahora)).thenReturn(List.of(padel, piscina));
            when(summaryDao.repairsByEmployee(OTONO, ahora))
                    .thenReturn(List.of(new RepairStatsDto(4L, "Carla Soto Mora", 3, 14, 2, 0)));

            RepairSummaryDto repairs = service.summary(OTONO).repairs();

            assertEquals(new RepairStatsDto(null, "", 3, 14, 2, 3), repairs.total());
            assertEquals(List.of(padel, piscina), repairs.byFacility());
            assertEquals(PSEUDONYMS.of(4), repairs.byEmployee().get(0).name());
        }

        @Test
        void laOcupacionComparaLasHorasConAlgunaReservaConLasQueAbreElClub() {
            // Del lunes 9 al domingo 15 de noviembre: 6 días abiertos de 14 horas = 84 horas
            DateRange semana = new DateRange(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 15));
            when(passStatsDao.salesIn(semana, DashboardFilter.NONE)).thenReturn(PassSalesDto.EMPTY);
            when(passStatsDao.revenueByDay(semana, DashboardFilter.NONE)).thenReturn(Map.of());
            when(courseStatsDao.collectedRevenueByDay(semana, DashboardFilter.NONE)).thenReturn(Map.of());
            when(summaryDao.feesByReceiptStatus(semana)).thenReturn(List.of());
            when(summaryDao.bookingsByFacility(semana)).thenReturn(List.of(
                    new FacilityOccupancyDto(1, "Piscina", "POOL", BookType.INDIVIDUAL, 10, 30, 42, null),
                    new FacilityOccupancyDto(2, "Padel", "OTHER", BookType.COLLECTIVE, 4, 8, 21, null)));

            List<FacilityOccupancyDto> usage = service.summary(semana).usage();

            // 42 de 84 = 50 % y 21 de 84 = 25 %, sin contar el aforo
            assertEquals(new BigDecimal("50.0"), usage.get(0).occupancy());
            assertEquals(new BigDecimal("25.0"), usage.get(1).occupancy());
        }

        @Test
        void unRangoDeSoloDomingosNoTieneOcupacion() {
            DateRange domingo = new DateRange(LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 15));
            when(passStatsDao.salesIn(domingo, DashboardFilter.NONE)).thenReturn(PassSalesDto.EMPTY);
            when(passStatsDao.revenueByDay(domingo, DashboardFilter.NONE)).thenReturn(Map.of());
            when(courseStatsDao.collectedRevenueByDay(domingo, DashboardFilter.NONE)).thenReturn(Map.of());
            when(summaryDao.feesByReceiptStatus(domingo)).thenReturn(List.of());
            when(summaryDao.bookingsByFacility(domingo)).thenReturn(List.of(
                    new FacilityOccupancyDto(1, "Piscina", "POOL", BookType.INDIVIDUAL, 10, 0, 0, null)));

            assertNull(service.summary(domingo).usage().get(0).occupancy());
        }
    }
}
