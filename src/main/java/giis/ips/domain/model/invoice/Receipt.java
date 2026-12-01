package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Datos propios del recibo, sin su desglose.
 *
 * @param batchId      lote con el que se exportó; {@code null} mientras no se haya exportado
 * @param returnReason motivo de la devolución; solo si está {@link ReceiptStatus#RETURNED} o
 *                     {@link ReceiptStatus#RECLAIMED}
 * @param reissueOfId  recibo devuelto que reemite; {@code null} si no es una reemisión
 * @param claim        número de reclamación: 0 si no es una reemisión, 1 si reemite un recibo que no lo era y uno
 *                     más que el que reemite si este ya era una reclamación
 * @param surcharge    recargo por devolución que se suma a sus cuotas; solo en las reemisiones
 */
public record Receipt(
        long id,
        long clientId,
        @Nullable Long batchId,
        ReceiptStatus status,
        @Nullable String returnReason,
        @Nullable Long reissueOfId,
        int claim,
        @Nullable BigDecimal surcharge
) {}
