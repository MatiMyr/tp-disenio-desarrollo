package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dto.PlantillaRespuestaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PlantillaRespuestaDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorPlantillasRespuesta;

/** CU024 (buscar opciones de respuesta) y CU029 (alta); CU021 las usa para precargar la grilla. */
@Tag(name = "Opciones de respuesta (CU024, CU029)")
@RestController
@RequestMapping("/plantillas")
public class PlantillaController {

    private final GestorPlantillasRespuesta gestorPlantillasRespuesta;

    public PlantillaController(GestorPlantillasRespuesta gestorPlantillasRespuesta) {
        this.gestorPlantillasRespuesta = gestorPlantillasRespuesta;
    }

    @GetMapping
    public List<PlantillaRespuestaDTO> buscarPlantillas(
            @RequestParam(required = false) String nombre) {
        return gestorPlantillasRespuesta.buscarPlantillas(nombre);
    }

    @GetMapping("/{id}")
    public PlantillaRespuestaDetalleDTO obtenerPlantilla(@PathVariable int id) {
        return gestorPlantillasRespuesta.obtenerPlantilla(id);
    }

    /** CU029. Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void altaPlantilla(@RequestBody PlantillaRespuestaDetalleDTO datos) {
        List<String> errores = gestorPlantillasRespuesta.altaPlantilla(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }
}
