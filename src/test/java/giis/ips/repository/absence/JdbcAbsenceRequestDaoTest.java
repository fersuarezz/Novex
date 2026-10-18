package giis.ips.repository.absence;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.absence.AbsencePeriod;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.absence.NewAbsenceRequestDto;
import giis.ips.domain.model.absence.PendingAbsenceDto;
import giis.ips.service.absence.AbsenceRequestDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcAbsenceRequestDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql", "/sql/availability-test-data.sql"})
class JdbcAbsenceRequestDaoTest {

    // Del 1 de febrero de 2026 al 31 de enero de 2027
    private static final AbsencePeriod PERIODO_2026 = AbsencePeriod.containing(LocalDate.of(2026, 10, 16));

    @Autowired
    private AbsenceRequestDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void findApprovedCoveringIncluyeElPrimerDiaDeLaAusencia() {
        assertEquals(List.of(2L), ausentesEl(LocalDate.of(2026, 8, 3)));
    }

    @Test
    void findApprovedCoveringIncluyeElUltimoDiaDeLaAusencia() {
        assertEquals(List.of(2L), ausentesEl(LocalDate.of(2026, 8, 12)));
    }

    @Test
    void findApprovedCoveringNoIncluyeElDiaSiguienteAlFinal() {
        assertTrue(ausentesEl(LocalDate.of(2026, 8, 13)).isEmpty());
    }

    @Test
    void findApprovedCoveringDevuelveTodosLosEmpleadosAusentesEseDia() {
        assertEquals(List.of(2L, 3L), ausentesEl(LocalDate.of(2026, 8, 5)));
    }

    @Test
    void findApprovedCoveringIgnoraLasAusenciasNoAprobadas() {
        assertTrue(ausentesEl(LocalDate.of(2026, 10, 9)).isEmpty());    // PENDING
        assertTrue(ausentesEl(LocalDate.of(2026, 11, 2)).isEmpty());    // CANCELLED
        assertTrue(ausentesEl(LocalDate.of(2026, 12, 21)).isEmpty());   // REJECTED
    }

    @Test
    void findApprovedCoveringConvierteLaAusenciaADto() {
        AbsenceRequestDto ausencia = dao.findApprovedCovering(LocalDate.of(2026, 8, 6)).stream()
                .filter(a -> a.userId() == 3L)
                .findFirst()
                .orElseThrow();

        assertEquals(LocalDate.of(2026, 8, 5), ausencia.startDate());
        assertEquals(2, ausencia.days());
    }

    @Test
    void hasApprovedCoveringDentroYFueraDeLaAusencia() {
        assertTrue(dao.hasApprovedCovering(2, LocalDate.of(2026, 8, 3)));
        assertTrue(dao.hasApprovedCovering(2, LocalDate.of(2026, 8, 12)));
        assertFalse(dao.hasApprovedCovering(2, LocalDate.of(2026, 8, 2)));
        assertFalse(dao.hasApprovedCovering(2, LocalDate.of(2026, 8, 13)));
    }

    @Test
    void hasApprovedCoveringSoloMiraLasAusenciasDelEmpleado() {
        assertFalse(dao.hasApprovedCovering(3, LocalDate.of(2026, 8, 10)));
    }

    @Test
    void hasApprovedCoveringIgnoraLasAusenciasNoAprobadas() {
        assertFalse(dao.hasApprovedCovering(3, LocalDate.of(2026, 10, 9)));
        assertFalse(dao.hasApprovedCovering(9, LocalDate.of(2026, 11, 2)));
        assertFalse(dao.hasApprovedCovering(10, LocalDate.of(2026, 12, 21)));
    }

    @Test
    void existsOverlapDetectaSolapesEnLosExtremos() {
        assertTrue(dao.existsOverlap(2, LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 20)));
        assertTrue(dao.existsOverlap(2, LocalDate.of(2026, 7, 25), LocalDate.of(2026, 8, 3)));
        assertTrue(dao.existsOverlap(2, LocalDate.of(2026, 8, 12), LocalDate.of(2026, 8, 12)));
        assertFalse(dao.existsOverlap(2, LocalDate.of(2026, 8, 13), LocalDate.of(2026, 8, 20)));
        assertFalse(dao.existsOverlap(2, LocalDate.of(2026, 7, 25), LocalDate.of(2026, 8, 2)));
    }

    @Test
    void existsOverlapTieneEnCuentaLasPendientes() {
        assertTrue(dao.existsOverlap(3, LocalDate.of(2026, 10, 9), LocalDate.of(2026, 10, 9)));
    }

    @Test
    void existsOverlapIgnoraLasCanceladasYRechazadas() {
        assertFalse(dao.existsOverlap(9, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 6)));
        assertFalse(dao.existsOverlap(10, LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 28)));
    }

    @Test
    void existsOverlapSoloMiraLasSolicitudesDelEmpleado() {
        assertFalse(dao.existsOverlap(9, LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 12)));
    }

    @Test
    void usedDaysSumaPendientesYAprobadasDelTipo() {
        assertEquals(3, dao.usedDays(3, AbsenceType.PERSONAL, PERIODO_2026));
        assertEquals(10, dao.usedDays(2, AbsenceType.VACATION, PERIODO_2026));
        assertEquals(0, dao.usedDays(2, AbsenceType.PERSONAL, PERIODO_2026));
    }

    @Test
    void usedDaysSoloCuentaElPeriodoIndicado() {
        assertEquals(0, dao.usedDays(2, AbsenceType.VACATION, AbsencePeriod.containing(LocalDate.of(2027, 3, 1))));
    }

    @Test
    void usedDaysCuentaEneroEnElPeriodoQueEmpezoElAnioAnterior() {
        dao.insert(new NewAbsenceRequestDto(
                AbsenceType.VACATION, LocalDate.of(2027, 1, 25), LocalDate.of(2027, 1, 29), 9), 5,
                AbsenceStatus.PENDING, null);

        assertEquals(5, dao.usedDays(9, AbsenceType.VACATION, PERIODO_2026));
        assertEquals(0, dao.usedDays(9, AbsenceType.VACATION, AbsencePeriod.containing(LocalDate.of(2027, 3, 1))));
    }

    @Test
    void usedDaysIgnoraLasCanceladasYRechazadas() {
        assertEquals(0, dao.usedDays(9, AbsenceType.VACATION, PERIODO_2026));
        assertEquals(0, dao.usedDays(10, AbsenceType.VACATION, PERIODO_2026));
    }

    @Test
    void findOverlappingFiltraPorEmpleadosYFechas() {
        assertEquals(List.of(2L, 3L), ausentesEntre(List.of(2L, 3L), LocalDate.of(2026, 8, 6), LocalDate.of(2026, 8, 6)));
        assertEquals(List.of(3L), ausentesEntre(List.of(3L), LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31)));
        assertEquals(List.of(2L), ausentesEntre(List.of(2L, 3L), LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 31)));
    }

    @Test
    void findOverlappingIgnoraLasNoAprobadas() {
        assertTrue(ausentesEntre(List.of(3L, 9L, 10L), LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31)).isEmpty());
    }

    @Test
    void findOverlappingSinEmpleadosDevuelveListaVacia() {
        assertTrue(dao.findOverlapping(List.of(), AbsenceStatus.APPROVED, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31)).isEmpty());
    }

    @Test
    void insertGuardaUnaSolicitudPendienteSinResolver() {
        long id = dao.insert(new NewAbsenceRequestDto(
                AbsenceType.PERSONAL, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 21), 9), 2,
                AbsenceStatus.PENDING, null);

        Map<String, Object> fila = fila(id);
        assertEquals("PERSONAL", fila.get("type"));
        assertEquals(LocalDate.of(2026, 10, 20), ((java.sql.Date) fila.get("startDate")).toLocalDate());
        assertEquals(LocalDate.of(2026, 10, 21), ((java.sql.Date) fila.get("endDate")).toLocalDate());
        assertEquals(2, ((Number) fila.get("days")).intValue());
        assertEquals("PENDING", fila.get("status"));
        assertEquals(9L, ((Number) fila.get("requester_id")).longValue());
        assertNull(fila.get("resolution_reason"));
        assertNull(fila.get("resolved_at"));
        assertNotNull(fila.get("created_at"));
    }

    @Test
    void insertDeUnaRechazadaGuardaElMotivoYLaFechaDeResolucion() {
        long id = dao.insert(new NewAbsenceRequestDto(
                AbsenceType.VACATION, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 23), 9), 5,
                AbsenceStatus.REJECTED, "absencerequest.noCoverage");

        Map<String, Object> fila = fila(id);
        assertEquals("REJECTED", fila.get("status"));
        assertEquals("absencerequest.noCoverage", fila.get("resolution_reason"));
        assertNotNull(fila.get("resolved_at"));
    }

    @Test
    void findOverlappingConPendientesSoloDevuelveLasPendientes() {
        List<AbsenceRequestDto> pendientes = dao.findOverlapping(List.of(2L, 3L), AbsenceStatus.PENDING,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 10, 31));

        assertEquals(List.of(3L), pendientes.stream().map(AbsenceRequestDto::id).toList());
    }

    @Test
    void findByRequesterDevuelveSusSolicitudesDeLaMasRecienteALaMasAntigua() {
        assertEquals(List.of(3L, 2L), dao.findByRequester(3).stream().map(AbsenceRequestDto::id).toList());
        assertTrue(dao.findByRequester(11).isEmpty());
    }

    @Test
    void findByIdDevuelveLaSolicitudSiExiste() {
        AbsenceRequestDto solicitud = dao.findById(1).orElseThrow();

        assertEquals(AbsenceType.VACATION, solicitud.type());
        assertEquals(AbsenceStatus.APPROVED, solicitud.status());
        assertEquals(2L, solicitud.userId());
        assertTrue(dao.findById(99).isEmpty());
    }

    @Test
    void findPendingTraeElEmpleadoYSuEquipo() {
        long sinEquipo = dao.insert(new NewAbsenceRequestDto(
                AbsenceType.PERSONAL, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 20), 9), 1,
                AbsenceStatus.PENDING, null);

        List<PendingAbsenceDto> pendientes = dao.findPending();

        assertEquals(List.of(3L, sinEquipo), pendientes.stream().map(p -> p.request().id()).toList());
        PendingAbsenceDto deMarta = pendientes.get(0);
        assertEquals("Marta", deMarta.employee().name());
        assertEquals(1L, deMarta.employee().teamId());
        assertEquals("Mantenimiento Norte", deMarta.teamName());
        assertNull(pendientes.get(1).teamName());
    }

    @Test
    void findPendingNoIncluyeLasSolicitudesDeEmpleadosDesactivados() {
        dao.insert(new NewAbsenceRequestDto(
                AbsenceType.PERSONAL, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 20), 11), 1,
                AbsenceStatus.PENDING, null);   // Raul esta desactivado

        List<PendingAbsenceDto> pendientes = dao.findPending();

        assertEquals(List.of(3L), pendientes.stream().map(p -> p.request().id()).toList());
    }

    @Test
    void findPendingSinPendientesEstaVacia() {
        dao.cancel(3, 3);   // la unica pendiente de los datos de prueba

        assertTrue(dao.findPending().isEmpty());
    }

    @Test
    void insertNoPermiteUnaRechazadaSinMotivo() {
        NewAbsenceRequestDto solicitud = new NewAbsenceRequestDto(
                AbsenceType.VACATION, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 23), 9);

        assertThrows(DataIntegrityViolationException.class,
                () -> dao.insert(solicitud, 5, AbsenceStatus.REJECTED, null));
    }

    @Test
    void cancelarUnaPendientePropiaLaDejaCancelada() {
        assertTrue(dao.cancel(3, 3));
        assertEquals("CANCELLED", fila(3).get("status"));
    }

    @Test
    void noSePuedeCancelarUnaSolicitudAjenaNiUnaQueNoEstaPendiente() {
        assertFalse(dao.cancel(3, 2));      // es de Marta, no de Carlos
        assertFalse(dao.cancel(1, 2));      // ya esta aprobada
        assertEquals("PENDING", fila(3).get("status"));
        assertEquals("APPROVED", fila(1).get("status"));
    }

    @Test
    void resolveGuardaElEstadoElMotivoYElAprobador() {
        assertTrue(dao.resolve(3, AbsenceStatus.APPROVED, "Todo cubierto", 1L));

        Map<String, Object> fila = fila(3);
        assertEquals("APPROVED", fila.get("status"));
        assertEquals("Todo cubierto", fila.get("resolution_reason"));
        assertEquals(1L, ((Number) fila.get("approver_id")).longValue());
        assertNotNull(fila.get("resolved_at"));
    }

    @Test
    void resolveSinAprobadorNiMotivoDejaLasColumnasVacias() {
        assertTrue(dao.resolve(3, AbsenceStatus.APPROVED, null, null));

        Map<String, Object> fila = fila(3);
        assertNull(fila.get("resolution_reason"));
        assertNull(fila.get("approver_id"));
    }

    @Test
    void resolveDeUnaDenegacionAutomaticaNoTieneAprobador() {
        assertTrue(dao.resolve(3, AbsenceStatus.REJECTED, "absencerequest.noCoverage", null));

        Map<String, Object> fila = fila(3);
        assertEquals("REJECTED", fila.get("status"));
        assertNull(fila.get("approver_id"));
    }

    @Test
    void resolveNoCambiaUnaSolicitudQueNoEstaPendiente() {
        assertFalse(dao.resolve(1, AbsenceStatus.REJECTED, "Demasiado tarde", 1L));
        assertEquals("APPROVED", fila(1).get("status"));
    }

    private Map<String, Object> fila(long id) {
        return jdbc.queryForMap("SELECT * FROM absence_request WHERE id = ?", id);
    }

    private List<Long> ausentesEntre(List<Long> empleados, LocalDate inicio, LocalDate fin) {
        return dao.findOverlapping(empleados, AbsenceStatus.APPROVED, inicio, fin).stream()
                .map(AbsenceRequestDto::userId).sorted().toList();
    }

    private List<Long>ausentesEl(LocalDate fecha) {
        return dao.findApprovedCovering(fecha).stream().map(AbsenceRequestDto::userId).sorted().toList();
    }
}
