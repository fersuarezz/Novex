package giis.ips.domain.model.invoice;

/**
 * Fichero de respuesta del banco a un lote, tal como se cargó.
 */
public record IntakeFile(
        String fileName,
        byte[] content
) {}
