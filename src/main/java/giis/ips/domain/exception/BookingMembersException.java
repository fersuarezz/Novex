package giis.ips.domain.exception;

import giis.ips.domain.model.booking.MemberProblem;

import java.io.Serial;
import java.util.List;

/**
 * Algún miembro de la reserva no cumple los requisitos. Lleva todos los fallos, de todos los miembros, para
 * mostrar cada uno junto a quien lo tiene.
 */
public class BookingMembersException extends ValidationException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final transient List<MemberProblem> problems;

    public BookingMembersException(List<MemberProblem> problems) {
        super("booking.membersInvalid");
        this.problems = List.copyOf(problems);
    }

    public List<MemberProblem> getProblems() {
        return problems;
    }
}
