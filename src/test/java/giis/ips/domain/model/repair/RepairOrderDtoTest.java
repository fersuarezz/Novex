package giis.ips.domain.model.repair;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairOrderDtoTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 12, 10, 14, 0);

    private static RepairOrderDto orden(LocalDateTime cerradaEn) {
        return new RepairOrderDto(1, 2, 3, 4L, "Cambiar el suelo", 4, INICIO.minusDays(1), INICIO, FIN,
                cerradaEn, cerradaEn == null ? null : 4L);
    }

    @Test
    void elFinRealEsElCierreManualSoloSiLlegaAntesDeLaEstimacion() {
        assertEquals(FIN, orden(null).endsAt());
        assertEquals(FIN, orden(FIN.plusHours(1)).endsAt());
        assertEquals(FIN.minusHours(1), orden(FIN.minusHours(1)).endsAt());
    }

    @Test
    void estaEnCursoOProgramadaSegunElMomentoYElCierre() {
        RepairOrderDto abierta = orden(null);
        LocalDateTime antes = INICIO.minusHours(1);
        LocalDateTime durante = INICIO.plusHours(1);

        assertTrue(abierta.isScheduled(antes));
        assertFalse(abierta.isInProgress(antes));
        assertTrue(abierta.isInProgress(durante));
        assertFalse(abierta.isScheduled(durante));
        assertFalse(abierta.isInProgress(FIN));
        assertFalse(abierta.isScheduled(FIN));
        assertFalse(orden(INICIO.plusMinutes(30)).isInProgress(durante));
    }
}
