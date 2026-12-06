package ar.edu.utn.frsf.capitalhumano.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class FabricaFactorTest {

    @Test
    void creaElFactorNormalizadoYAsociadoALaCompetencia() {
        Competencia c = new Competencia("C1", "Liderazgo");

        Factor f = FabricaFactor.crear(" f1 ", " Nombre ", " Desc ", 2, c);

        assertEquals("F1", f.getCodigo());
        assertEquals("Nombre", f.getNombre());
        assertEquals("Desc", f.getDescripcion());
        assertEquals(2, f.getNroOrden());
        assertFalse(f.isEliminado());
        assertSame(c, f.getCompetencia());
    }

    @Test
    void laDescripcionVaciaQuedaNula() {
        assertNull(FabricaFactor.crear("F", "N", "  ", 1, null).getDescripcion());
        assertNull(FabricaFactor.crear("F", "N", null, 1, null).getDescripcion());
    }
}
