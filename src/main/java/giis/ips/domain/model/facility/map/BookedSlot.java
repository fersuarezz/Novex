package giis.ips.domain.model.facility.map;

import jakarta.annotation.Nullable;

import java.time.LocalTime;

/**
 * Franja de hoy en la que la instalación está reservada.
 *
 * @param inProgress si la reserva está en marcha en este momento
 * @param mine       si la reserva es del usuario que mira el mapa
 * @param clientName socio que la ha hecho; solo se informa a los administradores y si no es la del propio usuario
 */
public record BookedSlot(LocalTime start, LocalTime end, boolean inProgress, boolean mine,
                         @Nullable String clientName) {
}
