package ar.edu.utn.frsf.capitalhumano.dto;

/**
 * Competencia que pide un puesto y la ponderación mínima deseada (escala 0 a 10).
 *
 * @param codigoCompetencia  código de la competencia
 * @param ponderacionMinima  ponderación mínima deseada para el puesto
 */
public record CompetenciaRequeridaDTO(String codigoCompetencia, Double ponderacionMinima) {
}
