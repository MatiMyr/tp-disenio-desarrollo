package ar.edu.utn.frsf.capitalhumano.gestor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.config.ReglaNegocioException;
import ar.edu.utn.frsf.capitalhumano.dao.CandidatoDAO;
import ar.edu.utn.frsf.capitalhumano.dao.CuestionarioDAO;
import ar.edu.utn.frsf.capitalhumano.dao.EvaluacionDAO;
import ar.edu.utn.frsf.capitalhumano.dao.FactorDAO;
import ar.edu.utn.frsf.capitalhumano.dao.IConfiguracionDAO;
import ar.edu.utn.frsf.capitalhumano.dao.PuestoDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.CompetenciaRequerida;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.Cuestionario;
import ar.edu.utn.frsf.capitalhumano.dominio.Evaluacion;
import ar.edu.utn.frsf.capitalhumano.dominio.Factor;
import ar.edu.utn.frsf.capitalhumano.dominio.Pregunta;
import ar.edu.utn.frsf.capitalhumano.dominio.Puesto;
import ar.edu.utn.frsf.capitalhumano.dominio.estado.EstadoActivo;
import ar.edu.utn.frsf.capitalhumano.dto.ArchivoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoClaveDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoGestionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaEvaluableDTO;
import ar.edu.utn.frsf.capitalhumano.externo.IExportadorExcel;

/** CU025: evaluar candidatos para un puesto. */
@Service
public class GestorEvaluaciones {

    /** Las claves de ingreso son de 8 caracteres, con letras y dígitos. */
    private static final int LARGO_CLAVE = 8;
    private static final String LETRAS_CLAVE = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz";
    private static final String DIGITOS_CLAVE = "23456789";
    private static final String CARACTERES_CLAVE = LETRAS_CLAVE + DIGITOS_CLAVE;
    private static final SecureRandom AZAR = new SecureRandom();
    /**
     * Forma válida de una clave de ingreso (CU025): 8 letras o dígitos, con al
     * menos una letra y al menos un dígito.
     */
    private static final Pattern FORMATO_CLAVE = Pattern.compile(
            "(?=.*[A-Za-z])(?=.*[0-9])[A-Za-z0-9]{" + LARGO_CLAVE + "}");

    private static final String CLAVE_TIEMPO_MAXIMO = "tiempo_maximo_minutos";
    private static final String CLAVE_PLAZO_ACTIVO = "plazo_activo_dias";
    private static final String CLAVE_MAX_ACCESOS = "max_accesos";

    private static final DateTimeFormatter FORMATO_ARCHIVO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

    private final CandidatoDAO candidatoDAO;
    private final PuestoDAO puestoDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CuestionarioDAO cuestionarioDAO;
    private final FactorDAO factorDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final IExportadorExcel exportadorExcel;

    public GestorEvaluaciones(CandidatoDAO candidatoDAO, PuestoDAO puestoDAO,
            EvaluacionDAO evaluacionDAO, CuestionarioDAO cuestionarioDAO, FactorDAO factorDAO,
            IConfiguracionDAO configuracionDAO, IExportadorExcel exportadorExcel) {
        this.candidatoDAO = candidatoDAO;
        this.puestoDAO = puestoDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.factorDAO = factorDAO;
        this.configuracionDAO = configuracionDAO;
        this.exportadorExcel = exportadorExcel;
    }

    // ---------- Paso 6.A: candidatos que ya tienen cuestionario ----------

    /** Un candidato no puede evaluarse de nuevo si ya tiene uno activo o en proceso. */
    public boolean tieneCuestionarioActivo(int nroCandidato) {
        Candidato candidato = candidatoDAO.buscarPorNroCandidato(nroCandidato);
        if (candidato == null) {
            return false;
        }
        return cuestionarioDAO.buscarActivoOEnProceso(candidato) != null;
    }

    // ---------- Paso 9: competencias del puesto ----------

    /**
     * Una competencia se puede evaluar si tiene al menos un factor con 2 o más
     * preguntas activas.
     */
    public List<CompetenciaEvaluableDTO> validarCompetenciasEvaluables(String codigoPuesto) {
        Puesto puesto = buscarPuesto(codigoPuesto);
        List<CompetenciaEvaluableDTO> competencias = new ArrayList<>();
        for (CompetenciaRequerida requerida : puesto.getCompetenciasRequeridas()) {
            boolean evaluable = factorDAO.buscarPorCompetencia(requerida.getCompetencia().getCodigo())
                    .stream()
                    .anyMatch(Factor::tieneMinimoPreguntas);
            competencias.add(new CompetenciaEvaluableDTO(requerida.getCompetencia().getNombre(),
                    requerida.getPonderacionMinima(), evaluable));
        }
        return competencias;
    }

    // ---------- Paso 11: claves de ingreso ----------

    /** Genera una clave por candidato. Todavía no guarda nada. */
    public List<CandidatoClaveDTO> generarClaves(List<CandidatoGestionDTO> candidatos) {
        return candidatos.stream()
                .map(c -> new CandidatoClaveDTO(c.nroCandidato(), c.apellido(), c.nombre(),
                        c.tipoDocumento(), c.nroDocumento(), generarClaveAleatoria()))
                .toList();
    }

    /**
     * Clave de 8 caracteres con letras y dígitos (CU025, requerimientos
     * especiales): se asegura una letra y un dígito, se completa con caracteres
     * al azar y se mezcla el orden para que no queden en posiciones fijas.
     */
    public String generarClaveAleatoria() {
        List<Character> caracteres = new ArrayList<>(LARGO_CLAVE);
        caracteres.add(alAzar(LETRAS_CLAVE));
        caracteres.add(alAzar(DIGITOS_CLAVE));
        while (caracteres.size() < LARGO_CLAVE) {
            caracteres.add(alAzar(CARACTERES_CLAVE));
        }
        Collections.shuffle(caracteres, AZAR);
        StringBuilder clave = new StringBuilder(LARGO_CLAVE);
        caracteres.forEach(clave::append);
        return clave.toString();
    }

    private char alAzar(String alfabeto) {
        return alfabeto.charAt(AZAR.nextInt(alfabeto.length()));
    }

    // ---------- Paso 13: generar la evaluación ----------

    /**
     * Crea la evaluación con su copia del modelo y un cuestionario activo por
     * candidato. Todo en una sola transacción: si algo falla, no se guarda nada.
     */
    @Transactional
    public void evaluarCandidatos(List<CandidatoClaveDTO> claves, String codigoPuesto,
            Consultor consultor) {
        if (claves == null || claves.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar uno o más candidatos");
        }
        Puesto puesto = buscarPuesto(codigoPuesto);

        // la clave la genera el servidor (paso 11) pero vuelve del navegador: se valida acá
        List<String> erroresClaves = validarClaves(claves);
        if (!erroresClaves.isEmpty()) {
            throw new ErroresValidacionException(erroresClaves);
        }

        List<String> yaEvaluados = claves.stream()
                .filter(c -> tieneCuestionarioActivo(c.nroCandidato()))
                .map(c -> c.apellido() + ", " + c.nombre())
                .toList();
        if (!yaEvaluados.isEmpty()) {
            throw new ReglaNegocioException("Los candidatos " + String.join("; ", yaEvaluados)
                    + " no pueden ser evaluados nuevamente");
        }

        List<String> noEvaluables = validarCompetenciasEvaluables(codigoPuesto).stream()
                .filter(c -> !c.evaluable())
                .map(CompetenciaEvaluableDTO::nombreCompetencia)
                .toList();
        if (!noEvaluables.isEmpty()) {
            throw new ReglaNegocioException("Las siguientes competencias no pueden ser evaluadas: "
                    + String.join(", ", noEvaluables));
        }

        Evaluacion evaluacion = new Evaluacion(puesto, consultor);
        evaluacion.definirModelo(preguntasDelModelo(puesto));
        evaluacionDAO.guardar(evaluacion);

        generarCuestionarios(claves, evaluacion);
    }

    /**
     * Valida las claves que llegan del cliente: que cada candidato tenga una clave
     * con el formato válido (8 letras o dígitos), que no se repita el candidato y
     * que no se repita ninguna clave. Devuelve TODOS los errores juntos.
     */
    public List<String> validarClaves(List<CandidatoClaveDTO> claves) {
        List<String> errores = new ArrayList<>();
        Set<String> usadas = new HashSet<>();
        Set<Integer> candidatos = new HashSet<>();
        boolean candidatoRepetido = false;
        boolean claveRepetida = false;
        List<String> sinClaveValida = new ArrayList<>();
        for (CandidatoClaveDTO c : claves) {
            if (!candidatos.add(c.nroCandidato())) {
                candidatoRepetido = true;
            }
            if (c.clave() == null || !FORMATO_CLAVE.matcher(c.clave()).matches()) {
                sinClaveValida.add(c.apellido() + ", " + c.nombre());
            } else if (!usadas.add(c.clave())) {
                claveRepetida = true;
            }
        }
        if (!sinClaveValida.isEmpty()) {
            errores.add("La clave de ingreso debe tener " + LARGO_CLAVE
                    + " caracteres, con letras y dígitos. Revise: " + String.join("; ", sinClaveValida));
        }
        if (claveRepetida) {
            errores.add("No puede repetirse la clave de ingreso entre candidatos");
        }
        if (candidatoRepetido) {
            errores.add("No puede repetirse un candidato en la evaluación");
        }
        return errores;
    }

    /** Las preguntas activas de los factores evaluables de cada competencia requerida. */
    private List<Pregunta> preguntasDelModelo(Puesto puesto) {
        List<Pregunta> preguntas = new ArrayList<>();
        for (CompetenciaRequerida requerida : puesto.getCompetenciasRequeridas()) {
            for (Factor factor : factorDAO.buscarPorCompetencia(requerida.getCompetencia().getCodigo())) {
                if (factor.tieneMinimoPreguntas()) {
                    preguntas.addAll(factor.obtenerPreguntasActivas());
                }
            }
        }
        return preguntas;
    }

    /**
     * Un cuestionario activo por candidato, con su clave y con el tiempo máximo,
     * el plazo activo y la cantidad de accesos que salen de la configuración.
     */
    public void generarCuestionarios(List<CandidatoClaveDTO> claves, Evaluacion evaluacion) {
        int tiempoMaximo = parametroEntero(CLAVE_TIEMPO_MAXIMO);
        int plazoActivo = parametroEntero(CLAVE_PLAZO_ACTIVO);
        int maxAccesos = parametroEntero(CLAVE_MAX_ACCESOS);

        for (CandidatoClaveDTO clave : claves) {
            Candidato candidato = candidatoDAO.buscarPorNroCandidato(clave.nroCandidato());
            if (candidato == null) {
                throw new NoEncontradoException("No existe el candidato " + clave.nroCandidato());
            }
            Cuestionario cuestionario = new Cuestionario(candidato, clave.clave(),
                    EstadoActivo.getInstancia());
            cuestionario.setTiempoMaximo(tiempoMaximo);
            cuestionario.setPlazoActivo(plazoActivo);
            cuestionario.setMaxAccesos(maxAccesos);
            evaluacion.agregarCuestionario(cuestionario);
            cuestionarioDAO.guardar(cuestionario);
        }
    }

    // ---------- Paso 17: exportar a Excel ----------

    /**
     * Arma la planilla con los candidatos y sus claves. En la web "elegir la
     * carpeta" es la descarga del navegador, así que el archivo se genera en una
     * carpeta temporal y se devuelve para descargarlo.
     */
    public ArchivoDTO exportarClavesExcel(List<CandidatoClaveDTO> claves, String carpeta,
            String nombrePuesto) {
        if (claves == null || claves.isEmpty()) {
            throw new ReglaNegocioException("No hay candidatos para exportar");
        }
        // Mismo contenido que el informe de claves: datos del proceso, la grilla
        // de candidatos y la nota de confidencialidad
        List<List<String>> datos = new ArrayList<>();
        datos.add(List.of("Capit@l Humano - Lista de candidatos y claves de acceso"));
        datos.add(List.of("Puesto / función:", nombrePuesto));
        datos.add(List.of("Fecha de generación:",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
        datos.add(List.of("Total de candidatos:", String.valueOf(claves.size())));
        datos.add(List.of(""));
        datos.add(List.of("Nro Cand.", "Apellido", "Nombre", "Tipo Doc.", "Nro Documento",
                "Clave de Acceso"));
        for (CandidatoClaveDTO clave : claves) {
            datos.add(List.of(String.valueOf(clave.nroCandidato()), clave.apellido(), clave.nombre(),
                    clave.tipoDocumento(), clave.nroDocumento(), clave.clave()));
        }
        datos.add(List.of(""));
        datos.add(List.of("Documento de distribución restringida: las claves son de uso exclusivo "
                + "e intransferible de cada candidato."));

        String nombreArchivo = LocalDateTime.now().format(FORMATO_ARCHIVO) + "-"
                + normalizar(nombrePuesto) + ".xls";
        try {
            Path destino = (carpeta == null || carpeta.isBlank())
                    ? Files.createTempDirectory("capital-humano").resolve(nombreArchivo)
                    : Path.of(carpeta, nombreArchivo);
            exportadorExcel.exportar(datos, destino.toString());
            byte[] contenido = Files.readAllBytes(destino);
            Files.deleteIfExists(destino);
            return new ArchivoDTO(nombreArchivo, contenido);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el archivo de claves", e);
        }
    }

    /** El nombre del archivo es aaaa-mm-dd-hh-mm-NombreFunción.xls. */
    private String normalizar(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "Evaluacion";
        }
        return java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .trim()
                .replaceAll("\\s+", "-");
    }

    private Puesto buscarPuesto(String codigoPuesto) {
        Puesto puesto = puestoDAO.buscarPorCodigo(codigoPuesto);
        if (puesto == null) {
            throw new NoEncontradoException("No existe el puesto " + codigoPuesto);
        }
        return puesto;
    }

    private int parametroEntero(String clave) {
        Object valor = configuracionDAO.obtenerParametro(clave);
        if (valor == null) {
            throw new IllegalStateException("Falta el parámetro de configuración " + clave);
        }
        return Integer.parseInt(valor.toString().trim());
    }
}
