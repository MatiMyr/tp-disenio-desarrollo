package ar.edu.utn.frsf.capitalhumano.dto;

import java.util.List;

/** Datos de entrada de CU029: nombre, descripción y lista de opciones (orden, descripción). */
public record AltaPlantillaDTO(String nombre, String descripcion, List<ItemPlantillaDTO> items) {
}
