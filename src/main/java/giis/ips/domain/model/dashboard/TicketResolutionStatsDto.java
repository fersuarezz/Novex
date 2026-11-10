package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.time.Duration;

/** Incidencias cerradas en un periodo y tiempo medio que tardaron en resolverse (nulo si no hay ninguna). */
public record TicketResolutionStatsDto(long closedCount, @Nullable Duration averageResolution) {
}
