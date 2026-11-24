package giis.ips;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MessagesTest {

    @ParameterizedTest
    @ValueSource(strings = { "messages_en.properties" })
    void todasLasClavesEstanTraducidas(String fichero) throws IOException {
        Set<String> base = keys("messages.properties");
        Set<String> idioma = keys(fichero);

        Set<String> faltan = new TreeSet<>(base);
        faltan.removeAll(idioma);
        Set<String> sobran = new TreeSet<>(idioma);
        sobran.removeAll(base);

        assertTrue(faltan.isEmpty(), "Faltan en " + fichero + ": " + faltan);
        assertTrue(sobran.isEmpty(), "Sobran en " + fichero + " (no estan en messages.properties): " + sobran);
    }

    @ParameterizedTest
    @ValueSource(strings = { "messages.properties", "messages_en.properties" })
    void losFicherosExisten(String fichero) throws IOException {
        assertNotNull(keys(fichero)); // keys() lanza IOException si el fichero no existe
    }

    @ParameterizedTest
    @ValueSource(strings = { "es", "en" })
    void elPlazoDeConservacionSeMuestraComoArgumento(String idioma) {
        org.springframework.context.support.ResourceBundleMessageSource messages =
                new org.springframework.context.support.ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        java.util.Locale locale = java.util.Locale.forLanguageTag(idioma);

        for (String key : new String[] { "account.terms.s7.p2", "account.delete.help" }) {
            String text = messages.getMessage(key, new Object[] { 9 }, locale);
            assertTrue(text.contains("9 "), key + " no muestra el plazo: " + text);
            assertTrue(!text.contains("{0}") && !text.contains("6 "), key + " tiene el plazo sin sustituir: " + text);
        }
        // Todos los textos de los términos pasan por MessageFormat: un apóstrofo sin duplicar desaparecería
        String text = messages.getMessage("account.terms.s5.p2", new Object[] { 9 }, locale);
        assertTrue(!text.contains("''"), text);
        if (idioma.equals("en")) {
            assertTrue(text.contains("club's"), text);
        }
    }

    private static Set<String> keys(String fichero) throws IOException {
        try (InputStream in = MessagesTest.class.getClassLoader().getResourceAsStream(fichero)) {
            if (in == null)
                throw new IOException("No se encuentra " + fichero + " en src/main/resources");
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return new TreeSet<>(p.stringPropertyNames());
        }
    }
}
