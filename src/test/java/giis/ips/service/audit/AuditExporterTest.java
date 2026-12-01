package giis.ips.service.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.ExportFormat;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.audit.summary.AuditSummaryDto;
import giis.ips.domain.model.audit.summary.EconomicSummaryDto;
import giis.ips.domain.model.audit.summary.FacilityOccupancyDto;
import giis.ips.domain.model.audit.summary.FeeStatusDto;
import giis.ips.domain.model.audit.summary.MonthlyRevenueDto;
import giis.ips.domain.model.audit.summary.RepairStatsDto;
import giis.ips.domain.model.audit.summary.RepairSummaryDto;
import giis.ips.domain.model.audit.summary.TicketStatsDto;
import giis.ips.domain.model.audit.summary.TicketSummaryDto;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.invoice.ReceiptStatus;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditExporterTest {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateRange NOVIEMBRE = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final LocalDateTime EXPORTED_AT = LocalDateTime.of(2026, 11, 23, 20, 40);

    private static final AuditEntryDto COMPRA = new AuditEntryDto(1, LocalDateTime.of(2026, 11, 2, 9, 15, 30),
            4L, "U-0000AAAA", List.of(ActorRole.CLIENT), AuditModule.ECONOMIC, AuditAction.PASSES_PURCHASED,
            AuditAction.PASSES_PURCHASED.entity(), 12L, details("passes", "POOL x2", "total", "33.60"));
    private static final AuditEntryDto PROMOCION = new AuditEntryDto(2, LocalDateTime.of(2026, 11, 3, 18, 0),
            null, null, List.of(ActorRole.SYSTEM), AuditModule.COURSES, AuditAction.COURSE_WAITLIST_PROMOTED,
            AuditAction.COURSE_WAITLIST_PROMOTED.entity(), 5L, details("courseId", "2"));
    private static final AuditEntryDto COMENTARIO = new AuditEntryDto(3, LocalDateTime.of(2026, 11, 4, 12, 0),
            2L, "U-0000BBBB", List.of(ActorRole.ADMIN, ActorRole.EMPLOYEE), AuditModule.INCIDENTS,
            AuditAction.TICKET_COMMENTED, AuditAction.TICKET_COMMENTED.entity(), 8L,
            details("comment", "=HYPERLINK(\"http://x\";\"pincha\")"));
    private static final List<AuditEntryDto> TRES = List.of(COMPRA, PROMOCION, COMENTARIO);

    private static final TicketStatsDto TOTAL = new TicketStatsDto(null, "", 5, 3, 2, Duration.ofMinutes(150));
    private static final AuditSummaryDto RESUMEN = new AuditSummaryDto(NOVIEMBRE,
            new EconomicSummaryDto(new BigDecimal("120.00"), 3, 5, new BigDecimal("0.00"),
                    List.of(new FeeStatusDto(ReceiptStatus.COLLECTED, 2, new BigDecimal("60.00")),
                            new FeeStatusDto(ReceiptStatus.RETURNED, 1, new BigDecimal("30.00"))),
                    List.of(new MonthlyRevenueDto(YearMonth.of(2026, 11), new BigDecimal("120.00"), new BigDecimal("60.00"),
                            new BigDecimal("0.00")))),
            new TicketSummaryDto(TOTAL, List.of(new TicketStatsDto(null, "INCIDENT", 5, 3, 2, Duration.ofMinutes(150))),
                    List.of(new TicketStatsDto(1L, "Piscina Cubierta", 5, 3, 2, Duration.ofMinutes(150))),
                    List.of(new TicketStatsDto(2L, "U-0000BBBB", 0, 3, 2, Duration.ofMinutes(150)))),
            List.of(new FacilityOccupancyDto(1, "Piscina Cubierta", "POOL", BookType.INDIVIDUAL, 40, 30, 21,
                    new BigDecimal("25.0"))),
            RepairSummaryDto.of(List.of(new RepairStatsDto(1L, "Piscina Cubierta", 2, 12, 1, 3)), List.of()));

    private final AuditExporter exporter = new AuditExporter(messages());

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding(StandardCharsets.UTF_8.name());
        source.setFallbackToSystemLocale(false);
        return source;
    }

    private static Map<String, String> details(String... keysAndValues) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put(keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    private static String message(String code, Object... args) {
        return messages().getMessage(code, args, ES);
    }

    private static ExportInfo info(Set<ExportSection> sections) {
        return new ExportInfo(EXPORTED_AT, NOVIEMBRE, EnumSet.copyOf(sections), AuditFilter.NONE, null);
    }

    private byte[] log(List<AuditEntryDto> entries, ExportFormat format) {
        return exporter.export(info(Set.of(ExportSection.LOG)), entries, null, format, ES);
    }

    private static Workbook workbook(byte[] xlsx) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(xlsx));
    }

    private static List<String> sheetNames(Workbook workbook) {
        List<String> names = new ArrayList<>();
        workbook.forEach(sheet -> names.add(sheet.getSheetName()));
        return names;
    }

    private static Sheet logSheet(Workbook workbook) {
        return workbook.getSheet(message("audit.export.section.LOG"));
    }

    /** Las parejas etiqueta (columna B) - valor (columna C) de una hoja, como texto. */
    private static Map<String, String> pairs(Sheet sheet) {
        Map<String, String> pairs = new LinkedHashMap<>();
        for (Row row : sheet) {
            Cell label = row.getCell(1);
            Cell value = row.getCell(2);
            if (label != null && value != null && label.getCellType() == CellType.STRING) {
                pairs.put(label.getStringCellValue(), value.getCellType() == CellType.NUMERIC
                        ? String.valueOf(value.getNumericCellValue()) : value.getStringCellValue());
            }
        }
        return pairs;
    }

    private static Row rowStartingWith(Sheet sheet, String text) {
        for (Row row : sheet) {
            Cell first = row.getCell(1);
            if (first != null && first.getCellType() == CellType.STRING && text.equals(first.getStringCellValue())) {
                return row;
            }
        }
        throw new AssertionError("No hay ninguna fila con " + text);
    }

    // ---------------------------------------------------------------- CSV

    @Test
    void elCsvEmpiezaPorElBomYUnaCabeceraTraducida() {
        String csv = new String(log(List.of(), ExportFormat.CSV), StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("﻿"));
        String header = csv.substring(1).split("\r\n")[0];
        assertEquals(String.join(";", message("audit.column.id"), message("audit.column.occurredAt"),
                message("audit.column.actor"), message("audit.column.roles"), message("audit.column.module"),
                message("audit.column.action"), message("audit.column.entity"), message("audit.column.entityId"),
                message("audit.column.details")), header);
    }

    @Test
    void cadaEntradaEsUnaFilaConSusTextosTraducidos() {
        String csv = new String(log(List.of(COMPRA, PROMOCION), ExportFormat.CSV), StandardCharsets.UTF_8);
        String[] lines = csv.split("\r\n");

        assertEquals(3, lines.length);
        assertEquals(String.join(";", "1", "2026-11-02 09:15:30", "U-0000AAAA", message("audit.actorRole.CLIENT"),
                message("audit.module.ECONOMIC"), message("audit.action.PASSES_PURCHASED"),
                message("audit.entity.PAYMENT"), "12",
                // Los detalles llevan el separador, así que van entre comillas
                "\"" + message("audit.detail.passes") + ": POOL x2; " + message("audit.detail.total") + ": 33.60\""),
                lines[1]);
        assertTrue(lines[2].contains(";" + message("audit.actor.system") + ";" + message("audit.actorRole.SYSTEM") + ";"));
    }

    @Test
    void unaFormulaEnUnComentarioNoSeEjecutaAlAbrirElCsv() {
        assertEquals("'=1+1", AuditExporter.csvField("=1+1"));
        assertEquals("'+34", AuditExporter.csvField("+34"));
        assertEquals("'-2", AuditExporter.csvField("-2"));
        assertEquals("'@SUM(A1)", AuditExporter.csvField("@SUM(A1)"));
        assertEquals("Piscina", AuditExporter.csvField("Piscina"));
    }

    @Test
    void lasComillasYElSeparadorVanEntreComillas() {
        assertEquals("\"a;b\"", AuditExporter.csvField("a;b"));
        assertEquals("\"dijo \"\"hola\"\"\"", AuditExporter.csvField("dijo \"hola\""));
        assertEquals("\"dos\nlineas\"", AuditExporter.csvField("dos\nlineas"));
        assertEquals("\"'=HYPERLINK(\"\"x\"\";\"\"y\"\")\"", AuditExporter.csvField("=HYPERLINK(\"x\";\"y\")"));
    }

    @Test
    void unDetalleSinTraduccionUsaSuClave() {
        AuditEntryDto entry = new AuditEntryDto(9, LocalDateTime.of(2026, 11, 1, 0, 0), null, null,
                List.of(ActorRole.SYSTEM), AuditModule.STAFF, AuditAction.TEAM_CREATED,
                AuditAction.TEAM_CREATED.entity(), 1L, details("claveNueva", "x"));

        assertEquals("claveNueva: x", new AuditTexts(messages(), ES).details(entry));
    }

    // ---------------------------------------------------------------- Excel

    @Test
    void conTodoMarcadoElExcelLlevaLaPortadaLosResumenesYElRegistroPorModulo() throws Exception {
        byte[] xlsx = exporter.export(info(EnumSet.allOf(ExportSection.class)), TRES, RESUMEN, ExportFormat.XLSX, ES);

        try (Workbook workbook = workbook(xlsx)) {
            // Solo los módulos con alguna acción tienen su hoja
            assertEquals(List.of(message("audit.export.sheet.cover"), message("audit.export.section.ECONOMIC"),
                    message("audit.export.section.INCIDENTS"), message("audit.export.section.USAGE"),
                    message("audit.export.section.REPAIRS"), message("audit.export.section.LOG"),
                    message("audit.export.sheet.module", message("audit.module.ECONOMIC")),
                    message("audit.export.sheet.module", message("audit.module.COURSES")),
                    message("audit.export.sheet.module", message("audit.module.INCIDENTS"))),
                    sheetNames(workbook));
            assertEquals(0, workbook.getActiveSheetIndex());
            assertEquals(3, logSheet(workbook).getLastRowNum());
        }
    }

    @Test
    void soloSeIncluyeLoMarcado() throws Exception {
        byte[] xlsx = exporter.export(info(Set.of(ExportSection.USAGE)), List.of(), RESUMEN, ExportFormat.XLSX, ES);

        try (Workbook workbook = workbook(xlsx)) {
            assertEquals(List.of(message("audit.export.sheet.cover"), message("audit.export.section.USAGE")),
                    sheetNames(workbook));
            // Sin el registro, la portada no habla de acciones ni de sus filtros
            Map<String, String> cover = pairs(workbook.getSheetAt(0));
            assertFalse(cover.containsKey(message("audit.export.cover.entries")));
            assertFalse(cover.containsKey(message("audit.filter.role")));
        }
    }

    @Test
    void laPortadaCuentaElPeriodoLoQueLlevaYLosFiltrosDelRegistro() throws Exception {
        ExportInfo info = new ExportInfo(EXPORTED_AT, NOVIEMBRE, EnumSet.of(ExportSection.ECONOMIC, ExportSection.LOG),
                new AuditFilter(NOVIEMBRE.from(), NOVIEMBRE.to(), 4L, ActorRole.CLIENT, null, null), "U-0000AAAA");

        byte[] xlsx = exporter.export(info, TRES, RESUMEN, ExportFormat.XLSX, ES);

        try (Workbook workbook = workbook(xlsx)) {
            Sheet sheet = workbook.getSheetAt(0);
            Map<String, String> cover = pairs(sheet);
            assertEquals(message("audit.export.period", "01/11/2026", "30/11/2026"),
                    cover.get(message("audit.export.cover.period")));
            assertEquals("3.0", cover.get(message("audit.export.cover.entries")));
            assertEquals("02/11/2026 09:15", cover.get(message("audit.export.cover.first")));
            assertEquals("04/11/2026 12:00", cover.get(message("audit.export.cover.last")));
            assertEquals("U-0000AAAA", cover.get(message("audit.filter.actor")));
            assertEquals(message("audit.actorRole.CLIENT"), cover.get(message("audit.filter.role")));
            assertEquals(message("audit.export.cover.noFilter"), cover.get(message("audit.filter.module")));

            // El índice enlaza con cada hoja; un módulo sin acciones no tiene hoja ni enlace
            assertEquals("'" + message("audit.export.section.ECONOMIC") + "'!A1",
                    rowStartingWith(sheet, message("audit.export.section.ECONOMIC")).getCell(3).getHyperlink().getAddress());
            assertEquals("'" + message("audit.export.section.LOG") + "'!A1",
                    rowStartingWith(sheet, message("audit.export.section.LOG")).getCell(3).getHyperlink().getAddress());
            Row economicModule = rowStartingWith(sheet, message("audit.module.ECONOMIC"));
            assertEquals(1, economicModule.getCell(2).getNumericCellValue());
            assertEquals("'" + message("audit.export.sheet.module", message("audit.module.ECONOMIC")) + "'!A1",
                    economicModule.getCell(3).getHyperlink().getAddress());
            Row staff = rowStartingWith(sheet, message("audit.module.STAFF"));
            assertEquals(0, staff.getCell(2).getNumericCellValue());
            assertEquals(null, staff.getCell(3).getHyperlink());
        }
    }

    @Test
    void losResumenesLlevanSusCifrasComoNumerosConFormato() throws Exception {
        byte[] xlsx = exporter.export(info(EnumSet.of(ExportSection.ECONOMIC, ExportSection.INCIDENTS,
                ExportSection.USAGE, ExportSection.REPAIRS)), List.of(), RESUMEN, ExportFormat.XLSX, ES);

        try (Workbook workbook = workbook(xlsx)) {
            Sheet economic = workbook.getSheet(message("audit.export.section.ECONOMIC"));
            Cell revenue = rowStartingWith(economic, message("audit.summary.economic.total")).getCell(2);
            assertEquals(180.0, revenue.getNumericCellValue());
            assertTrue(revenue.getCellStyle().getDataFormatString().contains("€"));
            Row returned = rowStartingWith(economic, message("receipt.status.RETURNED"));
            assertEquals(1, returned.getCell(3).getNumericCellValue());
            assertEquals(30.0, returned.getCell(4).getNumericCellValue());
            assertEquals("Noviembre 2026", rowStartingWith(economic, "Noviembre 2026").getCell(1).getStringCellValue());

            Sheet incidents = workbook.getSheet(message("audit.export.section.INCIDENTS"));
            assertEquals(2.5, rowStartingWith(incidents, message("audit.summary.tickets.average")).getCell(2).getNumericCellValue());
            assertEquals(3, rowStartingWith(incidents, "U-0000BBBB").getCell(2).getNumericCellValue());
            rowStartingWith(incidents, message("ticket.type.INCIDENT"));

            // La ocupación es un porcentaje: 25 % se guarda como 0,25
            Sheet usage = workbook.getSheet(message("audit.export.section.USAGE"));
            Cell occupancy = rowStartingWith(usage, "Piscina Cubierta").getCell(7);
            assertEquals(0.25, occupancy.getNumericCellValue(), 1e-9);
            assertEquals("0.0%", occupancy.getCellStyle().getDataFormatString());

            // Las reparaciones llevan el total y sus desgloses; sin ninguno, la tabla avisa de que no hay datos
            Sheet repairs = workbook.getSheet(message("audit.export.section.REPAIRS"));
            assertEquals(12, rowStartingWith(repairs, message("audit.summary.repairs.hours")).getCell(2).getNumericCellValue());
            assertEquals(3, rowStartingWith(repairs, "Piscina Cubierta").getCell(5).getNumericCellValue());
            rowStartingWith(repairs, message("audit.summary.empty"));
        }
    }

    @Test
    void unRegistroSinAccionesTieneLaCabeceraYUnAviso() throws Exception {
        try (Workbook workbook = workbook(log(List.of(), ExportFormat.XLSX))) {
            Sheet sheet = logSheet(workbook);
            assertEquals(message("audit.column.id"), sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals(message("audit.export.sheet.empty"), sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals(2, workbook.getNumberOfSheets());
        }
    }

    @Test
    void enElExcelCadaDetalleVaEnSuLinea() throws Exception {
        try (Workbook workbook = workbook(log(List.of(COMPRA), ExportFormat.XLSX))) {
            Cell details = logSheet(workbook).getRow(1).getCell(8);
            assertEquals(message("audit.detail.passes") + ": POOL x2\n" + message("audit.detail.total") + ": 33.60",
                    details.getStringCellValue());
            assertTrue(details.getCellStyle().getWrapText());
        }
    }

    @Test
    void enElExcelLasFechasYLosNumerosSonDatosYLasFormulasTexto() throws Exception {
        try (Workbook workbook = workbook(log(TRES, ExportFormat.XLSX))) {
            Sheet all = logSheet(workbook);
            Row compra = all.getRow(1);
            assertEquals(CellType.NUMERIC, compra.getCell(0).getCellType());
            assertEquals(1, compra.getCell(0).getNumericCellValue());
            assertEquals(LocalDateTime.of(2026, 11, 2, 9, 15, 30), compra.getCell(1).getLocalDateTimeCellValue());
            assertEquals(12, compra.getCell(7).getNumericCellValue());
            assertEquals(message("audit.actor.system"), all.getRow(2).getCell(2).getStringCellValue());

            Row comentario = all.getRow(3);
            assertEquals(CellType.STRING, comentario.getCell(8).getCellType());
            assertTrue(comentario.getCell(8).getStringCellValue().endsWith("=HYPERLINK(\"http://x\";\"pincha\")"));
            assertEquals(message("audit.actorRole.ADMIN") + ", " + message("audit.actorRole.EMPLOYEE"),
                    comentario.getCell(3).getStringCellValue());
        }
    }

    @Test
    void elExcelEsUnFicheroZipValido() {
        byte[] xlsx = log(List.of(), ExportFormat.XLSX);

        assertArrayEquals(new byte[]{'P', 'K'}, new byte[]{xlsx[0], xlsx[1]});
    }

    // ---------------------------------------------------------------- PDF

    @Test
    void elPdfLlevaLosResumenesMarcadosCadaUnoEnSuPagina() throws Exception {
        byte[] pdf = exporter.export(info(EnumSet.of(ExportSection.ECONOMIC, ExportSection.USAGE)), List.of(),
                RESUMEN, ExportFormat.PDF, ES);

        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertEquals(2, document.getNumberOfPages());
            assertTrue(text.contains(message("audit.export.section.ECONOMIC")), text);
            assertTrue(text.contains(message("audit.export.section.USAGE")), text);
            assertFalse(text.contains(message("audit.export.section.INCIDENTS")), text);
            assertTrue(text.contains("180,00 €"), text);
            assertTrue(text.contains("25,0 %"), text);
            assertTrue(text.contains(message("audit.export.period", "01/11/2026", "30/11/2026")), text);
        }
    }

    @Test
    void enElPdfLosTextosSeEscapan() {
        assertEquals("a &lt;b&gt; &amp; &quot;c&quot; &#39;d&#39;", AuditSummaryPdf.escape("a <b> & \"c\" 'd'"));
    }
}
