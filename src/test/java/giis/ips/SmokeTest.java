package giis.ips;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/**
 * Test minimo para comprobar que el proyecto compila y que JUnit se ejecuta con Maven.
 * No depende de la base de datos ni de arrancar Spring.
 */
class SmokeTest {

    @Test
    void junitFunciona() {
        assertEquals(2, 1 + 1);
    }

    @Test
    void laClasePrincipalExiste() {
        assertNotNull(Application.class);
    }
}