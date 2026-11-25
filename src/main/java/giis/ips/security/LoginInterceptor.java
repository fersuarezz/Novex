package giis.ips.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Con el inicio de sesión exigido, nadie usa la aplicación sin haber entrado: las páginas llevan a {@code /login} y
 * la API responde 401. Las rutas públicas (inicio de sesión, registro, herramientas de desarrollo y recursos) se
 * dejan fuera al registrar el interceptor.
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private final ProfileSession profileSession;
    private final LoginSettings loginSettings;

    public LoginInterceptor(ProfileSession profileSession, LoginSettings loginSettings) {
        this.profileSession = profileSession;
        this.loginSettings = loginSettings;
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                             @NonNull Object handler) throws IOException {
        if (!loginSettings.isLoginRequired() || profileSession.isAuthenticated()) {
            return true;
        }
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        } else {
            response.sendRedirect(request.getContextPath() + "/login");
        }
        return false;
    }
}
