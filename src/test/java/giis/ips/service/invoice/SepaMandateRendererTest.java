package giis.ips.service.invoice;

import giis.ips.config.SepaCreditor;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.SepaMandate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SepaMandateRendererTest {

    private static final SepaCreditor ACREEDOR = new SepaCreditor("ES00000A00000000", "Club Deportivo IPS",
            "Calle Valdes Salas, 11", "33007", "Oviedo", "Asturias", "Spain");

    private final SepaMandateRenderer renderer = new SepaMandateRenderer(ACREEDOR);

    @Test
    void renderGeneraUnPdfDeUnaPaginaConLosDatosDelLoteDelReciboYDelDeudor() throws IOException {
        String texto;
        try (PDDocument pdf = Loader.loadPDF(renderer.render(orden("Carla Soto Mora", "Natacion - octubre 2026")))) {
            assertEquals(1, pdf.getNumberOfPages());
            texto = new PDFTextStripper().getText(pdf);
        }

        assertTrue(texto.contains("Orden de domiciliación de adeudo directo SEPA"));
        assertTrue(texto.contains("Club Deportivo IPS"));
        assertTrue(texto.contains("ES00000A00000000"));
        assertTrue(texto.contains("33007 - Oviedo - Asturias"));
        assertTrue(texto.contains("Carla Soto Mora"));
        assertTrue(texto.contains("IPS-CLI-00000004"));
        assertTrue(texto.contains("Cuota retroactiva: Padel - septiembre 2026"));
        assertTrue(texto.contains("Natacion - octubre 2026"));
        assertTrue(texto.contains("1.030,00 €"));
        assertTrue(texto.contains("01/10/2026"));
    }

    @Test
    void toHtmlRellenaLaPlantilla() {
        String html = renderer.toHtml(orden("Carla Soto Mora", "Natacion - octubre 2026"));

        assertFalse(html.contains("{{"), "Quedan claves sin sustituir");
        assertTrue(html.contains("<span class=\"value\">3</span>"), "Numero de lote");
        assertTrue(html.contains("<span class=\"value\">7</span>"), "Numero de recibo");
        assertTrue(html.contains("<td>E</td><td>S</td><td>9</td><td>1</td><td class=\"gap\"></td><td>2</td>"),
                "IBAN en casillas, sin espacios y en grupos de 4");
        assertTrue(html.contains("España"), "Pais del deudor sacado del IBAN");
        assertTrue(html.contains("<td>I</td><td>P</td><td>S</td><td>B</td><td>E</td><td>S</td><td>M</td><td>M</td>"
                + "<td>X</td><td>X</td><td>X</td>"), "BIC del deudor");
        assertTrue(html.contains("<span class=\"check\">X</span>Pago único"), "Pago unico marcado");
        assertTrue(html.contains("<span class=\"check\"></span>Pago recurrente"), "Pago recurrente sin marcar");
    }

    @Test
    void toHtmlDeUnaReemisionIncluyeElRecargoEnElDesgloseYEnElTotal() {
        ReceiptDto devuelto = orden("Carla Soto Mora", "Natacion - octubre 2026").receipt();
        ReceiptDto reemision = new ReceiptDto(9L, devuelto.clientId(), LocalDate.of(2026, 11, 17),
                devuelto.valueDate(), null, ReceiptStatus.GENERATED, null, devuelto.id(), 1,
                new BigDecimal("51.50"), devuelto.lines());

        String html = renderer.toHtml(new SepaMandate(4L, reemision, "Carla Soto Mora", "ES9121000418450200051332"));

        assertTrue(html.contains("<tr><td>Recargo por devolución</td><td class=\"amount\">51,50 €</td></tr>"));
        assertTrue(html.contains("<tr><td>Total</td><td class=\"amount\">1.081,50 €</td></tr>"));
        assertTrue(html.contains("01/10/2026"), "Misma fecha de valor que el devuelto");
    }

    @Test
    void toHtmlSinRecargoNoLoIncluye() {
        assertFalse(renderer.toHtml(orden("Carla Soto Mora", "Natacion - octubre 2026")).contains("Recargo"));
    }

    @Test
    void toHtmlEscapaLosDatos() {
        String html = renderer.toHtml(orden("Ana <b>& Co</b>", "Curso <script>"));

        assertTrue(html.contains("Ana &lt;b&gt;&amp; Co&lt;/b&gt;"));
        assertTrue(html.contains("Curso &lt;script&gt;"));
        assertFalse(html.contains("<script>"));
    }

    private static SepaMandate orden(String deudor, String concepto) {
        Set<DayOfWeek> dias = Set.of(DayOfWeek.MONDAY);
        List<InvoiceDto> lineas = List.of(
                new InvoiceDto(1L, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1), YearMonth.of(2026, 9),
                        "Cuota retroactiva: Padel - septiembre 2026", new BigDecimal("30.00"), dias, 4L, 2L, 7L, null),
                new InvoiceDto(2L, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1), YearMonth.of(2026, 10),
                        concepto, new BigDecimal("1000.00"), dias, 4L, 1L, 7L, null));
        ReceiptDto recibo = new ReceiptDto(7L, 4L, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1), 3L,
                ReceiptStatus.GENERATED, null, null, 0, null, lineas);
        return new SepaMandate(3L, recibo, deudor, "ES91 2100 0418 4502 0005 1332");
    }
}
