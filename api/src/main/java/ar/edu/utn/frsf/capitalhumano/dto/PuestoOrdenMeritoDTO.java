package ar.edu.utn.frsf.capitalhumano.dto;

/**
 * Puesto de la grilla del orden de mérito (CU028, paso 4): además de los datos
 * del puesto muestra cuántos candidatos fueron evaluados para él y cuántas de
 * sus evaluaciones están completas (todos sus cuestionarios completos).
 */
public record PuestoOrdenMeritoDTO(String codigo, String nombre, String empresa, int candidatos,
                                   int evaluacionesCompletas) {
}
