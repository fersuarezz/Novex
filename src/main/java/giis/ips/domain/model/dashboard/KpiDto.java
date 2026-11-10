package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.util.List;

/**
 * @param unavailable el KPI falló al calcularse; la vista muestra un aviso en su tarjeta y el resto del dashboard
 *                    sigue funcionando
 */
public record KpiDto(
        KpiKey key,
        List<KpiMetricDto> metrics,
        @Nullable ChartDto chart,
        @Nullable String detailPath,
        boolean unavailable
) {

    public KpiDto(KpiKey key, List<KpiMetricDto> metrics, @Nullable ChartDto chart, @Nullable String detailPath) {
        this(key, metrics, chart, detailPath, false);
    }

    public static KpiDto unavailable(KpiKey key) {
        return new KpiDto(key, List.of(), null, null, true);
    }
}
