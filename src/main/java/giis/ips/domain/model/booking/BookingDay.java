package giis.ips.domain.model.booking;

import java.time.LocalDate;

/**
 * Día que se ofrece para reservar.
 *
 * @param open si el club abre ese día; los que cierra se muestran, pero no se pueden elegir
 */
public record BookingDay(LocalDate date, boolean open) {
}
