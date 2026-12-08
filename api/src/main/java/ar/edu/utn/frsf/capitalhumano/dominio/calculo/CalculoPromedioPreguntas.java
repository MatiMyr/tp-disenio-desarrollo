package ar.edu.utn.frsf.capitalhumano.dominio.calculo;

import java.util.Collection;

/**
 * Variante: el total del factor es el promedio de las preguntas realmente
 * presentes (no un divisor fijo), util si algun factor llegara a tener mas de
 * dos preguntas. La competencia sigue siendo el promedio de sus factores.
 */
public class CalculoPromedioPreguntas implements EstrategiaCalculoPuntaje {

    public static final String NOMBRE = "PROMEDIO_PREGUNTAS";

    @Override
    public String nombre() {
        return NOMBRE;
    }

    @Override
    public double calcularTotalFactor(double sumaPonderaciones, int cantidadPreguntas) {
        return cantidadPreguntas == 0 ? 0 : sumaPonderaciones / cantidadPreguntas;
    }

    @Override
    public double calcularTotalCompetencia(Collection<Double> totalesFactor) {
        return totalesFactor.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }
}
