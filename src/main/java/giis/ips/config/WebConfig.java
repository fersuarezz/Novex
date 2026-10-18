package giis.ips.config;

import giis.ips.security.RoleInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.WebContentInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final RoleInterceptor roleInterceptor;

    public WebConfig(RoleInterceptor roleInterceptor) {
        this.roleInterceptor = roleInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(roleInterceptor);

        // No cachear páginas para evitar problemas de actualización
        WebContentInterceptor noCache = new WebContentInterceptor();
        noCache.addCacheMapping(CacheControl.noStore(), "/**");
        registry.addInterceptor(noCache).excludePathPatterns("/resources/**"); // Excluir recursos
    }
}
