package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dao.FactorDAO;
import ar.edu.utn.frsf.capitalhumano.dao.PreguntaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.Factor;
import ar.edu.utn.frsf.capitalhumano.dominio.Pregunta;
import ar.edu.utn.frsf.capitalhumano.dto.FiltroPreguntaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PonderacionOpcionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PreguntaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PreguntaDetalleDTO;

/** Pruebas unitarias de GestorPreguntas (CU020 a CU023) con los DAO simulados. */
@ExtendWith(MockitoExtension.class)
class GestorPreguntasTest {

    private static final String CODIGO = "P00001";

    @Mock
    private PreguntaDAO preguntaDAO;
    @Mock
    private FactorDAO factorDAO;
    @Mock
    private CompetenciaDAO competenciaDAO;
    @Mock
    private GestorAuditoria gestorAuditoria;

    private GestorPreguntas gestor;
    private Factor factor;

    @BeforeEach
    void preparar() {
        gestor = new GestorPreguntas(preguntaDAO, factorDAO, competenciaDAO, gestorAuditoria);
        Competencia competencia = new Competencia();
        competencia.setCodigo("C001");
        competencia.setNombre("LIDERAZGO");
        factor = new Factor();
        factor.setCodigo("F001");
        factor.setNombre("DELEGACION");
        factor.setCompetencia(competencia);
    }

    private Pregunta preguntaGuardada() {
        Pregunta p = new Pregunta("NOMBRE ORIGINAL", "ENUNCIADO ORIGINAL", "DESC", factor);
        p.setCodigo(CODIGO);
        p.agregarOpcion(1, "SI", 6);
        p.agregarOpcion(2, "NO", 4);
        return p;
    }

    private PreguntaDetalleDTO datos(String nombre, String enunciado, String descripcion, Double p1, Double p2) {
        return new PreguntaDetalleDTO(CODIGO, nombre, enunciado, descripcion, "C001", "F001",
                List.of(new PonderacionOpcionDTO(1, "XX", p1), new PonderacionOpcionDTO(2, "YY", p2)));
    }

    // ---------- CU020 / CU021 ----------

    @Test
    @DisplayName("CU020: arma la grilla con competencia, factor y nombre")
    void buscarPreguntasArmaLaGrilla() {
        when(preguntaDAO.buscarPorFiltros("C001", null, "ORIG")).thenReturn(List.of(preguntaGuardada()));

        List<PreguntaDTO> resultado = gestor.buscarPreguntas(new FiltroPreguntaDTO("C001", null, "ORIG"));

        assertEquals(1, resultado.size());
        assertEquals("LIDERAZGO", resultado.get(0).nombreCompetencia());
        assertEquals("DELEGACION", resultado.get(0).nombreFactor());
        assertEquals("NOMBRE ORIGINAL", resultado.get(0).nombrePregunta());
    }

    @Test
    @DisplayName("CU021: guarda la pregunta cuando los datos son válidos")
    void altaPreguntaValidaGuarda() {
        when(factorDAO.buscarPorCodigo("F001")).thenReturn(factor);

        List<String> errores = gestor.altaPregunta(datos("NUEVA", "ENUNCIADO", null, 5.0, 5.0));

        assertTrue(errores.isEmpty());
        verify(preguntaDAO).guardar(any(Pregunta.class));
    }

    @Test
    @DisplayName("CU021: acepta preguntas tan largas como los ejemplos del enunciado")
    void altaPreguntaConEnunciadoLargoComoLosEjemplos() {
        when(factorDAO.buscarPorCodigo("F001")).thenReturn(factor);
        String enunciado = "Cuando un integrante de su equipo comete un error frente a un cliente, "
                + "¿cuál es su primera reacción y cómo lo acompaña después?";

        List<String> errores = gestor.altaPregunta(datos("NUEVA", enunciado, "D".repeat(110), 5.0, 5.0));

        assertTrue(enunciado.length() > 100);
        assertTrue(errores.isEmpty());
        verify(preguntaDAO).guardar(any(Pregunta.class));
    }

    @Test
    @DisplayName("CU021: informa todos los errores juntos y no guarda")
    void altaPreguntaConErroresNoGuarda() {
        when(factorDAO.buscarPorCodigo("F001")).thenReturn(factor);

        List<String> errores = gestor.altaPregunta(datos("", "ENUNCIADO", null, 5.0, 3.0));

        assertTrue(errores.size() >= 2);
        verify(preguntaDAO, never()).guardar(any());
    }

    @Test
    @DisplayName("CU021: rechaza una pregunta repetida en el factor")
    void altaPreguntaRepetida() {
        when(factorDAO.buscarPorCodigo("F001")).thenReturn(factor);
        when(preguntaDAO.existePregunta("C001", "F001", "NUEVA", "ENUNCIADO")).thenReturn(true);

        List<String> errores = gestor.altaPregunta(datos("NUEVA", "ENUNCIADO", null, 5.0, 5.0));

        assertTrue(errores.contains("Ya existe una pregunta definida para esta competencia y factor"));
        verify(preguntaDAO, never()).guardar(any());
    }

    @Test
    @DisplayName("Las ponderaciones válidas suman 10 y no son negativas")
    void validarPonderaciones() {
        assertTrue(gestor.validarPonderaciones(List.of(
                new PonderacionOpcionDTO(1, "A", 7.5), new PonderacionOpcionDTO(2, "B", 2.5))));
        assertFalse(gestor.validarPonderaciones(List.of(
                new PonderacionOpcionDTO(1, "A", 12.0), new PonderacionOpcionDTO(2, "B", -2.0))));
        assertFalse(gestor.validarPonderaciones(List.of(
                new PonderacionOpcionDTO(1, "A", 10.0))));
    }

    // ---------- CU022 ----------

    @Test
    @DisplayName("CU022: devuelve los datos actuales para precargar la pantalla")
    void obtenerPregunta() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        PreguntaDetalleDTO dto = gestor.obtenerPregunta(CODIGO);

        assertEquals("C001", dto.codigoCompetencia());
        assertEquals("F001", dto.codigoFactor());
        assertEquals(2, dto.opciones().size());
    }

    @Test
    @DisplayName("CU022: una pregunta inexistente o dada de baja no se encuentra")
    void obtenerPreguntaInexistenteOEliminada() {
        when(preguntaDAO.buscarPorCodigo("NOEXISTE")).thenReturn(null);
        Pregunta eliminada = preguntaGuardada();
        eliminada.setEliminado(true);
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(eliminada);

        assertThrows(NoEncontradoException.class, () -> gestor.obtenerPregunta("NOEXISTE"));
        assertThrows(NoEncontradoException.class, () -> gestor.obtenerPregunta(CODIGO));
    }

    /** modificarPregunta toma el código de los datos: acá se lo pone a los datos de cada caso. */
    private List<String> modificar(String codigo, PreguntaDetalleDTO datos) {
        return gestor.modificarPregunta(new PreguntaDetalleDTO(codigo, datos.nombrePregunta(), datos.enunciado(),
                datos.descripcion(), datos.codigoCompetencia(), datos.codigoFactor(), datos.opciones()));
    }

    @Test
    @DisplayName("CU022: modifica los datos y las ponderaciones")
    void modificarPreguntaValida() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        List<String> errores = modificar(CODIGO, datos("  NUEVO NOMBRE ", "NUEVO ENUNCIADO", "  ", 3.0, 7.0));

        assertTrue(errores.isEmpty());
        ArgumentCaptor<Pregunta> captor = ArgumentCaptor.forClass(Pregunta.class);
        verify(preguntaDAO).actualizar(captor.capture());
        Pregunta guardada = captor.getValue();
        assertEquals("NUEVO NOMBRE", guardada.getNombre());
        assertEquals("NUEVO ENUNCIADO", guardada.getEnunciado());
        assertEquals(null, guardada.getDescripcion());
        assertEquals(3.0, guardada.getOpciones().get(0).getPonderacion());
        assertEquals(7.0, guardada.getOpciones().get(1).getPonderacion());
    }

    @Test
    @DisplayName("CU022: el orden y la descripción de las opciones son de solo lectura")
    void modificarNoCambiaDescripcionNiOrdenDeOpciones() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        modificar(CODIGO, datos("NOMBRE", "ENUNCIADO", null, 5.0, 5.0));

        ArgumentCaptor<Pregunta> captor = ArgumentCaptor.forClass(Pregunta.class);
        verify(preguntaDAO).actualizar(captor.capture());
        assertEquals("SI", captor.getValue().getOpciones().get(0).getDescripcion());
        assertEquals("NO", captor.getValue().getOpciones().get(1).getDescripcion());
        assertEquals(2, captor.getValue().getOpciones().get(1).getOrdenVisualizacion());
    }

    @Test
    @DisplayName("CU022: blanquear campos informa todas las omisiones juntas")
    void modificarConCamposVacios() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        List<String> errores = modificar(CODIGO, datos("", " ", null, 5.0, 5.0));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("Nombre de Pregunta"));
        assertTrue(errores.get(0).contains("Pregunta"));
        verify(preguntaDAO, never()).actualizar(any());
    }

    @Test
    @DisplayName("CU022: informa los campos que exceden su longitud máxima")
    void modificarConLongitudExcedida() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        List<String> errores = modificar(CODIGO,
                datos("N".repeat(41), "E".repeat(256), "D".repeat(256), 5.0, 5.0));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("Nombre de Pregunta"));
        assertTrue(errores.get(0).contains("Descripción"));
        verify(preguntaDAO, never()).actualizar(any());
    }

    @Test
    @DisplayName("CU022: rechaza ponderaciones que no suman 10")
    void modificarConPonderacionesQueNoSuman10() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        List<String> errores = modificar(CODIGO, datos("NOMBRE", "ENUNCIADO", null, 5.0, 3.0));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("Suma actual: 8"));
        verify(preguntaDAO, never()).actualizar(any());
    }

    @Test
    @DisplayName("CU022: rechaza ponderaciones negativas o vacías")
    void modificarConPonderacionesInvalidas() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        List<String> errores = modificar(CODIGO, datos("NOMBRE", "ENUNCIADO", null, -1.0, null));

        assertTrue(errores.contains("Las ponderaciones deben ser números mayores o iguales a 0"));
        verify(preguntaDAO, never()).actualizar(any());
    }

    @Test
    @DisplayName("CU022: rechaza nombre o enunciado que ya tiene otra pregunta del factor")
    void modificarConPreguntaRepetida() {
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());
        when(preguntaDAO.existeOtraPregunta("C001", "F001", "REPETIDA", "ENUNCIADO", CODIGO)).thenReturn(true);

        List<String> errores = modificar(CODIGO, datos("REPETIDA", "ENUNCIADO", null, 5.0, 5.0));

        assertEquals(List.of("Ya existe una pregunta definida para esta competencia y factor"), errores);
        verify(preguntaDAO, never()).actualizar(any());
    }

    @Test
    @DisplayName("CU022: modificar una pregunta inexistente falla")
    void modificarPreguntaInexistente() {
        when(preguntaDAO.buscarPorCodigo("NOEXISTE")).thenReturn(null);

        assertThrows(NoEncontradoException.class,
                () -> modificar("NOEXISTE", datos("N", "E", null, 5.0, 5.0)));
        verify(preguntaDAO, never()).actualizar(any());
    }

    // ---------- CU023 ----------

    @Test
    @DisplayName("CU023: da de baja la pregunta y registra la auditoría")
    void bajaPreguntaRegistraAuditoria() {
        Consultor consultor = new Consultor("jperez");
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(preguntaGuardada());

        String nombre = gestor.bajaPregunta(CODIGO, consultor);

        assertEquals("NOMBRE ORIGINAL", nombre);
        verify(preguntaDAO).eliminar(CODIGO);
        verify(gestorAuditoria).registrarBaja(eq(consultor), eq("Pregunta P00001 - NOMBRE ORIGINAL"),
                any(LocalDateTime.class));
    }

    @Test
    @DisplayName("CU023: no se puede dar de baja una pregunta inexistente ni ya eliminada")
    void bajaPreguntaInexistenteOEliminada() {
        Pregunta eliminada = preguntaGuardada();
        eliminada.setEliminado(true);
        when(preguntaDAO.buscarPorCodigo("NOEXISTE")).thenReturn(null);
        when(preguntaDAO.buscarPorCodigo(CODIGO)).thenReturn(eliminada);
        Consultor consultor = new Consultor("jperez");

        assertThrows(NoEncontradoException.class, () -> gestor.bajaPregunta("NOEXISTE", consultor));
        assertThrows(NoEncontradoException.class, () -> gestor.bajaPregunta(CODIGO, consultor));
        verify(preguntaDAO, never()).eliminar(anyString());
        verify(gestorAuditoria, never()).registrarBaja(any(), anyString(), any());
    }
}
