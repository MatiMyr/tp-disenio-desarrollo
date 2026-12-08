package ar.edu.utn.frsf.capitalhumano.dominio.calculo;

import java.util.Collection;

/**
 * Patron Strategy: forma de calcular los totales de un cuestionario (CU026,
 * obs. 3). El {@code Cuestionario} delega en una estrategia y no conoce la
 * formula, asi se puede cambiar sin tocar su codigo.
 */
public interface EstrategiaCalculoPuntaje {

    /** Nombre con el que la fabrica identifica a la estrategia. */
    String nombre();

    /**
     * Total de un factor.
     *
     * @param sumaPonderaciones suma de las ponderaciones obtenidas en sus preguntas
     * @param cantidadPreguntas cantidad de preguntas del factor presentes en el cuestionario
     */
    double calcularTotalFactor(double sumaPonderaciones, int cantidadPreguntas);

    /** Total de una competencia a partir de los totales de sus factores. */
    double calcularTotalCompetencia(Collection<Double> totalesFactor);
}
