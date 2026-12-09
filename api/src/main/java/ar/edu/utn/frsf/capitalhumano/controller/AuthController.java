package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.ArrayList;
import java.util.List;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoDocumento;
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
        List<String> errores = new ArrayList<>();
        if (esVacio(credenciales.usuario())) {
            errores.add("Debe ingresar el usuario");
        }
        if (esVacio(credenciales.contrasena())) {
            errores.add("Debe ingresar la contraseña");
        }
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
        return gestorAutenticacion.iniciarSesionConsultor(
                credenciales.usuario(), credenciales.contrasena());
    }

    @PostMapping("/candidato")
    public CuestionarioAsignadoDTO autenticarCandidato(@RequestBody CredencialesCandidatoDTO credenciales) {
        List<String> errores = new ArrayList<>();
        TipoDocumento tipo = null;
        try {
            tipo = TipoDocumento.valueOf(credenciales.tipoDocumento());
        } catch (IllegalArgumentException | NullPointerException e) {
            errores.add("Debe seleccionar el tipo de documento");
        }
        if (esVacio(credenciales.nroDocumento())) {
            errores.add("Debe ingresar el número de documento");
        }
        if (esVacio(credenciales.clave())) {
            errores.add("Debe ingresar la clave de ingreso");
        }
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
        return gestorAutenticacion.iniciarSesionCandidato(
                tipo, credenciales.nroDocumento().trim(), credenciales.clave());
    }

    /** Cierra la sesion del token que viene en Authorization: Bearer. */
    @PostMapping("/cerrar")
    public void cerrarSesion(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            gestorAutenticacion.cerrarSesion(authorization.substring(7));
        }
    }

    private boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
