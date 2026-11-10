package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.service.dashboard.PassStatsDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcPassStatsDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/dashboard-test-data.sql"})
class JdbcPassStatsDaoTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Autowired
    private PassStatsDao dao;

    @Test
    void sumaLasComprasDelRangoIncluidaLaDelUltimoDiaALasOnceYMedia() {
        assertEquals(new PassSalesDto(2, 3), dao.salesIn(OCTUBRE, DashboardFilter.NONE));
    }

    @Test
    void conFiltroDeTipoSoloCuentanLasComprasYBonosDeEseTipo() {
        assertEquals(new PassSalesDto(1, 1), dao.salesIn(OCTUBRE, new DashboardFilter(null, "POOL", null)));
        assertEquals(new PassSalesDto(2, 2), dao.salesIn(OCTUBRE, new DashboardFilter(null, "OTHER", null)));
    }

    @Test
    void sinVentasDevuelveCeros() {
        DateRange agosto = new DateRange(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31));

        assertEquals(new PassSalesDto(0, 0), dao.salesIn(agosto, DashboardFilter.NONE));
    }

    @Test
    void laRecaudacionPorDiaVaPorElDiaDelPago() {
        assertEquals(Map.of(
                        LocalDate.of(2026, 10, 3), new BigDecimal("33.60"),
                        LocalDate.of(2026, 10, 31), new BigDecimal("18.00")),
                inCents(dao.revenueByDay(OCTUBRE, DashboardFilter.NONE)));
    }

    @Test
    void conFiltroDeTipoUnaCompraMixtaSeRepartePorElPrecioDeCadaBono() {
        // El pago 1 (33,60 €) tiene un bono de piscina de 10 € y otro de 32 €: a la piscina le tocan 10/42, 8 €
        assertEquals(Map.of(LocalDate.of(2026, 10, 3), new BigDecimal("8.00")),
                inCents(dao.revenueByDay(OCTUBRE, new DashboardFilter(null, "POOL", null))));
        assertEquals(Map.of(
                        LocalDate.of(2026, 10, 3), new BigDecimal("25.60"),
                        LocalDate.of(2026, 10, 31), new BigDecimal("18.00")),
                inCents(dao.revenueByDay(OCTUBRE, new DashboardFilter(null, "OTHER", null))));
    }

    @Test
    void cuentaLosBonosPorTipoIncluidosLosTiposSinVentas() {
        Map<String, Long> porTipo = dao.passesByFacilityType(OCTUBRE, DashboardFilter.NONE);

        assertEquals(List.of("OTHER", "POOL", "TENNIS"), List.copyOf(porTipo.keySet()));
        assertEquals(List.of(2L, 1L, 0L), List.copyOf(porTipo.values()));
    }

    @Test
    void conFiltroDeTipoSoloApareceEseTipo() {
        assertEquals(Map.of("POOL", 1L), dao.passesByFacilityType(OCTUBRE, new DashboardFilter(1L, "POOL", null)));
    }

    /** El DAO no redondea cada día para que la suma cuadre con el total; aquí se compara al céntimo. */
    private static Map<LocalDate, BigDecimal> inCents(Map<LocalDate, BigDecimal> byDay) {
        return byDay.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                day -> day.getValue().setScale(2, RoundingMode.HALF_UP)));
    }
}
