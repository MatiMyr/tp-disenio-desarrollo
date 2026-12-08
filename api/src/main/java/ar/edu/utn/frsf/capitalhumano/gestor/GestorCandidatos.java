package ar.edu.utn.frsf.capitalhumano.gestor;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.config.ReglaNegocioException;
import ar.edu.utn.frsf.capitalhumano.dao.CandidatoDAO;
import ar.edu.utn.frsf.capitalhumano.dao.ResultadoImportacion;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoGestionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.EstadisticaImportacionDTO;
import ar.edu.utn.frsf.capitalhumano.externo.IImportadorCandidatos;

/**
 * Candidatos: búsqueda (paso 3 de CU025) e importación desde el sistema de
 * candidatos y CV (CU006).
 */
@Service
public class GestorCandidatos {

    private final CandidatoDAO candidatoDAO;

    private final IImportadorCandidatos importador;

    public GestorCandidatos(CandidatoDAO candidatoDAO, IImportadorCandidatos importador) {
        this.candidatoDAO = candidatoDAO;
        this.importador = importador;
    }

    /**
     * CU006: importa los candidatos de un archivo. El nro de candidato es la
     * clave única: si existe se actualiza y si no se crea. Es todo o nada: si
     * algo falla no se importa ningún candidato.
     *
     * @param archivo contenido del archivo a importar
     * @return cantidad de candidatos creados, actualizados y eliminados
     * @throws ErroresValidacionException si el archivo es inválido o repite un nro de candidato
     * @throws ReglaNegocioException si un documento ya pertenece a otro candidato
     */
    @Transactional
    public EstadisticaImportacionDTO importarCandidatos(InputStream archivo) {
        List<Candidato> candidatos = importador.leer(archivo);
        validarSinRepetidos(candidatos);

        ResultadoImportacion resultado;
        try {
            resultado = candidatoDAO.importar(candidatos);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new ReglaNegocioException(
                    "Hay un tipo y número de documento que ya pertenece a otro candidato");
        }
        return new EstadisticaImportacionDTO(resultado.getCandidatosCreados(),
                resultado.getCandidatosActualizados(), resultado.getCandidatosEliminados());
    }

    private void validarSinRepetidos(List<Candidato> candidatos) {
        Set<Integer> vistos = new HashSet<>();
        List<String> errores = candidatos.stream()
                .map(Candidato::getNroCandidato)
                .filter(nro -> !vistos.add(nro))
                .distinct()
                .map(nro -> "El nro de candidato " + nro + " está repetido en el archivo")
                .toList();
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
    }

    public List<CandidatoGestionDTO> buscarCandidatos(String apellido, String nombre,
            Integer nroCandidato) {
        return candidatoDAO.buscarPorCriterios(apellido, nombre, nroCandidato).stream()
                .map(c -> new CandidatoGestionDTO(c.getNroCandidato(), c.getApellido(), c.getNombre(),
                        c.getTipoDocumento().name(), c.getNroDocumento()))
                .toList();
    }
}
