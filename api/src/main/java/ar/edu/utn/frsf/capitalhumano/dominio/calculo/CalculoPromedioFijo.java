package ar.edu.utn.frsf.capitalhumano.dominio.calculo;

import java.util.Collection;

import ar.edu.utn.frsf.capitalhumano.dominio.Factor;

/**
 * Estrategia por defecto, la del enunciado: el total del factor es la suma de
 * sus preguntas dividida por el minimo de preguntas por factor (2), y el de la
 * competencia es el promedio de sus factores.
 */
public class CalculoPromedioFijo implements EstrategiaCalculoPuntaje {

    public static final String NOMBRE = "PROMEDIO_FIJO";

    @Override
    public String nombre() {
        return NOMBRE;
    }

    @Override
    public double calcularTotalFactor(double sumaPonderaciones, int cantidadPreguntas) {
        return sumaPonderaciones / Factor.MINIMO_PREGUNTAS;
    }

    @Override
    public double calcularTotalCompetencia(Collection<Double> totalesFactor) {
        return totalesFactor.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }
}
