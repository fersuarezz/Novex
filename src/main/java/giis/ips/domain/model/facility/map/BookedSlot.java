package giis.ips.domain.model.facility.map;

import java.time.LocalTime;

/**
 * Franja de hoy en la que la instalación está reservada.
 *
 * @param inProgress si la reserva está en marcha en este momento
 * @param mine       si la reserva es del usuario que mira el mapa
 */
public record BookedSlot(LocalTime start, LocalTime end, boolean inProgress, boolean mine) {
}
