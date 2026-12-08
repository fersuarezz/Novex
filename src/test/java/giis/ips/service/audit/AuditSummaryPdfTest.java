package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.ExportFormat;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.audit.summary.AuditSummaryDto;
import giis.ips.domain.model.audit.summary.EconomicSummaryDto;
import giis.ips.domain.model.audit.summary.FacilityOccupancyDto;
import giis.ips.domain.model.audit.summary.RepairStatsDto;
import giis.ips.domain.model.audit.summary.RepairSummaryDto;
import giis.ips.domain.model.audit.summary.TicketStatsDto;
import giis.ips.domain.model.audit.summary.TicketSummaryDto;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.facility.BookType;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditSummaryPdfTest {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateRange NOVIEMBRE = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final ExportInfo INFO = new ExportInfo(LocalDateTime.of(2026, 11, 23, 20, 40), NOVIEMBRE,
            EnumSet.allOf(ExportSection.class), AuditFilter.NONE, null);

    private final AuditExporter exporter = new AuditExporter(messages());

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding(StandardCharsets.UTF_8.name());
        source.setFallbackToSystemLocale(false);
        return source;
    }

    private static TicketStatsDto tickets(Long id, String name, long opened) {
        return new TicketStatsDto(id, name, opened, 3, 2, Duration.ofMinutes(150));
    }

    private String texto(AuditSummaryDto summary) throws Exception {
        byte[] pdf = exporter.export(INFO, List.of(), summary, ExportFormat.PDF, ES);
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void conTodasLasTablasConVariasFilasElPdfLlevaIncidenciasYReparaciones() throws Exception {
        AuditSummaryDto resumen = new AuditSummaryDto(NOVIEMBRE,
                new EconomicSummaryDto(BigDecimal.TEN, 1, 1, BigDecimal.ZERO, List.of(), List.of()),
                new TicketSummaryDto(tickets(null, "", 9),
                        List.of(tickets(null, "INCIDENT", 5), tickets(null, "SUGGESTION", 4)),
                        List.of(tickets(1L, "Piscina Cubierta", 5), tickets(2L, "Pista Pádel", 4)),
                        List.of(tickets(3L, "Marta Gil", 0), tickets(4L, "Luis Ruiz", 0))),
                List.of(new FacilityOccupancyDto(1, "Piscina Cubierta", "POOL", BookType.INDIVIDUAL, 40, 30, 21,
                        new BigDecimal("25.0")),
                        new FacilityOccupancyDto(2, "Pista Pádel", "PADEL", BookType.COLLECTIVE, 4, 10, 8,
                                new BigDecimal("12.5"))),
                RepairSummaryDto.of(
                        List.of(new RepairStatsDto(1L, "Piscina Cubierta", 2, 12, 1, 3),
                                new RepairStatsDto(2L, "Pista Pádel", 1, 4, 1, 0)),
                        List.of(new RepairStatsDto(7L, "Marta Gil", 3, 16, 2, 0))));

        String text = texto(resumen);

        assertTrue(text.contains("Piscina Cubierta"), text);
        assertTrue(text.contains("Pista Pádel"), text);
        assertTrue(text.contains("Marta Gil"), text);
        assertTrue(text.contains("Luis Ruiz"), text);
        assertTrue(text.contains("12,5 %"), text);
    }

    @Test
    void sinDatosLasTablasMuestranQueEstanVacias() throws Exception {
        AuditSummaryDto vacio = new AuditSummaryDto(NOVIEMBRE,
                new EconomicSummaryDto(BigDecimal.ZERO, 0, 0, BigDecimal.ZERO, List.of(), List.of()),
                new TicketSummaryDto(tickets(null, "", 0), List.of(), List.of(), List.of()),
                List.of(),
                RepairSummaryDto.of(List.of(), List.of()));

        String text = texto(vacio);

        assertTrue(text.contains(messages().getMessage("audit.summary.empty", null, ES)), text);
    }

    @Test
    void sinDatosDeResumenNoSePuedeExportarElPdf() {
        assertThrows(IllegalStateException.class,
                () -> exporter.export(INFO, List.of(), null, ExportFormat.PDF, ES));
    }
}
