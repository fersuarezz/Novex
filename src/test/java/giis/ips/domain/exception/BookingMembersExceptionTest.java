package giis.ips.domain.exception;

import giis.ips.domain.model.booking.MemberProblem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingMembersExceptionTest {

    @Test
    void separaLosFallosDeQuienReservaDeLosDeCadaMiembroDelGrupo() {
        MemberProblem propio = new MemberProblem(null, "noPass", List.of("Pádel"));
        MemberProblem deB = new MemberProblem("B", "notFound", List.of());
        MemberProblem deA = new MemberProblem("A", "noPass", List.of("Pádel"));
        MemberProblem otroDeB = new MemberProblem("B", "hoursLimit", List.of());

        BookingMembersException e = new BookingMembersException(List.of(propio, deB, deA, otroDeB));

        assertEquals(List.of(propio), e.getBookerProblems());
        // En el orden en que aparecen, para mostrarlos como el grupo
        assertEquals(List.of("B", "A"), List.copyOf(e.getPartnerProblems().keySet()));
        assertEquals(Map.of("B", List.of(deB, otroDeB), "A", List.of(deA)), e.getPartnerProblems());
    }

    @Test
    void sinFallosDelGrupoNoHayMiembrosQueMostrar() {
        BookingMembersException e = new BookingMembersException(List.of(new MemberProblem(null, "noPass", List.of())));

        assertEquals(Map.of(), e.getPartnerProblems());
    }
}
