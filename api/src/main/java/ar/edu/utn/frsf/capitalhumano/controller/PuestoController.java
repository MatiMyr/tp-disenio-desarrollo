package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoAltaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorPuestos;

/** Búsqueda de puestos (paso 7 de CU025) y alta de puestos (CU009). */
@RestController
@RequestMapping("/puestos")
public class PuestoController {

    private final GestorPuestos gestorPuestos;

    public PuestoController(GestorPuestos gestorPuestos) {
        this.gestorPuestos = gestorPuestos;
    }

    @GetMapping
    public List<PuestoDTO> buscarPuestos(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return gestorPuestos.buscarPuestos(codigo, nombre, empresa);
    }

    /** Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void altaPuesto(@RequestBody PuestoAltaDTO datos) {
        List<String> errores = gestorPuestos.altaPuesto(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }
}
