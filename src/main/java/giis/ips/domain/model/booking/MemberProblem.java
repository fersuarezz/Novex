package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.util.List;

/**
 * Requisito que un miembro de la reserva no cumple.
 *
 * @param nif    DNI del miembro del grupo, o null si es el socio que reserva
 * @param reason qué falla: {@code noPass}, {@code hoursLimit} o {@code notFound}
 * @param args   datos del mensaje: instalación y, en {@code hoursLimit}, fecha y hora de otra reserva suya del mismo
 *               tipo y el máximo de horas cada 24 horas
 */
public record MemberProblem(@Nullable String nif, String reason, List<Object> args) {

    public boolean isBooker() {
        return nif == null;
    }
}
