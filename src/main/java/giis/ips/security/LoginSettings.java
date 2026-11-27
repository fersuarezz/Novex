package giis.ips.security;

import org.springframework.stereotype.Component;

/**
 * Qué modo de inicio de sesión está activo. Es de toda la aplicación, no de cada sesión, y se cambia desde las
 * herramientas de desarrollo; vuelve a {@link LoginMode#DROPDOWN} al reiniciar.
 */
@Component
public class LoginSettings {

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
