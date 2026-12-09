package ar.edu.utn.frsf.capitalhumano.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra el control de sesion; /auth y la documentacion quedan abiertos. */
@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final InterceptorSesion interceptorSesion;

    public ConfiguracionWeb(InterceptorSesion interceptorSesion) {
        this.interceptorSesion = interceptorSesion;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptorSesion)
                .addPathPatterns("/**")
                .excludePathPatterns("/auth/**", "/swagger-ui/**", "/swagger-ui.html",
                        "/v3/api-docs/**", "/error");
    }
}
