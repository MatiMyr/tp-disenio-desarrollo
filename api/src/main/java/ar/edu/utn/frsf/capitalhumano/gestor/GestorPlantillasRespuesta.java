package ar.edu.utn.frsf.capitalhumano.gestor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.dao.PlantillaRespuestaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.PlantillaRespuesta;
import ar.edu.utn.frsf.capitalhumano.dto.AltaPlantillaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.ItemPlantillaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PlantillaRespuestaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PlantillaRespuestaDTO;

/**
 * Opciones de respuesta (plantillas). CU024 las busca por nombre con criterio
 * "contiene" y CU029 las da de alta. CU021 las usa para precargar la grilla de
 * opciones de una pregunta. La modificación y la baja (CU030 y CU031) no entran
 * en esta etapa.
 */
@Service
public class GestorPlantillasRespuesta {

    private static final int LARGO_NOMBRE = 50;
    private static final int LARGO_DESCRIPCION = 200;
    private static final int LARGO_DESCRIPCION_ITEM = 50;
    private static final int MINIMO_ITEMS = 2;

    private final PlantillaRespuestaDAO plantillaRespuestaDAO;

    public GestorPlantillasRespuesta(PlantillaRespuestaDAO plantillaRespuestaDAO) {
        this.plantillaRespuestaDAO = plantillaRespuestaDAO;
    }

    /** CU024: búsqueda por nombre, criterio "contiene"; sin nombre devuelve todas. */
    public List<PlantillaRespuestaDTO> buscarPlantillas(String nombre) {
        return plantillaRespuestaDAO.buscarPorFiltro(nombre).stream()
                .map(p -> new PlantillaRespuestaDTO(p.getIdPlantilla(), p.getNombre(), p.getDescripcion()))
                .toList();
    }

    public PlantillaRespuestaDetalleDTO obtenerPlantilla(int idPlantilla) {
        PlantillaRespuesta plantilla = plantillaRespuestaDAO.buscarPorId(idPlantilla);
        if (plantilla == null) {
            throw new NoEncontradoException("No existe la plantilla de respuesta " + idPlantilla);
        }
        List<ItemPlantillaDTO> items = plantilla.obtenerItems().stream()
                .map(i -> new ItemPlantillaDTO(i.getOrdenVisualizacion(), i.getDescripcion()))
                .toList();
        return new PlantillaRespuestaDetalleDTO(plantilla.getIdPlantilla(), plantilla.getNombre(),
                plantilla.getDescripcion(), items);
    }

    /**
     * CU029: da de alta una opción de respuesta. Devuelve TODOS los errores
     * juntos; si la lista vuelve vacía, la opción quedó guardada. Los textos se
     * guardan en mayúsculas, como pide la consigna.
     */
    @Transactional
    public List<String> altaPlantilla(AltaPlantillaDTO datos) {
        List<String> errores = new ArrayList<>();
        List<ItemPlantillaDTO> items = datos.items() == null ? List.of() : datos.items();

        validarCampos(datos, errores);
        validarItems(items, errores);

        if (esTextoCargado(datos.nombre())
                && plantillaRespuestaDAO.existeNombre(datos.nombre().trim(), 0)) {
            errores.add("Ya existe una opción de respuesta con el nombre " + datos.nombre().trim());
        }
        if (!errores.isEmpty()) {
            return errores;
        }

        PlantillaRespuesta plantilla = new PlantillaRespuesta(
                datos.nombre().trim().toUpperCase(), datos.descripcion().trim().toUpperCase());
        items.stream()
                .sorted((a, b) -> Integer.compare(a.orden(), b.orden()))
                .forEach(i -> plantilla.agregarItem(i.orden(), i.descripcion().trim().toUpperCase()));
        plantillaRespuestaDAO.guardar(plantilla);
        return errores;
    }

    /** Obligatorios y longitud máxima de nombre y descripción. */
    private void validarCampos(AltaPlantillaDTO datos, List<String> errores) {
        List<String> faltantes = new ArrayList<>();
        if (!esTextoCargado(datos.nombre())) {
            faltantes.add("Nombre");
        }
        if (!esTextoCargado(datos.descripcion())) {
            faltantes.add("Descripción");
        }
        if (!faltantes.isEmpty()) {
            errores.add("Los siguientes campos son obligatorios: " + String.join(" · ", faltantes));
        }
        if (esTextoCargado(datos.nombre()) && datos.nombre().trim().length() > LARGO_NOMBRE) {
            errores.add("El nombre no puede superar los " + LARGO_NOMBRE + " caracteres");
        }
        if (esTextoCargado(datos.descripcion()) && datos.descripcion().trim().length() > LARGO_DESCRIPCION) {
            errores.add("La descripción no puede superar los " + LARGO_DESCRIPCION + " caracteres");
        }
    }

    /** Cantidad mínima, descripciones, repetidas y orden consecutivo desde 1. */
    private void validarItems(List<ItemPlantillaDTO> items, List<String> errores) {
        if (items.size() < MINIMO_ITEMS) {
            errores.add("Debe cargar al menos " + MINIMO_ITEMS + " opciones");
            return;
        }
        boolean hayVacia = false;
        boolean hayLarga = false;
        boolean hayRepetida = false;
        Set<String> descripciones = new HashSet<>();
        for (ItemPlantillaDTO item : items) {
            if (!esTextoCargado(item.descripcion())) {
                hayVacia = true;
                continue;
            }
            if (item.descripcion().trim().length() > LARGO_DESCRIPCION_ITEM) {
                hayLarga = true;
            }
            if (!descripciones.add(item.descripcion().trim().toUpperCase())) {
                hayRepetida = true;
            }
        }
        if (hayVacia) {
            errores.add("Todas las opciones deben tener descripción");
        }
        if (hayLarga) {
            errores.add("La descripción de una opción no puede superar los "
                    + LARGO_DESCRIPCION_ITEM + " caracteres");
        }
        if (hayRepetida) {
            errores.add("La descripción de una opción no puede repetirse");
        }
        List<Integer> ordenes = items.stream().map(ItemPlantillaDTO::orden).sorted().toList();
        for (int i = 0; i < ordenes.size(); i++) {
            if (ordenes.get(i) != i + 1) {
                errores.add("El orden de visualización debe ser consecutivo, empezando en 1");
                break;
            }
        }
    }

    private boolean esTextoCargado(String valor) {
        return valor != null && !valor.isBlank();
    }
}
