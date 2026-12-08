package ar.edu.utn.frsf.capitalhumano.dto;

/** Datos del alta de factor (CU017). El nro de orden es nulo si no se eligio. */
public record FactorDetalleDTO(String codigo, String nombre, String descripcion,
        String codigoCompetencia, Integer nroOrden) {
}
