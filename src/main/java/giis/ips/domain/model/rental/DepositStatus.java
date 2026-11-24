package giis.ips.domain.model.rental;

/**
 * En qué punto está la fianza de un alquiler.
 */
public enum DepositStatus {
    /** El día aún no ha pasado: no se puede revisar. */
    WAITING,
    /** Ya ha pasado el día y el administrador no la ha revisado. */
    PENDING,
    /** El administrador ya la ha revisado */
    RESOLVED,
    /** El alquiler se canceló: no hay nada que revisar. */
    NONE
}
