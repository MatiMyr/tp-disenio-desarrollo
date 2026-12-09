package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.dao.RegistroAuditoriaDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.RegistroAuditoria;

@ExtendWith(MockitoExtension.class)
class GestorAuditoriaTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 18, 0);

    @Mock
    private RegistroAuditoriaDAO registroAuditoriaDAO;

    private GestorAuditoria gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorAuditoria(registroAuditoriaDAO);
    }

    private RegistroAuditoria registroGuardado() {
        ArgumentCaptor<RegistroAuditoria> captor = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(registroAuditoriaDAO).guardar(captor.capture());
        return captor.getValue();
    }

    @Test
    void registrarBajaGuardaQuienYCuando() {
        Consultor consultor = new Consultor("mmeyer");

        gestor.registrarBaja(consultor, "Pregunta P00001", AHORA);

        RegistroAuditoria registro = registroGuardado();
        assertEquals("BAJA", registro.getAccion());
        assertEquals("Pregunta P00001", registro.getEntidadAfectada());
        assertEquals(AHORA, registro.getFechaHora());
        assertEquals("mmeyer", registro.getConsultor().getNombreUsuario());
    }

    @Test
    void laEjecucionDelProcesoBatchNoTieneConsultor() {
        gestor.registrarEjecucionProceso(AHORA, "VENCIMIENTO_CUESTIONARIOS");

        RegistroAuditoria registro = registroGuardado();
        assertEquals("VENCIMIENTO_CUESTIONARIOS", registro.getAccion());
        assertEquals("Proceso batch", registro.getEntidadAfectada());
        assertNull(registro.getConsultor());
    }
}
