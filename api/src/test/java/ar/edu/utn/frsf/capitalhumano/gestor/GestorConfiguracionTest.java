package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.dao.IConfiguracionDAO;

@ExtendWith(MockitoExtension.class)
class GestorConfiguracionTest {

    @Mock
    private IConfiguracionDAO configuracionDAO;

    private GestorConfiguracion gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorConfiguracion(configuracionDAO);
    }

    @Test
    void usaElValorConfigurado() {
        when(configuracionDAO.obtenerParametro("candidatos_por_pagina")).thenReturn(" 25 ");

        assertEquals(25, gestor.obtenerConfiguracion().candidatosPorPagina());
    }

    @Test
    void sinParametroUsaElValorPorDefecto() {
        when(configuracionDAO.obtenerParametro("candidatos_por_pagina")).thenReturn(null);

        assertEquals(10, gestor.obtenerCandidatosPorPagina());
    }

    @Test
    void valorInvalidoONoPositivoUsaElValorPorDefecto() {
        when(configuracionDAO.obtenerParametro("candidatos_por_pagina")).thenReturn("muchos", "0");

        assertEquals(10, gestor.obtenerCandidatosPorPagina());
        assertEquals(10, gestor.obtenerCandidatosPorPagina());
    }
}
