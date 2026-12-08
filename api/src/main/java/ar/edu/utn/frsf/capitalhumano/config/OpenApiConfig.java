package ar.edu.utn.frsf.capitalhumano.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Configura la documentación Swagger/OpenAPI. La interfaz queda en
 * /api/swagger-ui.html y la especificación en /api/v3/api-docs.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiCapitalHumano() {
        return new OpenAPI().info(new Info()
                .title("Capit@l Humano - API")
                .version("1.0")
                .description("Gestión de evaluaciones de perfiles (TP Desarrollo de Software 2026). "
                        + "Los errores de validación se devuelven como {\"errores\": [...]}."));
    }
}
