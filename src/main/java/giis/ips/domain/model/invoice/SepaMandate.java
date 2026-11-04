package giis.ips.domain.model.invoice;

/**
 * Datos del deudor y del recibo con los que se rellena la orden de domiciliación SEPA.
 */
public record SepaMandate(
        long batchId,
        ReceiptDto receipt,
        String debtorName,
        String iban
) {}
