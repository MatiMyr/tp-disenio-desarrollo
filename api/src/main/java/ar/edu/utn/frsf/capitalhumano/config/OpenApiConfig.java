package ar.edu.utn.frsf.capitalhumano.config;

import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Configura la documentación Swagger/OpenAPI. La interfaz queda en
 * /api/swagger-ui.html y la especificación en /api/v3/api-docs.
 *
 * Todos los endpoints piden el token de sesión (Authorization: Bearer) salvo
 * el ingreso de CU001. En Swagger se usa así: POST /auth/consultor con
 * {"usuario":"admin","contrasena":"admin"}, se copia el token de la respuesta
 * y se pega en el botón "Authorize".
 */
@Configuration
public class OpenApiConfig {

    static final String ESQUEMA_SESION = "sesion";

    /** Endpoints que se usan sin token (son los que lo entregan). */
    private static final List<String> RUTAS_SIN_TOKEN = List.of("/auth/consultor", "/auth/candidato");

    @Bean
    public OpenAPI apiCapitalHumano() {
        return new OpenAPI()
                .info(new Info()
                        .title("Capit@l Humano - API")
                        .version("1.0")
                        .description("Gestión de evaluaciones de perfiles (TP Desarrollo de Software 2026). "
                                + "Los errores de validación se devuelven como {\"errores\": [...]}. "
                                + "Para probar: POST /auth/consultor, copiar el token y pegarlo en Authorize."))
                .components(new Components().addSecuritySchemes(ESQUEMA_SESION, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .description("Token que devuelve POST /auth/consultor (o /auth/candidato). "
                                + "Sin token o con uno vencido la API responde 401.")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_SESION));
    }

    /** El ingreso de CU001 no pide token: se le quita el requisito en la documentación. */
    @Bean
    public OpenApiCustomizer ingresoSinToken() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            RUTAS_SIN_TOKEN.forEach(ruta -> {
                PathItem item = openApi.getPaths().get(ruta);
                if (item != null) {
                    item.readOperations().forEach(operacion -> operacion.setSecurity(List.of()));
                }
            });
        };
    }
}
