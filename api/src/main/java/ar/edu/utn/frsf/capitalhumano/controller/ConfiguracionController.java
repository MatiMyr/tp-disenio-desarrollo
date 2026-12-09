package ar.edu.utn.frsf.capitalhumano.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.capitalhumano.dto.ConfiguracionDTO;
import ar.edu.utn.frsf.capitalhumano.gestor.GestorConfiguracion;

/**
 * Expone los parámetros de configuración que las pantallas necesitan para
 * armarse. Solo traduce HTTP a la llamada al gestor.
 */
@Tag(name = "Configuración")
@RestController
@RequestMapping("/configuracion")
public class ConfiguracionController {

    private final GestorConfiguracion gestorConfiguracion;

    public ConfiguracionController(GestorConfiguracion gestorConfiguracion) {
        this.gestorConfiguracion = gestorConfiguracion;
    }

    @GetMapping
    public ConfiguracionDTO obtenerConfiguracion() {
        return gestorConfiguracion.obtenerConfiguracion();
    }
}
