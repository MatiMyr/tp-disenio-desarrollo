package ar.edu.utn.frsf.capitalhumano.gestor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoCompetencia;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;
import ar.edu.utn.frsf.capitalhumano.util.Textos;

/** CU013: dar de alta competencia. */
@Service
public class GestorCompetencias {

    static final int LARGO_CODIGO = 20;
    static final int LARGO_NOMBRE = 100;
    static final int LARGO_DESCRIPCION = 500;

    /** El diseño no pide el tipo al dar de alta: queda como técnica. */
    private static final TipoCompetencia TIPO_POR_DEFECTO = TipoCompetencia.TECNICA;

    private final CompetenciaDAO competenciaDAO;

    public GestorCompetencias(CompetenciaDAO competenciaDAO) {
        this.competenciaDAO = competenciaDAO;
    }

    /** Competencias vigentes cuyo nombre contiene el texto (criterio "contiene"); sin texto, todas. */
    public List<CompetenciaDTO> buscarCompetencias(String nombre) {
        return competenciaDAO.buscarPorNombre(nombre).stream()
                .map(c -> new CompetenciaDTO(c.getCodigo(), c.getNombre()))
                .toList();
    }

    /**
     * Da de alta la competencia. Devuelve TODOS los errores juntos; si la lista
     * vuelve vacía, la competencia quedó guardada.
     */
    public List<String> altaCompetencia(CompetenciaDetalleDTO datos) {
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

        if (errores.isEmpty() && existeCodigoNombre(Textos.enMayusculas(datos.codigo()), Textos.enMayusculas(datos.nombre()))) {
            errores.add("Ya existe una competencia con ese código y/o nombre");
        }
        if (!errores.isEmpty()) {
            return errores;
        }

        Competencia competencia = new Competencia(Textos.enMayusculas(datos.codigo()), Textos.enMayusculas(datos.nombre()));
        competencia.setDescripcion(Textos.enMayusculas(datos.descripcion()));
        competencia.setTipo(TIPO_POR_DEFECTO);
        competenciaDAO.guardar(competencia);
        return errores;
    }

    /** Hay una competencia (incluso dada de baja) con ese código o nombre. */
    public boolean existeCodigoNombre(String codigo, String nombre) {
        return competenciaDAO.existeCodigoONombre(codigo, nombre);
    }

    /** La competencia la requiere algún puesto, así que no se podría dar de baja. */
    public boolean validarCompetenciaEnUso(String codigo) {
        return competenciaDAO.estaEnUso(codigo);
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private boolean supera(String valor, int maximo) {
        return valor != null && valor.trim().length() > maximo;
    }
}
