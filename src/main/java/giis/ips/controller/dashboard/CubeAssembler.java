package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.ChartColumnDto;
import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.ComparedSeriesDto;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.facility.FacilityDto;
import jakarta.annotation.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Convierte lo calculado al explorar en el «cubo» que dibuja el navegador: todas las cifras de todas las celdas
 * (cada cruce de una fila con una columna), para que el administrador cambie de cifra y de gráfica sin volver al
 * servidor. Las etiquetas ya van traducidas; las fechas, en ISO, para que las formatee el navegador.
 */
@Component
public class CubeAssembler {

    /** Cifras que son la suma de las columnas de la gráfica de su KPI, y por tanto tienen evolución en el tiempo. */
    private static final Set<String> SUM_OF_COLUMNS = Set.of("dashboard.metric.totalRevenue", "dashboard.metric.opened");
    /** Cifras que no se pueden apilar porque sumarlas no significa nada (medias y porcentajes). */
    private static final Set<String> NOT_STACKABLE = Set.of("dashboard.metric.usesPerMember");

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final MessageSource messages;

    public CubeAssembler(MessageSource messages) {
        this.messages = messages;
    }

    /**
     * @param cube       celdas por filas: la de la fila {@code r} y la columna {@code c} es la {@code r * columnas + c}
     * @param cols       nulo si solo hay filas
     * @param facilities para ponerles nombre a las instalaciones elegidas
     * @return JSON listo para insertar en una página dentro de {@code <script type="application/json">}
     */
    public String assemble(ComparisonDto cube, Axis rows, @Nullable Axis cols, List<FacilityDto> facilities, Locale locale) {
        Labeler labeler = new Labeler(facilities, locale);
        int columns = cols == null ? 1 : cols.picks().size();

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("measures", measures(cube, locale));
        json.put("rows", axis(rows, labeler));
        json.put("cols", cols == null ? null : axis(cols, labeler));

        List<Map<String, Object>> cells = new ArrayList<>();
        for (int i = 0; i < cube.series().size(); i++) {
            cells.add(cell(cube.series().get(i), i / columns, i % columns));
        }
        json.put("cells", cells);
        return MAPPER.writeValueAsString(json).replace("<", "\\u003c");
    }

    private List<Map<String, Object>> measures(ComparisonDto cube, Locale locale) {
        List<Map<String, Object>> measures = new ArrayList<>();
        for (KpiKey key : cube.kpiKeys()) {
            String group = messages.getMessage("dashboard.kpi." + key + ".title", null, key.name(), locale);
            for (String labelKey : cube.metricLabelKeys(key)) {
                KpiMetricDto sample = cube.series().stream().map(s -> s.metric(key, labelKey))
                        .filter(m -> m != null).findFirst().orElseThrow();
                Map<String, Object> measure = new LinkedHashMap<>();
                measure.put("id", measureId(key, labelKey));
                measure.put("group", group);
                measure.put("label", messages.getMessage(labelKey, null, labelKey, locale));
                measure.put("unit", sample.unit().name());
                measure.put("stackable", sample.unit() != KpiUnit.PERCENT
                        && sample.unit() != KpiUnit.DURATION
                        && !NOT_STACKABLE.contains(labelKey));
                measures.add(measure);
            }
        }
        return measures;
    }

    private static String measureId(KpiKey key, String labelKey) {
        return key + "." + labelKey;
    }

    private Map<String, Object> axis(Axis axis, Labeler labeler) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (String pick : axis.picks()) {
            items.add(Map.of("id", pick, "label", labeler.label(axis, pick)));
        }
        return Map.of(
                "dimension", axis.dimension().name(),
                "label", labeler.message("dashboard.compare.by." + axis.dimension(), axis.dimension().name()),
                "items", items);
    }

    private Map<String, Object> cell(ComparedSeriesDto series, int row, int col) {
        Map<String, Object> cell = new LinkedHashMap<>();
        cell.put("r", row);
        cell.put("c", col);
        cell.put("range", List.of(series.range().from().toString(), series.range().to().toString()));

        Map<String, Double> values = new LinkedHashMap<>();
        Map<String, List<Double>> evolution = new LinkedHashMap<>();
        List<String> buckets = new ArrayList<>();
        for (KpiDto kpi : series.kpis()) {
            for (KpiMetricDto metric : kpi.metrics()) {
                values.put(measureId(kpi.key(), metric.labelKey()), number(metric.value()));
            }
            ChartDto chart = kpi.chart();
            if (chart != null && chart.type() == ChartType.COLUMNS) {
                buckets = chart.columns().stream().map(c -> c.range().from().toString()).toList();
                evolution(kpi, chart, evolution);
            }
        }
        cell.put("v", values);
        cell.put("evo", evolution);
        cell.put("buckets", buckets);
        cell.put("bucket", series.range().bucket().name());
        return cell;
    }

    /** Una línea por serie de la gráfica, y la suma de todas para las cifras que son el total. */
    private static void evolution(KpiDto kpi, ChartDto chart, Map<String, List<Double>> evolution) {
        for (int i = 0; i < chart.points().size(); i++) {
            int index = i;
            evolution.put(measureId(kpi.key(), chart.points().get(i).labelKey()),
                    chart.columns().stream().map(column -> number(column.values().get(index))).toList());
        }
        for (KpiMetricDto metric : kpi.metrics()) {
            if (SUM_OF_COLUMNS.contains(metric.labelKey())) {
                evolution.put(measureId(kpi.key(), metric.labelKey()),
                        chart.columns().stream().map(ChartColumnDto::total).map(CubeAssembler::number).toList());
            }
        }
    }

    @Nullable
    private static Double number(@Nullable BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    /** Nombres legibles de las opciones elegidas. */
    private final class Labeler {
        private final Map<Long, String> facilityNames = new LinkedHashMap<>();
        private final Locale locale;
        private final DateTimeFormatter dates;

        Labeler(List<FacilityDto> facilities, Locale locale) {
            facilities.forEach(f -> facilityNames.put(f.id(), f.name()));
            this.locale = locale;
            this.dates = DateTimeFormatter.ofPattern("d MMM yyyy", locale);
        }

        String message(String code, String fallback) {
            return messages.getMessage(code, null, fallback, locale);
        }

        String label(Axis axis, String pick) {
            return switch (axis.dimension()) {
                case FACILITY -> facilityNames.getOrDefault(Long.valueOf(pick), pick);
                case TYPE -> message("facility.list.filter." + pick, pick);
                case ACTIVITY -> message("dashboard.activity." + pick, pick);
                case PERIOD -> range(axis.ranges().get(axis.picks().indexOf(pick)));
            };
        }

        private String range(DateRange range) {
            return range.from().equals(range.to()) ? dates.format(range.from())
                    : dates.format(range.from()) + " – " + dates.format(range.to());
        }
    }
}
