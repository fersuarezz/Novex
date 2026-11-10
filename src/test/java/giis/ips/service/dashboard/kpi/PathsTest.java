package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.DateRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PathsTest {

    @Test
    void losValoresDeLaConsultaSeCodifican() {
        assertEquals("/facilities?type=Pista+de+p%C3%A1del", Paths.facilitiesOfType("Pista de pádel"));
    }

    @Test
    void lasIncidenciasDelPeriodoSeFiltranPorSuFechaDeApertura() {
        assertEquals("/tickets?from=2026-10-01&to=2026-10-31",
                Paths.ticketsOpenedIn(new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))));
    }

    @Test
    void elDetalleDeUnaInstalacionLlevaSuId() {
        assertEquals("/facilities/3", Paths.facility(3));
    }
}
