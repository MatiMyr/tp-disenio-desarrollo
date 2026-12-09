package ar.edu.utn.frsf.capitalhumano.dto;

/** Respuesta del ingreso del candidato: el cuestionario con el que sigue CU026 y su token de sesion. */
public record CuestionarioAsignadoDTO(int idCuestionario, String token) {
}
