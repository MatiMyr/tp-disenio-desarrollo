package ar.edu.utn.frsf.capitalhumano.externo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoDocumento;

/**
 * Adaptador del archivo CSV del sistema de candidatos y CV. Las columnas van
 * separadas por punto y coma y la primera fila trae sus nombres. Junta todos los
 * errores de formato (con el número de línea) antes de rechazar el archivo.
 */
@Component
public class AdaptadorCsvCandidatos implements IImportadorCandidatos {

    static final char SEPARADOR = ';';

    static final String NRO_CANDIDATO = "nro candidato";
    static final String APELLIDO = "apellido";
    static final String NOMBRE = "nombre";
    static final String NRO_DOCUMENTO = "nro documento";
    static final String TIPO_DOCUMENTO = "tipo documento";
    static final String FECHA_NACIMIENTO = "fecha de nacimiento";
    static final String GENERO = "genero";
    static final String NACIONALIDAD = "nacionalidad";
    static final String EMAIL = "email";
    static final String ESCOLARIDAD = "escolaridad";
    static final String ELIMINADO = "eliminado";

    private static final List<String> COLUMNAS = List.of(NRO_CANDIDATO, APELLIDO, NOMBRE,
            NRO_DOCUMENTO, TIPO_DOCUMENTO, FECHA_NACIMIENTO, GENERO, NACIONALIDAD, EMAIL,
            ESCOLARIDAD, ELIMINADO);

    @Override
    public List<Candidato> leer(InputStream archivo) {
        List<String> lineas = leerLineas(archivo);
        if (lineas.isEmpty()) {
            throw new ErroresValidacionException("El archivo está vacío");
        }

        Map<String, Integer> posiciones = posicionesDeColumnas(dividir(lineas.get(0)));
        List<String> faltantes = COLUMNAS.stream().filter(c -> !posiciones.containsKey(c)).toList();
        if (!faltantes.isEmpty()) {
            throw new ErroresValidacionException(
                    "Faltan columnas en la primera fila del archivo: " + String.join(", ", faltantes));
        }

        List<String> errores = new ArrayList<>();
        List<Candidato> candidatos = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            if (lineas.get(i).isBlank()) {
                continue;
            }
            List<String> erroresFila = new ArrayList<>();
            Candidato candidato = leerFila(dividir(lineas.get(i)), posiciones, erroresFila);
            if (erroresFila.isEmpty()) {
                candidatos.add(candidato);
            } else {
                final int linea = i + 1;
                erroresFila.forEach(e -> errores.add("Línea " + linea + ": " + e));
            }
        }
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
        if (candidatos.isEmpty()) {
            throw new ErroresValidacionException("El archivo no contiene candidatos para importar");
        }
        return candidatos;
    }

    private List<String> leerLineas(InputStream archivo) {
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo, StandardCharsets.UTF_8))) {
            List<String> lineas = new ArrayList<>(lector.lines().toList());
            if (!lineas.isEmpty() && lineas.get(0).startsWith("﻿")) {
                lineas.set(0, lineas.get(0).substring(1));
            }
            return lineas;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo", e);
        }
    }

    private Map<String, Integer> posicionesDeColumnas(List<String> encabezados) {
        Map<String, Integer> posiciones = new HashMap<>();
        for (int i = 0; i < encabezados.size(); i++) {
            posiciones.putIfAbsent(normalizar(encabezados.get(i)), i);
        }
        return posiciones;
    }

    /**
     * Minúsculas, sin tildes, espacios sobrantes ni aclaraciones entre paréntesis:
     * "Género (H/M)" y "genero" son la misma columna.
     */
    private String normalizar(String texto) {
        String limpio = java.text.Normalizer.normalize(texto.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("\\(.*?\\)", "");
        return limpio.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private Candidato leerFila(List<String> celdas, Map<String, Integer> posiciones,
            List<String> errores) {
        Candidato c = new Candidato();

        String nro = valor(celdas, posiciones, NRO_CANDIDATO);
        try {
            c.setNroCandidato(Integer.parseInt(nro));
        } catch (NumberFormatException e) {
            errores.add("El nro de candidato '" + nro + "' no es un número entero");
        }

        c.setApellido(obligatorio(celdas, posiciones, APELLIDO, 50, errores));
        c.setNombre(obligatorio(celdas, posiciones, NOMBRE, 50, errores));
        c.setNroDocumento(obligatorio(celdas, posiciones, NRO_DOCUMENTO, 20, errores));

        String tipo = valor(celdas, posiciones, TIPO_DOCUMENTO).toUpperCase(Locale.ROOT);
        try {
            c.setTipoDocumento(TipoDocumento.valueOf(tipo));
        } catch (IllegalArgumentException e) {
            errores.add("El tipo de documento '" + tipo + "' no es válido (DNI, LE, LC, PP)");
        }

        String fecha = valor(celdas, posiciones, FECHA_NACIMIENTO);
        if (!fecha.isEmpty()) {
            try {
                c.setFechaNacimiento(LocalDate.parse(fecha));
            } catch (DateTimeParseException e) {
                errores.add("La fecha de nacimiento '" + fecha + "' no tiene el formato aaaa-mm-dd");
            }
        }

        String genero = valor(celdas, posiciones, GENERO).toUpperCase(Locale.ROOT);
        if (genero.isEmpty()) {
            c.setGenero(' ');
        } else if (genero.equals("H") || genero.equals("M")) {
            c.setGenero(genero.charAt(0));
        } else {
            errores.add("El género '" + genero + "' no es válido (H/M)");
        }

        c.setNacionalidad(opcional(celdas, posiciones, NACIONALIDAD, 50, errores));
        c.setEmail(opcional(celdas, posiciones, EMAIL, 100, errores));
        c.setEscolaridad(opcional(celdas, posiciones, ESCOLARIDAD, 50, errores));

        String eliminado = valor(celdas, posiciones, ELIMINADO);
        if (eliminado.isEmpty() || eliminado.equalsIgnoreCase("false")) {
            c.setEliminado(false);
        } else if (eliminado.equalsIgnoreCase("true")) {
            c.setEliminado(true);
        } else {
            errores.add("El valor de eliminado '" + eliminado + "' no es válido (True/False)");
        }
        return c;
    }

    private String valor(List<String> celdas, Map<String, Integer> posiciones, String columna) {
        int posicion = posiciones.get(columna);
        return posicion < celdas.size() ? celdas.get(posicion).trim() : "";
    }

    private String obligatorio(List<String> celdas, Map<String, Integer> posiciones, String columna,
            int largoMaximo, List<String> errores) {
        String valor = valor(celdas, posiciones, columna);
        if (valor.isEmpty()) {
            errores.add("Falta el valor de " + columna);
        }
        return validarLargo(valor, columna, largoMaximo, errores);
    }

    private String opcional(List<String> celdas, Map<String, Integer> posiciones, String columna,
            int largoMaximo, List<String> errores) {
        String valor = valor(celdas, posiciones, columna);
        return Optional.of(valor).filter(v -> !v.isEmpty())
                .map(v -> validarLargo(v, columna, largoMaximo, errores)).orElse(null);
    }

    private String validarLargo(String valor, String columna, int largoMaximo, List<String> errores) {
        if (valor.length() > largoMaximo) {
            errores.add("El valor de " + columna + " supera los " + largoMaximo + " caracteres");
        }
        return valor;
    }

    /** Divide una línea por ";" respetando los valores entre comillas dobles. */
    static List<String> dividir(String linea) {
        List<String> celdas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char ch = linea.charAt(i);
            if (ch == '"') {
                if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }
            } else if (ch == SEPARADOR && !entreComillas) {
                celdas.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(ch);
            }
        }
        celdas.add(actual.toString());
        return celdas;
    }
}
