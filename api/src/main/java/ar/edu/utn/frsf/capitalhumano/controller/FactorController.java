package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FactorAltaDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorFactores;

/** CU017. Solo traduce HTTP a llamadas a GestorFactores. */
@RestController
@RequestMapping("/factores")
public class FactorController {

    private final GestorFactores gestorFactores;

    public FactorController(GestorFactores gestorFactores) {
        this.gestorFactores = gestorFactores;
    }

    @GetMapping("/competencias")
    public List<CompetenciaDTO> obtenerCompetencias() {
        return gestorFactores.obtenerCompetencias();
    }

    @GetMapping("/competencias/{codigo}/ordenes-ocupados")
    public List<Integer> obtenerOrdenesOcupados(@PathVariable String codigo) {
        return gestorFactores.obtenerOrdenesOcupados(codigo);
    }

    /** Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void altaFactor(@RequestBody FactorAltaDTO datos) {
        List<String> errores = gestorFactores.altaFactor(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }
}
