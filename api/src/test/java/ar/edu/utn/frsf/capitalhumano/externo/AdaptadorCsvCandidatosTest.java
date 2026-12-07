package ar.edu.utn.frsf.capitalhumano.externo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoDocumento;

class AdaptadorCsvCandidatosTest {

    private static final String ENCABEZADO = "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;"
            + "Fecha de nacimiento (aaaa-mm-dd);Género (H/M);Nacionalidad;Email;Escolaridad;Eliminado (True/False)";

    private final AdaptadorCsvCandidatos adaptador = new AdaptadorCsvCandidatos();

    private List<Candidato> leer(String contenido) {
        return adaptador.leer(new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void leeUnaFilaValida() {
        List<Candidato> candidatos = leer(ENCABEZADO
                + "\n10;Perez;Ana;30111222;DNI;1990-05-20;M;Argentina;ana@mail.com;Universitario;False\n");

        Candidato c = candidatos.get(0);
        assertEquals(10, c.getNroCandidato());
        assertEquals("Perez", c.getApellido());
        assertEquals(TipoDocumento.DNI, c.getTipoDocumento());
        assertEquals(LocalDate.of(1990, 5, 20), c.getFechaNacimiento());
        assertEquals('M', c.getGenero());
        assertFalse(c.isEliminado());
    }

    @Test
    void aceptaBomYTextoEntreComillas() {
        List<Candidato> candidatos = leer("﻿" + ENCABEZADO
                + "\n1;\"Perez; Gomez\";Ana;1;pp;;;;;;true");

        assertEquals("Perez; Gomez", candidatos.get(0).getApellido());
        assertEquals(TipoDocumento.PP, candidatos.get(0).getTipoDocumento());
        assertTrue(candidatos.get(0).isEliminado());
        assertEquals(' ', candidatos.get(0).getGenero());
    }

    @Test
    void archivoVacioEsInvalido() {
        assertThrows(ErroresValidacionException.class, () -> leer(""));
    }

    @Test
    void faltaUnaColumnaEnElEncabezado() {
        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> leer("Nro candidato;Apellido\n1;Perez"));

        assertTrue(e.getErrores().get(0).contains("Faltan columnas"));
    }

    @Test
    void sinFilasDeDatosEsInvalido() {
        assertThrows(ErroresValidacionException.class, () -> leer(ENCABEZADO + "\n\n"));
    }

    @Test
    void juntaTodosLosErroresConSuNumeroDeLinea() {
        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> leer(ENCABEZADO + "\nabc;;Ana;1;XX;20/05/1990;Z;;;;quizas\n"));

        assertTrue(e.getErrores().size() >= 6);
        assertTrue(e.getErrores().stream().allMatch(m -> m.startsWith("Línea 2: ")));
    }
}
