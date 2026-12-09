package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.dao.CompetenciaDAO;
import ar.edu.utn.frsf.capitalhumano.dao.FactorDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.Factor;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.FactorDetalleDTO;

/** Pruebas unitarias de GestorFactores (CU017). */
@ExtendWith(MockitoExtension.class)
class GestorFactoresTest {

    @Mock
    private FactorDAO factorDAO;
    @Mock
    private CompetenciaDAO competenciaDAO;

    private GestorFactores gestor;
    private Competencia competencia;

    @BeforeEach
    void preparar() {
        gestor = new GestorFactores(factorDAO, competenciaDAO);
        competencia = new Competencia("COMP01", "Liderazgo");
    }

    private FactorDetalleDTO datosValidos() {
        return new FactorDetalleDTO(" fac01 ", " Trabajo en equipo ", " Colabora ", "COMP01", 3);
    }

    @Test
    void buscarFactoresMapeaALosDTO() {
        Factor factor = new Factor();
        factor.setCodigo("F01");
        factor.setNombre("Escucha");
        factor.setCompetencia(competencia);
        when(factorDAO.buscarPorFiltros("COMP01", "esc")).thenReturn(List.of(factor));

        assertEquals(List.of(new FactorDTO("F01", "Escucha", "Liderazgo")), gestor.buscarFactores("COMP01", "esc"));
    }

    @Test
    void validarOrdenEsVerdaderoSoloSiNadieLoUsa() {
        when(factorDAO.existeOrdenEnCompetencia("COMP01", 1)).thenReturn(true);
        when(factorDAO.existeOrdenEnCompetencia("COMP01", 2)).thenReturn(false);

        assertFalse(gestor.validarOrden("COMP01", 1));
        assertTrue(gestor.validarOrden("COMP01", 2));
    }

    @Test
    void obtenerOrdenesOcupadosDevuelveLosDeLaCompetencia() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);
        when(factorDAO.buscarOrdenesOcupados("COMP01")).thenReturn(List.of(1, 2));

        assertEquals(List.of(1, 2), gestor.obtenerOrdenesOcupados("COMP01"));
    }

    @Test
    void obtenerOrdenesOcupadosDeCompetenciaInexistenteLanzaNoEncontrado() {
        when(competenciaDAO.buscarPorCodigo("X")).thenReturn(null);

        assertThrows(NoEncontradoException.class, () -> gestor.obtenerOrdenesOcupados("X"));
    }

    @Test
    void altaValidaGuardaElFactorNormalizado() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);

        List<String> errores = gestor.altaFactor(datosValidos());

        assertTrue(errores.isEmpty());
        ArgumentCaptor<Factor> captor = ArgumentCaptor.forClass(Factor.class);
        verify(factorDAO).guardar(captor.capture());
        Factor guardado = captor.getValue();
        assertEquals("FAC01", guardado.getCodigo());
        assertEquals("TRABAJO EN EQUIPO", guardado.getNombre());
        assertEquals("COLABORA", guardado.getDescripcion());
        assertEquals(3, guardado.getNroOrden());
        assertEquals(competencia, guardado.getCompetencia());
    }

    @Test
    void altaSinDatosInformaTodasLasOmisionesJuntas() {
        List<String> errores = gestor.altaFactor(new FactorDetalleDTO(null, " ", "", null, null));

        assertEquals(1, errores.size());
        String mensaje = errores.get(0);
        for (String campo : List.of("Código", "Nombre", "Descripción", "Competencia", "Nro de orden")) {
            assertTrue(mensaje.contains(campo), campo);
        }
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void altaConTextosLargosInformaLaLongitudMaxima() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);
        FactorDetalleDTO datos = new FactorDetalleDTO("A".repeat(21), "N".repeat(101), "D".repeat(501), "COMP01", 1);

        List<String> errores = gestor.altaFactor(datos);

        assertTrue(errores.get(0).contains("Código (máximo 20)"));
        assertTrue(errores.get(0).contains("Nombre (máximo 100)"));
        assertTrue(errores.get(0).contains("Descripción (máximo 500)"));
    }

    @Test
    void altaConOrdenMenorAUnoEsError() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);

        List<String> errores = gestor.altaFactor(new FactorDetalleDTO("F1", "N", "D", "COMP01", 0));

        assertTrue(errores.contains("El nro de orden debe ser mayor o igual a 1"));
    }

    @Test
    void altaConCompetenciaInexistenteOEliminadaEsError() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(null);

        assertTrue(gestor.altaFactor(datosValidos()).contains("La competencia seleccionada no existe"));

        competencia.setEliminado(true);
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);
        assertTrue(gestor.altaFactor(datosValidos()).contains("La competencia seleccionada no existe"));
    }

    @Test
    void altaConCodigoYNombreExistentesInformaAmbos() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);
        when(factorDAO.existeCodigo("FAC01")).thenReturn(true);
        when(factorDAO.existeNombre("TRABAJO EN EQUIPO")).thenReturn(true);

        List<String> errores = gestor.altaFactor(datosValidos());

        assertEquals(2, errores.size());
        assertTrue(errores.get(0).contains("código"));
        assertTrue(errores.get(1).contains("nombre"));
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void altaConOrdenYaUsadoEnLaCompetenciaEsError() {
        when(competenciaDAO.buscarPorCodigo("COMP01")).thenReturn(competencia);
        when(factorDAO.existeOrdenEnCompetencia("COMP01", 3)).thenReturn(true);

        List<String> errores = gestor.altaFactor(datosValidos());

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("nro de orden 3 ya existe"));
        verify(factorDAO, never()).guardar(any());
    }
}
