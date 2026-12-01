package giis.ips.domain.model.booking;

/**
 * Motivo por el que el club cancela una reserva. En todos se devuelve el uso del bono y se compensa con un uso extra.
 */
public enum CancellationReason {
    /** Se ha creado un curso que coincide con la reserva. */
    COURSE,
    /** La instalación queda fuera de servicio por una orden de reparación. */
    REPAIR,
    /** La instalación se alquila a un tercero. */
    THIRD_PARTY_RENTAL
}
