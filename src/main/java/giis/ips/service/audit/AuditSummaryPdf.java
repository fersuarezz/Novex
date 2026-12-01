package giis.ips.service.audit;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Los resúmenes marcados como informe en PDF, para leer o imprimir: una cabecera con el periodo y, por cada resumen,
 * sus cifras y sus tablas como en la web. Se genera como XHTML con openhtmltopdf, que no admite grid ni flex: las
 * cifras van en una tabla. Las fuentes son las estándar de PDF, que tienen tildes, eñes y el euro. Se usa una vez.
 */
final class AuditSummaryPdf {

    private static final String CSS = """
            @page {
              size: A4;
              margin: 16mm 15mm 18mm;
              @bottom-left { content: element(footer); }
              @bottom-right { content: counter(page) " / " counter(pages); font-size: 8pt; color: #6c6c70; }
            }
            body { font-family: Helvetica, Arial, sans-serif; font-size: 9.5pt; color: #1d1d1f; margin: 0; }
            .footer { position: running(footer); font-size: 8pt; color: #6c6c70; }
            .cover { border-bottom: 2pt solid #0071e3; padding-bottom: 8pt; margin-bottom: 6pt; }
            .eyebrow { font-size: 8.5pt; font-weight: bold; color: #0071e3; text-transform: uppercase; letter-spacing: 0.6pt; }
            h1 { font-size: 22pt; margin: 2pt 0 4pt; }
            .meta { color: #6c6c70; font-size: 9.5pt; }
            .meta strong { color: #1d1d1f; }
            .section { margin-top: 16pt; }
            .section.break { page-break-before: always; margin-top: 0; }
            h2 { font-size: 14pt; margin: 0 0 6pt; padding-bottom: 4pt; border-bottom: 1pt solid #d1d1d6; }
            h2 .dot { display: inline-block; width: 9pt; height: 9pt; border-radius: 3pt; margin-right: 6pt; }
            h3 { font-size: 10.5pt; margin: 12pt 0 4pt; }
            .hint { color: #6c6c70; font-size: 8.5pt; margin: 0 0 6pt; }
            table.figures { width: 100%; border-collapse: separate; border-spacing: 5pt 0; margin: 0 -5pt; }
            table.figures td { background: #f5f5f7; border-radius: 6pt; padding: 7pt 8pt; vertical-align: top; }
            .figure-label { font-size: 8pt; color: #6c6c70; }
            .figure-value { font-size: 14pt; font-weight: bold; margin-top: 2pt; }
            .figure-hint { font-size: 7.5pt; color: #6c6c70; margin-top: 1pt; }
            table.data { width: 100%; border-collapse: collapse; page-break-inside: avoid; }
            table.data th { background: #0071e3; color: #ffffff; font-size: 8.5pt; text-align: left; padding: 4pt 6pt; }
            table.data td { padding: 4pt 6pt; border-bottom: 0.5pt solid #d1d1d6; }
            table.data tr.band td { background: #f5f5f7; }
            table.data tr.total td { font-weight: bold; border-top: 1pt solid #1d1d1f; border-bottom: none; }
            table.data .num { text-align: right; }
            .muted { color: #6c6c70; font-size: 8pt; }
            .empty { color: #6c6c70; font-style: italic; text-align: center; padding: 8pt; }
            .note { margin-top: 18pt; color: #6c6c70; font-size: 8pt; font-style: italic; }
            """;

    /** Color de cada resumen: el de su icono en la web. */
    private static final Map<ExportSection, String> COLORS = Map.of(
            ExportSection.ECONOMIC, "#34c759",
            ExportSection.INCIDENTS, "#ff3b30",
            ExportSection.USAGE, "#ff9500",
            ExportSection.REPAIRS, "#30b0c7");

    private final AuditTexts texts;
    private final ExportInfo info;
    private final AuditSummaryDto summary;
    private final StringBuilder html = new StringBuilder();

    AuditSummaryPdf(AuditTexts texts, ExportInfo info, @Nullable AuditSummaryDto summary) {
        if (summary == null) {
            throw new IllegalStateException("Se exportan los resúmenes sin sus datos");
        }
        this.texts = texts;
        this.info = info;
        this.summary = summary;
    }

    byte[] render() {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(toHtml(), null);
            builder.toStream(pdf);
            builder.run();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el PDF de los resúmenes", e);
        }
        return pdf.toByteArray();
    }

    String toHtml() {
        String title = texts.message("audit.summary.title");
        html.append("<!DOCTYPE html><html lang=\"").append(escape(texts.locale().getLanguage())).append("\"><head>")
                .append("<meta charset=\"utf-8\"/><title>").append(escape(title)).append("</title>")
                .append("<style>").append(CSS).append("</style></head><body>");
        html.append("<div class=\"footer\">").append(escape(title)).append(" · ")
                .append(escape(texts.period(info.range()))).append("</div>");

        html.append("<div class=\"cover\"><div class=\"eyebrow\">")
                .append(escape(texts.message("audit.export.cover.title"))).append("</div><h1>").append(escape(title))
                .append("</h1><div class=\"meta\"><strong>").append(escape(texts.period(info.range())))
                .append("</strong> · ")
                .append(escape(texts.message("audit.export.cover.subtitle", texts.dateTime(info.exportedAt()))))
                .append("</div></div>");

        boolean first = true;
        for (ExportSection section : info.sections()) {
            if (!section.isSummary()) {
                continue;
            }
            // Cada resumen empieza en su página, salvo el primero, que va bajo la cabecera
            sectionStart(section, !first);
            first = false;
            switch (section) {
                case ECONOMIC -> economic(summary.economic());
                case INCIDENTS -> tickets(summary.incidents());
                case USAGE -> usage(summary.usage());
                case REPAIRS -> repairs(summary.repairs());
                case LOG -> throw new IllegalStateException("El PDF no lleva el registro");
            }
            html.append("</div>");
        }

        html.append("<p class=\"note\">").append(escape(texts.message("audit.export.pdf.note"))).append("</p>");
        html.append("</body></html>");
        return html.toString();
    }

    private void sectionStart(ExportSection section, boolean newPage) {
        html.append("<div class=\"section").append(newPage ? " break" : "").append("\"><h2><span class=\"dot\" style=\"background:")
                .append(COLORS.get(section)).append("\"></span>").append(escape(texts.section(section))).append("</h2>");
    }

    // ---------------------------------------------------------------- Resúmenes

    private void economic(EconomicSummaryDto eco) {
        // En dos filas: los importes en la primera y las ventas de bonos en la segunda, para que no se partan
        figures(List.of(
                figure("audit.summary.economic.total", texts.money(eco.totalRevenue()), "audit.summary.economic.total.hint"),
                figure("audit.summary.economic.passes", texts.money(eco.passesRevenue()), null),
                figure("audit.summary.economic.collectedFees", texts.money(eco.collectedFees()), null),
                figure("audit.summary.economic.rentals", texts.money(eco.rentalsRevenue()),
                        "audit.summary.economic.rentals.hint")));
        figures(List.of(
                figure("audit.summary.economic.passPurchases", texts.integer(eco.passPurchases()), null),
                figure("audit.summary.economic.passesSold", texts.integer(eco.passesSold()), null)));

        h3("audit.summary.economic.fees");
        List<String[]> fees = new ArrayList<>();
        for (FeeStatusDto fee : eco.fees()) {
            fees.add(new String[]{escape(texts.message("receipt.status." + fee.status()))
                    + "<br/><span class=\"muted\">" + escape(texts.message("audit.summary.economic.receiptStatus." + fee.status()))
                    + "</span>", texts.integer(fee.receipts()), texts.money(fee.amount())});
        }
        table(new String[]{"audit.summary.economic.receiptStatus", "audit.summary.economic.receipts",
                "audit.summary.economic.amount"}, new boolean[]{false, true, true}, fees, null);

        h3("audit.summary.economic.byMonth");
        List<String[]> months = new ArrayList<>();
        for (MonthlyRevenueDto month : eco.byMonth()) {
            months.add(new String[]{escape(texts.month(month.firstDay())), texts.money(month.passes()),
                    texts.money(month.fees()), texts.money(month.rentals()), texts.money(month.total())});
        }
        table(new String[]{"audit.summary.economic.month", "audit.summary.economic.passes",
                        "audit.summary.economic.collectedFees", "audit.summary.economic.rentals",
                        "audit.summary.economic.monthTotal"},
                new boolean[]{false, true, true, true, true}, months,
                new String[]{texts.message("audit.summary.total"), texts.money(eco.passesRevenue()),
                        texts.money(eco.collectedFees()), texts.money(eco.rentalsRevenue()),
                        texts.money(eco.totalRevenue())});
    }

    private void tickets(TicketSummaryDto tickets) {
        TicketStatsDto total = tickets.total();
        figures(List.of(
                figure("audit.summary.tickets.average", texts.hours(total.averageHours()), "audit.summary.tickets.average.hint"),
                figure("audit.summary.tickets.opened", texts.integer(total.opened()), null),
                figure("audit.summary.tickets.closed", texts.integer(total.closed()), null),
                figure("audit.summary.tickets.pending", texts.integer(total.pending()), "audit.summary.tickets.pending.hint")));
        ticketTable("audit.summary.byType", "audit.summary.type", tickets.byType(), true, true);
        ticketTable("audit.summary.byFacility", "audit.summary.facility", tickets.byFacility(), true, false);
        ticketTable("audit.summary.byEmployee", "audit.summary.employee", tickets.byEmployee(), false, false);
    }

    private void repairs(RepairSummaryDto repairs) {
        html.append("<p class=\"hint\">").append(escape(texts.message("audit.summary.repairs.hint"))).append("</p>");
        RepairStatsDto total = repairs.total();
        figures(List.of(
                figure("audit.summary.repairs.opened", texts.integer(total.opened()), null),
                figure("audit.summary.repairs.hours", texts.integer(total.estimatedHours()), null),
                figure("audit.summary.repairs.finished", texts.integer(total.finished()), null),
                figure("audit.summary.repairs.cancelled", texts.integer(total.cancelledBookings()), null)));
        repairTable("audit.summary.byFacility", "audit.summary.facility", repairs.byFacility(), true);
        repairTable("audit.summary.repairs.byOpener", "audit.summary.employee", repairs.byEmployee(), false);
    }

    /** Las reservas canceladas no se reparten por empleado. */
    private void repairTable(String titleKey, String groupKey, List<RepairStatsDto> rows, boolean withCancelled) {
        h3(titleKey);
        List<String> headers = new ArrayList<>(List.of(groupKey, "audit.summary.repairs.opened",
                "audit.summary.repairs.hours", "audit.summary.repairs.finished"));
        if (withCancelled) {
            headers.add("audit.summary.repairs.cancelled");
        }
        boolean[] numeric = new boolean[headers.size()];
        Arrays.fill(numeric, 1, numeric.length, true);

        List<String[]> values = new ArrayList<>();
        for (RepairStatsDto row : rows) {
            List<String> value = new ArrayList<>(List.of(escape(row.name()), texts.integer(row.opened()),
                    texts.integer(row.estimatedHours()), texts.integer(row.finished())));
            if (withCancelled) {
                value.add(texts.integer(row.cancelledBookings()));
            }
            values.add(value.toArray(String[]::new));
        }
        table(headers.toArray(String[]::new), numeric, values, null);
    }

    /** Por empleado no hay "abiertas": las abre quien las reporta, no el asignado. */
    private void ticketTable(String titleKey, String groupKey, List<TicketStatsDto> rows, boolean withOpened,
                             boolean byType) {
        h3(titleKey);
        List<String> headers = new ArrayList<>(List.of(groupKey));
        if (withOpened) {
            headers.add("audit.summary.tickets.opened");
        }
        headers.addAll(List.of("audit.summary.tickets.closed", "audit.summary.tickets.pending",
                "audit.summary.tickets.average"));
        boolean[] numeric = new boolean[headers.size()];
        Arrays.fill(numeric, 1, numeric.length, true);

        List<String[]> values = new ArrayList<>();
        for (TicketStatsDto row : rows) {
            List<String> value = new ArrayList<>();
            value.add(escape(byType ? texts.message("ticket.type." + row.name()) : row.name()));
            if (withOpened) {
                value.add(texts.integer(row.opened()));
            }
            value.addAll(List.of(texts.integer(row.closed()), texts.integer(row.pending()),
                    texts.hours(row.averageHours())));
            values.add(value.toArray(String[]::new));
        }
        table(headers.toArray(String[]::new), numeric, values, null);
    }

    private void usage(List<FacilityOccupancyDto> usage) {
        html.append("<p class=\"hint\">").append(escape(texts.message("audit.summary.usage.hint"))).append("</p>");
        List<String[]> rows = new ArrayList<>();
        long uses = 0;
        long hours = 0;
        for (FacilityOccupancyDto f : usage) {
            rows.add(new String[]{escape(f.name()), escape(texts.facilityType(f.type())),
                    escape(texts.message("bookType." + f.bookType())), texts.integer(f.capacity()),
                    texts.integer(f.uses()), texts.integer(f.bookedHours()), texts.percent(f.occupancy())});
            uses += f.uses();
            hours += f.bookedHours();
        }
        table(new String[]{"audit.summary.facility", "audit.summary.usage.type", "audit.summary.usage.bookType",
                        "audit.summary.usage.capacity", "audit.summary.usage.uses", "audit.summary.usage.hours",
                        "audit.summary.usage.occupancy"},
                new boolean[]{false, false, false, true, true, true, true}, rows,
                new String[]{texts.message("audit.summary.total"), "", "", "", texts.integer(uses),
                        texts.integer(hours), ""});
    }

    // ---------------------------------------------------------------- Piezas

    private record Figure(String label, String value, @Nullable String hint) {
    }

    private Figure figure(String labelKey, String value, @Nullable String hintKey) {
        return new Figure(texts.message(labelKey), value, hintKey == null ? null : texts.message(hintKey));
    }

    /** Las cifras en una fila de tarjetas del mismo ancho. */
    private void figures(List<Figure> figures) {
        html.append("<table class=\"figures\"><tr>");
        for (Figure f : figures) {
            html.append("<td style=\"width:").append(100 / figures.size()).append("%\"><div class=\"figure-label\">")
                    .append(escape(f.label())).append("</div><div class=\"figure-value\">").append(escape(f.value()))
                    .append("</div>");
            if (f.hint() != null) {
                html.append("<div class=\"figure-hint\">").append(escape(f.hint())).append("</div>");
            }
            html.append("</td>");
        }
        html.append("</tr></table>");
    }

    private void h3(String key) {
        html.append("<h3>").append(escape(texts.message(key))).append("</h3>");
    }

    /**
     * Una tabla con cabecera azul, filas alternas y, si se da, una fila de total.
     *
     * @param rows  los textos, ya escapados (algunos llevan marcado); los números, sin escapar
     * @param total sin escapar
     */
    private void table(String[] headerKeys, boolean[] numeric, List<String[]> rows, @Nullable String[] total) {
        html.append("<table class=\"data\"><thead><tr>");
        for (int i = 0; i < headerKeys.length; i++) {
            html.append("<th").append(numeric[i] ? " class=\"num\"" : "").append(">")
                    .append(escape(texts.message(headerKeys[i]))).append("</th>");
        }
        html.append("</tr></thead><tbody>");
        if (rows.isEmpty()) {
            html.append("<tr><td class=\"empty\" colspan=\"").append(headerKeys.length).append("\">")
                    .append(escape(texts.message("audit.summary.empty"))).append("</td></tr>");
        }
        for (int r = 0; r < rows.size(); r++) {
            html.append("<tr").append(r % 2 == 1 ? " class=\"band\"" : "").append(">");
            for (int i = 0; i < headerKeys.length; i++) {
                String cell = rows.get(r)[i];
                html.append("<td").append(numeric[i] ? " class=\"num\"" : "").append(">")
                        .append(numeric[i] ? escape(cell) : cell).append("</td>");
            }
            html.append("</tr>");
        }
        if (total != null) {
            html.append("<tr class=\"total\">");
            for (int i = 0; i < headerKeys.length; i++) {
                html.append("<td").append(numeric[i] ? " class=\"num\"" : "").append(">").append(escape(total[i]))
                        .append("</td>");
            }
            html.append("</tr>");
        }
        html.append("</tbody></table>");
    }

    /** Para XHTML: solo las cinco entidades de XML (las de HTML, como {@code &aacute;}, no las entiende). */
    static String escape(@Nullable String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length());
        for (char ch : value.toCharArray()) {
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(ch);
            }
        }
        return out.toString();
    }
}
