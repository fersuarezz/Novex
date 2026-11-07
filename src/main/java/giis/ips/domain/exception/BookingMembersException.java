package giis.ips.domain.exception;

import giis.ips.domain.model.booking.MemberProblem;

import java.io.Serial;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Algún miembro de la reserva no cumple los requisitos. Lleva todos los fallos, de todos los miembros, separados
 * para mostrar los del socio que reserva en el aviso y los del resto junto a cada uno.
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

    /**
     * Fallos del socio que reserva.
     */
    public List<MemberProblem> getBookerProblems() {
        return problems.stream().filter(MemberProblem::isBooker).toList();
    }

    /**
     * Fallos del resto del grupo, por DNI y en el orden en que se añadieron.
     */
    public Map<String, List<MemberProblem>> getPartnerProblems() {
        return problems.stream()
                .filter(problem -> !problem.isBooker())
                .collect(Collectors.groupingBy(MemberProblem::nif, LinkedHashMap::new, Collectors.toList()));
    }
}
