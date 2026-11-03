package giis.ips.service.dashboard.kpi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PathsTest {

    @Test
    void losValoresDeLaConsultaSeCodifican() {
        assertEquals("/facilities?type=Pista+de+p%C3%A1del", Paths.facilitiesOfType("Pista de pádel"));
        assertEquals("/tickets?status=OPEN", Paths.ticketsWithStatus("OPEN"));
    }

    @Test
    void elDetalleDeUnaInstalacionLlevaSuId() {
        assertEquals("/facilities/3", Paths.facility(3));
    }
}
