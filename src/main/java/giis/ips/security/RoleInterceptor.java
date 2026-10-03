package giis.ips.security;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class RoleInterceptor implements HandlerInterceptor {

    private final ProfileSession profileSession;

    public RoleInterceptor(ProfileSession profileSession) {
        this.profileSession = profileSession;
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws ForbiddenException {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        RequiresRole requirement = method.getMethodAnnotation(RequiresRole.class);
        if (requirement == null) {
            requirement = method.getBeanType().getAnnotation(RequiresRole.class);
        }
        if (requirement == null) {
            return true;
        }
        Role role = profileSession.getCurrentUser().map(UserDto::role).orElse(null);
        if (role != null && Arrays.asList(requirement.value()).contains(role)) {
            return true;
        }
        throw new ForbiddenException("forbidden");
    }
}
