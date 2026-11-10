package giis.ips.domain.model.dashboard;

import java.time.LocalDate;

/** Incidencias abiertas un día, según cómo están ahora: sin resolver o ya cerradas. */
public record OpenedTicketsDto(LocalDate day, long unresolved, long closed) {
}
