package giis.ips.service.invoice;

import giis.ips.config.SepaCreditor;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.SepaMandate;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SepaMandateRendererMutationTest {

    private static final SepaCreditor ACREEDOR = new SepaCreditor("ES00000A00000000", "Club Deportivo IPS",
            "Calle Valdes Salas, 11", "33007", "Oviedo", "Asturias", "Spain");
    private static final Pattern CASILLAS = Pattern.compile("<table class=\"boxes\"><tr>(.*?)</tr></table>");
    private static final Pattern PAIS = Pattern.compile("Country of the debtor</span></div>\\s*<div class=\"line\">([^<]*)</div>");

    private final SepaMandateRenderer renderer = new SepaMandateRenderer(ACREEDOR);

    @Test
    void lasCasillasDelIbanSeAgrupanDeCuatroYSeRellenanHastaVeinticuatro() {
        // 24 posiciones: grupos de 4 sin hueco al principio ni al final
        assertEquals(casillas("ES9121000418450200051332", 24), ibanCasillas("ES91 2100 0418 4502 0005 1332"));
        // 22 posiciones: se rellena con dos casillas vacías hasta las 24
        assertEquals(casillas("GB29NWBK60161331926819", 24), ibanCasillas("gb29 nwbk 6016 1331 9268 19"));
        assertTrue(ibanCasillas("GB29NWBK60161331926819").endsWith("<td>9</td><td></td><td></td>"));
        // Más largo que 24: se usan todas sus posiciones, sin casillas de más
        String largo = "MT84MALT011000012345MTLCAST001S";
        assertEquals(casillas(largo, 31), ibanCasillas(largo));
        assertTrue(ibanCasillas(largo).endsWith("<td>S</td>"));
    }

    @Test
    void elPaisDelDeudorSaleDeLasDosPrimerasLetrasDelIban() {
        assertEquals("España", pais("ES9121000418450200051332"));
        // Justo dos caracteres: ya hay país
        assertEquals("España", pais("ES"));
        // Con menos de dos no hay país y no falla
        assertEquals("", pais("E"));
        // Una región mal formada se deja en blanco
        assertEquals("", pais("12AB"));
    }

    private String pais(String iban) {
        Matcher m = PAIS.matcher(renderer.toHtml(mandato(iban)));
        assertTrue(m.find(), "No se encuentra el país del deudor");
        return m.group(1);
    }

    private String ibanCasillas(String iban) {
        Matcher m = CASILLAS.matcher(renderer.toHtml(mandato(iban)));
        assertTrue(m.find() && m.find(), "No se encuentran las casillas del IBAN");
        return m.group(1);
    }

    private static String casillas(String texto, int longitud) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < longitud; i++) {
            if (i > 0 && i % 4 == 0)
                sb.append("<td class=\"gap\"></td>");
            sb.append("<td>").append(i < texto.length() ? String.valueOf(texto.charAt(i)) : "").append("</td>");
        }
        return sb.toString();
    }

    private static SepaMandate mandato(String iban) {
        ReceiptDto recibo = new ReceiptDto(7L, 4L, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1), 3L,
                ReceiptStatus.GENERATED, null, null, 0, null, List.of());
        return new SepaMandate(3L, recibo, "Carla Soto Mora", iban);
    }
}
