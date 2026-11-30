package giis.ips.service.client;

import giis.ips.domain.model.client.ClientDataReport;
import giis.ips.domain.model.client.ClientProfileDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileReportRendererTest {

    private static final Locale ES = Locale.forLanguageTag("es");

    private final ProfileReportRenderer renderer = new ProfileReportRenderer(messages(),
            Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC), 6);

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }

    private static ClientDataReport profile(String name, boolean communications) {
        return new ClientDataReport(new ClientProfileDto(7, "12345678Z", name, "Pérez", "ana@example.com", LocalDate.of(1990, 5, 1),
                "ES1121000418450200051336", communications), List.of(), List.of(), List.of(), List.of());
    }

    @Test
    void elInformeIncluyeLosDatosYSuUso() {
        String html = renderer.toHtml(profile("Ana", true), ES);

        assertTrue(html.contains("Ana") && html.contains("12345678Z") && html.contains("ES1121000418450200051336"));
        assertTrue(html.contains("01/05/1990") && html.contains("25/11/2026"));
        assertTrue(html.contains("Cómo usamos tus datos") && html.contains("No hay datos"));
        assertTrue(html.contains("Aceptado"));
    }

    @Test
    void sinConsentimientoLoDiceYSeEscapaElHtml() {
        String html = renderer.toHtml(profile("<b>Ana</b>", false), ES);

        assertTrue(html.contains("No aceptado"));
        assertFalse(html.contains("<b>Ana</b>"));
    }

    @Test
    void generaUnPdfValido() {
        byte[] pdf = renderer.render(profile("Ana", false), ES);

        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }
}
