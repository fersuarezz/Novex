package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.domain.model.dashboard.PassUsageDto;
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

    // --- Bonos gastados en una instalación ---
    // Pago 1: 33,60 € por dos bonos; al de piscina (10 € de 42) le tocan 8,00 € y tiene 5 usos: 1,60 € cada uno.
    // El bono de OTHER (25,60 €) tiene 20 usos (19 restantes más la reserva activa): 1,28 € cada uno

    @Test
    void cadaUsoValeLoQueSePagoPorSuBonoEntreSusUsos() {
        // La piscina (1) tuvo en octubre dos reservas del mismo bono; la del 1 de noviembre queda fuera
        PassUsageDto usage = dao.usageIn(OCTUBRE, 1);

        assertEquals(2, usage.uses());
        assertEquals(1, usage.passes());
        assertEquals(new BigDecimal("3.20"), usage.revenue().setScale(2, RoundingMode.HALF_UP));
    }

    @Test
    void lasReservasCanceladasNoGastanBonoNiSumanImporte() {
        // El pádel (2) tiene una reserva activa y otra cancelada del mismo bono
        PassUsageDto usage = dao.usageIn(OCTUBRE, 2);

        assertEquals(1, usage.uses());
        assertEquals(new BigDecimal("1.28"), usage.revenue().setScale(2, RoundingMode.HALF_UP));
    }

    @Test
    void unaInstalacionSinReservasNoGastaBonos() {
        PassUsageDto usage = dao.usageIn(OCTUBRE, 3);

        assertEquals(0, usage.uses());
        assertEquals(0, usage.revenue().signum());
    }

    @Test
    void elImporteDeLosUsosVaPorElDiaDeLaReservaYNoPorElDeLaCompra() {
        assertEquals(Map.of(
                        LocalDate.of(2026, 10, 5), new BigDecimal("1.60"),
                        LocalDate.of(2026, 10, 31), new BigDecimal("1.60")),
                inCents(dao.usageRevenueByDay(OCTUBRE, 1)));
        assertEquals(Map.of(LocalDate.of(2026, 10, 15), new BigDecimal("1.28")),
                inCents(dao.usageRevenueByDay(OCTUBRE, 2)));
    }

    /** El DAO no redondea cada día para que la suma cuadre con el total; aquí se compara al céntimo. */
    private static Map<LocalDate, BigDecimal> inCents(Map<LocalDate, BigDecimal> byDay) {
        return byDay.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                day -> day.getValue().setScale(2, RoundingMode.HALF_UP)));
    }
}
