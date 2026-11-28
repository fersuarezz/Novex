package giis.ips.service.client;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import giis.ips.domain.model.client.ClientDataReport;
import giis.ips.domain.model.client.ClientProfileDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * El PDF que el socio se descarga desde "Mi perfil": todos sus datos personales, cómo se obtuvieron y para qué se usan.
 * Es XHTML para openhtmltopdf, igual que la orden SEPA.
 */
@Component
public class ProfileReportRenderer {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final List<String> USAGE_ROWS = List.of("identity", "birth", "iban", "activity", "marketing");

    private final MessageSource messages;
    private final Clock clock;
    private final int invoiceRetentionYears;

    public ProfileReportRenderer(MessageSource messages, Clock clock,
                                 @Value("${retention.invoices-years}") int invoiceRetentionYears) {
        this.messages = messages;
        this.clock = clock;
        this.invoiceRetentionYears = invoiceRetentionYears;
    }

    public byte[] render(ClientDataReport report, Locale locale) {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(toHtml(report, locale), null);
            builder.toStream(pdf);
            builder.run();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not render the data report of client " + report.profile().id(), e);
        }
        return pdf.toByteArray();
    }

    String toHtml(ClientDataReport report, Locale locale) {
        ClientProfileDto profile = report.profile();
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"").append(locale.getLanguage()).append("\"><head><meta charset=\"utf-8\"/>")
                .append("<title>").append(text("account.report.title", locale)).append("</title><style>")
                .append("@page { size: A4; margin: 16mm 16mm 18mm; }")
                .append("body { font-family: Arial, Helvetica, sans-serif; font-size: 9.5pt; color: #1f2937; margin: 0; }")
                .append(".header { background: #1e3a8a; color: #fff; padding: 7mm 8mm; margin-bottom: 6mm; }")
                .append(".header h1 { margin: 0 0 1.5mm; font-size: 20pt; }")
                .append(".header p { margin: 0; font-size: 9.5pt; color: #dbeafe; }")
                .append("h2 { font-size: 12.5pt; color: #1e3a8a; border-bottom: 2px solid #1e3a8a; padding-bottom: 1mm; margin: 6mm 0 3mm; }")
                .append("h3 { font-size: 10.5pt; color: #1e3a8a; margin: 4mm 0 1.5mm; }")
                .append("table { width: 100%; border-collapse: collapse; }")
                .append("th { background: #e0e7ff; color: #1e3a8a; text-align: left; font-size: 9pt; }")
                .append("th, td { padding: 1.8mm 2.2mm; border: 1px solid #c7d2fe; vertical-align: top; }")
                .append("td.value { font-weight: bold; }")
                .append(".none { color: #6b7280; font-style: italic; }")
                .append(".rights { font-size: 9.5pt; line-height: 1.4; }")
                .append("</style></head><body>");

        html.append("<div class=\"header\"><h1>").append(text("account.report.title", locale)).append("</h1><p>")
                .append(escape(profile.name() + " " + profile.surname())).append(" · ")
                .append(text("account.report.generated", locale)).append(' ')
                .append(DATE_FORMAT.format(LocalDate.now(clock))).append("</p></div>");

        html.append("<h2>").append(text("account.usage.title", locale)).append("</h2><table><tr>");
        for (String column : List.of("data", "value", "origin", "purpose")) {
            html.append("<th>").append(text("account.usage.col." + column, locale)).append("</th>");
        }
        html.append("</tr>");
        for (String key : USAGE_ROWS) {
            html.append("<tr><td>").append(text("account.usage." + key + ".data", locale)).append("</td><td class=\"value\">")
                    .append(escape(usageValue(key, report, locale))).append("</td><td>")
                    .append(text("account.usage." + key + ".origin", locale)).append("</td><td>")
                    .append(text("account.usage." + key + ".purpose", locale)).append("</td></tr>");
        }
        html.append("</table>");

        html.append("<h2>").append(text("account.report.activity", locale)).append("</h2>");
        bookings(html, report, locale);
        courses(html, report, locale);
        passes(html, report, locale);
        receipts(html, report, locale);

        html.append("<h2>").append(text("account.report.rights", locale)).append("</h2><p class=\"rights\">")
                .append(escape(messages.getMessage("account.report.rights.text",
                        new Object[] {invoiceRetentionYears}, locale)))
                .append("</p></body></html>");
        return html.toString();
    }

    private String usageValue(String key, ClientDataReport report, Locale locale) {
        ClientProfileDto profile = report.profile();
        return switch (key) {
            case "identity" -> String.join(" · ", profile.name() + " " + profile.surname(), profile.nif(),
                    profile.email());
            case "birth" -> profile.birthDate() == null ? "" : DATE_FORMAT.format(profile.birthDate());
            case "iban" -> profile.iban();
            case "activity" -> messages.getMessage("account.usage.activity.value", new Object[] {
                    report.bookings().size(), report.courses().size(), report.passes().size(),
                    report.receipts().size()}, locale);
            default -> messages.getMessage(profile.acceptsCommunications() ? "account.usage.marketing.on"
                    : "account.usage.marketing.off", null, locale);
        };
    }

    private void bookings(StringBuilder html, ClientDataReport report, Locale locale) {
        table(html, "account.report.bookings", List.of("account.report.col.facility", "account.report.col.date",
                "account.report.col.hours", "account.report.col.status"), report.bookings().stream()
                .map(b -> List.of(b.facilityName(), DATE_TIME_FORMAT.format(b.start()), String.valueOf(b.hours()),
                        b.status().name())).toList(), locale);
    }

    private void courses(StringBuilder html, ClientDataReport report, Locale locale) {
        table(html, "account.report.courses", List.of("account.report.col.course", "account.report.col.facility",
                "account.report.col.period", "account.report.col.status"), report.courses().stream()
                .map(c -> List.of(c.course().name(), c.course().facilityName(),
                        DATE_FORMAT.format(c.course().schedule().startDate()) + " – "
                                + DATE_FORMAT.format(c.course().schedule().endDate()),
                        c.status().name())).toList(), locale);
    }

    private void passes(StringBuilder html, ClientDataReport report, Locale locale) {
        table(html, "account.report.passes", List.of("account.report.col.type", "account.report.col.bought",
                "account.report.col.uses"), report.passes().stream()
                .map(p -> List.of(p.facilityType(), DATE_TIME_FORMAT.format(p.boughtAt()),
                        String.valueOf(p.remainingUses()))).toList(), locale);
    }

    private void receipts(StringBuilder html, ClientDataReport report, Locale locale) {
        table(html, "account.report.receipts", List.of("account.report.col.number", "account.report.col.issued",
                "account.report.col.total", "account.report.col.status"), report.receipts().stream()
                .map(r -> List.of(String.valueOf(r.id()), DATE_FORMAT.format(r.issueDate()),
                        String.format(locale, "%,.2f €", r.total()), r.status().name())).toList(), locale);
    }

    private void table(StringBuilder html, String titleKey, List<String> columns, List<List<String>> rows,
                       Locale locale) {
        html.append("<h3>").append(text(titleKey, locale)).append("</h3>");
        if (rows.isEmpty()) {
            html.append("<p class=\"none\">").append(text("account.report.none", locale)).append("</p>");
            return;
        }
        html.append("<table><tr>");
        columns.forEach(column -> html.append("<th>").append(text(column, locale)).append("</th>"));
        html.append("</tr>");
        for (List<String> row : rows) {
            html.append("<tr>");
            row.forEach(cell -> html.append("<td>").append(escape(cell)).append("</td>"));
            html.append("</tr>");
        }
        html.append("</table>");
    }

    private String text(String key, Locale locale) {
        return escape(messages.getMessage(key, null, locale));
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value, StandardCharsets.UTF_8.name());
    }
}
