package giis.ips.service.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;

public interface DashboardService {

    /**
     * KPIs del periodo en curso (esta semana, este mes o este año).
     *
     * @throws NotFoundException si se filtra por una instalación o un tipo de instalación que no existe
     */
    DashboardDto getDashboard(DashboardPeriod period, DashboardFilter filter) throws NotFoundException;
}
