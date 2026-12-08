package ar.edu.utn.frsf.capitalhumano.dto;

import java.util.List;

/**
 * Datos de alta de un puesto (CU009), con sus características: las
 * competencias requeridas y la ponderación deseada en cada una.
 */
public record PuestoDetalleDTO(String codigo, String nombre, String descripcion, String empresa,
                            List<CompetenciaRequeridaDTO> competencias) {

    public List<CompetenciaRequeridaDTO> competencias() {
        return competencias == null ? List.of() : competencias;
    }
}
