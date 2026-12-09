package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dao.PuestoDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.Puesto;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaRequeridaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoDTO;

/** Tests de CU009 (alta de puesto) y de la búsqueda sobre GestorPuestos. */
@ExtendWith(MockitoExtension.class)
class GestorPuestosTest {

    @Mock
    private PuestoDAO puestoDAO;

    @Mock
    private CompetenciaDAO competenciaDAO;

    @InjectMocks
    private GestorPuestos gestor;

    private PuestoDetalleDTO puesto(List<CompetenciaRequeridaDTO> competencias) {
        return new PuestoDetalleDTO(" P01 ", " Analista ", "Analiza sistemas", "ACME", competencias);
    }

    @Test
    void altaValidaGuardaElPuestoConSusCompetencias() {
        when(competenciaDAO.buscarPorCodigo("C01")).thenReturn(new Competencia("C01", "Liderazgo"));
        when(puestoDAO.existeCodigoONombre("P01", "ANALISTA")).thenReturn(false);

        List<String> errores = gestor.altaPuesto(puesto(List.of(new CompetenciaRequeridaDTO("C01", null, 7.5))));

        assertTrue(errores.isEmpty());
        ArgumentCaptor<Puesto> captor = ArgumentCaptor.forClass(Puesto.class);
        verify(puestoDAO).guardar(captor.capture());
        Puesto guardado = captor.getValue();
        assertEquals("P01", guardado.getCodigo());
        assertEquals("ANALISTA", guardado.getNombre());
        assertEquals(1, guardado.getCompetenciasRequeridas().size());
        assertEquals(7.5, guardado.getCompetenciasRequeridas().get(0).getPonderacionMinima());
    }

    @Test
    void faltantesSeInformanTodosJuntos() {
        List<String> errores = gestor.altaPuesto(new PuestoDetalleDTO("", " ", null, "", null));

        assertEquals(2, errores.size());
        assertTrue(errores.get(0).contains("Código"));
        assertTrue(errores.get(0).contains("Nombre del Puesto"));
        assertTrue(errores.get(0).contains("Descripción"));
        assertTrue(errores.get(0).contains("Empresa"));
        assertTrue(errores.get(1).contains("al menos una competencia"));
        verify(puestoDAO, never()).guardar(any());
    }

    @Test
    void campoMuyLargoEsError() {
        PuestoDetalleDTO datos = new PuestoDetalleDTO("P", "N", "d".repeat(GestorPuestos.LARGO_DESCRIPCION + 1), "E",
                List.of(new CompetenciaRequeridaDTO("C01", null, 5.0)));
        when(competenciaDAO.buscarPorCodigo("C01")).thenReturn(new Competencia("C01", "L"));

        List<String> errores = gestor.altaPuesto(datos);

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("longitud máxima"));
    }

    @Test
    void competenciaInexistenteOEliminadaEsError() {
        Competencia eliminada = new Competencia("C02", "Vieja");
        eliminada.setEliminado(true);
        when(competenciaDAO.buscarPorCodigo("C01")).thenReturn(null);
        when(competenciaDAO.buscarPorCodigo("C02")).thenReturn(eliminada);

        List<String> errores = gestor.altaPuesto(puesto(List.of(
                new CompetenciaRequeridaDTO("C01", null, 5.0), new CompetenciaRequeridaDTO("C02", null, 5.0))));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("deben estar seleccionadas y existir"));
    }

    @Test
    void competenciaRepetidaYPonderacionFueraDeRangoSonErrores() {
        when(competenciaDAO.buscarPorCodigo("C01")).thenReturn(new Competencia("C01", "L"));

        List<String> errores = gestor.altaPuesto(puesto(List.of(
                new CompetenciaRequeridaDTO("C01", null, 11.0), new CompetenciaRequeridaDTO("C01", null, null))));

        assertEquals(2, errores.size());
        assertTrue(errores.get(0).contains("repetir"));
        assertTrue(errores.get(1).contains("entre 0 y 10"));
    }

    @Test
    void codigoONombreExistenteEsError() {
        when(competenciaDAO.buscarPorCodigo("C01")).thenReturn(new Competencia("C01", "L"));
        when(puestoDAO.existeCodigoONombre("P01", "ANALISTA")).thenReturn(true);

        List<String> errores = gestor.altaPuesto(puesto(List.of(new CompetenciaRequeridaDTO("C01", null, 5.0))));

        assertEquals(List.of("Ya existe un puesto con ese código y/o nombre"), errores);
        verify(puestoDAO, never()).guardar(any());
    }

    @Test
    void buscarPuestosMapeaAlDto() {
        Puesto p = new Puesto();
        p.setCodigo("P01");
        p.setNombre("Analista");
        p.setEmpresa("ACME");
        when(puestoDAO.buscarPorFiltros(null, "ana", null)).thenReturn(List.of(p));

        assertEquals(List.of(new PuestoDTO("P01", "Analista", "ACME")), gestor.buscarPuestos(null, "ana", null));
    }

    @Test
    void buscarPuestosSinCoincidenciasDevuelveListaVacia() {
        when(puestoDAO.buscarPorFiltros(null, "zzz", null)).thenReturn(List.of());

        assertTrue(gestor.buscarPuestos(null, "zzz", null).isEmpty());
    }

    @Test
    void validarPuestoEnUsoConsultaAlDao() {
        when(puestoDAO.estaEnUso("P01")).thenReturn(true);

        assertTrue(gestor.validarPuestoEnUso("P01"));
        assertFalse(gestor.validarPuestoEnUso("P02"));
    }

    @Test
    void existeCodigoNombreConsultaAlDao() {
        when(puestoDAO.existeCodigoONombre("P01", "Analista")).thenReturn(true);

        assertTrue(gestor.existeCodigoNombre("P01", "Analista"));
        assertFalse(gestor.existeCodigoNombre("P09", "Otro"));
    }
}
