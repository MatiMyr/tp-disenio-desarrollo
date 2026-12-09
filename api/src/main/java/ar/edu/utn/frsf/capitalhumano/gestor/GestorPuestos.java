package ar.edu.utn.frsf.capitalhumano.gestor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dao.PuestoDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.Puesto;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaRequeridaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoDTO;
import ar.edu.utn.frsf.capitalhumano.util.Textos;

/** Puestos: búsqueda (la usa CU025) y alta (CU009). */
@Service
public class GestorPuestos {

    static final int LARGO_CODIGO = 20;
    static final int LARGO_NOMBRE = 100;
    static final int LARGO_DESCRIPCION = 500;
    static final int LARGO_EMPRESA = 100;
    static final double PONDERACION_MAXIMA = 10;

    private final PuestoDAO puestoDAO;
    private final CompetenciaDAO competenciaDAO;

    public GestorPuestos(PuestoDAO puestoDAO, CompetenciaDAO competenciaDAO) {
        this.puestoDAO = puestoDAO;
        this.competenciaDAO = competenciaDAO;
    }

    public List<PuestoDTO> buscarPuestos(String codigo, String nombre, String empresa) {
        return puestoDAO.buscarPorFiltros(codigo, nombre, empresa).stream()
                .map(p -> new PuestoDTO(p.getCodigo(), p.getNombre(), p.getEmpresa()))
                .toList();
    }

    /**
     * CU009. Da de alta el puesto con sus competencias requeridas. Devuelve
     * TODOS los errores juntos; si la lista vuelve vacía, el puesto quedó guardado.
     */
    @Transactional
    public List<String> altaPuesto(PuestoDetalleDTO datos) {
        List<String> errores = validarDatos(datos);
        List<Competencia> competencias = new ArrayList<>();
        errores.addAll(validarCompetencias(datos.competencias(), competencias));

        if (errores.isEmpty() && existeCodigoNombre(Textos.enMayusculas(datos.codigo()), Textos.enMayusculas(datos.nombre()))) {
            errores.add("Ya existe un puesto con ese código y/o nombre");
        }
        if (!errores.isEmpty()) {
            return errores;
        }

        Puesto puesto = new Puesto();
        puesto.setCodigo(Textos.enMayusculas(datos.codigo()));
        puesto.setNombre(Textos.enMayusculas(datos.nombre()));
        puesto.setDescripcion(Textos.enMayusculas(datos.descripcion()));
        puesto.setEmpresa(Textos.enMayusculas(datos.empresa()));
        for (int i = 0; i < competencias.size(); i++) {
            puesto.agregarCompetenciaRequerida(competencias.get(i),
                    datos.competencias().get(i).ponderacionMinima());
        }
        puestoDAO.guardar(puesto);
        return errores;
    }

    /** Hay un puesto (incluso dado de baja) con ese código o nombre. */
    public boolean existeCodigoNombre(String codigo, String nombre) {
        return puestoDAO.existeCodigoONombre(codigo, nombre);
    }

    /** El puesto ya se usó en una evaluación, así que no se podría dar de baja. */
    public boolean validarPuestoEnUso(String codigo) {
        return puestoDAO.estaEnUso(codigo);
    }

    /** Obligatorios y longitud máxima de cada campo. */
    private List<String> validarDatos(PuestoDetalleDTO datos) {
        List<String> errores = new ArrayList<>();

        List<String> faltantes = new ArrayList<>();
        if (vacio(datos.codigo())) {
            faltantes.add("Código");
        }
        if (vacio(datos.nombre())) {
            faltantes.add("Nombre del Puesto");
        }
        if (vacio(datos.descripcion())) {
            faltantes.add("Descripción");
        }
        if (vacio(datos.empresa())) {
            faltantes.add("Empresa");
        }
        if (!faltantes.isEmpty()) {
            errores.add("Los siguientes campos son obligatorios: " + String.join(" · ", faltantes));
        }

        List<String> largos = new ArrayList<>();
        if (supera(datos.codigo(), LARGO_CODIGO)) {
            largos.add("Código (máximo " + LARGO_CODIGO + ")");
        }
        if (supera(datos.nombre(), LARGO_NOMBRE)) {
            largos.add("Nombre del Puesto (máximo " + LARGO_NOMBRE + ")");
        }
        if (supera(datos.descripcion(), LARGO_DESCRIPCION)) {
            largos.add("Descripción (máximo " + LARGO_DESCRIPCION + ")");
        }
        if (supera(datos.empresa(), LARGO_EMPRESA)) {
            largos.add("Empresa (máximo " + LARGO_EMPRESA + ")");
        }
        if (!largos.isEmpty()) {
            errores.add("Los siguientes campos superan la longitud máxima: " + String.join(" · ", largos));
        }
        return errores;
    }

    /** Características del puesto: al menos una competencia, sin repetir, con ponderación de 0 a 10. */
    private List<String> validarCompetencias(List<CompetenciaRequeridaDTO> pedidas, List<Competencia> encontradas) {
        List<String> errores = new ArrayList<>();
        if (pedidas.isEmpty()) {
            errores.add("Debe agregar al menos una competencia a las características del puesto");
            return errores;
        }

        Set<String> codigos = new HashSet<>();
        boolean repetida = false;
        boolean inexistente = false;
        boolean ponderacionInvalida = false;
        for (CompetenciaRequeridaDTO pedida : pedidas) {
            String codigo = pedida.codigoCompetencia() == null ? "" : pedida.codigoCompetencia().trim();
            Competencia competencia = codigo.isEmpty() ? null : competenciaDAO.buscarPorCodigo(codigo);
            if (competencia == null || competencia.isEliminado()) {
                inexistente = true;
            } else {
                encontradas.add(competencia);
            }
            if (!codigos.add(codigo)) {
                repetida = true;
            }
            Double ponderacion = pedida.ponderacionMinima();
            if (ponderacion == null || ponderacion < 0 || ponderacion > PONDERACION_MAXIMA) {
                ponderacionInvalida = true;
            }
        }
        if (inexistente) {
            errores.add("Todas las competencias del puesto deben estar seleccionadas y existir");
        }
        if (repetida) {
            errores.add("No puede repetir una competencia en el puesto");
        }
        if (ponderacionInvalida) {
            errores.add("Las ponderaciones deseadas deben ser números entre 0 y 10");
        }
        return errores;
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private boolean supera(String valor, int maximo) {
        return valor != null && valor.trim().length() > maximo;
    }
}
