package giis.ips.domain.model.facility.timeline;

import jakarta.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Una franja ocupada de la instalación en un día concreto.
 *
 * @param title nombre de lo que la ocupa, p. ej. el curso
 * @param detail dato secundario, p. ej. el entrenador
 * @param seats plazas de la instalación que reserva
 */
public record TimelineSlot(
        SlotKind kind,
        String title,
        @Nullable String detail,
        LocalDate date,
        LocalTime start,
        LocalTime end,
        int seats
) {
}
