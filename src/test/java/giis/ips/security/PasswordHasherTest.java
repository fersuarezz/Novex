package giis.ips.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void laContrasenaCorrectaCoincideConSuHash() {
        String hash = hasher.hash("clave-segura-1");

        assertTrue(hasher.matches("clave-segura-1", hash));
    }

    @Test
    void otraContrasenaNoCoincide() {
        String hash = hasher.hash("clave-segura-1");

        assertFalse(hasher.matches("clave-segura-2", hash));
    }

    @Test
    void elHashNoContieneLaContrasenaYLlevaSalAleatoria() {
        String uno = hasher.hash("clave-segura-1");
        String otro = hasher.hash("clave-segura-1");

        assertFalse(uno.contains("clave-segura-1"));
        assertNotEquals(uno, otro);
        assertTrue(hasher.matches("clave-segura-1", otro));
    }

    @Test
    void unHashAusenteOMalFormadoNoCoincideConNada() {
        assertFalse(hasher.matches("clave", null));
        assertFalse(hasher.matches(null, hasher.hash("clave")));
        assertFalse(hasher.matches("clave", ""));
        assertFalse(hasher.matches("clave", "no-es-un-hash"));
        assertFalse(hasher.matches("clave", "abc$%%%$%%%"));
    }
}
