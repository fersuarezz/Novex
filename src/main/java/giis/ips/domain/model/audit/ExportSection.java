package giis.ips.domain.model.audit;

/**
 * Lo que el auditor puede marcar para exportar: el registro de acciones y cada uno de los resúmenes. En el Excel, cada
 * una va en su hoja (el registro, además, en una por módulo). Su texto es {@code audit.export.section.<NOMBRE>}.
 */
public enum ExportSection {
    ECONOMIC,
    INCIDENTS,
    USAGE,
    REPAIRS,
    LOG;

    public boolean isSummary() {
        return this != LOG;
    }
}
