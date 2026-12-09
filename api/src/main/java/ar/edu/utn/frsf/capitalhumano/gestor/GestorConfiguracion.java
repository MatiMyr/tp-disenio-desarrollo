package ar.edu.utn.frsf.capitalhumano.gestor;

import org.springframework.stereotype.Service;

import ar.edu.utn.frsf.capitalhumano.dao.IConfiguracionDAO;
import ar.edu.utn.frsf.capitalhumano.dto.ConfiguracionDTO;

/**
 * Lee los parámetros de configuración que necesitan las pantallas. Hoy solo la
 * cantidad de candidatos por página de CU025; si el parámetro falta o no es un
 * número positivo se usa el valor por defecto.
 */
@Service
public class GestorConfiguracion {

    static final String CLAVE_CANDIDATOS_POR_PAGINA = "candidatos_por_pagina";
    static final int CANDIDATOS_POR_PAGINA_POR_DEFECTO = 10;

    private final IConfiguracionDAO configuracionDAO;

    public GestorConfiguracion(IConfiguracionDAO configuracionDAO) {
        this.configuracionDAO = configuracionDAO;
    }

    public ConfiguracionDTO obtenerConfiguracion() {
        return new ConfiguracionDTO(obtenerCandidatosPorPagina());
    }

    public int obtenerCandidatosPorPagina() {
        Object valor = configuracionDAO.obtenerParametro(CLAVE_CANDIDATOS_POR_PAGINA);
        if (valor == null) {
            return CANDIDATOS_POR_PAGINA_POR_DEFECTO;
        }
        try {
            int porPagina = Integer.parseInt(valor.toString().trim());
            return porPagina > 0 ? porPagina : CANDIDATOS_POR_PAGINA_POR_DEFECTO;
        } catch (NumberFormatException e) {
            return CANDIDATOS_POR_PAGINA_POR_DEFECTO;
        }
    }
}
