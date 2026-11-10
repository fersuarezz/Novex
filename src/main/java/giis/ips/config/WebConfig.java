package giis.ips.config;

import giis.ips.security.RoleInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.WebContentInterceptor;

@Configuration
@EnableSpringDataWebSupport // Permite recibir un Pageable en los controladores
public class WebConfig implements WebMvcConfigurer {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;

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

    @Bean
    PageableHandlerMethodArgumentResolverCustomizer pageableCustomizer() {
        return resolver -> {
            resolver.setOneIndexedParameters(true); // En la URL la primera página es page=1 (internamente sigue siendo 0)
            resolver.setMaxPageSize(MAX_PAGE_SIZE); // Aunque pidan ?size=10000, como mucho MAX_PAGE_SIZE
            resolver.setFallbackPageable(PageRequest.of(0, DEFAULT_PAGE_SIZE)); // Sin parámetros: 1ª página
        };
    }
}
