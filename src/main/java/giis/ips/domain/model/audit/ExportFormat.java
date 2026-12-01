package giis.ips.domain.model.audit;

/**
 * Formatos en los que el auditor descarga los datos. El Excel es el principal: lleva todo lo marcado, cada cosa en su
 * hoja. El CSV, que solo tiene una tabla, lleva solo el registro; el PDF, pensado para leer o imprimir, solo los
 * resúmenes.
 */
public enum ExportFormat {
    /** Una portada y una hoja por cada cosa marcada. */
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    /** Los resúmenes marcados, como informe. */
    PDF("pdf", "application/pdf"),
    /** El registro en una tabla separada por ";" y en UTF-8 con BOM para que Excel respete las tildes. */
    CSV("csv", "text/csv");

    private final String extension;
    private final String contentType;

    ExportFormat(String extension, String contentType) {
        this.extension = extension;
        this.contentType = contentType;
    }

    public String extension() {
        return extension;
    }

    public String contentType() {
        return contentType;
    }

    /** Si el formato puede llevar esa parte. */
    public boolean supports(ExportSection section) {
        return switch (this) {
            case XLSX -> true;
            case PDF -> section.isSummary();
            case CSV -> section == ExportSection.LOG;
        };
    }
}
