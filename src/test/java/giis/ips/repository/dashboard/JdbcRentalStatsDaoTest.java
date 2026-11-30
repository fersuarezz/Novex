package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.RentalDepositDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.service.dashboard.RentalStatsDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcRentalStatsDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/rentals-test-data.sql"})
class JdbcRentalStatsDaoTest {

    private static final DateRange NOVIEMBRE = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final BigDecimal FIANZA = new BigDecimal("500.00");

    @Autowired
    private RentalStatsDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void incomeByDayCuentaLosAlquileresNoCanceladosElDiaAlquiladoSinLaFianza() {
        assertEquals(Map.of(LocalDate.of(2026, 11, 21), new BigDecimal("480.00")),
                dao.incomeByDay(NOVIEMBRE, DashboardFilter.NONE, LocalDate.of(2026, 11, 30)));
    }

    @Test
    void incomeByDayIncluyeLasReservasCanceladasPagadasPorLaEmpresa() {
        DateRange diciembre = new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertEquals(Map.of(LocalDate.of(2026, 12, 1), new BigDecimal("486.00")),
                dao.incomeByDay(diciembre, DashboardFilter.NONE, LocalDate.of(2026, 12, 2)));
    }

    @Test
    void incomeByDayNoCuentaUnAlquilerHastaQuePasaSuDia() {
        assertEquals(Map.of(), dao.incomeByDay(NOVIEMBRE, DashboardFilter.NONE, LocalDate.of(2026, 11, 21)));
    }

    @Test
    void depositDeductionsByDayCuentaLoDescontadoElDiaQueSeReviso() {
        jdbc.update("UPDATE facility_rental SET deposit_deduction = 120.50, deposit_resolved_at = '2026-11-22 18:00:00'"
                + " WHERE id = 1");

        assertEquals(Map.of(LocalDate.of(2026, 11, 22), new BigDecimal("120.50")),
                dao.depositDeductionsByDay(NOVIEMBRE, DashboardFilter.NONE));
    }

    @Test
    void depositDeductionsByDayNoCuentaLasFianzasDevueltasEnteras() {
        jdbc.update("UPDATE facility_rental SET deposit_deduction = 0, deposit_resolved_at = '2026-11-22 18:00:00'"
                + " WHERE id = 1");

        assertEquals(Map.of(), dao.depositDeductionsByDay(NOVIEMBRE, DashboardFilter.NONE));
    }

    @Test
    void depositsInDevuelveLasFianzasDeLosAlquileresConfirmadosEnElPeriodoAunqueSeCancelaran() {
        assertEquals(Set.of(
                        new RentalDepositDto(LocalDate.of(2026, 11, 21), RentalStatus.ACTIVE, FIANZA, null),
                        new RentalDepositDto(LocalDate.of(2026, 12, 1), RentalStatus.ACTIVE, FIANZA, null),
                        new RentalDepositDto(LocalDate.of(2026, 11, 25), RentalStatus.CANCELLED, FIANZA, null)),
                Set.copyOf(dao.depositsIn(NOVIEMBRE, DashboardFilter.NONE)));
    }

    @Test
    void depositsInSoloCuentaLosConfirmadosEnElPeriodo() {
        DateRange desdeEl15 = new DateRange(LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 30));

        assertEquals(Set.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 25)),
                dao.depositsIn(desdeEl15, DashboardFilter.NONE).stream().map(RentalDepositDto::rentalDate)
                        .collect(Collectors.toSet()));
    }

    @Test
    void depositsInTraeLoDescontadoAlRevisarla() {
        jdbc.update("UPDATE facility_rental SET deposit_deduction = 120.50, deposit_resolved_at = '2026-11-22 18:00:00'"
                + " WHERE id = 1");

        assertEquals(List.of(new RentalDepositDto(LocalDate.of(2026, 11, 21), RentalStatus.ACTIVE, FIANZA,
                        new BigDecimal("120.50"))),
                dao.depositsIn(NOVIEMBRE, new DashboardFilter(6L, null, null)).stream()
                        .filter(fianza -> fianza.deduction() != null).toList());
    }

    @Test
    void depositsInFiltraPorInstalacion() {
        assertEquals(List.of(new RentalDepositDto(LocalDate.of(2026, 11, 25), RentalStatus.CANCELLED, FIANZA, null)),
                dao.depositsIn(NOVIEMBRE, new DashboardFilter(5L, null, null)));
    }

    @Test
    void incomeByDayFiltraPorInstalacionYPorTipo() {
        LocalDate hoy = LocalDate.of(2026, 11, 30);

        assertEquals(Map.of(), dao.incomeByDay(NOVIEMBRE, new DashboardFilter(5L, null, null), hoy));
        assertEquals(Map.of(LocalDate.of(2026, 11, 21), new BigDecimal("480.00")),
                dao.incomeByDay(NOVIEMBRE, new DashboardFilter(null, "COURT", null), hoy));
    }
}
