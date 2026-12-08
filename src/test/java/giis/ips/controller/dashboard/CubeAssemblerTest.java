package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.ChartColumnDto;
import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparedSeriesDto;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.TimeBucket;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CubeAssemblerTest {

    private static final DateRange ENERO = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 3));
    private static final String TOTAL = "dashboard.metric.totalRevenue";
    private static final String PER_MEMBER = "dashboard.metric.usesPerMember";

    private final StaticMessageSource messages = new StaticMessageSource();
    private final CubeAssembler assembler = new CubeAssembler(messages);

    private ComparedSeriesDto celda(DashboardActivity actividad, String euros, String perMember) {
        ChartDto chart = ChartDto.columns(KpiUnit.EUR,
                List.of(ChartPointDto.translated("dashboard.revenue.passes", new BigDecimal(euros), null)),
                TimeBucket.DAY, ENERO.split().stream().map(day -> new ChartColumnDto(day, List.of(new BigDecimal("10")))).toList());
        return new ComparedSeriesDto(ENERO, new DashboardFilter(null, null, actividad), List.of(
                new KpiDto(KpiKey.REVENUE, List.of(KpiMetricDto.euros(TOTAL, new BigDecimal(euros))), chart, null),
                new KpiDto(KpiKey.FACILITY_USAGE, List.of(
                        KpiMetricDto.count(PER_MEMBER, new BigDecimal(perMember))), null, null)));
    }

    @Test
    void lasMediasNoSePuedenApilarYLosImportesSi() {
        ComparisonDto cube = new ComparisonDto(List.of(celda(DashboardActivity.PASSES, "30", "1.5")));

        JsonNode measures = parse(assembler.assemble(cube, new Axis(CompareBy.ACTIVITY, List.of("PASSES")), null,
                List.of(), Locale.ROOT)).get("measures");

        for (JsonNode measure : measures) {
            boolean media = measure.get("id").asString().endsWith(PER_MEMBER);
            assertEquals(!media, measure.get("stackable").asBoolean(), measure.get("id").asString());
        }
    }

    @Test
    void lasCeldasSeIndexanPorFilaYColumna() {
        ComparisonDto cube = new ComparisonDto(List.of(
                celda(DashboardActivity.PASSES, "1", "1"), celda(DashboardActivity.PASSES, "2", "1"),
                celda(DashboardActivity.COURSES, "3", "1"), celda(DashboardActivity.COURSES, "4", "1")));
        Axis rows = new Axis(CompareBy.ACTIVITY, List.of("PASSES", "COURSES"));
        Axis cols = new Axis(CompareBy.TYPE, List.of("POOL", "TENNIS"));

        JsonNode cells = parse(assembler.assemble(cube, rows, cols, List.of(), Locale.ROOT)).get("cells");

        assertEquals(4, cells.size());
        assertEquals(1, cells.get(1).get("c").asInt());
        assertEquals(1, cells.get(2).get("r").asInt());
        assertEquals(0, cells.get(2).get("c").asInt());
        assertEquals(4.0, cells.get(3).get("v").get("REVENUE." + TOTAL).asDouble());
    }

    private static JsonNode parse(String json) {
        return JsonMapper.builder().build().readTree(json);
    }
}
