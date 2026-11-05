package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalTime;

/**
 * Hora a la que empieza una franja de una instalación en el formulario de reserva: libre, fuera del límite de horas
 * del socio o ya reservada por él.
 *
 * @param freePlaces plazas libres en las de uso individual; null en las de uso colectivo, que se reservan enteras
 * @param overLimit  si al socio no le deja reservarla el límite de horas del mismo tipo de instalación
 * @param mineUntil  si es una reserva del propio socio, la hora a la que termina; null en las libres
 */
public record AvailableSlotDto(LocalTime start, @Nullable Integer freePlaces, boolean overLimit,
                               @Nullable LocalTime mineUntil) {

    public AvailableSlotDto(LocalTime start, @Nullable Integer freePlaces) {
        this(start, freePlaces, false, null);
    }

    public AvailableSlotDto(LocalTime start) {
        this(start, null);
    }

    /**
     * Reserva que ya tiene el socio a esa hora, para mostrarla en su sitio.
     */
    public static AvailableSlotDto mine(LocalTime start, LocalTime end) {
        return new AvailableSlotDto(start, null, false, end);
    }

    public boolean isMine() {
        return mineUntil != null;
    }

    public AvailableSlotDto withOverLimit(boolean overLimit) {
        return new AvailableSlotDto(start, freePlaces, overLimit, mineUntil);
    }
}
