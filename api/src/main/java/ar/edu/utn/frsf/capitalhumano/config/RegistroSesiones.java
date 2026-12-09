package ar.edu.utn.frsf.capitalhumano.config;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Sesiones abiertas en memoria. Cada ingreso exitoso (CU001) genera un token
 * aleatorio que el frontend manda en el header Authorization: Bearer. Una
 * sesion es de un consultor o de un candidato para un cuestionario puntual.
 */
@Component
public class RegistroSesiones {

    /** Sesion abierta: o es de consultor (nombreUsuario) o de candidato (idCuestionario). */
    public record Sesion(String nombreUsuario, Integer idCuestionario) {
        public boolean esConsultor() {
            return nombreUsuario != null;
        }
    }

    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();
    private final SecureRandom azar = new SecureRandom();

    public String abrirSesionConsultor(String nombreUsuario) {
        return registrar(new Sesion(nombreUsuario, null));
    }

    public String abrirSesionCandidato(int idCuestionario) {
        return registrar(new Sesion(null, idCuestionario));
    }

    public Optional<Sesion> buscar(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sesiones.get(token.trim()));
    }

    public void cerrar(String token) {
        if (token != null) {
            sesiones.remove(token.trim());
        }
    }

    private String registrar(Sesion sesion) {
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesiones.put(token, sesion);
        return token;
    }
}
