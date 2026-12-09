package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.config.ReglaNegocioException;
import ar.edu.utn.frsf.capitalhumano.dao.CuestionarioDAO;
import ar.edu.utn.frsf.capitalhumano.dao.EvaluacionDAO;
import ar.edu.utn.frsf.capitalhumano.dao.PuestoDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.Cuestionario;
import ar.edu.utn.frsf.capitalhumano.dominio.Evaluacion;
import ar.edu.utn.frsf.capitalhumano.dominio.Puesto;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoDocumento;
import ar.edu.utn.frsf.capitalhumano.dto.ArchivoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.EvaluacionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.InformeDTO;
import ar.edu.utn.frsf.capitalhumano.dto.OrdenMeritoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf.capitalhumano.externo.IImpresora;

/** Tests de CU028 (orden de mérito) sobre GestorReportes. */
@ExtendWith(MockitoExtension.class)
class GestorReportesTest {

    @Mock
    private PuestoDAO puestoDAO;
    @Mock
    private EvaluacionDAO evaluacionDAO;
    @Mock
    private CuestionarioDAO cuestionarioDAO;
    @Mock
    private IImpresora impresora;

    private GestorReportes gestor;
    private Puesto puesto;
    private Evaluacion evaluacion;

    @BeforeEach
    void preparar() {
        gestor = new GestorReportes(puestoDAO, evaluacionDAO, cuestionarioDAO, impresora);
        puesto = new Puesto();
        puesto.setCodigo("P01");
        puesto.setNombre("Analista");
        puesto.setEmpresa("ACME");
        puesto.agregarCompetenciaRequerida(new Competencia("C01", "Liderazgo"), 3);
        evaluacion = new Evaluacion(puesto, new Consultor("consultor"));
        evaluacion.setIdEvaluacion(1);
        evaluacion.setFechaCreacion(LocalDateTime.of(2026, 12, 1, 10, 0));
    }

    private Candidato candidato(String apellido) {
        Candidato c = new Candidato();
        c.setApellido(apellido);
        c.setNombre("Ana");
        c.setTipoDocumento(TipoDocumento.DNI);
        c.setNroDocumento("3000" + apellido.length());
        return c;
    }

    private Cuestionario cuestionario(String apellido, String estado) {
        Cuestionario c = mock(Cuestionario.class);
        when(c.obtenerEstado()).thenReturn(estado);
        return c;
    }

    private Cuestionario completo(String apellido, float puntaje, boolean cumple) {
        Cuestionario c = cuestionario(apellido, "COMPLETO");
        when(c.getCandidato()).thenReturn(candidato(apellido));
        when(c.obtenerPuntajeTotal()).thenReturn(puntaje);
        when(c.cumpleMinimos(any())).thenReturn(cumple);
        return c;
    }

    private Cuestionario sinPuntaje(String apellido, String estado) {
        Cuestionario c = cuestionario(apellido, estado);
        when(c.getCandidato()).thenReturn(candidato(apellido));
        return c;
    }

    // ---------- paso 4: grilla de puestos ----------

    @Test
    void buscarPuestosCuentaCandidatosYEvaluacionesCompletas() {
        Evaluacion otra = new Evaluacion(puesto, new Consultor("consultor"));
        Cuestionario completo1 = cuestionario("A", "COMPLETO");
        Cuestionario completo2 = cuestionario("B", "COMPLETO");
        Cuestionario incompleto = cuestionario("C", "INCOMPLETO");
        when(puestoDAO.buscarPorFiltros(null, "ana", null)).thenReturn(List.of(puesto));
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of(evaluacion, otra));
        when(cuestionarioDAO.buscarPorEvaluacion(evaluacion)).thenReturn(List.of(completo1, completo2));
        when(cuestionarioDAO.buscarPorEvaluacion(otra)).thenReturn(List.of(incompleto));

        List<PuestoOrdenMeritoDTO> puestos = gestor.buscarPuestos(null, "ana", null);

        assertEquals(List.of(new PuestoOrdenMeritoDTO("P01", "Analista", "ACME", 3, 1)), puestos);
    }

    @Test
    void puestoSinEvaluacionesTieneCeroCandidatos() {
        when(puestoDAO.buscarPorFiltros(null, null, null)).thenReturn(List.of(puesto));
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of());

        assertEquals(List.of(new PuestoOrdenMeritoDTO("P01", "Analista", "ACME", 0, 0)),
                gestor.buscarPuestos(null, null, null));
    }

    // ---------- paso 6 ----------

    @Test
    void obtenerEvaluacionesDevuelveLasDelPuesto() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of(evaluacion));

        assertEquals(List.of(new EvaluacionDTO(1, LocalDateTime.of(2026, 12, 1, 10, 0))),
                gestor.obtenerEvaluaciones("P01"));
    }

    @Test
    void puestoInexistenteLanzaNoEncontrado() {
        when(puestoDAO.buscarPorCodigo("X")).thenReturn(null);

        assertThrows(NoEncontradoException.class, () -> gestor.obtenerEvaluaciones("X"));
    }

    // ---------- paso 7: orden de mérito ----------

    @Test
    void sinEvaluacionesSeleccionadasLanzaReglaDeNegocio() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);

        assertThrows(ReglaNegocioException.class, () -> gestor.generarOrdenMerito("P01", List.of()));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarOrdenMerito("P01", null));
    }

    @Test
    void losAptosVanPrimeroOrdenadosPorPuntajeYElRestoPorEstado() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of(evaluacion));
        Cuestionario sin = sinPuntaje("Sin", "SIN_CONTESTAR");
        Cuestionario bajo = completo("Bajo", 2.5f, false);
        Cuestionario medio = completo("Medio", 4f, true);
        Cuestionario inc = sinPuntaje("Inc", "INCOMPLETO");
        Cuestionario alto = completo("Alto", 4.8f, true);
        Cuestionario act = sinPuntaje("Act", "ACTIVO");
        Cuestionario proc = sinPuntaje("Proc", "EN_PROCESO");
        when(cuestionarioDAO.buscarPorEvaluacion(evaluacion))
                .thenReturn(List.of(sin, act, bajo, medio, inc, proc, alto));

        List<OrdenMeritoDTO> orden = gestor.generarOrdenMerito("P01", List.of(1));

        // no aptos agrupados por estado: completos, en proceso, activos, incompletos, sin contestar
        assertEquals(List.of("Alto", "Medio", "Bajo", "Proc", "Act", "Inc", "Sin"),
                orden.stream().map(OrdenMeritoDTO::apellido).toList());
        assertTrue(orden.get(0).apto());
        assertFalse(orden.get(2).apto());
        assertEquals(null, orden.get(3).puntajeObtenido());
        assertEquals(null, orden.get(5).puntajeObtenido());
    }

    @Test
    void ignoraLasEvaluacionesNoSeleccionadas() {
        Evaluacion otra = new Evaluacion(puesto, new Consultor("consultor"));
        otra.setIdEvaluacion(2);
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of(evaluacion, otra));
        Cuestionario uno = completo("Uno", 4f, true);
        when(cuestionarioDAO.buscarPorEvaluacion(evaluacion)).thenReturn(List.of(uno));

        List<OrdenMeritoDTO> orden = gestor.generarOrdenMerito("P01", List.of(1));

        assertEquals(1, orden.size());
    }

    // ---------- pasos 8 y 9: impresión ----------

    @Test
    void imprimirArmaElInformeYDevuelveElPdf() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of(evaluacion));
        doAnswer(invocacion -> {
            Files.write(Path.of(invocacion.getArgument(1, String.class)), new byte[] {9, 9});
            return null;
        }).when(impresora).imprimir(any(InformeDTO.class), anyString());
        OrdenMeritoDTO apto = new OrdenMeritoDTO("DNI", "30000001", "Alto", "Ana", 4.8f, "COMPLETO",
                null, null, LocalDateTime.of(2026, 12, 2, 9, 0), null, 2, true);
        OrdenMeritoDTO noApto = new OrdenMeritoDTO("DNI", "30000002", "Bajo", "Ana", 2f, "COMPLETO",
                null, LocalDateTime.of(2026, 12, 2, 8, 0), null, null, 1, false);
        OrdenMeritoDTO incompleto = new OrdenMeritoDTO("DNI", "30000003", "Inc", "Ana", null, "INCOMPLETO",
                null, LocalDateTime.of(2026, 12, 2, 8, 0), null, LocalDateTime.of(2026, 12, 2, 8, 30), 3, false);
        OrdenMeritoDTO sinContestar = new OrdenMeritoDTO("DNI", "30000004", "Sin", "Ana", null,
                "SIN_CONTESTAR", LocalDateTime.of(2026, 12, 1, 10, 0), null, null, null, 0, false);

        OrdenMeritoDTO enProceso = new OrdenMeritoDTO("DNI", "30000005", "Proc", "Ana", null, "EN_PROCESO",
                null, LocalDateTime.of(2026, 12, 2, 8, 0), null, LocalDateTime.of(2026, 12, 2, 8, 10), 1, false);
        OrdenMeritoDTO activo = new OrdenMeritoDTO("DNI", "30000006", "Act", "Ana", null, "ACTIVO",
                LocalDateTime.of(2026, 12, 1, 10, 0), null, null, null, 0, false);

        ArchivoDTO archivo = gestor.imprimirOrdenMerito(
                List.of(apto, noApto, enProceso, activo, incompleto, sinContestar),
                "P01", List.of(1), new Consultor("consultor"));

        assertTrue(archivo.nombre().endsWith("-Orden-de-Merito.pdf"));
        assertEquals(2, archivo.contenido().length);
        ArgumentCaptor<InformeDTO> captor = ArgumentCaptor.forClass(InformeDTO.class);
        verify(impresora).imprimir(captor.capture(), anyString());
        InformeDTO informe = captor.getValue();
        assertEquals(5, informe.secciones().size());
        // los que todavía están respondiendo o no empezaron también salen en el listado (CU028)
        assertEquals(2, informe.secciones().get(2).filas().size());
        assertEquals("En proceso", informe.secciones().get(2).filas().get(0).get(4));
        assertEquals("Activo", informe.secciones().get(2).filas().get(1).get(4));
        int filasTotales = informe.secciones().stream().mapToInt(sec -> sec.filas().size()).sum();
        assertEquals(6, filasTotales);
        assertEquals("consultor", informe.firmante());
        assertTrue(informe.pie().startsWith("Capit@l Humano"));
        assertTrue(informe.datos().stream().anyMatch(p -> p.valor().startsWith("TODAS")));
        assertTrue(informe.resumen().stream().anyMatch(p -> p.etiqueta().equals("Tasa de aptitud")
                && p.valor().equals("17 %")));
    }

    @Test
    void imprimirSinConsultorNiCandidatosUsaGuiones() {
        when(puestoDAO.buscarPorCodigo("P01")).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(puesto)).thenReturn(List.of(evaluacion, evaluacion));
        doAnswer(invocacion -> {
            Files.write(Path.of(invocacion.getArgument(1, String.class)), new byte[] {1});
            return null;
        }).when(impresora).imprimir(any(InformeDTO.class), anyString());

        gestor.imprimirOrdenMerito(List.of(), "P01", List.of(1), null);

        ArgumentCaptor<InformeDTO> captor = ArgumentCaptor.forClass(InformeDTO.class);
        verify(impresora).imprimir(captor.capture(), anyString());
        assertEquals("-", captor.getValue().firmante());
        assertTrue(captor.getValue().resumen().stream().anyMatch(p -> p.valor().equals("-")));
        assertFalse(captor.getValue().datos().stream().anyMatch(p -> p.valor().startsWith("TODAS")));
    }
}
