package ar.edu.utn.frsf.capitalhumano.controller;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoGestionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.EstadisticaImportacionDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorCandidatos;

/** Búsqueda de candidatos (paso 3 de CU025) e importación desde CSV (CU006). */
@Tag(name = "Candidatos (CU006, CU025)")
@RestController
@RequestMapping("/candidatos")
public class CandidatoController {

    private final GestorCandidatos gestorCandidatos;

    public CandidatoController(GestorCandidatos gestorCandidatos) {
        this.gestorCandidatos = gestorCandidatos;
    }

    @GetMapping
    public List<CandidatoGestionDTO> buscarCandidatos(
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Integer nroCandidato) {
        return gestorCandidatos.buscarCandidatos(apellido, nombre, nroCandidato);
    }

    /** CU006: recibe el archivo csv elegido por el consultor y devuelve la estadística. */
    @PostMapping("/importacion")
    public EstadisticaImportacionDTO importarCandidatos(@RequestPart("archivo") MultipartFile archivo)
            throws IOException {
        if (archivo.isEmpty()) {
            throw new ErroresValidacionException("Debe seleccionar un archivo csv para importar");
        }
        try (InputStream contenido = archivo.getInputStream()) {
            return gestorCandidatos.importarCandidatos(contenido);
        }
    }
}
