package ar.edu.utn.frsf.capitalhumano.gestor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dao.FactorDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.FabricaFactor;
import ar.edu.utn.frsf.capitalhumano.dominio.Factor;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.util.Textos;

/** CU017: dar de alta un factor. */
@Service
public class GestorFactores {

    private static final int LARGO_CODIGO = 20;
    private static final int LARGO_NOMBRE = 100;
    private static final int LARGO_DESCRIPCION = 500;

    private final FactorDAO factorDAO;
    private final CompetenciaDAO competenciaDAO;

    public GestorFactores(FactorDAO factorDAO, CompetenciaDAO competenciaDAO) {
        this.factorDAO = factorDAO;
        this.competenciaDAO = competenciaDAO;
    }

    /** Factores vigentes, filtrados por competencia y por nombre (criterio "contiene"). */
    public List<FactorDTO> buscarFactores(String codigoCompetencia, String nombre) {
        return factorDAO.buscarPorFiltros(codigoCompetencia, nombre).stream()
                .map(f -> new FactorDTO(f.getCodigo(), f.getNombre(), f.getCompetencia().getNombre()))
                .toList();
    }

    /** El orden está libre: ningún factor de la competencia lo usa (flujo 2.C). */
    public boolean validarOrden(String codigoCompetencia, int orden) {
        return !factorDAO.existeOrdenEnCompetencia(codigoCompetencia, orden);
    }

    /** Nros de orden que ya usa la competencia, para no ofrecerlos (flujo 2.C). */
    public List<Integer> obtenerOrdenesOcupados(String codigoCompetencia) {
        if (competenciaDAO.buscarPorCodigo(codigoCompetencia) == null) {
            throw new NoEncontradoException("No existe la competencia " + codigoCompetencia);
        }
        return factorDAO.buscarOrdenesOcupados(codigoCompetencia);
    }

    /**
     * Da de alta el factor. Devuelve TODOS los errores juntos (flujos 2.A, 2.B
     * y 2.C); si la lista vuelve vacia, el factor quedo guardado.
     */
    @Transactional
    public List<String> altaFactor(FactorDetalleDTO datos) {
        List<String> errores = new ArrayList<>();

        List<String> faltantes = new ArrayList<>();
        if (!hayTexto(datos.codigo())) {
            faltantes.add("Código");
        }
        if (!hayTexto(datos.nombre())) {
            faltantes.add("Nombre");
        }
        if (!hayTexto(datos.descripcion())) {
            faltantes.add("Descripción");
        }
        if (!hayTexto(datos.codigoCompetencia())) {
            faltantes.add("Competencia");
        }
        if (datos.nroOrden() == null) {
            faltantes.add("Nro de orden");
        }
        if (!faltantes.isEmpty()) {
            errores.add("Los siguientes campos son obligatorios: " + String.join(" · ", faltantes));
        }

        List<String> largos = new ArrayList<>();
        agregarSiSupera(largos, datos.codigo(), LARGO_CODIGO, "Código");
        agregarSiSupera(largos, datos.nombre(), LARGO_NOMBRE, "Nombre");
        agregarSiSupera(largos, datos.descripcion(), LARGO_DESCRIPCION, "Descripción");
        if (!largos.isEmpty()) {
            errores.add("Los siguientes campos superan la longitud máxima: " + String.join(" · ", largos));
        }
        if (datos.nroOrden() != null && datos.nroOrden() < 1) {
            errores.add("El nro de orden debe ser mayor o igual a 1");
        }

        Competencia competencia = null;
        if (hayTexto(datos.codigoCompetencia())) {
            competencia = competenciaDAO.buscarPorCodigo(datos.codigoCompetencia().trim());
            if (competencia == null || competencia.isEliminado()) {
                errores.add("La competencia seleccionada no existe");
                competencia = null;
            }
        }

        // 2.B: el codigo y/o el nombre ya existen
        if (hayTexto(datos.codigo()) && factorDAO.existeCodigo(Textos.enMayusculas(datos.codigo()))) {
            errores.add("Ya existe un factor con el código " + Textos.enMayusculas(datos.codigo()));
        }
        if (hayTexto(datos.nombre()) && factorDAO.existeNombre(Textos.enMayusculas(datos.nombre()))) {
            errores.add("Ya existe un factor con el nombre " + Textos.enMayusculas(datos.nombre()));
        }
        // 2.C: el orden ya esta usado en la competencia
        if (competencia != null && datos.nroOrden() != null
                && !validarOrden(competencia.getCodigo(), datos.nroOrden())) {
            errores.add("El nro de orden " + datos.nroOrden() + " ya existe para la competencia "
                    + competencia.getNombre());
        }

        if (!errores.isEmpty()) {
            return errores;
        }

        factorDAO.guardar(FabricaFactor.crear(datos.codigo(), datos.nombre(), datos.descripcion(),
                datos.nroOrden(), competencia));
        return errores;
    }

    private boolean hayTexto(String texto) {
        return texto != null && !texto.isBlank();
    }

    private void agregarSiSupera(List<String> largos, String texto, int maximo, String campo) {
        if (texto != null && texto.trim().length() > maximo) {
            largos.add(campo + " (máximo " + maximo + ")");
        }
    }
}
