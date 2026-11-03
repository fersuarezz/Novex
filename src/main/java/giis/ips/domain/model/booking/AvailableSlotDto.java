package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalTime;

/**
 * Hora a la que todavía se puede reservar una instalación.
 *
 * @param freePlaces plazas libres en las de uso individual; null en las de uso colectivo, que se reservan enteras
 */
public record AvailableSlotDto(LocalTime start, @Nullable Integer freePlaces) {

    public AvailableSlotDto(LocalTime start) {
        this(start, null);
    }
}
