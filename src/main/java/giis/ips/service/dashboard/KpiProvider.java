package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import jakarta.annotation.Nullable;

/**
 * Calcula un KPI del dashboard. Cada implementación anotada con {@code @Component} se registra sola en
 * {@link DashboardService}: para añadir un KPI basta con una clase nueva, un valor en {@link KpiKey} y sus
 * textos {@code dashboard.kpi.<KEY>.*}. Ni el controlador ni la vista cambian.
 */
public interface KpiProvider {

    KpiKey key();

    /**
     * Actividad de la que trata el KPI: al filtrar por otra, su tarjeta no sale. Nulo si no es de ninguna en
     * concreto (sale siempre y, si le afecta, aplica el filtro él mismo).
     */
    @Nullable
    default DashboardActivity activity() {
        return null;
    }

    /**
     * @param range  días del periodo consultado (ambos incluidos)
     * @param filter filtros ya validados; si hay instalación, {@code facilityType} es el suyo. Cada KPI
     *               aplica los que tengan sentido para él e ignora el resto.
     */
    KpiDto compute(DateRange range, DashboardFilter filter);
}
