package ar.edu.utn.frsf.capitalhumano.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class InterceptorSesionTest {

    private RegistroSesiones registro;
    private InterceptorSesion interceptor;

    @BeforeEach
    void preparar() {
        registro = new RegistroSesiones();
        interceptor = new InterceptorSesion(registro);
    }

    private MockHttpServletRequest pedido(String metodo, String ruta, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, "/api" + ruta);
        request.setContextPath("/api");
        if (token != null) {
            request.addHeader("Authorization", "Bearer " + token);
        }
        return request;
    }

    private boolean pasa(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {
        return interceptor.preHandle(request, response, new Object());
    }

    @Test
    void sinTokenResponde401() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(pasa(pedido("GET", "/puestos", null), response));

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("errores"));
    }

    @Test
    void tokenInventadoResponde401() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(pasa(pedido("GET", "/puestos", "falso"), response));

        assertEquals(401, response.getStatus());
    }

    @Test
    void consultorPasaYQuedaSuUsuarioEnElPedido() throws Exception {
        String token = registro.abrirSesionConsultor("ana");
        MockHttpServletRequest request = pedido("POST", "/evaluaciones", token);

        assertTrue(pasa(request, new MockHttpServletResponse()));

        assertEquals("ana", request.getAttribute(InterceptorSesion.ATRIBUTO_CONSULTOR));
    }

    @Test
    void consultorNoPuedeAbrirUnCuestionarioDeCandidato() throws Exception {
        String token = registro.abrirSesionConsultor("ana");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(pasa(pedido("GET", "/cuestionarios/5", token), response));

        assertEquals(403, response.getStatus());
    }

    @Test
    void candidatoAbreSoloSuCuestionario() throws Exception {
        String token = registro.abrirSesionCandidato(5);

        assertTrue(pasa(pedido("GET", "/cuestionarios/5", token), new MockHttpServletResponse()));
        assertTrue(pasa(pedido("POST", "/cuestionarios/5/comenzar", token), new MockHttpServletResponse()));
        assertTrue(pasa(pedido("POST", "/cuestionarios/5/bloques/2", token), new MockHttpServletResponse()));

        MockHttpServletResponse response = new MockHttpServletResponse();
        assertFalse(pasa(pedido("GET", "/cuestionarios/6", token), response));
        assertEquals(403, response.getStatus());
        assertFalse(pasa(pedido("POST", "/cuestionarios/6/comenzar", token), new MockHttpServletResponse()));
    }

    @Test
    void candidatoNoPuedeUsarEndpointsDelConsultor() throws Exception {
        String token = registro.abrirSesionCandidato(5);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockHttpServletRequest request = pedido("DELETE", "/preguntas/PR01", token);

        assertFalse(pasa(request, response));

        assertEquals(403, response.getStatus());
        assertNull(request.getAttribute(InterceptorSesion.ATRIBUTO_CONSULTOR));
    }

    @Test
    void elPreflightCorsPasaSinToken() throws Exception {
        assertTrue(pasa(pedido("OPTIONS", "/puestos", null), new MockHttpServletResponse()));
    }

    @Test
    void elTokenCerradoYaNoSirve() throws Exception {
        String token = registro.abrirSesionConsultor("ana");
        registro.cerrar(token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(pasa(pedido("GET", "/puestos", token), response));

        assertEquals(401, response.getStatus());
    }
}
