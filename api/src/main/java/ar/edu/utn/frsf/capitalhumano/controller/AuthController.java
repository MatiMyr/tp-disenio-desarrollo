package ar.edu.utn.frsf.capitalhumano.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.dto.ConsultorAutenticadoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CredencialesCandidatoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CredencialesConsultorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CuestionarioAsignadoDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorAutenticacion;

/** CU001. Solo traduce HTTP a llamadas al gestor. */
@Tag(name = "Autenticación (CU001)")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final GestorAutenticacion gestorAutenticacion;

    public AuthController(GestorAutenticacion gestorAutenticacion) {
        this.gestorAutenticacion = gestorAutenticacion;
    }

    @PostMapping("/consultor")
    public ConsultorAutenticadoDTO autenticarConsultor(@RequestBody CredencialesConsultorDTO credenciales) {
        return gestorAutenticacion.iniciarSesionConsultor(credenciales);
    }

    @PostMapping("/candidato")
    public CuestionarioAsignadoDTO autenticarCandidato(@RequestBody CredencialesCandidatoDTO credenciales) {
        return gestorAutenticacion.iniciarSesionCandidato(credenciales);
    }

    /** Cierra la sesion del token que viene en Authorization: Bearer. */
    @PostMapping("/cerrar")
    public void cerrarSesion(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            gestorAutenticacion.cerrarSesion(authorization.substring(7));
        }
    }
}
