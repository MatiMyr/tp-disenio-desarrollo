package ar.edu.utn.frsf.capitalhumano.dto;

/** Respuesta del ingreso del consultor: el token de sesion y su nombre de usuario. */
public record ConsultorAutenticadoDTO(String nombreUsuario, String token) {
}
