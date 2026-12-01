package giis.ips.domain.model.facility.map;

/** Estado de una instalación en este momento, tal como se muestra en el mapa. */
public enum FacilityStatus {
    /** El club está abierto y la instalación está libre. */
    OPEN,
    /** El club está cerrado (fuera de horario o en un día que no abre). */
    CLOSED,
    /** Hay una orden de reparación en curso en la instalación. */
    REPAIR,
    /** Hay un cursillo en marcha en la instalación. */
    COURSE,
    /** La instalación está alquilada hoy a una empresa externa. */
    RENTED,
    /** Otro socio tiene una reserva en curso en la instalación. */
    RESERVED,
    /** El usuario que mira el mapa tiene una reserva en curso en la instalación. */
    MINE
}
