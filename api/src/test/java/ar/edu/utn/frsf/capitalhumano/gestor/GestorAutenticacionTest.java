package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.config.RegistroSesiones;
import ar.edu.utn.frsf.capitalhumano.dao.CandidatoDAO;
import ar.edu.utn.frsf.capitalhumano.dao.ConsultorDAO;
import ar.edu.utn.frsf.capitalhumano.dao.CuestionarioDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;
import ar.edu.utn.frsf.capitalhumano.dominio.Cuestionario;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoDocumento;
import ar.edu.utn.frsf.capitalhumano.dto.ConsultorAutenticadoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CredencialesCandidatoDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CredencialesConsultorDTO;
import ar.edu.utn.frsf.capitalhumano.dto.CuestionarioAsignadoDTO;
import ar.edu.utn.frsf.capitalhumano.externo.ILDAP;

@ExtendWith(MockitoExtension.class)
class GestorAutenticacionTest {

    @Mock
    private ILDAP ldap;
    @Mock
    private ConsultorDAO consultorDAO;
    @Mock
    private CandidatoDAO candidatoDAO;
    @Mock
    private CuestionarioDAO cuestionarioDAO;

    private RegistroSesiones registro;
    private GestorAutenticacion gestor;

    @BeforeEach
    void preparar() {
        registro = new RegistroSesiones();
        gestor = new GestorAutenticacion(ldap, consultorDAO, candidatoDAO, cuestionarioDAO, registro);
    }

    private Cuestionario cuestionarioConClave(int id, String clave) {
        Cuestionario cuestionario = mock(Cuestionario.class);
        when(cuestionario.getClave()).thenReturn(clave);
        if (id > 0) {
            when(cuestionario.getIdCuestionario()).thenReturn(id);
        }
        return cuestionario;
    }

    // ---------- consultor ----------

    @Test
    void consultorConCredencialesValidasRecibeUnTokenDeSesion() {
        when(ldap.validarCredenciales("ana", "x")).thenReturn(true);
        when(consultorDAO.buscarOCrear("ana")).thenReturn(new Consultor("ana"));

        ConsultorAutenticadoDTO dto = gestor.iniciarSesionConsultor(" ana ".trim(), "x");

        assertEquals("ana", dto.nombreUsuario());
        RegistroSesiones.Sesion sesion = registro.buscar(dto.token()).orElseThrow();
        assertTrue(sesion.esConsultor());
        assertEquals("ana", sesion.nombreUsuario());
    }

    @Test
    void consultorConCredencialesInvalidasNoRecibeSesion() {
        when(ldap.validarCredenciales("ana", "mal")).thenReturn(false);

        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> gestor.iniciarSesionConsultor("ana", "mal"));

        assertEquals(java.util.List.of("El usuario o la contraseña no son válidos"), e.getErrores());
    }

    @Test
    void cadaIngresoGeneraUnTokenDistinto() {
        when(ldap.validarCredenciales("ana", "x")).thenReturn(true);
        when(consultorDAO.buscarOCrear("ana")).thenReturn(new Consultor("ana"));

        String uno = gestor.iniciarSesionConsultor("ana", "x").token();
        String otro = gestor.iniciarSesionConsultor("ana", "x").token();

        assertNotEquals(uno, otro);
    }

    // ---------- candidato ----------

    @Test
    void candidatoConClaveCorrectaRecibeSesionAtadaASuCuestionario() {
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = cuestionarioConClave(7, "ABCD1234");
        when(candidatoDAO.buscarPorTipoYNroDocumento(TipoDocumento.DNI, "30111222")).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(cuestionario);

        CuestionarioAsignadoDTO dto = gestor.iniciarSesionCandidato(TipoDocumento.DNI, "30111222", " ABCD1234 ");

        assertEquals(7, dto.idCuestionario());
        RegistroSesiones.Sesion sesion = registro.buscar(dto.token()).orElseThrow();
        assertEquals(7, sesion.idCuestionario());
        assertEquals(false, sesion.esConsultor());
    }

    @Test
    void candidatoInexistenteEsRechazado() {
        when(candidatoDAO.buscarPorTipoYNroDocumento(TipoDocumento.DNI, "1")).thenReturn(null);

        assertThrows(ErroresValidacionException.class,
                () -> gestor.iniciarSesionCandidato(TipoDocumento.DNI, "1", "ABCD1234"));
    }

    @Test
    void candidatoSinCuestionarioActivoEsRechazado() {
        Candidato candidato = new Candidato();
        when(candidatoDAO.buscarPorTipoYNroDocumento(TipoDocumento.DNI, "1")).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(null);

        assertThrows(ErroresValidacionException.class,
                () -> gestor.autenticarCandidato(TipoDocumento.DNI, "1", "ABCD1234"));
    }

    @Test
    void candidatoConClaveIncorrectaEsRechazado() {
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = cuestionarioConClave(0, "ABCD1234");
        when(candidatoDAO.buscarPorTipoYNroDocumento(TipoDocumento.DNI, "1")).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(cuestionario);

        assertThrows(ErroresValidacionException.class,
                () -> gestor.autenticarCandidato(TipoDocumento.DNI, "1", "OTRA9999"));
    }

    @Test
    void candidatoSinClaveEsRechazado() {
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = mock(Cuestionario.class);
        when(candidatoDAO.buscarPorTipoYNroDocumento(TipoDocumento.DNI, "1")).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(cuestionario);

        assertThrows(ErroresValidacionException.class,
                () -> gestor.autenticarCandidato(TipoDocumento.DNI, "1", null));
    }

    // ---------- cierre de sesión ----------

    @Test
    void cerrarSesionInvalidaElToken() {
        String token = registro.abrirSesionConsultor("ana");

        gestor.cerrarSesion(token);

        assertTrue(registro.buscar(token).isEmpty());
    }

    @Test
    void cerrarSesionConTokenNuloNoFalla() {
        gestor.cerrarSesion(null);
    }

    @Test
    void tokenVacioONuloNoTieneSesion() {
        assertTrue(registro.buscar(null).isEmpty());
        assertTrue(registro.buscar("  ").isEmpty());
        assertTrue(registro.buscar("inventado").isEmpty());
    }

    // ---------- validación de lo que manda la pantalla ----------

    @Test
    void consultorSinUsuarioNiContrasenaInformaLosDosErroresSinIrAlLdap() {
        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> gestor.iniciarSesionConsultor(new CredencialesConsultorDTO(" ", null)));

        assertEquals(2, e.getErrores().size());
        assertTrue(e.getErrores().get(0).contains("usuario"));
        assertTrue(e.getErrores().get(1).contains("contraseña"));
        verify(ldap, never()).validarCredenciales(anyString(), anyString());
    }

    @Test
    void consultorConCredencialesCompletasAbreSesion() {
        when(ldap.validarCredenciales("ana", "x")).thenReturn(true);
        when(consultorDAO.buscarOCrear("ana")).thenReturn(new Consultor("ana"));

        ConsultorAutenticadoDTO dto = gestor.iniciarSesionConsultor(new CredencialesConsultorDTO("ana", "x"));

        assertTrue(registro.buscar(dto.token()).isPresent());
    }

    @Test
    void candidatoSinDatosInformaTodosLosErroresSinBuscarlo() {
        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> gestor.iniciarSesionCandidato(new CredencialesCandidatoDTO("XX", " ", "")));

        assertEquals(3, e.getErrores().size());
        assertTrue(e.getErrores().get(0).contains("tipo de documento"));
        verify(candidatoDAO, never()).buscarPorTipoYNroDocumento(any(), anyString());
    }

    @Test
    void candidatoConDatosCompletosAbreSesion() {
        Candidato candidato = mock(Candidato.class);
        Cuestionario cuestionario = cuestionarioConClave(7, "ABCD1234");
        when(candidatoDAO.buscarPorTipoYNroDocumento(TipoDocumento.DNI, "30111222")).thenReturn(candidato);
        when(cuestionarioDAO.buscarActivoOEnProceso(candidato)).thenReturn(cuestionario);

        CuestionarioAsignadoDTO dto = gestor.iniciarSesionCandidato(
                new CredencialesCandidatoDTO("DNI", " 30111222 ", "ABCD1234"));

        assertEquals(7, dto.idCuestionario());
    }

    @Test
    void obtenerConsultorDeLaSesionLoBuscaPorNombre() {
        when(consultorDAO.buscarOCrear("ana")).thenReturn(new Consultor("ana"));

        assertEquals("ana", gestor.obtenerConsultor(" ana ").getNombreUsuario());
    }
}
