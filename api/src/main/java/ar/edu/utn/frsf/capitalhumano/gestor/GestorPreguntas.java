package ar.edu.utn.frsf.capitalhumano.gestor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dao.FactorDAO;
import ar.edu.utn.frsf.capitalhumano.dao.PreguntaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.Factor;
import ar.edu.utn.frsf.capitalhumano.dominio.OpcionRespuesta;
import ar.edu.utn.frsf.capitalhumano.dominio.Pregunta;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FiltroPreguntaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PonderacionOpcionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PreguntaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PreguntaDTO;
import ar.edu.utn.frsf.capitalhumano.util.Textos;

/** CU020 (gestionar preguntas), CU021 (alta), CU022 (modificar) y CU023 (baja de pregunta). */
@Service
public class GestorPreguntas {

    /** Las ponderaciones de las opciones tienen que sumar 10 puntos. */
    private static final double SUMA_PONDERACIONES = 10;
    private static final int MINIMO_OPCIONES = 2;

    private static final int LARGO_NOMBRE = 40;
    /** Alcanza para las preguntas y opciones de ejemplo del enunciado (hasta 96 y 110 caracteres). */
    private static final int LARGO_ENUNCIADO = 255;
    private static final int LARGO_DESCRIPCION = 255;
    private static final int LARGO_DESCRIPCION_OPCION = 200;

    private final PreguntaDAO preguntaDAO;
    private final FactorDAO factorDAO;
    private final CompetenciaDAO competenciaDAO;
    private final GestorAuditoria gestorAuditoria;

    public GestorPreguntas(PreguntaDAO preguntaDAO, FactorDAO factorDAO, CompetenciaDAO competenciaDAO,
            GestorAuditoria gestorAuditoria) {
        this.preguntaDAO = preguntaDAO;
        this.factorDAO = factorDAO;
        this.competenciaDAO = competenciaDAO;
        this.gestorAuditoria = gestorAuditoria;
    }

    // ---------- CU020 ----------

    public List<PreguntaDTO> buscarPreguntas(FiltroPreguntaDTO filtros) {
        return preguntaDAO
                .buscarPorFiltros(filtros.codigoCompetencia(), filtros.codigoFactor(), filtros.nombre())
                .stream()
                .map(p -> new PreguntaDTO(p.getCodigo(),
                        p.getFactor().getCompetencia().getNombre(),
                        p.getFactor().getNombre(),
                        p.getNombre()))
                .toList();
    }

    // ---------- CU021 ----------

    public List<CompetenciaDTO> obtenerCompetencias() {
        return competenciaDAO.buscarTodas().stream()
                .map(c -> new CompetenciaDTO(c.getCodigo(), c.getNombre()))
                .toList();
    }

    /** Al elegir una competencia se cargan sus factores. */
    public List<FactorDTO> obtenerFactores(String codigoCompetencia) {
        return factorDAO.buscarPorCompetencia(codigoCompetencia).stream()
                .map(f -> new FactorDTO(f.getCodigo(), f.getNombre(), f.getCompetencia().getNombre()))
                .toList();
    }

    /**
     * Da de alta la pregunta con sus opciones. Devuelve TODOS los errores
     * juntos; si la lista vuelve vacía, la pregunta quedó guardada.
     */
    @Transactional
    public List<String> altaPregunta(PreguntaDetalleDTO datos) {
        List<String> errores = validarDatos(datos);

        Factor factor = null;
        if (datos.codigoFactor() != null && !datos.codigoFactor().isBlank()) {
            factor = factorDAO.buscarPorCodigo(datos.codigoFactor());
            if (factor == null) {
                errores.add("El factor seleccionado no existe");
            }
        }

        errores.addAll(erroresDeOpciones(datos.opciones()));

        if (factor != null && esTextoCargado(datos.nombrePregunta()) && esTextoCargado(datos.enunciado())
                && existePregunta(datos.codigoCompetencia(), datos.codigoFactor(),
                        Textos.enMayusculas(datos.nombrePregunta()), Textos.enMayusculas(datos.enunciado()))) {
            errores.add("Ya existe una pregunta definida para esta competencia y factor");
        }

        if (!errores.isEmpty()) {
            return errores;
        }

        Pregunta pregunta = new Pregunta(Textos.enMayusculas(datos.nombrePregunta()), Textos.enMayusculas(datos.enunciado()),
                textoOpcional(datos.descripcion()), factor);
        for (PonderacionOpcionDTO opcion : datos.opciones()) {
            pregunta.agregarOpcion(opcion.orden(), Textos.enMayusculas(opcion.descripcion()), opcion.ponderacion());
        }
        preguntaDAO.guardar(pregunta);
        return errores;
    }

    // ---------- CU022 ----------

    /**
     * Datos de la pregunta para precargar la pantalla de modificacion.
     *
     * @throws NoEncontradoException si la pregunta no existe o ya fue dada de baja
     */
    public PreguntaDetalleDTO obtenerPregunta(String codigo) {
        Pregunta pregunta = buscarActiva(codigo);
        List<PonderacionOpcionDTO> opciones = pregunta.getOpciones().stream()
                .map(o -> new PonderacionOpcionDTO(o.getOrdenVisualizacion(), o.getDescripcion(),
                        o.getPonderacion()))
                .toList();
        return new PreguntaDetalleDTO(pregunta.getCodigo(), pregunta.getNombre(), pregunta.getEnunciado(),
                pregunta.getDescripcion(), pregunta.getFactor().getCompetencia().getCodigo(),
                pregunta.getFactor().getCodigo(), opciones);
    }

    /**
     * Modifica nombre, enunciado, descripcion y ponderaciones. Competencia, factor y el
     * orden y la descripcion de las opciones son de solo lectura: se toman de lo que ya
     * esta guardado. Devuelve TODOS los errores juntos; si vuelve vacia, quedo guardada.
     *
     * @throws NoEncontradoException si la pregunta no existe o ya fue dada de baja
     */
    @Transactional
    public List<String> modificarPregunta(PreguntaDetalleDTO datos) {
        String codigo = datos.codigo();
        Pregunta pregunta = buscarActiva(codigo);
        Factor factor = pregunta.getFactor();

        List<String> errores = validarDatosModificables(datos);

        List<PonderacionOpcionDTO> opciones = new ArrayList<>();
        for (OpcionRespuesta existente : pregunta.getOpciones()) {
            // una ponderación vacía llega como null: se valida más abajo
            Double ponderacion = null;
            for (PonderacionOpcionDTO enviada : datos.opciones()) {
                if (enviada.orden() == existente.getOrdenVisualizacion()) {
                    ponderacion = enviada.ponderacion();
                    break;
                }
            }
            opciones.add(new PonderacionOpcionDTO(existente.getOrdenVisualizacion(),
                    existente.getDescripcion(), ponderacion));
        }
        errores.addAll(erroresDeOpciones(opciones));

        if (esTextoCargado(datos.nombrePregunta()) && esTextoCargado(datos.enunciado())
                && preguntaDAO.existeOtraPregunta(factor.getCompetencia().getCodigo(), factor.getCodigo(),
                        Textos.enMayusculas(datos.nombrePregunta()), Textos.enMayusculas(datos.enunciado()), codigo)) {
            errores.add("Ya existe una pregunta definida para esta competencia y factor");
        }

        if (!errores.isEmpty()) {
            return errores;
        }

        pregunta.setNombre(Textos.enMayusculas(datos.nombrePregunta()));
        pregunta.setEnunciado(Textos.enMayusculas(datos.enunciado()));
        pregunta.setDescripcion(textoOpcional(datos.descripcion()));
        pregunta.setOpciones(new ArrayList<>());
        for (PonderacionOpcionDTO opcion : opciones) {
            pregunta.agregarOpcion(opcion.orden(), opcion.descripcion(), opcion.ponderacion());
        }
        preguntaDAO.actualizar(pregunta);
        return errores;
    }

    // ---------- CU023 ----------

    /**
     * Baja logica de la pregunta y registro de auditoria con el consultor, la fecha y la hora.
     *
     * @return el nombre de la pregunta, para el cartel de confirmacion
     * @throws NoEncontradoException si la pregunta no existe o ya fue dada de baja
     */
    @Transactional
    public String bajaPregunta(String codigo, Consultor consultor) {
        Pregunta pregunta = buscarActiva(codigo);
        preguntaDAO.eliminar(codigo);
        gestorAuditoria.registrarBaja(consultor, "Pregunta " + pregunta.getCodigo() + " - " + pregunta.getNombre(),
                LocalDateTime.now());
        return pregunta.getNombre();
    }

    private Pregunta buscarActiva(String codigo) {
        Pregunta pregunta = preguntaDAO.buscarPorCodigo(codigo);
        if (pregunta == null || pregunta.isEliminado()) {
            throw new NoEncontradoException("La pregunta no existe");
        }
        return pregunta;
    }

    /** Obligatorios y longitud maxima de los campos que se pueden editar. */
    private List<String> validarDatosModificables(PreguntaDetalleDTO datos) {
        List<String> errores = new ArrayList<>();
        List<String> faltantes = new ArrayList<>();
        if (!esTextoCargado(datos.nombrePregunta())) {
            faltantes.add("Nombre de Pregunta");
        }
        if (!esTextoCargado(datos.enunciado())) {
            faltantes.add("Pregunta");
        }
        if (!faltantes.isEmpty()) {
            errores.add("Los siguientes campos son obligatorios: " + String.join(" · ", faltantes));
        }
        List<String> largos = new ArrayList<>();
        if (superaLargo(datos.nombrePregunta(), LARGO_NOMBRE)) {
            largos.add("Nombre de Pregunta (máximo " + LARGO_NOMBRE + ")");
        }
        if (superaLargo(datos.enunciado(), LARGO_ENUNCIADO)) {
            largos.add("Pregunta (máximo " + LARGO_ENUNCIADO + ")");
        }
        if (superaLargo(datos.descripcion(), LARGO_DESCRIPCION)) {
            largos.add("Descripción (máximo " + LARGO_DESCRIPCION + ")");
        }
        if (!largos.isEmpty()) {
            errores.add("Los siguientes campos superan la longitud máxima: " + String.join(" · ", largos));
        }
        return errores;
    }

    public boolean existePregunta(String codigoCompetencia, String codigoFactor, String nombre,
            String enunciado) {
        return preguntaDAO.existePregunta(codigoCompetencia, codigoFactor, nombre, enunciado);
    }

    /** Obligatorios y longitud máxima de cada campo. */
    private List<String> validarDatos(PreguntaDetalleDTO datos) {
        List<String> errores = new ArrayList<>();

        List<String> faltantes = new ArrayList<>();
        if (!esTextoCargado(datos.codigoCompetencia())) {
            faltantes.add("Competencia");
        }
        if (!esTextoCargado(datos.codigoFactor())) {
            faltantes.add("Factor");
        }
        if (!esTextoCargado(datos.nombrePregunta())) {
            faltantes.add("Nombre de Pregunta");
        }
        if (!esTextoCargado(datos.enunciado())) {
            faltantes.add("Pregunta");
        }
        if (!faltantes.isEmpty()) {
            errores.add("Los siguientes campos son obligatorios: " + String.join(" · ", faltantes));
        }

        List<String> largos = new ArrayList<>();
        if (superaLargo(datos.nombrePregunta(), LARGO_NOMBRE)) {
            largos.add("Nombre de Pregunta (máximo " + LARGO_NOMBRE + ")");
        }
        if (superaLargo(datos.enunciado(), LARGO_ENUNCIADO)) {
            largos.add("Pregunta (máximo " + LARGO_ENUNCIADO + ")");
        }
        if (superaLargo(datos.descripcion(), LARGO_DESCRIPCION)) {
            largos.add("Descripción (máximo " + LARGO_DESCRIPCION + ")");
        }
        if (!largos.isEmpty()) {
            errores.add("Los siguientes campos superan la longitud máxima: " + String.join(" · ", largos));
        }
        return errores;
    }

    /** Las ponderaciones suman 10 y ninguna es negativa. */
    public boolean validarPonderaciones(List<PonderacionOpcionDTO> opciones) {
        if (opciones == null || opciones.size() < MINIMO_OPCIONES) {
            return false;
        }
        double suma = 0;
        for (PonderacionOpcionDTO opcion : opciones) {
            if (opcion.ponderacion() == null || opcion.ponderacion() < 0) {
                return false;
            }
            suma += opcion.ponderacion();
        }
        return Math.abs(suma - SUMA_PONDERACIONES) < 0.001;
    }

    /** Mensajes concretos de la grilla de opciones, todos juntos. */
    private List<String> erroresDeOpciones(List<PonderacionOpcionDTO> opciones) {
        List<String> errores = new ArrayList<>();
        if (opciones.size() < MINIMO_OPCIONES) {
            errores.add("Debe cargar al menos " + MINIMO_OPCIONES + " opciones de respuesta");
            return errores;
        }

        boolean hayDescripcionVacia = false;
        boolean hayLarga = false;
        boolean hayNegativaOVacia = false;
        double suma = 0;
        Set<String> descripciones = new HashSet<>();
        Set<Integer> ordenes = new HashSet<>();
        boolean hayDescripcionRepetida = false;
        boolean hayOrdenRepetido = false;

        for (PonderacionOpcionDTO opcion : opciones) {
            if (!esTextoCargado(opcion.descripcion())) {
                hayDescripcionVacia = true;
            } else {
                if (opcion.descripcion().trim().length() > LARGO_DESCRIPCION_OPCION) {
                    hayLarga = true;
                }
                if (!descripciones.add(opcion.descripcion().trim().toUpperCase())) {
                    hayDescripcionRepetida = true;
                }
            }
            if (!ordenes.add(opcion.orden())) {
                hayOrdenRepetido = true;
            }
            if (opcion.ponderacion() == null || opcion.ponderacion() < 0) {
                hayNegativaOVacia = true;
            } else {
                suma += opcion.ponderacion();
            }
        }

        if (hayDescripcionVacia) {
            errores.add("Todas las opciones de respuesta deben tener descripción");
        }
        if (hayLarga) {
            errores.add("La descripción de una opción no puede superar los "
                    + LARGO_DESCRIPCION_OPCION + " caracteres");
        }
        if (hayDescripcionRepetida) {
            errores.add("No puede repetir la descripción de una opción de respuesta");
        }
        if (hayOrdenRepetido) {
            errores.add("No puede repetir el orden de una opción de respuesta");
        }
        if (hayNegativaOVacia) {
            errores.add("Las ponderaciones deben ser números mayores o iguales a 0");
        } else if (!validarPonderaciones(opciones)) {
            errores.add("Las ponderaciones deben sumar exactamente " + (int) SUMA_PONDERACIONES
                    + " puntos. Suma actual: " + formatear(suma));
        }
        return errores;
    }

    private boolean esTextoCargado(String valor) {
        return valor != null && !valor.isBlank();
    }

    private boolean superaLargo(String valor, int maximo) {
        return valor != null && valor.trim().length() > maximo;
    }

    private String textoOpcional(String valor) {
        return esTextoCargado(valor) ? Textos.enMayusculas(valor) : null;
    }

    private String formatear(double valor) {
        return valor == Math.floor(valor) ? String.valueOf((long) valor) : String.valueOf(valor);
    }
}
