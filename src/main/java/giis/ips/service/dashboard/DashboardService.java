package giis.ips.service.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.ComparisonRequest;
import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;

import java.util.List;

public interface DashboardService {

    /**
     * KPIs del periodo en curso (esta semana, este mes o este año).
     *
     * @throws NotFoundException si se filtra por una instalación o un tipo de instalación que no existe
     */
    DashboardDto getDashboard(DashboardPeriod period, DashboardFilter filter) throws NotFoundException;

    /** Los días que abarca el periodo en curso hasta hoy. */
    DateRange rangeOf(DashboardPeriod period);

    /**
     * KPIs de un rango de fechas cualquiera, elegido por el administrador.
     *
     * @throws NotFoundException si se filtra por una instalación o un tipo de instalación que no existe
     */
    DashboardDto getDashboardInRange(DateRange range, DashboardFilter filter) throws NotFoundException;

    /**
     * Calcula los mismos KPIs para cada elemento, cada uno con su filtro y su rango, para ponerlos uno junto a otro.
     *
     * @param requests entre {@link ComparisonDto#MIN_SERIES} y {@link ComparisonDto#MAX_SERIES} elementos
     * @throws IllegalArgumentException si hay menos o más de los permitidos
     * @throws NotFoundException        si algún filtro apunta a una instalación o a un tipo que no existe
     */
    ComparisonDto compare(List<ComparisonRequest> requests) throws NotFoundException;

    /**
     * Lo mismo que {@link #compare} para el cruce de dos dimensiones: admite desde un elemento hasta
     * {@link ComparisonDto#MAX_CELLS}.
     */
    ComparisonDto explore(List<ComparisonRequest> requests) throws NotFoundException;
}
