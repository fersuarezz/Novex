package giis.ips.domain.model.facility.map;

import java.time.LocalTime;
import java.util.List;

/**
 * Franja de hoy en la que la instalación está reservada. Junta todas las reservas que empiezan a esa hora con esa
 * duración: en las de uso colectivo es la del grupo (cada miembro tiene la suya, con su bono) y en las de uso
 * individual, las de todos los socios.
 *
 * @param inProgress  si la franja está en marcha en este momento
 * @param mine        si el usuario que mira el mapa tiene reserva en ella
 * @param group       si es la reserva de un grupo (instalación de uso colectivo)
 * @param people      reservas que hay: miembros del grupo o socios con reserva individual
 * @param clientNames socios que han reservado, sin el propio usuario; solo se informa a los administradores
 */
public record BookedSlot(LocalTime start, LocalTime end, boolean inProgress, boolean mine, boolean group,
                         int people, List<String> clientNames) {

    /** Nombres que se ven en la ficha; del resto solo se dice cuántos son. */
    public static final int NAMES_SHOWN = 2;

    public BookedSlot {
        clientNames = List.copyOf(clientNames);
    }

    public List<String> shownNames() {
        return clientNames.subList(0, Math.min(NAMES_SHOWN, clientNames.size()));
    }

    public int hiddenNames() {
        return Math.max(0, clientNames.size() - NAMES_SHOWN);
    }
}
