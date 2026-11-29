package giis.ips.domain.model.audit;

import giis.ips.domain.model.dashboard.DateRange;
import org.springframework.data.domain.Sort;

import java.util.EnumSet;
import java.util.Set;

/**
 * Qué exportar: las partes marcadas, del periodo elegido, en un formato. El registro se exporta además con sus
 * filtros y su orden; las fechas de sus filtros son las del periodo.
 *
 * @param range     periodo de todo lo exportado
 * @param filter    filtros del registro (usuario, rol, módulo, acción), sin contar las fechas
 * @param sort      orden del registro
 * @param sections  partes marcadas, aunque el formato no las admita
 * @param format    formato del fichero
 */
public record ExportRequest(DateRange range, AuditFilter filter, Sort sort, Set<ExportSection> sections,
                            ExportFormat format) {

    public ExportRequest {
        sections = Set.copyOf(sections);
    }

    /** Las partes marcadas que admite el formato, en el orden en que van en el fichero. */
    public Set<ExportSection> exported() {
        EnumSet<ExportSection> exported = EnumSet.noneOf(ExportSection.class);
        sections.stream().filter(format::supports).forEach(exported::add);
        return exported;
    }

    /** Los filtros del registro con las fechas del periodo. */
    public AuditFilter logFilter() {
        return new AuditFilter(range.from(), range.to(), filter.actorId(), filter.role(), filter.module(),
                filter.action());
    }
}
