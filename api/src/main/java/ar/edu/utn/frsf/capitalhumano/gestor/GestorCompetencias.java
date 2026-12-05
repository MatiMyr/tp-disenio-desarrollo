package ar.edu.utn.frsf.capitalhumano.gestor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoCompetencia;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaAltaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;

/** CU013: dar de alta competencia. */
@Service
public class GestorCompetencias {

    static final int LARGO_CODIGO = 20;
    static final int LARGO_NOMBRE = 100;
    static final int LARGO_DESCRIPCION = 500;

    private final CompetenciaDAO competenciaDAO;

    public GestorCompetencias(CompetenciaDAO competenciaDAO) {
        this.competenciaDAO = competenciaDAO;
    }

    /** Competencias vigentes, para las grillas y combos. */
    public List<CompetenciaDTO> listarCompetencias() {
        return competenciaDAO.buscarTodas().stream()
                .map(c -> new CompetenciaDTO(c.getCodigo(), c.getNombre()))
                .toList();
    }

    /**
     * Da de alta la competencia. Devuelve TODOS los errores juntos; si la lista
     * vuelve vacía, la competencia quedó guardada.
     */
    public List<String> altaCompetencia(CompetenciaAltaDTO datos) {
        List<String> errores = new ArrayList<>();

        List<String> faltantes = new ArrayList<>();
        if (vacio(datos.codigo())) {
            faltantes.add("Código");
        }
        if (vacio(datos.nombre())) {
            faltantes.add("Nombre");
        }
        if (vacio(datos.descripcion())) {
            faltantes.add("Descripción");
        }
        if (!faltantes.isEmpty()) {
            errores.add("Los siguientes campos son obligatorios: " + String.join(" · ", faltantes));
        }

        List<String> largos = new ArrayList<>();
        if (supera(datos.codigo(), LARGO_CODIGO)) {
            largos.add("Código (máximo " + LARGO_CODIGO + ")");
        }
        if (supera(datos.nombre(), LARGO_NOMBRE)) {
            largos.add("Nombre (máximo " + LARGO_NOMBRE + ")");
        }
        if (supera(datos.descripcion(), LARGO_DESCRIPCION)) {
            largos.add("Descripción (máximo " + LARGO_DESCRIPCION + ")");
        }
        if (!largos.isEmpty()) {
            errores.add("Los siguientes campos superan la longitud máxima: " + String.join(" · ", largos));
        }

        TipoCompetencia tipo = TipoCompetencia.TECNICA;
        if (!vacio(datos.tipo())) {
            try {
                tipo = TipoCompetencia.valueOf(datos.tipo().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                errores.add("El tipo de competencia debe ser TECNICA o ACTITUDINAL");
            }
        }

        if (errores.isEmpty() && competenciaDAO.existeCodigoONombre(datos.codigo().trim(), datos.nombre().trim())) {
            errores.add("Ya existe una competencia con ese código y/o nombre");
        }
        if (!errores.isEmpty()) {
            return errores;
        }

        Competencia competencia = new Competencia(datos.codigo().trim(), datos.nombre().trim());
        competencia.setDescripcion(datos.descripcion().trim());
        competencia.setTipo(tipo);
        competenciaDAO.guardar(competencia);
        return errores;
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private boolean supera(String valor, int maximo) {
        return valor != null && valor.trim().length() > maximo;
    }
}
