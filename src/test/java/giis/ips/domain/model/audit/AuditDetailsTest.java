package giis.ips.domain.model.audit;

import giis.ips.domain.model.ticket.TicketStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditDetailsTest {

    @Test
    void guardaLosDatosEnElOrdenEnQueSeDan() {
        AuditDetails details = AuditDetails.of("z", 1, "a", 2, "m", 3);

        assertEquals(List.of("z", "a", "m"), List.copyOf(details.asMap().keySet()));
    }

    @Test
    void losValoresNulosNoSeGuardan() {
        AuditDetails details = AuditDetails.of("nombre", "Ana", "motivo", null);

        assertEquals(Map.of("nombre", "Ana"), details.asMap());
        assertTrue(AuditDetails.of("motivo", null).isEmpty());
    }

    @Test
    void normalizaFechasEnumeradosNumerosYColecciones() {
        AuditDetails details = AuditDetails.of(
                "dia", LocalDate.of(2026, 11, 18),
                "inicio", LocalDateTime.of(2026, 11, 18, 10, 30),
                "hora", LocalTime.of(9, 0),
                "estado", TicketStatus.CLOSED,
                "importe", 12.5,
                "usos", 3,
                "lista", Arrays.asList(TicketStatus.OPEN, null, 7L));

        assertEquals("2026-11-18", details.asMap().get("dia"));
        assertEquals("2026-11-18T10:30", details.asMap().get("inicio"));
        assertEquals("09:00", details.asMap().get("hora"));
        assertEquals("CLOSED", details.asMap().get("estado"));
        assertEquals(new BigDecimal("12.5"), details.asMap().get("importe"));
        assertEquals(3, details.asMap().get("usos"));
        assertEquals(List.of("OPEN", 7L), details.asMap().get("lista"));
    }

    @Test
    void withDevuelveUnaCopiaConElDatoNuevo() {
        AuditDetails original = AuditDetails.of("a", 1);

        AuditDetails copy = original.with("b", 2);

        assertEquals(Map.of("a", 1), original.asMap());
        assertEquals(AuditDetails.of("a", 1, "b", 2), copy);
        assertEquals(original, original.with("c", null));
    }

    @Test
    void losDatosNoSePuedenCambiarDesdeFuera() {
        Map<String, Object> map = AuditDetails.of("a", 1).asMap();

        assertThrows(UnsupportedOperationException.class, () -> map.put("b", 2));
    }

    @Test
    void lasClavesYLosValoresVanPorParejasYLasClavesSonTexto() {
        assertThrows(IllegalArgumentException.class, () -> AuditDetails.of("a"));
        assertThrows(IllegalArgumentException.class, () -> AuditDetails.of(1, "a"));
    }

    @Test
    void noneEstaVacio() {
        assertTrue(AuditDetails.NONE.isEmpty());
        assertFalse(AuditDetails.of("a", "b").isEmpty());
    }
}
