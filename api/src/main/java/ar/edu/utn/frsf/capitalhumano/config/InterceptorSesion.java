package ar.edu.utn.frsf.capitalhumano.config;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import ar.edu.utn.frsf.capitalhumano.config.RegistroSesiones.Sesion;

/**
 * Controla la sesion de cada pedido (menos /auth y la documentacion):
 * - /cuestionarios/{id}/** solo lo abre el candidato cuya sesion es de ese cuestionario;
 * - todo lo demas es del consultor autenticado.
 * Si no corresponde responde 401 (sin sesion) o 403 (sesion de otro tipo o de otro cuestionario).
 */
@Component
public class InterceptorSesion implements HandlerInterceptor {

    public static final String ATRIBUTO_CONSULTOR = "capitalhumano.consultor";

    private static final Pattern RUTA_CUESTIONARIO = Pattern.compile("^/cuestionarios/(\\d+)(/.*)?$");

    private final RegistroSesiones registro;

    public InterceptorSesion(RegistroSesiones registro) {
        this.registro = registro;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String token = extraerToken(request.getHeader("Authorization"));
        Sesion sesion = registro.buscar(token).orElse(null);
        if (sesion == null) {
            rechazar(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Debe iniciar sesión para realizar esta operación");
            return false;
        }

        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        Matcher cuestionario = RUTA_CUESTIONARIO.matcher(ruta);
        if (cuestionario.matches()) {
            int idPedido = Integer.parseInt(cuestionario.group(1));
            if (sesion.esConsultor() || sesion.idCuestionario() != idPedido) {
                rechazar(response, HttpServletResponse.SC_FORBIDDEN,
                        "No tiene acceso a este cuestionario");
                return false;
            }
            return true;
        }
        if (!sesion.esConsultor()) {
            rechazar(response, HttpServletResponse.SC_FORBIDDEN,
                    "No tiene permiso para realizar esta operación");
            return false;
        }
        request.setAttribute(ATRIBUTO_CONSULTOR, sesion.nombreUsuario());
        return true;
    }

    static String extraerToken(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return authorization.substring(7).trim();
    }

    private void rechazar(HttpServletResponse response, int estado, String mensaje) throws Exception {
        response.setStatus(estado);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"errores\":[\"" + mensaje + "\"]}");
    }
}
