package ar.edu.utn.frsf.capitalhumano.dto;

/** Estadística que muestra CU006 al terminar la importación (paso 4). */
public record ResultadoImportacionDTO(int candidatosCreados, int candidatosActualizados,
                                      int candidatosEliminados) {
}
