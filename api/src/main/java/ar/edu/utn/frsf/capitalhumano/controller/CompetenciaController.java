package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaAltaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorCompetencias;

/** CU013. Solo traduce HTTP a llamadas a GestorCompetencias. */
@RestController
@RequestMapping("/competencias")
public class CompetenciaController {

    private final GestorCompetencias gestorCompetencias;

    public CompetenciaController(GestorCompetencias gestorCompetencias) {
        this.gestorCompetencias = gestorCompetencias;
    }

    @GetMapping
    public List<CompetenciaDTO> listar() {
        return gestorCompetencias.listarCompetencias();
    }

    /** Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void alta(@RequestBody CompetenciaAltaDTO datos) {
        List<String> errores = gestorCompetencias.altaCompetencia(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }
}
