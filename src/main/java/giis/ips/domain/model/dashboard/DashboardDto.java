package giis.ips.domain.model.dashboard;

import java.time.LocalDate;
import java.util.List;

public record DashboardDto(
        DashboardPeriod period,
        DateRange range,
        List<KpiDto> kpis
) {

    /** Primer día del periodo anterior; sirve como fecha para navegar hacia atrás. */
    public LocalDate previousDate() {
        return period.shift(range.from(), -1);
    }

    /** Primer día del periodo siguiente; sirve como fecha para navegar hacia delante. */
    public LocalDate nextDate() {
        return period.shift(range.from(), 1);
    }
}
