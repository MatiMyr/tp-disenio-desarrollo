package ar.edu.utn.frsf.capitalhumano.dto;

/**
 * Datos de alta de una competencia (CU013).
 *
 * @param codigo      código único de la competencia
 * @param nombre      nombre único de la competencia
 * @param descripcion descripción de la competencia
 * @param tipo        TECNICA o ACTITUDINAL; si no viene se toma TECNICA
 */
public record CompetenciaAltaDTO(String codigo, String nombre, String descripcion, String tipo) {
}
