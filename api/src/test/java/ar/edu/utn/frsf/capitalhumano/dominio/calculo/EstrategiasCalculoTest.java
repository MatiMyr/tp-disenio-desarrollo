package ar.edu.utn.frsf.capitalhumano.dominio.calculo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class EstrategiasCalculoTest {

    @Test
    void promedioFijoDivideSiempreEntreDos() {
        EstrategiaCalculoPuntaje e = new CalculoPromedioFijo();

        assertEquals(6.0, e.calcularTotalFactor(12, 3), 1e-9);
        assertEquals(5.0, e.calcularTotalCompetencia(List.of(4.0, 6.0)), 1e-9);
        assertEquals(0.0, e.calcularTotalCompetencia(List.of()), 1e-9);
        assertEquals("PROMEDIO_FIJO", e.nombre());
    }

    @Test
    void promedioPreguntasDivideEntreLasPreguntasPresentes() {
        EstrategiaCalculoPuntaje e = new CalculoPromedioPreguntas();

        assertEquals(4.0, e.calcularTotalFactor(12, 3), 1e-9);
        assertEquals(0.0, e.calcularTotalFactor(0, 0), 1e-9);
        assertEquals(3.0, e.calcularTotalCompetencia(List.of(2.0, 4.0)), 1e-9);
        assertEquals("PROMEDIO_PREGUNTAS", e.nombre());
    }

    @Test
    void laFabricaCreaLaEstrategiaPedida() {
        assertInstanceOf(CalculoPromedioFijo.class, FabricaEstrategiaCalculo.crear(null));
        assertInstanceOf(CalculoPromedioFijo.class, FabricaEstrategiaCalculo.crear("  "));
        assertInstanceOf(CalculoPromedioFijo.class, FabricaEstrategiaCalculo.crear("promedio_fijo"));
        assertInstanceOf(CalculoPromedioPreguntas.class, FabricaEstrategiaCalculo.crear(" PROMEDIO_PREGUNTAS "));
        assertThrows(IllegalArgumentException.class, () -> FabricaEstrategiaCalculo.crear("otra"));
    }
}
