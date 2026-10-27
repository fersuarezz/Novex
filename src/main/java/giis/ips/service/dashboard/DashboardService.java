package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardPeriod;

import java.time.LocalDate;

public interface DashboardService {
    DashboardDto getDashboard(DashboardPeriod period, LocalDate date);
}
