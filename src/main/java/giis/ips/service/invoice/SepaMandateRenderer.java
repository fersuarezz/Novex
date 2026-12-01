package giis.ips.service.invoice;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import giis.ips.config.SepaCreditor;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.SepaMandate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.IllformedLocaleException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;


@Component
public class SepaMandateRenderer {

    private static final String TEMPLATE = "sepa/mandate.html";
    private static final Locale SPANISH = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String DEBTOR_BIC = "IPSBESMMXXX";
    private static final int BIC_LENGTH = 11;
    private static final int SPANISH_IBAN_LENGTH = 24;
    private static final int IBAN_GROUP = 4;
    private static final String SURCHARGE_CONCEPT = "Recargo por devolución";

    private final SepaCreditor creditor;
    private final String template;

    public SepaMandateRenderer(SepaCreditor creditor) {
        this.creditor = creditor;
        this.template = loadTemplate();
    }

    public byte[] render(SepaMandate mandate) {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(toHtml(mandate), null);
            builder.toStream(pdf);
            builder.run();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not render the SEPA mandate of receipt " + mandate.receipt().id(), e);
        }
        return pdf.toByteArray();
    }

    String toHtml(SepaMandate mandate) {
        ReceiptDto receipt = mandate.receipt();
        String iban = mandate.iban().replaceAll("\\s", "").toUpperCase(Locale.ROOT);

        Map<String, String> values = new LinkedHashMap<>();
        values.put("batchId", String.valueOf(mandate.batchId()));
        values.put("receiptId", String.valueOf(receipt.id()));
        values.put("valueDate", DATE_FORMAT.format(receipt.valueDate()));
        values.put("total", money(receipt.total()));
        values.put("mandateReference", String.format("IPS-CLI-%08d", receipt.clientId()));
        values.put("creditorIdentifier", creditor.identifier());
        values.put("creditorName", creditor.name());
        values.put("creditorAddress", creditor.address());
        values.put("creditorCity",
                String.join(" - ", creditor.postalCode(), creditor.city(), creditor.province()));
        values.put("creditorCountry", creditor.country());
        values.put("debtorName", mandate.debtorName());
        values.put("debtorCountry", country(iban));
        values.put("signingPlace", DATE_FORMAT.format(receipt.issueDate()));

        String html = template;
        for (Map.Entry<String, String> value : values.entrySet()) {
            html = html.replace("{{" + value.getKey() + "}}", escape(value.getValue()));
        }
        return html
                .replace("{{bicBoxes}}", boxes(DEBTOR_BIC, BIC_LENGTH, 0))
                .replace("{{ibanBoxes}}", boxes(iban, Math.max(iban.length(), SPANISH_IBAN_LENGTH), IBAN_GROUP))
                .replace("{{lines}}", lines(receipt));
    }

    private static String lines(ReceiptDto receipt) {
        Stream<String> lines = receipt.lines().stream().map(line -> line(line.concept(), line.amount()));
        if (receipt.surcharge() != null) {
            lines = Stream.concat(lines, Stream.of(line(SURCHARGE_CONCEPT, receipt.surcharge())));
        }
        return lines.collect(Collectors.joining("\n"));
    }

    private static String line(String concept, BigDecimal amount) {
        return "    <tr><td>" + escape(concept) + "</td><td class=\"amount\">" + escape(money(amount)) + "</td></tr>";
    }

    private static String boxes(String text, int length, int groupEvery) {
        StringBuilder html = new StringBuilder();
        for (int i = 0; i < length; i++) {
            if (groupEvery > 0 && i > 0 && i % groupEvery == 0) {
                html.append("<td class=\"gap\"></td>");
            }
            html.append("<td>").append(i < text.length() ? escape(String.valueOf(text.charAt(i))) : "").append("</td>");
        }
        return html.toString();
    }

    private static String country(String iban) {
        if (iban.length() < 2) {
            return "";
        }
        try {
            return new Locale.Builder().setRegion(iban.substring(0, 2)).build().getDisplayCountry(SPANISH);
        } catch (IllformedLocaleException e) {
            return "";
        }
    }

    private static String money(BigDecimal amount) {
        return String.format(SPANISH, "%,.2f €", amount);
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value, StandardCharsets.UTF_8.name());
    }

    private static String loadTemplate() {
        try (InputStream in = new ClassPathResource(TEMPLATE).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load the SEPA mandate template " + TEMPLATE, e);
        }
    }
}
