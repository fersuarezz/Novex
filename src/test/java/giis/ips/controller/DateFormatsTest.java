package giis.ips.controller;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DateFormatsTest {

    private static final Locale ES = Locale.forLanguageTag("es");

    @Test
    void dateFormateaLaFechaEnElIdiomaDelUsuario() {
        assertEquals("12 oct 2026", DateFormats.date(LocalDate.of(2026, 10, 12), ES));
        assertEquals("12 Oct 2026", DateFormats.date(LocalDate.of(2026, 10, 12), Locale.ENGLISH));
    }

    @Test
    void dateNoPoneCeroDelanteDelDia() {
        assertEquals("5 nov 2026", DateFormats.date(LocalDate.of(2026, 11, 5), ES));
    }

    @Test
    void localizeSoloFormateaLasFechas() {
        Object[] args = {LocalDate.of(2026, 11, 5), LocalTime.of(17, 0), 40, "Pilates"};

        assertArrayEquals(new Object[]{"5 nov 2026", LocalTime.of(17, 0), 40, "Pilates"}, DateFormats.localize(args, ES));
    }

    @Test
    void localizeSinArgumentosDevuelveNulo() {
        assertNull(DateFormats.localize(null, ES));
    }
}
