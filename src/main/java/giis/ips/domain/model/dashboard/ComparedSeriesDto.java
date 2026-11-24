package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.util.List;

/**
 * Un elemento comparado: lo que sale de calcular todos los KPIs con un filtro y un rango concretos (una instalación,
 * un tipo, bonos o cursillos, o una mezcla, en unos días determinados).
 *
 * @param range  días que abarca este elemento; pueden ser distintos de los de otro elemento comparado
 * @param filter filtro ya validado que define el elemento
 * @param kpis   KPIs que le aplican; faltan los de la otra actividad (los bonos no tienen incidencias, etc.)
 */
public record ComparedSeriesDto(
        DateRange range,
        DashboardFilter filter,
        List<KpiDto> kpis
) {

    /** El KPI de esa clave, o nulo si no le aplica a este elemento. */
    @Nullable
    public KpiDto kpi(KpiKey key) {
        return kpis.stream().filter(kpi -> kpi.key() == key).findFirst().orElse(null);
    }

    /** La cifra de un KPI por la clave de su etiqueta, o nula si el KPI no le aplica o no la trae. */
    @Nullable
    public KpiMetricDto metric(KpiKey key, String labelKey) {
        KpiDto kpi = kpi(key);
        return kpi == null ? null : kpi.metrics().stream()
                .filter(metric -> metric.labelKey().equals(labelKey)).findFirst().orElse(null);
    }
}
