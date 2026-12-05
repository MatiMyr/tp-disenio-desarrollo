package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FiltroPreguntaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PreguntaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PreguntaDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorPreguntas;

/** CU020 a CU023. Solo traduce HTTP a llamadas a GestorPreguntas. */
@RestController
@RequestMapping("/preguntas")
public class PreguntaController {

    private final GestorPreguntas gestorPreguntas;
    private final UsuarioActual usuarioActual;

    public PreguntaController(GestorPreguntas gestorPreguntas, UsuarioActual usuarioActual) {
        this.gestorPreguntas = gestorPreguntas;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    public List<PreguntaDTO> buscarPreguntas(
            @RequestParam(required = false) String competencia,
            @RequestParam(required = false) String factor,
            @RequestParam(required = false) String nombre) {
        return gestorPreguntas.buscarPreguntas(new FiltroPreguntaDTO(competencia, factor, nombre));
    }

    @GetMapping("/competencias")
    public List<CompetenciaDTO> obtenerCompetencias() {
        return gestorPreguntas.obtenerCompetencias();
    }

    @GetMapping("/competencias/{codigo}/factores")
    public List<FactorDTO> obtenerFactores(@PathVariable String codigo) {
        return gestorPreguntas.obtenerFactores(codigo);
    }

    /** Si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void altaPregunta(@RequestBody PreguntaDetalleDTO datos) {
        List<String> errores = gestorPreguntas.altaPregunta(datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }

    /** CU022: datos de la pregunta para precargar la pantalla de modificacion. */
    @GetMapping("/{codigo}")
    public PreguntaDetalleDTO obtenerPregunta(@PathVariable String codigo) {
        return gestorPreguntas.obtenerPregunta(codigo);
    }

    /** CU022: si el gestor devuelve errores, la respuesta es 400 con todos juntos. */
    @PutMapping("/{codigo}")
    public void modificarPregunta(@PathVariable String codigo, @RequestBody PreguntaDetalleDTO datos) {
        List<String> errores = gestorPreguntas.modificarPregunta(codigo, datos);
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }

    /** CU023: baja logica; el consultor del header X-Usuario queda en la auditoria. */
    @DeleteMapping("/{codigo}")
    public void eliminarPregunta(@PathVariable String codigo,
            @RequestHeader(value = "X-Usuario", required = false) String nombreUsuario) {
        Consultor consultor = usuarioActual.resolver(nombreUsuario);
        gestorPreguntas.eliminarPregunta(codigo, consultor);
    }
}
