package ar.edu.utn.frsf.capitalhumano.dto;

/** Estadística que muestra CU006 al terminar la importación (paso 4). */
public record EstadisticaImportacionDTO(int candidatosCreados, int candidatosActualizados,
                                      int candidatosEliminados) {
}
