package giis.ips.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El modo con el que arranca la aplicación sale de la propiedad {@code app.login.mode}.
 */
class LoginSettingsTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(LoginSettings.class);

    @Test
    void sinPropiedadArrancaConElDesplegable() {
        runner.run(context -> {
            LoginSettings settings = context.getBean(LoginSettings.class);
            assertEquals(LoginMode.DROPDOWN, settings.getMode());
            assertFalse(settings.isLoginRequired());
        });
    }

    @Test
    void laPropiedadPuedeExigirElInicioDeSesion() {
        runner.withPropertyValues("app.login.mode=LOGIN").run(context -> {
            LoginSettings settings = context.getBean(LoginSettings.class);
            assertEquals(LoginMode.LOGIN, settings.getMode());
            assertTrue(settings.isLoginRequired());
        });
    }

    @Test
    void sePuedeCambiarEnMarchaSinTocarLaPropiedad() {
        runner.withPropertyValues("app.login.mode=LOGIN").run(context -> {
            LoginSettings settings = context.getBean(LoginSettings.class);
            settings.setMode(LoginMode.DROPDOWN);
            assertEquals(LoginMode.DROPDOWN, settings.getMode());
        });
    }
}
