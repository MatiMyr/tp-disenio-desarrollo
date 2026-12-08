package ar.edu.utn.frsf.capitalhumano.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import ar.edu.utn.frsf.capitalhumano.dominio.calculo.CalculoPromedioPreguntas;

/** El cuestionario delega el calculo en la estrategia elegida (patron Strategy). */
class CuestionarioEstrategiaTest {

    private Cuestionario cuestionarioConTresPreguntas() {
        Competencia c = new Competencia("C1", "Liderazgo");
        Factor f = new Factor("F1", "Equipo");
        c.agregarFactor(f);
        BloquePreguntas bloque = new BloquePreguntas(1);
        for (int i = 0; i < 3; i++) {
            Pregunta p = new Pregunta();
            f.agregarPregunta(p);
            PreguntaEvaluacion pe = new PreguntaEvaluacion(p);
            PreguntaCuestionario pc = new PreguntaCuestionario(pe, i + 1);
            pc.responder(new OpcionEvaluacion(1, "Op", 6));
            bloque.agregarPregunta(pc);
        }
        Cuestionario cuestionario = new Cuestionario();
        cuestionario.getBloques().add(bloque);
        return cuestionario;
    }

    @Test
    void conLaEstrategiaPorDefectoDivideEntreDos() {
        Cuestionario cuestionario = cuestionarioConTresPreguntas();

        cuestionario.calcularPuntaje();

        assertEquals(9.0, cuestionario.getResultados().get(0).getResultadosFactor().get(0).getTotalFactor(), 1e-9);
    }

    @Test
    void conOtraEstrategiaCambiaElResultadoSinTocarElCuestionario() {
        Cuestionario cuestionario = cuestionarioConTresPreguntas();
        cuestionario.setEstrategiaCalculo(new CalculoPromedioPreguntas());

        cuestionario.calcularPuntaje();

        assertEquals(6.0, cuestionario.getResultados().get(0).getResultadosFactor().get(0).getTotalFactor(), 1e-9);
        assertEquals(6.0, cuestionario.getResultados().get(0).getTotalCompetencia(), 1e-9);
    }
}
