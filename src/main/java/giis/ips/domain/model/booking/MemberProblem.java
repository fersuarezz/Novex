package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.util.List;

/**
 * Requisito que un miembro de la reserva no cumple.
 *
 * @param nif    DNI del miembro del grupo, o null si es el socio que reserva
 * @param reason qué falla: {@code noPass}, {@code tooSoon} o {@code notFound}
 * @param args   datos del mensaje: instalación y, en {@code tooSoon}, fecha y hora de la otra reserva
 */
public record MemberProblem(@Nullable String nif, String reason, List<Object> args) {

    public boolean isBooker() {
        return nif == null;
    }
}
