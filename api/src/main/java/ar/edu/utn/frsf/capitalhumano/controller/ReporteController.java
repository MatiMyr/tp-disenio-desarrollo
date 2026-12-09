package ar.edu.utn.frsf.capitalhumano.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.dto.ArchivoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.EvaluacionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.OrdenMeritoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorReportes;

/** CU028. Solo traduce HTTP a llamadas a GestorReportes. */
@Tag(name = "Orden de mérito (CU028)")
@RestController
@RequestMapping("/reportes/orden-merito")
public class ReporteController {

    /** Cuerpo del paso 7: el puesto y las evaluaciones elegidas. */
    public record SolicitudOrdenMeritoDTO(String codigoPuesto, List<Integer> idsEvaluaciones,
            String nombrePuesto) {
    }

    private final GestorReportes gestorReportes;
    private final UsuarioActual usuarioActual;

    public ReporteController(GestorReportes gestorReportes, UsuarioActual usuarioActual) {
        this.gestorReportes = gestorReportes;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping("/puestos")
    public List<PuestoOrdenMeritoDTO> buscarPuestos(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return gestorReportes.buscarPuestos(codigo, nombre, empresa);
    }

    @GetMapping("/puestos/{codigo}/evaluaciones")
    public List<EvaluacionDTO> obtenerEvaluaciones(@PathVariable String codigo) {
        return gestorReportes.obtenerEvaluaciones(codigo);
    }

    @PostMapping
    public List<OrdenMeritoDTO> generarOrdenMerito(@RequestBody SolicitudOrdenMeritoDTO datos) {
        return gestorReportes.generarOrdenMerito(datos.codigoPuesto(), datos.idsEvaluaciones());
    }

    @PostMapping("/impresion")
    public ResponseEntity<byte[]> imprimirOrdenMerito(@RequestBody SolicitudOrdenMeritoDTO datos,
            @RequestHeader(value = "X-Usuario", required = false) String nombreUsuario) {
        List<OrdenMeritoDTO> ordenMerito =
                gestorReportes.generarOrdenMerito(datos.codigoPuesto(), datos.idsEvaluaciones());
        ArchivoDTO archivo = gestorReportes.imprimirOrdenMerito(ordenMerito, datos.codigoPuesto(),
                datos.idsEvaluaciones(), usuarioActual.resolver(nombreUsuario));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + archivo.nombre() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(archivo.contenido());
    }
}
