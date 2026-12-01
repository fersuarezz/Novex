package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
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
import jakarta.annotation.Nullable;
import org.apache.poi.common.usermodel.HyperlinkType;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.ConditionalFormattingRule;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Hyperlink;
import org.apache.poi.ss.usermodel.PatternFormatting;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.SheetConditionalFormatting;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * El Excel de una exportación. Empieza con una portada (cuándo se exportó, de qué periodo, qué lleva, con enlaces a
 * cada hoja, y los filtros del registro). Detrás, en este orden, una hoja por cada resumen marcado y, si se marcó el
 * registro, una con todo y otra por cada módulo que tenga alguna acción.
 * <p>
 * Los resúmenes llevan sus cifras y sus tablas como en la web; el registro, la cabecera fija, filtros y filas
 * alternas. Todas las hojas están listas para imprimir. Se usa una vez.
 */
final class AuditWorkbook {

    private static final String EXCEL_DATE_TIME = "dd/mm/yyyy hh:mm:ss";
    /** Anchos de las columnas del registro, en caracteres. */
    private static final int[] LOG_WIDTHS = {8, 20, 28, 24, 16, 34, 20, 10, 60};
    private static final int DETAILS_COLUMN = 8;
    /** Altura de una línea de texto de 10 pt, en puntos. */
    private static final float LINE_HEIGHT = 13.5f;
    /** Las tablas de los resúmenes empiezan en la columna B: la A es margen. */
    private static final int FIRST = 1;

    // Colores de la aplicación: azul del sistema, grises y el de cada módulo y resumen (el de sus iconos en la web).
    // Para el texto, la variante oscura (contraste suficiente sobre blanco); para la pestaña, la viva.
    private static final String BLUE = "0071E3";
    private static final String TEXT = "1D1D1F";
    private static final String MUTED = "6C6C70";
    private static final String BAND = "F5F5F7";
    private static final String SEPARATOR_LINE = "D1D1D6";
    private static final Map<AuditModule, String[]> MODULE_COLORS = Map.of(
            AuditModule.ECONOMIC, new String[]{"1F7A35", "34C759"},
            AuditModule.BOOKINGS, new String[]{"0062C4", "007AFF"},
            AuditModule.COURSES, new String[]{"4B49B6", "5856D6"},
            AuditModule.INCIDENTS, new String[]{"D70015", "FF3B30"},
            AuditModule.FACILITIES, new String[]{"9A4A00", "FF9500"},
            AuditModule.STAFF, new String[]{"0E7490", "30B0C7"},
            AuditModule.CLIENTS, new String[]{"8944AB", "AF52DE"},
            AuditModule.AUDIT, new String[]{"6C6C70", "8E8E93"});
    private static final Map<ExportSection, String[]> SECTION_COLORS = Map.of(
            ExportSection.ECONOMIC, new String[]{"1F7A35", "34C759"},
            ExportSection.INCIDENTS, new String[]{"D70015", "FF3B30"},
            ExportSection.USAGE, new String[]{"9A4A00", "FF9500"},
            ExportSection.REPAIRS, new String[]{"0E7490", "30B0C7"},
            ExportSection.LOG, new String[]{BLUE, BLUE});

    /** Cómo se escribe cada columna de una tabla de los resúmenes. */
    private enum Kind { TEXT, INTEGER, MONEY, HOURS, PERCENT }

    private final AuditTexts texts;
    private final ExportInfo info;
    private final List<AuditEntryDto> entries;
    @Nullable
    private final AuditSummaryDto summary;
    private final XSSFWorkbook workbook = new XSSFWorkbook();
    private final Styles styles = new Styles(workbook);
    /** Hoja de cada parte exportada, para enlazarla desde la portada. */
    private final Map<ExportSection, String> sectionSheets = new EnumMap<>(ExportSection.class);
    private final Map<AuditModule, String> moduleSheets = new EnumMap<>(AuditModule.class);

    AuditWorkbook(AuditTexts texts, ExportInfo info, List<AuditEntryDto> entries, @Nullable AuditSummaryDto summary) {
        this.texts = texts;
        this.info = info;
        this.entries = entries;
        this.summary = summary;
    }

    byte[] write() {
        try (workbook; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.getProperties().getCoreProperties().setTitle(texts.message("audit.export.cover.title"));
            XSSFSheet cover = workbook.createSheet(sheetName(texts.message("audit.export.sheet.cover")));
            for (ExportSection section : info.sections()) {
                switch (section) {
                    case ECONOMIC -> economic(summary().economic());
                    case INCIDENTS -> tickets(summary().incidents());
                    case USAGE -> usage(summary().usage());
                    case REPAIRS -> repairs(summary().repairs());
                    case LOG -> log();
                }
            }
            fillCover(cover);
            workbook.setActiveSheet(0);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el Excel de la auditoría", e);
        }
    }

    private AuditSummaryDto summary() {
        if (summary == null) {
            throw new IllegalStateException("Se exporta un resumen sin sus datos");
        }
        return summary;
    }

    // ---------------------------------------------------------------- Portada

    private void fillCover(XSSFSheet sheet) {
        sheet.setDisplayGridlines(false);
        sheet.setColumnWidth(0, 4 * 256);
        sheet.setColumnWidth(1, 32 * 256);
        sheet.setColumnWidth(2, 44 * 256);
        sheet.setColumnWidth(3, 14 * 256);
        Cursor c = new Cursor(sheet, 1);

        Row titleRow = c.row();
        titleRow.setHeightInPoints(30);
        text(titleRow, 1, texts.message("audit.export.cover.title"), styles.title);
        text(c.row(), 1, texts.message("audit.export.cover.subtitle", texts.dateTime(info.exportedAt())), styles.subtitle);
        c.skip();

        boolean withLog = info.sections().contains(ExportSection.LOG);
        heading(c, texts.message("audit.export.cover.export"), 3);
        pair(c, texts.message("audit.export.cover.period"), texts.period(info.range()));
        if (withLog) {
            pair(c, texts.message("audit.export.cover.entries"), entries.size());
            if (!entries.isEmpty()) {
                LocalDateTime first = entries.stream().map(AuditEntryDto::occurredAt).min(LocalDateTime::compareTo).orElseThrow();
                LocalDateTime last = entries.stream().map(AuditEntryDto::occurredAt).max(LocalDateTime::compareTo).orElseThrow();
                pair(c, texts.message("audit.export.cover.first"), texts.dateTime(first));
                pair(c, texts.message("audit.export.cover.last"), texts.dateTime(last));
            }
        }
        c.skip();

        // Índice: cada hoja, con lo que lleva y un enlace
        heading(c, texts.message("audit.export.cover.contents"), 3);
        String open = texts.message("audit.export.cover.open");
        for (ExportSection section : info.sections()) {
            Row row = c.row();
            text(row, 1, texts.section(section), styles.sectionName.get(section));
            if (section == ExportSection.LOG) {
                number(row, 2, entries.size(), styles.indexCount);
            } else {
                text(row, 2, texts.message("audit.export.section." + section + ".hint"), styles.indexHint);
            }
            link(row, 3, open, sectionSheets.get(section));
            if (section == ExportSection.LOG) {
                for (AuditModule module : AuditModule.values()) {
                    long count = entries.stream().filter(e -> e.module() == module).count();
                    Row moduleRow = c.row();
                    text(moduleRow, 1, texts.message("audit.module." + module), styles.indexModule.get(module));
                    number(moduleRow, 2, count, styles.indexCount);
                    if (moduleSheets.containsKey(module)) {
                        link(moduleRow, 3, open, moduleSheets.get(module));
                    } else {
                        text(moduleRow, 3, "", styles.indexHint);
                    }
                }
            }
        }
        c.skip();

        if (withLog) {
            AuditFilter filter = info.filter();
            String none = texts.message("audit.export.cover.noFilter");
            heading(c, texts.message("audit.export.cover.filters"), 3);
            pair(c, texts.message("audit.filter.actor"), info.actor() == null ? none : info.actor());
            pair(c, texts.message("audit.filter.role"),
                    filter.role() == null ? none : texts.message("audit.actorRole." + filter.role()));
            pair(c, texts.message("audit.filter.module"),
                    filter.module() == null ? none : texts.message("audit.module." + filter.module()));
            pair(c, texts.message("audit.filter.action"),
                    filter.action() == null ? none : texts.message("audit.action." + filter.action()));
            c.skip();
        }

        Row note = c.row();
        note.setHeightInPoints(3 * LINE_HEIGHT + 4);
        text(note, 1, texts.message("audit.export.cover.masked"), styles.note);
        sheet.addMergedRegion(new CellRangeAddress(note.getRowNum(), note.getRowNum(), 1, 3));

        sheet.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
        sheet.setFitToPage(true);
        sheet.getPrintSetup().setFitWidth((short) 1);
        sheet.getPrintSetup().setFitHeight((short) 1);
    }

    private void link(Row row, int column, String label, String sheetName) {
        Cell cell = text(row, column, label + " →", styles.indexLink);
        Hyperlink link = workbook.getCreationHelper().createHyperlink(HyperlinkType.DOCUMENT);
        link.setAddress("'" + sheetName.replace("'", "''") + "'!A1");
        cell.setHyperlink(link);
    }

    // ---------------------------------------------------------------- Resúmenes

    private void economic(EconomicSummaryDto eco) {
        Cursor c = summarySheet(ExportSection.ECONOMIC, null, new int[]{34, 30, 18, 18, 18});
        heading(c, texts.message("audit.export.figures"), 4);
        figure(c, "audit.summary.economic.total", eco.totalRevenue(), Kind.MONEY, "audit.summary.economic.total.hint");
        figure(c, "audit.summary.economic.passes", eco.passesRevenue(), Kind.MONEY, null);
        figure(c, "audit.summary.economic.passPurchases", eco.passPurchases(), Kind.INTEGER, null);
        figure(c, "audit.summary.economic.passesSold", eco.passesSold(), Kind.INTEGER, null);
        figure(c, "audit.summary.economic.collectedFees", eco.collectedFees(), Kind.MONEY, null);
        figure(c, "audit.summary.economic.rentals", eco.rentalsRevenue(), Kind.MONEY,
                "audit.summary.economic.rentals.hint");
        c.skip();

        heading(c, texts.message("audit.summary.economic.fees"), 4);
        List<Object[]> fees = new ArrayList<>();
        long receipts = 0;
        BigDecimal amount = BigDecimal.ZERO;
        for (FeeStatusDto fee : eco.fees()) {
            fees.add(new Object[]{texts.message("receipt.status." + fee.status()),
                    texts.message("audit.summary.economic.receiptStatus." + fee.status()), fee.receipts(), fee.amount()});
            receipts += fee.receipts();
            amount = amount.add(fee.amount());
        }
        table(c, headers("audit.summary.economic.receiptStatus", "audit.export.situation",
                        "audit.summary.economic.receipts", "audit.summary.economic.amount"),
                new Kind[]{Kind.TEXT, Kind.TEXT, Kind.INTEGER, Kind.MONEY}, fees,
                new Object[]{texts.message("audit.summary.total"), "", receipts, amount});
        c.skip();

        heading(c, texts.message("audit.summary.economic.byMonth"), 5);
        List<Object[]> months = new ArrayList<>();
        for (MonthlyRevenueDto month : eco.byMonth()) {
            months.add(new Object[]{texts.month(month.firstDay()), month.passes(), month.fees(), month.rentals(),
                    month.total()});
        }
        table(c, headers("audit.summary.economic.month", "audit.summary.economic.passes",
                        "audit.summary.economic.collectedFees", "audit.summary.economic.rentals",
                        "audit.summary.economic.monthTotal"),
                new Kind[]{Kind.TEXT, Kind.MONEY, Kind.MONEY, Kind.MONEY, Kind.MONEY}, months,
                new Object[]{texts.message("audit.summary.total"), eco.passesRevenue(), eco.collectedFees(),
                        eco.rentalsRevenue(), eco.totalRevenue()});
    }

    private void tickets(TicketSummaryDto tickets) {
        Cursor c = summarySheet(ExportSection.INCIDENTS, null, new int[]{34, 14, 14, 16, 18});
        TicketStatsDto total = tickets.total();
        heading(c, texts.message("audit.export.figures"), 5);
        figure(c, "audit.summary.tickets.average", total.averageHours(), Kind.HOURS, "audit.summary.tickets.average.hint");
        figure(c, "audit.summary.tickets.opened", total.opened(), Kind.INTEGER, null);
        figure(c, "audit.summary.tickets.closed", total.closed(), Kind.INTEGER, null);
        figure(c, "audit.summary.tickets.pending", total.pending(), Kind.INTEGER, "audit.summary.tickets.pending.hint");
        c.skip();

        ticketTable(c, "audit.summary.byType", "audit.summary.type", tickets.byType(), true, true);
        ticketTable(c, "audit.summary.byFacility", "audit.summary.facility", tickets.byFacility(), true, false);
        ticketTable(c, "audit.summary.byEmployee", "audit.summary.employee", tickets.byEmployee(), false, false);
    }

    private void repairs(RepairSummaryDto repairs) {
        Cursor c = summarySheet(ExportSection.REPAIRS, texts.message("audit.summary.repairs.hint"),
                new int[]{34, 20, 18, 22, 22});
        RepairStatsDto total = repairs.total();
        heading(c, texts.message("audit.export.figures"), 5);
        figure(c, "audit.summary.repairs.opened", total.opened(), Kind.INTEGER, null);
        figure(c, "audit.summary.repairs.hours", total.estimatedHours(), Kind.INTEGER, null);
        figure(c, "audit.summary.repairs.finished", total.finished(), Kind.INTEGER, null);
        figure(c, "audit.summary.repairs.cancelled", total.cancelledBookings(), Kind.INTEGER, null);
        c.skip();

        repairTable(c, "audit.summary.byFacility", "audit.summary.facility", repairs.byFacility(), true);
        repairTable(c, "audit.summary.repairs.byOpener", "audit.summary.employee", repairs.byEmployee(), false);
    }

    /** Las reservas canceladas no se reparten por empleado. */
    private void repairTable(Cursor c, String titleKey, String groupKey, List<RepairStatsDto> rows,
                             boolean withCancelled) {
        heading(c, texts.message(titleKey), 5);
        List<String> headers = new ArrayList<>(headers(groupKey, "audit.summary.repairs.opened",
                "audit.summary.repairs.hours", "audit.summary.repairs.finished"));
        List<Kind> kinds = new ArrayList<>(List.of(Kind.TEXT, Kind.INTEGER, Kind.INTEGER, Kind.INTEGER));
        if (withCancelled) {
            headers.add(texts.message("audit.summary.repairs.cancelled"));
            kinds.add(Kind.INTEGER);
        }

        List<Object[]> values = new ArrayList<>();
        for (RepairStatsDto row : rows) {
            List<Object> value = new ArrayList<>(
                    List.of(row.name(), row.opened(), row.estimatedHours(), row.finished()));
            if (withCancelled) {
                value.add(row.cancelledBookings());
            }
            values.add(value.toArray());
        }
        table(c, headers, kinds.toArray(Kind[]::new), values, null);
        c.skip();
    }

    /** Por empleado no hay "abiertas": las abre quien las reporta, no el asignado. */
    private void ticketTable(Cursor c, String titleKey, String groupKey, List<TicketStatsDto> rows, boolean withOpened,
                             boolean byType) {
        heading(c, texts.message(titleKey), 5);
        List<String> headers = new ArrayList<>(List.of(texts.message(groupKey)));
        List<Kind> kinds = new ArrayList<>(List.of(Kind.TEXT));
        if (withOpened) {
            headers.add(texts.message("audit.summary.tickets.opened"));
            kinds.add(Kind.INTEGER);
        }
        headers.addAll(List.of(texts.message("audit.summary.tickets.closed"),
                texts.message("audit.summary.tickets.pending"), texts.message("audit.summary.tickets.average")));
        kinds.addAll(List.of(Kind.INTEGER, Kind.INTEGER, Kind.HOURS));

        List<Object[]> values = new ArrayList<>();
        for (TicketStatsDto row : rows) {
            List<Object> value = new ArrayList<>();
            value.add(byType ? texts.message("ticket.type." + row.name()) : row.name());
            if (withOpened) {
                value.add(row.opened());
            }
            value.addAll(Arrays.asList(row.closed(), row.pending(), row.averageHours()));
            values.add(value.toArray());
        }
        table(c, headers, kinds.toArray(Kind[]::new), values, null);
        c.skip();
    }

    private void usage(List<FacilityOccupancyDto> usage) {
        Cursor c = summarySheet(ExportSection.USAGE, texts.message("audit.summary.usage.hint"),
                new int[]{30, 18, 14, 10, 12, 16, 14});
        heading(c, texts.message("audit.export.section.USAGE"), 7);
        List<Object[]> rows = new ArrayList<>();
        long uses = 0;
        long hours = 0;
        for (FacilityOccupancyDto f : usage) {
            rows.add(new Object[]{f.name(), texts.facilityType(f.type()), texts.message("bookType." + f.bookType()),
                    (long) f.capacity(), f.uses(), f.bookedHours(), f.occupancy()});
            uses += f.uses();
            hours += f.bookedHours();
        }
        table(c, headers("audit.summary.facility", "audit.summary.usage.type", "audit.summary.usage.bookType",
                        "audit.summary.usage.capacity", "audit.summary.usage.uses", "audit.summary.usage.hours",
                        "audit.summary.usage.occupancy"),
                new Kind[]{Kind.TEXT, Kind.TEXT, Kind.TEXT, Kind.INTEGER, Kind.INTEGER, Kind.INTEGER, Kind.PERCENT},
                rows, new Object[]{texts.message("audit.summary.total"), "", "", "", uses, hours, null});
    }

    /** Una hoja de resumen con su título, el periodo y, si lo hay, un aviso de cómo se cuenta. */
    private Cursor summarySheet(ExportSection section, @Nullable String hint, int[] widths) {
        String name = sheetName(texts.section(section));
        XSSFSheet sheet = workbook.createSheet(name);
        sectionSheets.put(section, name);
        sheet.setTabColor(color(SECTION_COLORS.get(section)[1]));
        sheet.setDisplayGridlines(false);
        sheet.setColumnWidth(0, 3 * 256);
        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(FIRST + i, widths[i] * 256);
        }
        sheet.getHeader().setLeft(texts.message("audit.export.cover.title") + " · " + name);
        sheet.getFooter().setRight("&P / &N");
        PrintSetup print = sheet.getPrintSetup();
        print.setPaperSize(PrintSetup.A4_PAPERSIZE);
        sheet.setFitToPage(true);
        print.setFitWidth((short) 1);
        print.setFitHeight((short) 0);

        Cursor c = new Cursor(sheet, 1);
        Row title = c.row();
        title.setHeightInPoints(30);
        text(title, FIRST, texts.section(section), styles.title);
        text(c.row(), FIRST, texts.period(info.range()), styles.subtitle);
        if (hint != null) {
            Row row = c.row();
            row.setHeightInPoints(2 * LINE_HEIGHT + 4);
            text(row, FIRST, hint, styles.note);
            sheet.addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), FIRST, FIRST + widths.length - 1));
        }
        c.skip();
        return c;
    }

    /** Una cifra suelta: etiqueta, valor y, si la hay, una aclaración. */
    private void figure(Cursor c, String labelKey, @Nullable Object value, Kind kind, @Nullable String hintKey) {
        Row row = c.row();
        row.setHeightInPoints(18);
        text(row, FIRST, texts.message(labelKey), styles.label);
        value(row, FIRST + 1, value, kind, styles.figure);
        if (hintKey != null) {
            text(row, FIRST + 2, texts.message(hintKey), styles.hint);
        }
    }

    /** Una tabla con cabecera azul, filas alternas y, si se da, una fila de total. Sin filas, un aviso. */
    private void table(Cursor c, List<String> headers, Kind[] kinds, List<Object[]> rows, @Nullable Object[] total) {
        Row header = c.row();
        header.setHeightInPoints(20);
        for (int i = 0; i < headers.size(); i++) {
            text(header, FIRST + i, headers.get(i), kinds[i] == Kind.TEXT ? styles.header : styles.headerRight);
        }
        if (rows.isEmpty()) {
            Row row = c.row();
            text(row, FIRST, texts.message("audit.summary.empty"), styles.empty);
            for (int i = 1; i < headers.size(); i++) {
                text(row, FIRST + i, "", styles.empty);
            }
            c.sheet.addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), FIRST, FIRST + headers.size() - 1));
            return;
        }
        for (int r = 0; r < rows.size(); r++) {
            Row row = c.row();
            Map<Kind, XSSFCellStyle> rowStyles = r % 2 == 0 ? styles.cells : styles.bandedCells;
            for (int i = 0; i < headers.size(); i++) {
                value(row, FIRST + i, rows.get(r)[i], kinds[i], rowStyles);
            }
        }
        if (total != null) {
            Row row = c.row();
            for (int i = 0; i < headers.size(); i++) {
                value(row, FIRST + i, total[i], kinds[i], styles.totals);
            }
        }
    }

    private static void value(Row row, int column, @Nullable Object value, Kind kind, Map<Kind, XSSFCellStyle> byKind) {
        XSSFCellStyle style = byKind.get(kind);
        if (value == null || value instanceof String) {
            text(row, column, value == null ? AuditTexts.NONE : (String) value, style);
            return;
        }
        double number = ((Number) value).doubleValue();
        number(row, column, kind == Kind.PERCENT ? number / 100 : number, style);
    }

    private List<String> headers(String... keys) {
        return Arrays.stream(keys).map(texts::message).toList();
    }

    private void heading(Cursor c, String title, int columns) {
        Row row = c.row();
        row.setHeightInPoints(22);
        for (int i = 0; i < columns; i++) {
            text(row, FIRST + i, i == 0 ? title : "", styles.heading);
        }
    }

    private void pair(Cursor c, String label, Object value) {
        Row row = c.row();
        text(row, 1, label, styles.label);
        if (value instanceof Number n) {
            number(row, 2, n.doubleValue(), styles.figure.get(Kind.INTEGER));
        } else {
            text(row, 2, String.valueOf(value), styles.figure.get(Kind.TEXT));
        }
    }

    // ---------------------------------------------------------------- Registro

    /** Una hoja con todo y, si no se filtró por módulo, una por cada módulo con alguna acción. */
    private void log() {
        String allName = sheetName(texts.section(ExportSection.LOG));
        XSSFSheet all = workbook.createSheet(allName);
        all.setTabColor(color(BLUE));
        sectionSheets.put(ExportSection.LOG, allName);
        fillLogSheet(all, entries);
        if (info.filter().module() != null) {
            return;
        }
        for (AuditModule module : AuditModule.values()) {
            List<AuditEntryDto> ofModule = entries.stream().filter(e -> e.module() == module).toList();
            if (ofModule.isEmpty()) {
                continue;
            }
            String name = sheetName(texts.message("audit.export.sheet.module", texts.message("audit.module." + module)));
            XSSFSheet sheet = workbook.createSheet(name);
            sheet.setTabColor(color(MODULE_COLORS.get(module)[1]));
            moduleSheets.put(module, name);
            fillLogSheet(sheet, ofModule);
        }
    }

    private void fillLogSheet(XSSFSheet sheet, List<AuditEntryDto> rows) {
        sheet.getHeader().setLeft(texts.message("audit.export.cover.title") + " · " + sheet.getSheetName());
        Row header = sheet.createRow(0);
        header.setHeightInPoints(24);
        List<String> headers = texts.logHeaders();
        for (int i = 0; i < headers.size(); i++) {
            text(header, i, headers.get(i), i == 0 || i == 7 ? styles.headerCenter : styles.header);
            sheet.setColumnWidth(i, LOG_WIDTHS[i] * 256);
        }
        sheet.createFreezePane(0, 1);

        if (rows.isEmpty()) {
            Row row = sheet.createRow(1);
            text(row, 0, texts.message("audit.export.sheet.empty"), styles.empty);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, headers.size() - 1));
            sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, headers.size() - 1));
            logPrintSetup(sheet);
            return;
        }

        int rowIndex = 1;
        for (AuditEntryDto entry : rows) {
            Row row = sheet.createRow(rowIndex++);
            number(row, 0, entry.id(), styles.id);
            Cell when = row.createCell(1);
            when.setCellValue(entry.occurredAt());
            when.setCellStyle(styles.dateTime);
            text(row, 2, texts.actor(entry), entry.bySystem() ? styles.system : styles.cell);
            text(row, 3, texts.roles(entry), styles.cell);
            text(row, 4, texts.message("audit.module." + entry.module()), styles.module.get(entry.module()));
            text(row, 5, texts.message("audit.action." + entry.action()), styles.action);
            text(row, 6, texts.message("audit.entity." + entry.entityType()), styles.cell);
            if (entry.entityId() != null) {
                number(row, 7, entry.entityId(), styles.id);
            } else {
                text(row, 7, "", styles.cell);
            }
            List<String> lines = texts.detailLines(entry);
            text(row, DETAILS_COLUMN, String.join("\n", lines), styles.details);
            // Excel no ajusta solo la altura de una fila con varias líneas: se calcula con las líneas que ocupan
            int width = LOG_WIDTHS[DETAILS_COLUMN];
            int height = lines.stream().mapToInt(line -> Math.max(1, (line.length() + width - 5) / (width - 4))).sum();
            row.setHeightInPoints(Math.max(1, height) * LINE_HEIGHT + 4);
        }
        int lastRow = rowIndex - 1;
        sheet.setAutoFilter(new CellRangeAddress(0, lastRow, 0, headers.size() - 1));

        // Filas alternas con formato condicional: siguen alternando aunque se ordene o se filtre
        SheetConditionalFormatting formatting = sheet.getSheetConditionalFormatting();
        ConditionalFormattingRule band = formatting.createConditionalFormattingRule("MOD(ROW(),2)=1");
        PatternFormatting fill = band.createPatternFormatting();
        fill.setFillBackgroundColor(color(BAND));
        fill.setFillPattern(PatternFormatting.SOLID_FOREGROUND);
        formatting.addConditionalFormatting(
                new CellRangeAddress[]{new CellRangeAddress(1, lastRow, 0, headers.size() - 1)}, band);

        logPrintSetup(sheet);
    }

    /** Horizontal, a una página de ancho, con la cabecera en todas las páginas y el número de página abajo. */
    private static void logPrintSetup(XSSFSheet sheet) {
        PrintSetup print = sheet.getPrintSetup();
        print.setPaperSize(PrintSetup.A4_PAPERSIZE);
        print.setLandscape(true);
        sheet.setFitToPage(true);
        print.setFitWidth((short) 1);
        print.setFitHeight((short) 0);
        sheet.setRepeatingRows(CellRangeAddress.valueOf("1:1"));
        sheet.getFooter().setRight("&P / &N");
    }

    // ---------------------------------------------------------------- Celdas

    /** La fila por la que se va escribiendo una hoja. */
    private static final class Cursor {
        private final XSSFSheet sheet;
        private int next;

        private Cursor(XSSFSheet sheet, int first) {
            this.sheet = sheet;
            this.next = first;
        }

        private Row row() {
            return sheet.createRow(next++);
        }

        private void skip() {
            next++;
        }
    }

    private static String sheetName(String name) {
        return WorkbookUtil.createSafeSheetName(name);
    }

    private static Cell text(Row row, int column, String value, XSSFCellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
        return cell;
    }

    private static void number(Row row, int column, double value, XSSFCellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static XSSFColor color(String hex) {
        return new XSSFColor(new byte[]{(byte) Integer.parseInt(hex.substring(0, 2), 16),
                (byte) Integer.parseInt(hex.substring(2, 4), 16), (byte) Integer.parseInt(hex.substring(4, 6), 16)}, null);
    }

    // ---------------------------------------------------------------- Estilos

    /** Los estilos se crean una vez por libro: Excel admite unos 64 000 y cada celda solo apunta a uno. */
    private static final class Styles {
        private final XSSFWorkbook workbook;

        // Comunes
        private final XSSFCellStyle title;
        private final XSSFCellStyle subtitle;
        private final XSSFCellStyle heading;
        private final XSSFCellStyle label;
        private final XSSFCellStyle note;
        private final XSSFCellStyle hint;
        private final XSSFCellStyle header;
        private final XSSFCellStyle headerRight;
        private final XSSFCellStyle headerCenter;

        // Portada
        private final XSSFCellStyle indexCount;
        private final XSSFCellStyle indexHint;
        private final XSSFCellStyle indexLink;
        private final Map<ExportSection, XSSFCellStyle> sectionName = new EnumMap<>(ExportSection.class);
        private final Map<AuditModule, XSSFCellStyle> indexModule = new EnumMap<>(AuditModule.class);

        // Resúmenes: cifras sueltas y celdas de las tablas, según lo que lleven
        private final Map<Kind, XSSFCellStyle> figure = new EnumMap<>(Kind.class);
        private final Map<Kind, XSSFCellStyle> cells = new EnumMap<>(Kind.class);
        private final Map<Kind, XSSFCellStyle> bandedCells = new EnumMap<>(Kind.class);
        private final Map<Kind, XSSFCellStyle> totals = new EnumMap<>(Kind.class);
        private final XSSFCellStyle empty;

        // Registro
        private final XSSFCellStyle cell;
        private final XSSFCellStyle id;
        private final XSSFCellStyle dateTime;
        private final XSSFCellStyle system;
        private final XSSFCellStyle action;
        private final XSSFCellStyle details;
        private final Map<AuditModule, XSSFCellStyle> module = new EnumMap<>(AuditModule.class);

        private Styles(XSSFWorkbook workbook) {
            this.workbook = workbook;
            Map<Kind, Short> formats = new EnumMap<>(Kind.class);
            formats.put(Kind.TEXT, (short) 0);
            formats.put(Kind.INTEGER, format("#,##0"));
            formats.put(Kind.MONEY, format("#,##0.00 \"€\""));
            formats.put(Kind.HOURS, format("#,##0.0 \"h\""));
            formats.put(Kind.PERCENT, format("0.0%"));

            title = style(font(true, false, TEXT, 20));
            title.setVerticalAlignment(VerticalAlignment.CENTER);
            subtitle = style(font(false, false, MUTED, 11));
            heading = style(font(true, false, BLUE, 12));
            heading.setVerticalAlignment(VerticalAlignment.BOTTOM);
            heading.setBorderBottom(BorderStyle.THIN);
            heading.setBottomBorderColor(color(BLUE));
            label = style(font(false, false, MUTED, 11));
            label.setVerticalAlignment(VerticalAlignment.CENTER);
            hint = style(font(false, false, MUTED, 10));
            hint.setVerticalAlignment(VerticalAlignment.CENTER);
            note = style(font(false, true, MUTED, 10));
            note.setWrapText(true);
            note.setVerticalAlignment(VerticalAlignment.TOP);

            // Cabecera azul con texto blanco. Los números de identificación del registro van centrados: alineados a
            // la derecha se pegan a la columna siguiente
            header = style(font(true, false, "FFFFFF", 10));
            header.setFillForegroundColor(color(BLUE));
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            header.setWrapText(true);
            headerRight = clone(header);
            headerRight.setAlignment(HorizontalAlignment.RIGHT);
            headerCenter = clone(header);
            headerCenter.setAlignment(HorizontalAlignment.CENTER);

            indexCount = bottomLine(style(font(false, false, TEXT, 11)));
            indexCount.setDataFormat(formats.get(Kind.INTEGER));
            indexCount.setAlignment(HorizontalAlignment.LEFT);
            indexHint = bottomLine(style(font(false, false, MUTED, 10)));
            indexHint.setVerticalAlignment(VerticalAlignment.CENTER);
            XSSFFont linkFont = font(false, false, BLUE, 11);
            indexLink = bottomLine(style(linkFont));
            indexLink.setAlignment(HorizontalAlignment.RIGHT);
            for (ExportSection s : ExportSection.values()) {
                sectionName.put(s, bottomLine(style(font(true, false, SECTION_COLORS.get(s)[0], 11))));
            }
            for (AuditModule m : AuditModule.values()) {
                XSSFCellStyle moduleName = bottomLine(style(font(false, false, MODULE_COLORS.get(m)[0], 11)));
                moduleName.setIndention((short) 2);
                indexModule.put(m, moduleName);
            }

            for (Kind kind : Kind.values()) {
                boolean number = kind != Kind.TEXT;
                XSSFCellStyle fig = style(font(true, false, TEXT, 12));
                fig.setDataFormat(formats.get(kind));
                fig.setAlignment(HorizontalAlignment.LEFT);
                fig.setVerticalAlignment(VerticalAlignment.CENTER);
                figure.put(kind, fig);

                XSSFCellStyle plain = bottomLine(style(font(false, false, TEXT, 10)));
                plain.setDataFormat(formats.get(kind));
                plain.setAlignment(number ? HorizontalAlignment.RIGHT : HorizontalAlignment.LEFT);
                plain.setVerticalAlignment(VerticalAlignment.CENTER);
                cells.put(kind, plain);
                XSSFCellStyle banded = clone(plain);
                banded.setFillForegroundColor(color(BAND));
                banded.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                bandedCells.put(kind, banded);

                XSSFCellStyle total = style(font(true, false, TEXT, 10));
                total.setDataFormat(formats.get(kind));
                total.setAlignment(number ? HorizontalAlignment.RIGHT : HorizontalAlignment.LEFT);
                total.setBorderTop(BorderStyle.THIN);
                total.setTopBorderColor(color(TEXT));
                totals.put(kind, total);
            }
            empty = style(font(false, true, MUTED, 10));
            empty.setAlignment(HorizontalAlignment.CENTER);
            empty.setVerticalAlignment(VerticalAlignment.CENTER);

            cell = top(style(font(false, false, TEXT, 10)));
            id = top(style(font(false, false, MUTED, 10)));
            id.setDataFormat(format("0"));
            id.setAlignment(HorizontalAlignment.CENTER);
            dateTime = top(style(font(false, false, TEXT, 10)));
            dateTime.setDataFormat(format(EXCEL_DATE_TIME));
            dateTime.setAlignment(HorizontalAlignment.LEFT);
            system = top(style(font(false, true, MUTED, 10)));
            action = top(style(font(true, false, TEXT, 10)));
            details = top(style(font(false, false, TEXT, 10)));
            details.setWrapText(true);
            for (AuditModule m : AuditModule.values()) {
                module.put(m, top(style(font(true, false, MODULE_COLORS.get(m)[0], 10))));
            }
        }

        private short format(String pattern) {
            return workbook.createDataFormat().getFormat(pattern);
        }

        private XSSFFont font(boolean bold, boolean italic, String hex, int points) {
            XSSFFont font = workbook.createFont();
            font.setFontName("Calibri");
            font.setFontHeightInPoints((short) points);
            font.setBold(bold);
            font.setItalic(italic);
            font.setColor(color(hex));
            return font;
        }

        private XSSFCellStyle style(XSSFFont font) {
            XSSFCellStyle style = workbook.createCellStyle();
            style.setFont(font);
            return style;
        }

        private XSSFCellStyle clone(XSSFCellStyle source) {
            XSSFCellStyle style = workbook.createCellStyle();
            style.cloneStyleFrom(source);
            return style;
        }

        private static XSSFCellStyle top(XSSFCellStyle style) {
            style.setVerticalAlignment(VerticalAlignment.TOP);
            return style;
        }

        private static XSSFCellStyle bottomLine(XSSFCellStyle style) {
            style.setBorderBottom(BorderStyle.THIN);
            style.setBottomBorderColor(color(SEPARATOR_LINE));
            return style;
        }
    }
}
