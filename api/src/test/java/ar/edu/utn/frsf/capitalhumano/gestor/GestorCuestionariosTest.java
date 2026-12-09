package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.config.ReglaNegocioException;
import ar.edu.utn.frsf.capitalhumano.dao.CuestionarioDAO;
import ar.edu.utn.frsf.capitalhumano.dao.IConfiguracionDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.BloquePreguntas;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.Cuestionario;
import ar.edu.utn.frsf.capitalhumano.dominio.calculo.CalculoPromedioFijo;
import ar.edu.utn.frsf.capitalhumano.dominio.calculo.CalculoPromedioPreguntas;
import ar.edu.utn.frsf.capitalhumano.dominio.calculo.EstrategiaCalculoPuntaje;
import ar.edu.utn.frsf.capitalhumano.dominio.OpcionEvaluacion;
import ar.edu.utn.frsf.capitalhumano.dominio.PreguntaCuestionario;
import ar.edu.utn.frsf.capitalhumano.dominio.PreguntaEvaluacion;
import ar.edu.utn.frsf.capitalhumano.dto.BloqueRespondidoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoCuestionarioDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CuestionarioWizardDTO;
import ar.edu.utn.frsf.capitalhumano.dto.RespuestaSeleccionadaDTO;

/** Pruebas unitarias de GestorCuestionarios (CU026): DAOs y Cuestionario simulados con Mockito. */
@ExtendWith(MockitoExtension.class)
class GestorCuestionariosTest {

    private static final int ID = 7;

    @Mock
    private CuestionarioDAO cuestionarioDAO;
    @Mock
    private IConfiguracionDAO configuracionDAO;
    @Mock
    private Cuestionario cuestionario;

    private GestorCuestionarios gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorCuestionarios(cuestionarioDAO, configuracionDAO);
    }

    private Candidato candidato() {
        Candidato c = new Candidato();
        c.setApellido("Perez");
        c.setNombre("Ana");
        return c;
    }

    /** Un bloque con una pregunta (id 11) que tiene una opcion (id 5). */
    private BloquePreguntas bloqueConUnaPregunta(int nro) {
        PreguntaEvaluacion pe = new PreguntaEvaluacion();
        pe.setEnunciado("¿Trabaja en equipo?");
        OpcionEvaluacion opcion = new OpcionEvaluacion(1, "Siempre", 10);
        opcion.setIdOpcionEvaluacion(5);
        pe.setOpciones(List.of(opcion));
        PreguntaCuestionario pc = new PreguntaCuestionario(pe, 1);
        pc.setIdPreguntaCuestionario(11);
        BloquePreguntas bloque = new BloquePreguntas(nro);
        bloque.agregarPregunta(pc);
        return bloque;
    }

    // ---------- recuperarCuestionario ----------

    @Test
    void recuperarCuestionarioInexistenteLanzaNoEncontrado() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(null);

        assertThrows(NoEncontradoException.class, () -> gestor.recuperarCuestionario(ID));
    }

    @Test
    void recuperarCuestionarioActivoNoLoActualizaYDevuelveDatos() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.obtenerEstado()).thenReturn("ACTIVO");
        when(cuestionario.getCandidato()).thenReturn(candidato());
        when(cuestionario.getIdCuestionario()).thenReturn(ID);
        when(cuestionario.getFechaHoraComienzo()).thenReturn(null);
        when(cuestionario.getTiempoMaximo()).thenReturn(45);
        when(configuracionDAO.obtenerInstrucciones()).thenReturn("Instrucciones");

        CandidatoCuestionarioDTO dto = gestor.recuperarCuestionario(ID);

        assertEquals("Perez, Ana", dto.nombreCandidato());
        assertEquals("ACTIVO", dto.estado());
        assertEquals(45, dto.tiempoRestante());
        assertEquals("Instrucciones", dto.instrucciones());
        verify(cuestionario).verificarVencimiento();
        verify(cuestionarioDAO, never()).actualizar(cuestionario);
    }

    @Test
    void recuperarCuestionarioVencidoGuardaElCambioDeEstado() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.obtenerEstado()).thenReturn("INCOMPLETO");
        when(cuestionario.getCandidato()).thenReturn(candidato());
        when(cuestionario.getFechaHoraComienzo()).thenReturn(null);
        when(cuestionario.getTiempoMaximo()).thenReturn(30);

        gestor.recuperarCuestionario(ID);

        verify(cuestionarioDAO).actualizar(cuestionario);
    }

    @Test
    void recuperarCuestionarioSinContestarTambienSeGuarda() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.obtenerEstado()).thenReturn("SIN_CONTESTAR");
        when(cuestionario.getCandidato()).thenReturn(candidato());
        when(cuestionario.getFechaHoraComienzo()).thenReturn(null);

        gestor.recuperarCuestionario(ID);

        verify(cuestionarioDAO).actualizar(cuestionario);
    }

    @Test
    void tiempoRestanteEsCeroSiSePasoElTiempoMaximo() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.obtenerEstado()).thenReturn("EN_PROCESO");
        when(cuestionario.getCandidato()).thenReturn(candidato());
        when(cuestionario.getFechaHoraComienzo()).thenReturn(LocalDateTime.now().minusMinutes(120));
        when(cuestionario.getTiempoMaximo()).thenReturn(30);

        assertEquals(0, gestor.recuperarCuestionario(ID).tiempoRestante());
    }

    @Test
    void tiempoRestanteDescuentaLoYaUsado() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.obtenerEstado()).thenReturn("EN_PROCESO");
        when(cuestionario.getCandidato()).thenReturn(candidato());
        when(cuestionario.getFechaHoraComienzo()).thenReturn(LocalDateTime.now().minusMinutes(10));
        when(cuestionario.getTiempoMaximo()).thenReturn(30);

        int restante = gestor.recuperarCuestionario(ID).tiempoRestante();

        assertTrue(restante >= 19 && restante <= 20, "restante = " + restante);
    }

    // ---------- comenzar ----------

    @Test
    void comenzarVencidoLanzaReglaDeNegocio() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(false);

        assertThrows(ReglaNegocioException.class, () -> gestor.comenzar(ID));
        verify(cuestionario, never()).ingresar(anyInt());
    }

    @Test
    void comenzarArmaElWizardConElPrimerBloquePendiente() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(configuracionDAO.obtenerCantidadPreguntasPorBloque()).thenReturn(5);
        when(cuestionario.obtenerEstado()).thenReturn("EN_PROCESO");
        BloquePreguntas bloque = bloqueConUnaPregunta(1);
        when(cuestionario.getBloques()).thenReturn(List.of(bloque));
        when(cuestionario.primerBloqueSinResponder()).thenReturn(bloque);
        when(cuestionario.getIdCuestionario()).thenReturn(ID);

        CuestionarioWizardDTO wizard = gestor.comenzar(ID);

        verify(cuestionario).ingresar(5);
        verify(cuestionarioDAO).actualizar(cuestionario);
        assertEquals(1, wizard.nroBloqueActual());
        assertEquals(1, wizard.cantidadBloquesTotales());
        assertEquals("¿Trabaja en equipo?", wizard.preguntas().get(0).enunciado());
        assertEquals(5, wizard.preguntas().get(0).opciones().get(0).idOpcion());
        assertFalse(wizard.terminado());
    }

    @Test
    void comenzarConExcesoDeAccesosGuardaYLanzaError() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(configuracionDAO.obtenerCantidadPreguntasPorBloque()).thenReturn(5);
        when(cuestionario.obtenerEstado()).thenReturn("INCOMPLETO");

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> gestor.comenzar(ID));

        assertTrue(e.getMessage().contains("accesos"));
        verify(cuestionarioDAO).actualizar(cuestionario);
    }

    @Test
    void comenzarSinBloquesPendientesDevuelveWizardTerminado() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(configuracionDAO.obtenerCantidadPreguntasPorBloque()).thenReturn(5);
        when(cuestionario.obtenerEstado()).thenReturn("COMPLETO");
        when(cuestionario.getBloques()).thenReturn(List.of());
        when(cuestionario.primerBloqueSinResponder()).thenReturn(null);

        assertTrue(gestor.comenzar(ID).terminado());
    }

    // ---------- responderBloque ----------

    @Test
    void responderBloqueConCuestionarioVencidoLanzaError() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(false);

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 1, List.of());
        assertThrows(ReglaNegocioException.class, () -> gestor.responderBloque(dto));
    }

    @Test
    void responderBloqueInexistenteLanzaNoEncontrado() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(cuestionario.buscarBloque(9)).thenReturn(null);

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 9, List.of());
        assertThrows(NoEncontradoException.class, () -> gestor.responderBloque(dto));
    }

    @Test
    void responderBloqueYaRespondidoLanzaReglaDeNegocio() {
        BloquePreguntas respondido = bloqueConUnaPregunta(1);
        respondido.setRespondido(true);
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(cuestionario.buscarBloque(1)).thenReturn(respondido);

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 1, List.of(new RespuestaSeleccionadaDTO(11, 5)));
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> gestor.responderBloque(dto));

        assertTrue(e.getMessage().contains("ya fue respondido"));
        verify(cuestionario, never()).responderBloque(anyInt(), anyMap());
    }

    @Test
    void responderUnBloqueSalteandoElOrdenLanzaReglaDeNegocio() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(cuestionario.buscarBloque(2)).thenReturn(bloqueConUnaPregunta(2));
        when(cuestionario.primerBloqueSinResponder()).thenReturn(bloqueConUnaPregunta(1));

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 2, List.of(new RespuestaSeleccionadaDTO(11, 5)));
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> gestor.responderBloque(dto));

        assertTrue(e.getMessage().contains("en orden"));
        verify(cuestionario, never()).responderBloque(anyInt(), anyMap());
    }

    @Test
    void responderBloqueIncompletoInformaLasPreguntasSinResponder() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(cuestionario.buscarBloque(1)).thenReturn(bloqueConUnaPregunta(1));

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 1, null);
        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> gestor.responderBloque(dto));

        assertEquals(2, e.getErrores().size());
        assertTrue(e.getErrores().get(1).startsWith("Pregunta 1"));
        verify(cuestionario, never()).responderBloque(anyInt(), anyMap());
    }

    @Test
    void responderUltimoBloqueCalculaResultadosYGuarda() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(cuestionario.buscarBloque(1)).thenReturn(bloqueConUnaPregunta(1));
        when(cuestionario.obtenerEstado()).thenReturn("COMPLETO");
        when(cuestionario.getBloques()).thenReturn(List.of());
        when(cuestionario.primerBloqueSinResponder()).thenReturn(null);

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 1, List.of(new RespuestaSeleccionadaDTO(11, 5)));
        CuestionarioWizardDTO wizard = gestor.responderBloque(dto);

        verify(cuestionario).responderBloque(1, Map.of(11, 5));
        verify(cuestionario).calcularPuntaje();
        verify(cuestionarioDAO).actualizar(cuestionario);
        assertTrue(wizard.terminado());
    }

    @Test
    void responderBloqueIntermedioNoCalculaResultados() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        BloquePreguntas bloque = bloqueConUnaPregunta(1);
        when(cuestionario.buscarBloque(1)).thenReturn(bloque);
        when(cuestionario.obtenerEstado()).thenReturn("EN_PROCESO");
        when(cuestionario.getBloques()).thenReturn(List.of(bloque, bloqueConUnaPregunta(2)));
        when(cuestionario.primerBloqueSinResponder()).thenReturn(bloque, bloqueConUnaPregunta(2));

        BloqueRespondidoDTO dto = new BloqueRespondidoDTO(ID, 1, List.of(new RespuestaSeleccionadaDTO(11, 5)));
        CuestionarioWizardDTO wizard = gestor.responderBloque(dto);

        verify(cuestionario, never()).calcularPuntaje();
        assertEquals(2, wizard.nroBloqueActual());
    }

    // ---------- validarBloqueCompleto / tiempo ----------

    private void prepararRespuestaDelBloque1() {
        BloquePreguntas bloque = bloqueConUnaPregunta(1);
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.estaActivo()).thenReturn(true);
        when(cuestionario.buscarBloque(1)).thenReturn(bloque);
        when(cuestionario.obtenerEstado()).thenReturn("EN_PROCESO");
        when(cuestionario.getBloques()).thenReturn(List.of(bloque));
        when(cuestionario.primerBloqueSinResponder()).thenReturn(bloque, (BloquePreguntas) null);
    }

    @Test
    void responderBloqueUsaLaEstrategiaConfigurada() {
        prepararRespuestaDelBloque1();
        when(configuracionDAO.obtenerEstrategiaCalculo()).thenReturn("PROMEDIO_PREGUNTAS");

        gestor.responderBloque(new BloqueRespondidoDTO(ID, 1, List.of(new RespuestaSeleccionadaDTO(11, 5))));

        ArgumentCaptor<EstrategiaCalculoPuntaje> captor = ArgumentCaptor.forClass(EstrategiaCalculoPuntaje.class);
        verify(cuestionario).setEstrategiaCalculo(captor.capture());
        assertTrue(captor.getValue() instanceof CalculoPromedioPreguntas);
    }

    @Test
    void sinEstrategiaConfiguradaSeUsaLaDePorDefecto() {
        prepararRespuestaDelBloque1();
        when(configuracionDAO.obtenerEstrategiaCalculo()).thenReturn(null);

        gestor.responderBloque(new BloqueRespondidoDTO(ID, 1, List.of(new RespuestaSeleccionadaDTO(11, 5))));

        ArgumentCaptor<EstrategiaCalculoPuntaje> captor = ArgumentCaptor.forClass(EstrategiaCalculoPuntaje.class);
        verify(cuestionario).setEstrategiaCalculo(captor.capture());
        assertTrue(captor.getValue() instanceof CalculoPromedioFijo);
    }

    @Test
    void estrategiaConfiguradaInexistenteLanzaIllegalState() {
        when(configuracionDAO.obtenerEstrategiaCalculo()).thenReturn("NO_EXISTE");

        assertThrows(IllegalStateException.class, () -> gestor.elegirEstrategiaCalculo());
    }

    @Test
    void validarBloqueCompletoDevuelveTrueSoloSiRespondioTodo() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.buscarBloque(1)).thenReturn(bloqueConUnaPregunta(1));

        assertTrue(gestor.validarBloqueCompleto(
                new BloqueRespondidoDTO(ID, 1, List.of(new RespuestaSeleccionadaDTO(11, 5)))));
        assertFalse(gestor.validarBloqueCompleto(new BloqueRespondidoDTO(ID, 1, List.of())));
    }

    @Test
    void validarBloqueCompletoDeBloqueInexistenteEsFalso() {
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(cuestionario);
        when(cuestionario.buscarBloque(3)).thenReturn(null);

        assertFalse(gestor.validarBloqueCompleto(new BloqueRespondidoDTO(ID, 3, List.of())));
    }

    @Test
    void calcularResultadosDelegaEnElCuestionario() {
        gestor.calcularResultados(cuestionario);

        verify(cuestionario).calcularPuntaje();
    }

    @Test
    void verificarTiempoMaximoSinComienzoEsFalso() {
        when(cuestionario.getFechaHoraComienzo()).thenReturn(null);

        assertFalse(gestor.verificarTiempoMaximo(cuestionario));
    }

    @Test
    void verificarTiempoMaximoDetectaSiSePaso() {
        when(cuestionario.getFechaHoraComienzo()).thenReturn(LocalDateTime.now().minusMinutes(50));
        when(cuestionario.getTiempoMaximo()).thenReturn(30);

        assertTrue(gestor.verificarTiempoMaximo(cuestionario));
    }

    @Test
    void verificarTiempoMaximoDentroDelPlazoEsFalso() {
        when(cuestionario.getFechaHoraComienzo()).thenReturn(LocalDateTime.now().minusMinutes(5));
        when(cuestionario.getTiempoMaximo()).thenReturn(30);

        assertFalse(gestor.verificarTiempoMaximo(cuestionario));
    }
}
