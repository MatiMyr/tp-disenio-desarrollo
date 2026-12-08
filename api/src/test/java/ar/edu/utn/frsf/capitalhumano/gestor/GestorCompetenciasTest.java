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
import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoCompetencia;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CompetenciaDTO;

/** Tests de CU013 (alta de competencia) sobre GestorCompetencias. */
@ExtendWith(MockitoExtension.class)
class GestorCompetenciasTest {

    @Mock
    private CompetenciaDAO competenciaDAO;

    @InjectMocks
    private GestorCompetencias gestor;

    @Test
    void altaValidaGuardaLaCompetenciaConTipoPorDefecto() {
        when(competenciaDAO.existeCodigoONombre("C01", "Liderazgo")).thenReturn(false);

        List<String> errores = gestor.altaCompetencia(
                new CompetenciaDetalleDTO(" C01 ", " Liderazgo ", "Guía equipos"));

        assertTrue(errores.isEmpty());
        ArgumentCaptor<Competencia> captor = ArgumentCaptor.forClass(Competencia.class);
        verify(competenciaDAO).guardar(captor.capture());
        assertEquals("C01", captor.getValue().getCodigo());
        assertEquals("Liderazgo", captor.getValue().getNombre());
        assertEquals(TipoCompetencia.TECNICA, captor.getValue().getTipo());
    }

    @Test
    void faltantesSeInformanTodosJuntos() {
        List<String> errores = gestor.altaCompetencia(new CompetenciaDetalleDTO("", null, "  "));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("Código"));
        assertTrue(errores.get(0).contains("Nombre"));
        assertTrue(errores.get(0).contains("Descripción"));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void campoMuyLargoEsError() {
        String largo = "x".repeat(GestorCompetencias.LARGO_CODIGO + 1);

        List<String> errores = gestor.altaCompetencia(new CompetenciaDetalleDTO(largo, "N", "D"));

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("longitud máxima"));
    }

    @Test
    void codigoONombreExistenteEsError() {
        when(competenciaDAO.existeCodigoONombre("C01", "Liderazgo")).thenReturn(true);

        List<String> errores = gestor.altaCompetencia(new CompetenciaDetalleDTO("C01", "Liderazgo", "D"));

        assertEquals(List.of("Ya existe una competencia con ese código y/o nombre"), errores);
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void buscarMapeaAlDto() {
        when(competenciaDAO.buscarPorNombre("lid")).thenReturn(List.of(new Competencia("C01", "Liderazgo")));

        assertEquals(List.of(new CompetenciaDTO("C01", "Liderazgo")), gestor.buscarCompetencias("lid"));
    }

    @Test
    void validarCompetenciaEnUsoConsultaAlDao() {
        when(competenciaDAO.estaEnUso("C01")).thenReturn(true);
        when(competenciaDAO.estaEnUso("C02")).thenReturn(false);

        assertTrue(gestor.validarCompetenciaEnUso("C01"));
        assertFalse(gestor.validarCompetenciaEnUso("C02"));
    }
}
