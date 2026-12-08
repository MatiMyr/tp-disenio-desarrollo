package ar.edu.utn.frsf.capitalhumano.dominio.calculo;

import java.util.Locale;

/**
 * Patron Factory (Simple Factory): crea la estrategia de calculo a partir de su
 * nombre, para que quien la necesita (p. ej. una configuracion) no dependa de
 * las clases concretas.
 */
public final class FabricaEstrategiaCalculo {

    private FabricaEstrategiaCalculo() {
    }

    /** Estrategia que se usa si no se indica ninguna. */
    public static EstrategiaCalculoPuntaje porDefecto() {
        return new CalculoPromedioFijo();
    }

    /**
     * @param nombre nombre de la estrategia; si es nulo o vacio se usa la de por defecto
     * @throws IllegalArgumentException si el nombre no corresponde a ninguna estrategia
     */
    public static EstrategiaCalculoPuntaje crear(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return porDefecto();
        }
        return switch (nombre.trim().toUpperCase(Locale.ROOT)) {
            case CalculoPromedioFijo.NOMBRE -> new CalculoPromedioFijo();
            case CalculoPromedioPreguntas.NOMBRE -> new CalculoPromedioPreguntas();
            default -> throw new IllegalArgumentException("Estrategia de calculo desconocida: " + nombre);
        };
    }
}
