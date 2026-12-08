package ar.edu.utn.frsf.capitalhumano.dto;

/**
 * Competencia que pide un puesto y la ponderación mínima deseada (escala 0 a 10).
 * El nombre es solo para mostrar: al dar de alta el puesto se identifica por el código.
 *
 * @param codigoCompetencia  código de la competencia
 * @param nombreCompetencia  nombre de la competencia
 * @param ponderacionMinima  ponderación mínima deseada para el puesto
 */
public record CompetenciaRequeridaDTO(String codigoCompetencia, String nombreCompetencia,
                                      Double ponderacionMinima) {
}
