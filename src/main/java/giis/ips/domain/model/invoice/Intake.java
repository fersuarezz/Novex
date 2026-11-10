package giis.ips.domain.model.invoice;

import java.time.LocalDate;

/**
 * Respuesta del banco a un lote, ya registrada, sin el contenido del fichero.
 *
 * @param date     cuando se registró: fecha de cobro o devolución de los recibos del lote
 * @param fileName nombre del fichero que envió el banco
 */
public record Intake(
        long id,
        long batchId,
        LocalDate date,
        String fileName
) {}
