package ar.edu.utn.frsf.capitalhumano.util;

import java.util.Locale;

/** Utilidades de texto compartidas por los gestores. */
public final class Textos {

    private Textos() {
    }

    /**
     * Los datos literales se guardan SIEMPRE en mayúsculas (requerimiento especial
     * de los casos de uso de alta), sin espacios de más en los bordes.
     *
     * @return el texto en mayúsculas, o {@code null} si el texto es nulo
     */
    public static String enMayusculas(String texto) {
        return texto == null ? null : texto.trim().toUpperCase(Locale.ROOT);
    }
}
