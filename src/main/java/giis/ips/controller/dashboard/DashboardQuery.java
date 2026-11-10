package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;

/** Parámetros opcionales del dashboard: sin ellos se muestra el mes en curso de todo el club. */
public record DashboardQuery(
        DashboardPeriod period,
        Long facilityId,
        String facilityType,
        DashboardActivity activity) {

    static final DashboardPeriod DEFAULT_PERIOD = DashboardPeriod.MONTH;

    public DashboardPeriod periodOrDefault() {
        return period != null ? period : DEFAULT_PERIOD;
    }

    public DashboardFilter filter() {
        return new DashboardFilter(facilityId, facilityType, activity);
    }
}
