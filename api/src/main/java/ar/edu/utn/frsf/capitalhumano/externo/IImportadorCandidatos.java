package ar.edu.utn.frsf.capitalhumano.externo;

import java.io.InputStream;
import java.util.List;

import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;

/**
 * Puerto hacia el sistema de gestión de candidatos y CV (CU006). Convierte el
 * archivo que genera ese sistema en candidatos del dominio, de modo que el
 * gestor no dependa del formato del archivo.
 */
public interface IImportadorCandidatos {

    /**
     * Lee todos los candidatos del archivo.
     *
     * @param archivo contenido del archivo a importar
     * @return los candidatos leídos, en el orden del archivo
     * @throws ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException si el
     *         archivo no tiene el formato esperado; lleva todos los errores juntos
     */
    List<Candidato> leer(InputStream archivo);
}
