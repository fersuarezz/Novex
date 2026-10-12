package giis.ips.repository.absence;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.absence.AbsenceDto;
import giis.ips.service.absence.AbsenceRequestDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcAbsenceRequestDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql", "/sql/availability-test-data.sql"})
class JdbcAbsenceRequestDaoTest {

    @Autowired
    private AbsenceRequestDao dao;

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
        AbsenceDto ausencia = dao.findApprovedCovering(LocalDate.of(2026, 8, 6)).stream()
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

    private List<Long> ausentesEl(LocalDate fecha) {
        return dao.findApprovedCovering(fecha).stream().map(AbsenceDto::userId).sorted().toList();
    }
}
