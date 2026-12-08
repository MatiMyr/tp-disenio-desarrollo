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
import ar.edu.utn.frsf.capitalhumano.dto.FactorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorFactores;

/** CU017. Solo traduce HTTP a llamadas a GestorFactores. */
@Tag(name = "Factores (CU017)")
@RestController
@RequestMapping("/factores")
public class FactorController {

    private final GestorFactores gestorFactores;

    public FactorController(GestorFactores gestorFactores) {
        this.gestorFactores = gestorFactores;
    }

    @GetMapping
    public List<FactorDTO> buscarFactores(@RequestParam(required = false) String competencia,
            @RequestParam(required = false) String nombre) {
        return gestorFactores.buscarFactores(competencia, nombre);
    }

    @GetMapping("/competencias/{codigo}/ordenes-ocupados")
    public List<Integer> obtenerOrdenesOcupados(@PathVariable String codigo) {
        return gestorFactores.obtenerOrdenesOcupados(codigo);
    }

    /** Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void altaFactor(@RequestBody FactorDetalleDTO datos) {
        List<String> errores = gestorFactores.altaFactor(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }
}
