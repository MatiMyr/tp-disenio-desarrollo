package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.dao.PuestoDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Puesto;
import ar.edu.utn.frsf.capitalhumano.dto.PuestoDTO;

@ExtendWith(MockitoExtension.class)
class GestorPuestosTest {

    @Mock
    private PuestoDAO puestoDAO;

    @InjectMocks
    private GestorPuestos gestor;

    private Puesto puesto(String codigo, String nombre, String empresa) {
        Puesto p = new Puesto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setEmpresa(empresa);
        return p;
    }

    @Test
    void buscarPuestos_convierteLosPuestosEnDTOs() {
        when(puestoDAO.buscarPorFiltros("P01", "Analista", "ACME")).thenReturn(List.of(
                puesto("P01", "Analista", "ACME"), puesto("P02", "Analista Sr", "ACME")));

        List<PuestoDTO> resultado = gestor.buscarPuestos("P01", "Analista", "ACME");

        assertEquals(List.of(new PuestoDTO("P01", "Analista", "ACME"),
                new PuestoDTO("P02", "Analista Sr", "ACME")), resultado);
        verify(puestoDAO).buscarPorFiltros("P01", "Analista", "ACME");
    }

    @Test
    void buscarPuestos_sinCoincidenciasDevuelveListaVacia() {
        when(puestoDAO.buscarPorFiltros(null, "zzz", null)).thenReturn(List.of());

        assertTrue(gestor.buscarPuestos(null, "zzz", null).isEmpty());
    }
}
