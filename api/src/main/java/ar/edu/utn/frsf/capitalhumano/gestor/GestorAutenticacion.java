package ar.edu.utn.frsf.capitalhumano.gestor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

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

/** CU001: ingreso del consultor (contra el LDAP) y del candidato (con su clave). */
@Service
public class GestorAutenticacion {

    private static final String ERROR_CONSULTOR = "El usuario o la contraseña no son válidos";
    private static final String ERROR_CANDIDATO =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";

    private final ILDAP ldap;
    private final ConsultorDAO consultorDAO;
    private final CandidatoDAO candidatoDAO;
    private final CuestionarioDAO cuestionarioDAO;
    private final RegistroSesiones registroSesiones;

    public GestorAutenticacion(ILDAP ldap, ConsultorDAO consultorDAO, CandidatoDAO candidatoDAO,
            CuestionarioDAO cuestionarioDAO, RegistroSesiones registroSesiones) {
        this.ldap = ldap;
        this.consultorDAO = consultorDAO;
        this.candidatoDAO = candidatoDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.registroSesiones = registroSesiones;
    }

    public Consultor autenticarConsultor(String usuario, String contrasena) {
        if (!ldap.validarCredenciales(usuario, contrasena)) {
            throw new ErroresValidacionException(ERROR_CONSULTOR);
        }
        return consultorDAO.buscarOCrear(usuario.trim());
    }

    /**
     * Comprueba que exista el candidato, que tenga un cuestionario activo o en
     * proceso y que la clave sea la de ese cuestionario. Devuelve el numero de
     * cuestionario, que es con lo que sigue CU026.
     */
    public int autenticarCandidato(TipoDocumento tipo, String nroDocumento, String clave) {
        Candidato candidato = candidatoDAO.buscarPorTipoYNroDocumento(tipo, nroDocumento);
        if (candidato == null) {
            throw new ErroresValidacionException(ERROR_CANDIDATO);
        }
        Cuestionario cuestionario = cuestionarioDAO.buscarActivoOEnProceso(candidato);
        if (cuestionario == null || clave == null
                || !cuestionario.getClave().trim().equals(clave.trim())) {
            throw new ErroresValidacionException(ERROR_CANDIDATO);
        }
        return cuestionario.getIdCuestionario();
    }

    /**
     * Valida que la pantalla haya mandado usuario y contraseña (informa los dos
     * errores juntos) y despues autentica y abre la sesion del consultor.
     */
    public ConsultorAutenticadoDTO iniciarSesionConsultor(CredencialesConsultorDTO credenciales) {
        List<String> errores = new ArrayList<>();
        if (credenciales == null || esVacio(credenciales.usuario())) {
            errores.add("Debe ingresar el usuario");
        }
        if (credenciales == null || esVacio(credenciales.contrasena())) {
            errores.add("Debe ingresar la contraseña");
        }
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
        return iniciarSesionConsultor(credenciales.usuario(), credenciales.contrasena());
    }

    /**
     * Valida que la pantalla haya mandado tipo y numero de documento y clave
     * (informa todos los errores juntos) y despues autentica y abre la sesion
     * del candidato.
     */
    public CuestionarioAsignadoDTO iniciarSesionCandidato(CredencialesCandidatoDTO credenciales) {
        List<String> errores = new ArrayList<>();
        TipoDocumento tipo = null;
        try {
            tipo = TipoDocumento.valueOf(credenciales.tipoDocumento());
        } catch (IllegalArgumentException | NullPointerException e) {
            errores.add("Debe seleccionar el tipo de documento");
        }
        if (credenciales == null || esVacio(credenciales.nroDocumento())) {
            errores.add("Debe ingresar el número de documento");
        }
        if (credenciales == null || esVacio(credenciales.clave())) {
            errores.add("Debe ingresar la clave de ingreso");
        }
        if (!errores.isEmpty()) {
            throw new ErroresValidacionException(errores);
        }
        return iniciarSesionCandidato(tipo, credenciales.nroDocumento().trim(), credenciales.clave());
    }

    /** Consultor de una sesion ya abierta (lo usa UsuarioActual en cada pedido). */
    public Consultor obtenerConsultor(String nombreUsuario) {
        return consultorDAO.buscarOCrear(nombreUsuario.trim());
    }

    /** Valida al consultor y le abre una sesion: devuelve su token. */
    public ConsultorAutenticadoDTO iniciarSesionConsultor(String usuario, String contrasena) {
        Consultor consultor = autenticarConsultor(usuario, contrasena);
        String token = registroSesiones.abrirSesionConsultor(consultor.getNombreUsuario());
        return new ConsultorAutenticadoDTO(consultor.getNombreUsuario(), token);
    }

    /** Valida al candidato y le abre una sesion atada a su cuestionario: devuelve su token. */
    public CuestionarioAsignadoDTO iniciarSesionCandidato(TipoDocumento tipo, String nroDocumento,
            String clave) {
        int idCuestionario = autenticarCandidato(tipo, nroDocumento, clave);
        return new CuestionarioAsignadoDTO(idCuestionario,
                registroSesiones.abrirSesionCandidato(idCuestionario));
    }

    public void cerrarSesion(String token) {
        registroSesiones.cerrar(token);
    }

    private boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
