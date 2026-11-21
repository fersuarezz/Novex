package giis.ips.domain.model.invoice;

/**
 * Estado de un recibo, en el orden en que los recorre.
 */
public enum ReceiptStatus {
    /** Calculado a partir de las cuotas sin cobrar; no se guarda en la base de datos. */
    NOT_GENERATED,
    /** Guardado, a la espera de exportarlo en un lote. */
    GENERATED,
    /** Exportado en un lote y pendiente de la respuesta del banco. */
    ISSUED,
    /** El banco respondió al lote y este recibo no aparece en la respuesta. */
    COLLECTED,
    /** Aparece en la respuesta del banco, con el motivo por el que no se pudo cobrar. */
    RETURNED,
    /** Devuelto que se ha reemitido con recargo en otro recibo, que es el que se cobra; conserva su motivo. */
    RECLAIMED
}
