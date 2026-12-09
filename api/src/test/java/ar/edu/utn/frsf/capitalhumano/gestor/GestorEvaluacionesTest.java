package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.Cuestionario;
import ar.edu.utn.frsf.capitalhumano.dominio.Evaluacion;
import ar.edu.utn.frsf.capitalhumano.dominio.Factor;
import ar.edu.utn.frsf.capitalhumano.dominio.Pregunta;
import ar.edu.utn.frsf.capitalhumano.dominio.Puesto;
import ar.edu.utn.frsf.capitalhumano.dto.ArchivoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoClaveDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoGestionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaEvaluableDTO;
import ar.edu.utn.frsf.capitalhumano.externo.IExportadorExcel;

/** Tests de CU025 (evaluar candidatos) sobre GestorEvaluaciones. */
@ExtendWith(MockitoExtension.class)
class GestorEvaluacionesTest {

    @Mock
    private CandidatoDAO candidatoDAO;
    @Mock
    private PuestoDAO puestoDAO;
    @Mock
    private EvaluacionDAO evaluacionDAO;
    @Mock
    private CuestionarioDAO cuestionarioDAO;
    @Mock
    private FactorDAO factorDAO;
    @Mock
    private IConfiguracionDAO configuracionDAO;
    @Mock
    private IExportadorExcel exportadorExcel;

    private GestorEvaluaciones gestor;
    private Candidato candidato;
    private Puesto puesto;
    private Consultor consultor;

    @BeforeEach
    void preparar() {
        gestor = new GestorEvaluaciones(candidatoDAO, puestoDAO, evaluacionDAO, cuestionarioDAO, factorDAO,
                configuracionDAO, exportadorExcel);
        candidato = new Candidato();
        candidato.setNroCandidato(1);
        candidato.setApellido("Sosa");
        candidato.setNombre("Lucía");
        puesto = new Puesto();
        puesto.setCodigo("P01");
        puesto.setNombre("Analista");
        puesto.agregarCompetenciaRequerida(new Competencia("C01", "Liderazgo"), 3);
        consultor = new Consultor("consultor");
    }

    private CandidatoClaveDTO clave(int nro, String clave) {
        return new CandidatoClaveDTO(nro, "Sosa", "Lucía", "DNI", "30000001", clave);
    }

    private Factor factorConPreguntas(int cantidad) {
        Factor factor = new Factor("F1", "Escucha");
        for (int i = 0; i < cantidad; i++) {
            Pregunta pregunta = new Pregunta();
            pregunta.setCodigo("PR" + i);
            factor.agregarPregunta(pregunta);
        }
        return factor;
    }

    // ---------- 6.A ----------

    @Test
    void candidatoInexistenteNoTieneCuestionarioActivo() {
        when(candidatoDAO.buscarPorNroCandidato(9)).thenReturn(null);

        assertFalse(gestor.tieneCuestionarioActivo(9));
    }

    @Test
    void tieneCuestionarioActivoSegunElDao() {
        when(candidatoDAO.buscarPorNroCandidato(1)).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(new Cuestionario());

        assertTrue(gestor.tieneCuestionarioActivo(1));
    }

    @Test
    void candidatoSinCuestionarioActivoPuedeEvaluarse() {
        when(candidatoDAO.buscarPorNroCandidato(1)).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(null);

        assertFalse(gestor.tieneCuestionarioActivo(1));
    }

    // ---------- 9 ----------

    @Test
    void competenciaEvaluableSiTieneUnFactorConDosPreguntas() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(factorDAO.buscarPorCompetencia("C01")).thenReturn(List.of(factorConPreguntas(2)));

        List<CompetenciaEvaluableDTO> resultado = gestor.validarCompetenciasEvaluables("P01");

        assertEquals(1, resultado.size());
        assertTrue(resultado.get(0).evaluable());
        assertEquals("Liderazgo", resultado.get(0).nombreCompetencia());
    }

    @Test
    void competenciaConUnaSolaPreguntaNoEsEvaluable() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(factorDAO.buscarPorCompetencia("C01")).thenReturn(List.of(factorConPreguntas(1)));

        assertFalse(gestor.validarCompetenciasEvaluables("P01").get(0).evaluable());
    }

    @Test
    void puestoInexistenteLanzaNoEncontrado() {
        when(puestoDAO.buscarPorCodigo("X")).thenReturn(null);

        assertThrows(NoEncontradoException.class, () -> gestor.validarCompetenciasEvaluables("X"));
    }

    // ---------- 11 ----------

    @Test
    void generaUnaClaveValidaPorCandidato() {
        List<CandidatoClaveDTO> claves = gestor.generarClaves(List.of(
                new CandidatoGestionDTO(1, "Sosa", "Lucía", "DNI", "30000001"),
                new CandidatoGestionDTO(2, "Paz", "Juan", "DNI", "30000002")));

        assertEquals(2, claves.size());
        assertTrue(gestor.validarClaves(claves).isEmpty());
        assertEquals("Lucía", claves.get(0).nombre());
    }

    // ---------- validación de claves en el servidor ----------

    @Test
    void validarClavesAceptaClavesBienFormadas() {
        assertTrue(gestor.validarClaves(List.of(clave(1, "Ab3dEf7h"), clave(2, "ACT00006"))).isEmpty());
    }

    @Test
    void validarClavesRechazaClaveNulaCortaOConSimbolos() {
        List<String> errores = gestor.validarClaves(List.of(clave(1, null), clave(2, "abc"), clave(3, "abcd efg")));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("con letras y dígitos"));
    }

    @Test
    void validarClavesRechazaClaveSoloConLetrasOSoloConDigitos() {
        List<String> errores = gestor.validarClaves(List.of(clave(1, "jctQidDH"), clave(2, "12345678")));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("con letras y dígitos"));
    }

    @Test
    void laClaveGeneradaSiempreTieneLetrasYDigitos() {
        for (int i = 0; i < 500; i++) {
            String clave = gestor.generarClaveAleatoria();
            assertEquals(8, clave.length());
            assertTrue(clave.chars().anyMatch(Character::isLetter), "sin letras: " + clave);
            assertTrue(clave.chars().anyMatch(Character::isDigit), "sin dígitos: " + clave);
            assertTrue(clave.chars().allMatch(Character::isLetterOrDigit), "con símbolos: " + clave);
        }
    }

    @Test
    void validarClavesRechazaClavesYCandidatosRepetidos() {
        List<String> errores = gestor.validarClaves(List.of(clave(1, "Ab3dEf7h"), clave(1, "Ab3dEf7h")));

        assertEquals(2, errores.size());
        assertTrue(errores.get(0).contains("repetirse la clave"));
        assertTrue(errores.get(1).contains("repetirse un candidato"));
    }

    // ---------- 13 ----------

    @Test
    void evaluarSinCandidatosLanzaReglaDeNegocio() {
        assertThrows(ReglaNegocioException.class, () -> gestor.evaluarCandidatos(List.of(), "P01", consultor));
        assertThrows(ReglaNegocioException.class, () -> gestor.evaluarCandidatos(null, "P01", consultor));
    }

    @Test
    void evaluarConClaveInvalidaLanzaErroresDeValidacion() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);

        List<CandidatoClaveDTO> claves = List.of(clave(1, "corta"));
        assertThrows(ErroresValidacionException.class, () -> gestor.evaluarCandidatos(claves, "P01", consultor));
        verify(evaluacionDAO, never()).guardar(any());
    }

    @Test
    void evaluarCandidatoQueYaTieneCuestionarioLanzaReglaDeNegocio() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(candidatoDAO.buscarPorNroCandidato(1)).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(new Cuestionario());

        List<CandidatoClaveDTO> claves = List.of(clave(1, "Ab3dEf7h"));
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> gestor.evaluarCandidatos(claves, "P01", consultor));

        assertTrue(e.getMessage().contains("no pueden ser evaluados nuevamente"));
    }

    @Test
    void evaluarConCompetenciaNoEvaluableLanzaReglaDeNegocio() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(candidatoDAO.buscarPorNroCandidato(1)).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(null);
        when(factorDAO.buscarPorCompetencia("C01")).thenReturn(List.of(factorConPreguntas(1)));

        List<CandidatoClaveDTO> claves = List.of(clave(1, "Ab3dEf7h"));
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> gestor.evaluarCandidatos(claves, "P01", consultor));

        assertTrue(e.getMessage().contains("Liderazgo"));
    }

    @Test
    void evaluarCandidatosGuardaLaEvaluacionYUnCuestionarioPorCandidato() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(candidatoDAO.buscarPorNroCandidato(1)).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(null);
        when(factorDAO.buscarPorCompetencia("C01")).thenReturn(List.of(factorConPreguntas(2)));
        when(configuracionDAO.obtenerParametro("tiempo_maximo_minutos")).thenReturn("60");
        when(configuracionDAO.obtenerParametro("plazo_activo_dias")).thenReturn("7");
        when(configuracionDAO.obtenerParametro("max_accesos")).thenReturn(" 3 ");

        gestor.evaluarCandidatos(List.of(clave(1, "Ab3dEf7h")), "P01", consultor);

        verify(evaluacionDAO).guardar(any(Evaluacion.class));
        verify(cuestionarioDAO).guardar(any(Cuestionario.class));
    }

    @Test
    void generarCuestionariosConCandidatoInexistenteLanzaNoEncontrado() {
        when(configuracionDAO.obtenerParametro(anyString())).thenReturn("1");
        when(candidatoDAO.buscarPorNroCandidato(1)).thenReturn(null);

        Evaluacion evaluacion = new Evaluacion(puesto, consultor);
        List<CandidatoClaveDTO> claves = List.of(clave(1, "Ab3dEf7h"));
        assertThrows(NoEncontradoException.class, () -> gestor.generarCuestionarios(claves, evaluacion));
    }

    @Test
    void faltaUnParametroDeConfiguracionLanzaIllegalState() {
        when(configuracionDAO.obtenerParametro("tiempo_maximo_minutos")).thenReturn(null);

        Evaluacion evaluacion = new Evaluacion(puesto, consultor);
        List<CandidatoClaveDTO> claves = List.of(clave(1, "Ab3dEf7h"));
        assertThrows(IllegalStateException.class, () -> gestor.generarCuestionarios(claves, evaluacion));
    }

    // ---------- 17 ----------

    @Test
    void exportarSinClavesLanzaReglaDeNegocio() {
        assertThrows(ReglaNegocioException.class, () -> gestor.exportarClavesExcel(List.of(), null, "Analista"));
    }

    @Test
    void exportarClavesGeneraElArchivoConElNombreNormalizado() {
        doAnswer(invocacion -> {
            Files.write(Path.of(invocacion.getArgument(1, String.class)), new byte[] {1, 2, 3});
            return null;
        }).when(exportadorExcel).exportar(any(), anyString());

        ArchivoDTO archivo = gestor.exportarClavesExcel(List.of(clave(1, "Ab3dEf7h")), null, "Líder de Proyecto");

        assertTrue(archivo.nombre().endsWith("-Lider-de-Proyecto.xls"));
        assertEquals(3, archivo.contenido().length);
    }

    @Test
    void exportarSinNombreDePuestoUsaUnNombreGenerico() {
        doAnswer(invocacion -> {
            Files.write(Path.of(invocacion.getArgument(1, String.class)), new byte[] {1});
            return null;
        }).when(exportadorExcel).exportar(any(), anyString());

        ArchivoDTO archivo = gestor.exportarClavesExcel(List.of(clave(1, "Ab3dEf7h")), null, " ");

        assertTrue(archivo.nombre().endsWith("-Evaluacion.xls"));
    }
}
