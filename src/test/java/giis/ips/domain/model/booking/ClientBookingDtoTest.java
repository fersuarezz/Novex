package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.BookType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientBookingDtoTest {

    private static ClientBookingDto grupo(List<String> resto, List<String> hanPedido, int minimo) {
        return new ClientBookingDto(1, 6, "Pádel", BookType.COLLECTIVE, LocalDateTime.of(2026, 12, 4, 10, 0),
                BookingStatus.ACTIVE, null, null, null, resto, 1, false, false, null, hanPedido, minimo);
    }

    @Test
    void siElRestoLlegaAlMinimoNoPasaNadaConElGrupo() {
        ClientBookingDto reserva = grupo(List.of("Paula", "Lucía"), List.of(), 2);
        assertFalse(reserva.cancelWouldBeRequest());
        assertFalse(reserva.cancelWouldCancelGroup());
    }

    @Test
    void siSinElNoSeLlegaAlMinimoQuedaPedida() {
        ClientBookingDto reserva = grupo(List.of("Paula"), List.of(), 2);
        assertTrue(reserva.cancelWouldBeRequest());
        assertFalse(reserva.cancelWouldCancelGroup());
    }

    @Test
    void losQueYaHanPedidoCancelarNoCuentanComoQueSeQuedan() {
        ClientBookingDto reserva = grupo(List.of("Paula", "Lucía"), List.of("Lucía"), 2);
        assertTrue(reserva.cancelWouldBeRequest());
    }

    @Test
    void siTodosLosDemasHanPedidoCancelarSeCancelaLaDeTodos() {
        ClientBookingDto reserva = grupo(List.of("Paula"), List.of("Paula"), 2);
        assertFalse(reserva.cancelWouldBeRequest());
        assertTrue(reserva.cancelWouldCancelGroup());
    }

    @Test
    void enLasIndividualesNoHayGrupo() {
        ClientBookingDto reserva = new ClientBookingDto(1, 5, "Gimnasio", BookType.INDIVIDUAL,
                LocalDateTime.of(2026, 12, 4, 10, 0), BookingStatus.ACTIVE, null, null, null, List.of(), 1,
                false, false, null, List.of(), 2);
        assertFalse(reserva.cancelWouldBeRequest());
        assertFalse(reserva.cancelWouldCancelGroup());
    }
}
