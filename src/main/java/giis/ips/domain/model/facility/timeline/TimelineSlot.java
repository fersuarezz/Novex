package giis.ips.domain.model.facility.timeline;

import jakarta.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Una franja ocupada de la instalación en un día concreto.
 *
 * @param title     nombre de lo que la ocupa, p. ej. el curso
 * @param detail    dato secundario, p. ej. el entrenador
 * @param seats     plazas de la instalación que reserva
 * @param occupancy texto que sustituye a "N plazas" cuando no describe bien la franja (p. ej. las plazas que
 *                  quedan en las reservas individuales); vacío para no mostrar esa línea, null para la de por defecto
 * @param tooltip   información completa que se ve al pasar el ratón, o null si basta con el título y la hora
 */
public record TimelineSlot(
        SlotKind kind,
        String title,
        @Nullable String detail,
        LocalDate date,
        LocalTime start,
        LocalTime end,
        int seats,
        @Nullable String occupancy,
        @Nullable String tooltip
) {
    public TimelineSlot(SlotKind kind, String title, @Nullable String detail, LocalDate date, LocalTime start,
                        LocalTime end, int seats) {
        this(kind, title, detail, date, start, end, seats, null, null);
    }
}
