package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.dashboard.DateRange;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Lo que la portada de una exportación cuenta de ella: cuándo se hizo, de qué periodo, qué lleva y, si lleva el
 * registro, con qué filtros.
 *
 * @param exportedAt momento de la exportación
 * @param range      periodo exportado
 * @param sections   partes que lleva, en orden
 * @param filter     filtros del registro, con las fechas del periodo
 * @param actor      seudónimo del usuario por el que se filtró el registro, si se filtró por uno
 */
public record ExportInfo(LocalDateTime exportedAt, DateRange range, Set<ExportSection> sections, AuditFilter filter,
                         @Nullable String actor) {
}
