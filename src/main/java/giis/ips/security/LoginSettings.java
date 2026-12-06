package giis.ips.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Qué modo de inicio de sesión está activo. Es de toda la aplicación, no de cada sesión. Al arrancar es el de la
 * propiedad {@code app.login.mode} ({@code APP_LOGIN_MODE}); si no está, {@link LoginMode#DROPDOWN}. Las herramientas
 * de desarrollo (si están activas) lo pueden cambiar mientras la aplicación está en marcha, y al reiniciar vuelve al
 * de la propiedad.
 */
@Component
public class LoginSettings {

    @Value("${app.login.mode:DROPDOWN}")
    private volatile LoginMode mode = LoginMode.DROPDOWN;

    public LoginMode getMode() {
        return mode;
    }

    public void setMode(LoginMode mode) {
        this.mode = mode;
    }

    public boolean isLoginRequired() {
        return mode == LoginMode.LOGIN;
    }
}
