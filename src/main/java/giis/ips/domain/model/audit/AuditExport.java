package giis.ips.domain.model.audit;

/** Fichero con el registro exportado, listo para descargar. */
public record AuditExport(String fileName, ExportFormat format, byte[] content, int entries) {
}
