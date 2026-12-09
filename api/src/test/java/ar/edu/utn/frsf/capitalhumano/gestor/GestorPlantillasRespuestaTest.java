package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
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

import ar.edu.utn.frsf.capitalhumano.config.NoEncontradoException;
import ar.edu.utn.frsf.capitalhumano.dao.PlantillaRespuestaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.PlantillaRespuesta;
import ar.edu.utn.frsf.capitalhumano.dto.PlantillaRespuestaDetalleDTO;
import ar.edu.utn.frsf.capitalhumano.dto.ItemPlantillaDTO;
import ar.edu.utn.frsf.capitalhumano.dto.PlantillaRespuestaDTO;

/** Pruebas unitarias de CU024 (búsqueda) y CU029 (alta) con el DAO simulado. */
@ExtendWith(MockitoExtension.class)
class GestorPlantillasRespuestaTest {

    @Mock
    private PlantillaRespuestaDAO plantillaRespuestaDAO;

    @InjectMocks
    private GestorPlantillasRespuesta gestor;

    private static List<ItemPlantillaDTO> itemsValidos() {
        return List.of(new ItemPlantillaDTO(1, "verdadero"), new ItemPlantillaDTO(2, "falso"));
    }

    private static PlantillaRespuestaDetalleDTO altaValida() {
        return new PlantillaRespuestaDetalleDTO(0, "  verdadero falso ", " opciones binarias ", itemsValidos());
    }

    // ---------- CU024 ----------

    @Test
    void buscarPlantillasConvierteLasEncontradasADTO() {
        PlantillaRespuesta p = new PlantillaRespuesta("FRECUENCIA", "NUNCA A SIEMPRE");
        p.setIdPlantilla(3);
        when(plantillaRespuestaDAO.buscarPorFiltro("FREC")).thenReturn(List.of(p));

        List<PlantillaRespuestaDTO> resultado = gestor.buscarPlantillas("FREC");

        assertEquals(1, resultado.size());
        assertEquals(new PlantillaRespuestaDTO(3, "FRECUENCIA", "NUNCA A SIEMPRE"), resultado.get(0));
    }

    @Test
    void buscarPlantillasSinNombreDelegaTodasAlDAO() {
        when(plantillaRespuestaDAO.buscarPorFiltro(null)).thenReturn(List.of());

        assertTrue(gestor.buscarPlantillas(null).isEmpty());
        verify(plantillaRespuestaDAO).buscarPorFiltro(null);
    }

    @Test
    void obtenerPlantillaDevuelveSusItems() {
        PlantillaRespuesta p = new PlantillaRespuesta("SI NO", "BINARIA");
        p.setIdPlantilla(1);
        p.agregarItem(1, "SI");
        p.agregarItem(2, "NO");
        when(plantillaRespuestaDAO.buscarPorId(1)).thenReturn(p);

        PlantillaRespuestaDetalleDTO detalle = gestor.obtenerPlantilla(1);

        assertEquals("SI NO", detalle.nombre());
        assertEquals(List.of(new ItemPlantillaDTO(1, "SI"), new ItemPlantillaDTO(2, "NO")), detalle.items());
    }

    @Test
    void obtenerPlantillaInexistenteLanzaNoEncontrado() {
        when(plantillaRespuestaDAO.buscarPorId(99)).thenReturn(null);

        assertThrows(NoEncontradoException.class, () -> gestor.obtenerPlantilla(99));
    }

    // ---------- CU029 ----------

    @Test
    void altaValidaGuardaEnMayusculasYSinErrores() {
        when(plantillaRespuestaDAO.existeNombre(anyString(), anyInt())).thenReturn(false);

        List<String> errores = gestor.altaPlantilla(altaValida());

        assertTrue(errores.isEmpty());
        ArgumentCaptor<PlantillaRespuesta> captor = ArgumentCaptor.forClass(PlantillaRespuesta.class);
        verify(plantillaRespuestaDAO).guardar(captor.capture());
        PlantillaRespuesta guardada = captor.getValue();
        assertEquals("VERDADERO FALSO", guardada.getNombre());
        assertEquals("OPCIONES BINARIAS", guardada.getDescripcion());
        assertEquals("VERDADERO", guardada.obtenerItems().get(0).getDescripcion());
        assertEquals(2, guardada.obtenerItems().size());
    }

    @Test
    void altaGuardaLosItemsOrdenados() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, "A", "B",
                List.of(new ItemPlantillaDTO(2, "malo"), new ItemPlantillaDTO(1, "bueno")));

        assertTrue(gestor.altaPlantilla(datos).isEmpty());

        ArgumentCaptor<PlantillaRespuesta> captor = ArgumentCaptor.forClass(PlantillaRespuesta.class);
        verify(plantillaRespuestaDAO).guardar(captor.capture());
        assertEquals(1, captor.getValue().obtenerItems().get(0).getOrdenVisualizacion());
        assertEquals("BUENO", captor.getValue().obtenerItems().get(0).getDescripcion());
    }

    @Test
    void altaSinDatosInformaTodasLasOmisionesJuntas() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, " ", null, List.of());

        List<String> errores = gestor.altaPlantilla(datos);

        assertEquals(2, errores.size());
        assertTrue(errores.get(0).contains("Nombre") && errores.get(0).contains("Descripción"));
        assertTrue(errores.get(1).contains("al menos"));
        verify(plantillaRespuestaDAO, never()).guardar(any());
    }

    @Test
    void altaConItemsNulosEsComoSinItems() {
        List<String> errores = gestor.altaPlantilla(new PlantillaRespuestaDetalleDTO(0, "A", "B", null));

        assertEquals(1, errores.size());
        verify(plantillaRespuestaDAO, never()).guardar(any());
    }

    @Test
    void altaConNombreExistenteInformaElError() {
        when(plantillaRespuestaDAO.existeNombre("verdadero falso", 0)).thenReturn(true);

        List<String> errores = gestor.altaPlantilla(altaValida());

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("Ya existe"));
        verify(plantillaRespuestaDAO, never()).guardar(any());
    }

    @Test
    void altaConOrdenNoConsecutivoInformaElError() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, "A", "B",
                List.of(new ItemPlantillaDTO(1, "uno"), new ItemPlantillaDTO(3, "tres")));

        List<String> errores = gestor.altaPlantilla(datos);

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("consecutivo"));
    }

    @Test
    void altaConOrdenRepetidoNoEsConsecutivo() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, "A", "B",
                List.of(new ItemPlantillaDTO(1, "uno"), new ItemPlantillaDTO(1, "dos")));

        assertTrue(gestor.altaPlantilla(datos).get(0).contains("consecutivo"));
    }

    @Test
    void altaConDescripcionDeItemRepetidaInformaElError() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, "A", "B",
                List.of(new ItemPlantillaDTO(1, "bueno"), new ItemPlantillaDTO(2, "BUENO")));

        List<String> errores = gestor.altaPlantilla(datos);

        assertEquals(1, errores.size());
        assertTrue(errores.get(0).contains("repetirse"));
    }

    @Test
    void altaConItemSinDescripcionOMuyLargoInformaAmbosErrores() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, "A", "B",
                List.of(new ItemPlantillaDTO(1, " "), new ItemPlantillaDTO(2, "x".repeat(201))));

        List<String> errores = gestor.altaPlantilla(datos);

        assertEquals(2, errores.size());
    }

    @Test
    void altaConNombreODescripcionMuyLargosInformaLosLargos() {
        PlantillaRespuestaDetalleDTO datos = new PlantillaRespuestaDetalleDTO(0, "x".repeat(51), "y".repeat(201), itemsValidos());

        List<String> errores = gestor.altaPlantilla(datos);

        assertEquals(2, errores.size());
        verify(plantillaRespuestaDAO, never()).guardar(any());
    }
}
