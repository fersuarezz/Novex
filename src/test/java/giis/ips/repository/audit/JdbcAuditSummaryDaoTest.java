package giis.ips.repository.audit;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.audit.summary.FacilityOccupancyDto;
import giis.ips.domain.model.audit.summary.FeeStatusDto;
import giis.ips.domain.model.audit.summary.TicketStatsDto;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.service.audit.AuditSummaryDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Con los datos del dashboard. Incidencias de octubre: se abren la 1, 2, 3, 5 y 6; se cierran la 2 (506 h), la 3 (2 h)
 * y la 6 (6 h); al acabar el mes siguen sin cerrar la 1, la 4 (abierta en septiembre) y la 5 (cerrada en noviembre).
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcAuditSummaryDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/dashboard-test-data.sql"})
class JdbcAuditSummaryDaoTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Autowired
    private AuditSummaryDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    private static Duration hours(long... hours) {
        long total = 0;
        for (long h : hours) {
            total += h;
        }
        return Duration.ofHours(total).dividedBy(hours.length);
    }

    @Test
    void lasCuotasSeAgrupanPorEstadoDelReciboSegunSuFechaDeValor() {
        // Cobradas: la 1, la 2 (día 31) y la 6, en los recibos 1 y 2. La 4 tiene fecha de valor en noviembre
        assertEquals(Set.of(
                        new FeeStatusDto(ReceiptStatus.COLLECTED, 2, new BigDecimal("85.50")),
                        new FeeStatusDto(ReceiptStatus.RETURNED, 1, new BigDecimal("25.50")),
                        new FeeStatusDto(ReceiptStatus.ISSUED, 1, new BigDecimal("30.00")),
                        new FeeStatusDto(ReceiptStatus.GENERATED, 1, new BigDecimal("30.00"))),
                Set.copyOf(dao.feesByReceiptStatus(OCTUBRE)));
    }

    @Test
    void elTotalDeIncidenciasCuentaAbiertasCerradasYPendientesAlAcabarElRango() {
        assertEquals(new TicketStatsDto(null, "", 5, 3, 3, hours(506, 2, 6)), dao.ticketTotals(OCTUBRE, null));
    }

    @Test
    void unaIncidenciaCerradaDespuesDelRangoEstabaPendiente() {
        // Hasta el día 20: la 2 se cerró el 31, así que entonces seguía abierta
        DateRange hasta20 = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 20));

        assertEquals(new TicketStatsDto(null, "", 4, 2, 3, hours(2, 6)), dao.ticketTotals(hasta20, null));
    }

    @Test
    void sinIncidenciasEnElRangoNoHayMedia() {
        DateRange agosto = new DateRange(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31));

        assertEquals(new TicketStatsDto(null, "", 0, 0, 0, null), dao.ticketTotals(agosto, null));
    }

    @Test
    void porTipo() {
        assertEquals(List.of(
                        new TicketStatsDto(null, "INCIDENT", 2, 1, 2, hours(2)),
                        new TicketStatsDto(null, "MAINTENANCE", 2, 2, 0, hours(506, 6)),
                        new TicketStatsDto(null, "WATER_QUALITY", 1, 0, 1, null)),
                dao.ticketsByType(OCTUBRE, null));
    }

    @Test
    void porInstalacionOrdenadasPorNombre() {
        assertEquals(List.of(
                        new TicketStatsDto(3L, "Gimnasio", 1, 1, 0, hours(6)),
                        new TicketStatsDto(1L, "Piscina Cubierta", 3, 1, 3, hours(2)),
                        new TicketStatsDto(2L, "Pistas de Padel", 1, 1, 0, hours(506))),
                dao.ticketsByFacility(OCTUBRE, null));
    }

    @Test
    void porEmpleadoAsignadoSinContarLasAbiertas() {
        assertEquals(List.of(new TicketStatsDto(2L, "Carlos Martinez Ruiz", 0, 3, 2, hours(506, 2, 6))),
                dao.ticketsByAssignee(OCTUBRE, null));
    }

    @Test
    void lasReparacionesSoloCuentanLasDeMantenimiento() {
        assertEquals(new TicketStatsDto(null, "", 2, 2, 0, hours(506, 6)),
                dao.ticketTotals(OCTUBRE, TicketType.MAINTENANCE));
        assertEquals(List.of(
                        new TicketStatsDto(3L, "Gimnasio", 1, 1, 0, hours(6)),
                        new TicketStatsDto(2L, "Pistas de Padel", 1, 1, 0, hours(506))),
                dao.ticketsByFacility(OCTUBRE, TicketType.MAINTENANCE));
    }

    @Test
    void elUsoCuentaLasReservasNoCanceladasDeLasInstalacionesQueSeReservan() {
        // La pista de tenis no se reserva; la reserva 5 está cancelada y la 4 es de noviembre
        assertEquals(List.of(
                        new FacilityOccupancyDto(3, "Gimnasio", "OTHER", BookType.COLLECTIVE, 30, 0, 0, null),
                        new FacilityOccupancyDto(1, "Piscina Cubierta", "POOL", BookType.INDIVIDUAL, 40, 2, 2, null),
                        new FacilityOccupancyDto(2, "Pistas de Padel", "OTHER", BookType.COLLECTIVE, 8, 1, 1, null)),
                dao.bookingsByFacility(OCTUBRE));
    }

    @Test
    void unaHoraCuentaUnaVezAunqueLaReservenVariosSocios() {
        // Carla reserva el pádel 2 horas para ella y para Dario: dos usos, pero la pista se ocupa 2 horas
        jdbc.update("INSERT INTO booking (id, reserved_at, duration_hours, pass_id, facility_id, booked_by) VALUES"
                + " (10, '2026-10-16 10:00:00', 2, 2, 2, 4), (11, '2026-10-16 10:00:00', 2, 3, 2, 4)");

        FacilityOccupancyDto padel = dao.bookingsByFacility(OCTUBRE).get(2);

        assertEquals(3, padel.uses());
        assertEquals(1 + 2, padel.bookedHours());
    }

    @Test
    void enUsoIndividualLasReservasQueSeSolapanOcupanLaHoraUnaSolaVez() {
        // En la piscina, una de 10 a 12 y otra de 11 a 12: ocupan las 10 y las 11
        jdbc.update("INSERT INTO booking (id, reserved_at, duration_hours, pass_id, facility_id, booked_by) VALUES"
                + " (10, '2026-10-20 10:00:00', 2, 1, 1, 4), (11, '2026-10-20 11:00:00', 1, 3, 1, 5)");

        FacilityOccupancyDto piscina = dao.bookingsByFacility(OCTUBRE).get(1);

        assertEquals(2 + 2, piscina.uses());
        assertEquals(2 + 2, piscina.bookedHours());
    }
}
