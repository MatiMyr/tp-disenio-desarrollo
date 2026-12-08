package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorCompetencias;

/** CU013. Solo traduce HTTP a llamadas a GestorCompetencias. */
@Tag(name = "Competencias (CU013)")
@RestController
@RequestMapping("/competencias")
public class CompetenciaController {

    private final GestorCompetencias gestorCompetencias;

    public CompetenciaController(GestorCompetencias gestorCompetencias) {
        this.gestorCompetencias = gestorCompetencias;
    }

    @GetMapping
    public List<CompetenciaDTO> buscar(@RequestParam(required = false) String nombre) {
        return gestorCompetencias.buscarCompetencias(nombre);
    }

    /** Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void alta(@RequestBody CompetenciaDetalleDTO datos) {
        List<String> errores = gestorCompetencias.altaCompetencia(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }
}
