package ar.edu.utn.frsf.capitalhumano.controller;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import ar.edu.utn.frsf.capitalhumano.config.InterceptorSesion;
import ar.edu.utn.frsf.capitalhumano.config.SesionNoAutorizadaException;
import ar.edu.utn.frsf.capitalhumano.dao.ConsultorDAO;
import ar.edu.utn.frsf.capitalhumano.dominio.Consultor;

/**
 * Consultor de la sesion del pedido en curso (lo deja el InterceptorSesion a
 * partir del token). Los controladores se lo pasan a los gestores que lo
 * registran (evaluaciones y auditoria de bajas).
 */
@Component
public class UsuarioActual {

    private final ConsultorDAO consultorDAO;

    public UsuarioActual(ConsultorDAO consultorDAO) {
        this.consultorDAO = consultorDAO;
    }

    public Consultor actual() {
        Object nombre = RequestContextHolder.currentRequestAttributes()
                .getAttribute(InterceptorSesion.ATRIBUTO_CONSULTOR, RequestAttributes.SCOPE_REQUEST);
        if (nombre == null) {
            throw new SesionNoAutorizadaException("Debe iniciar sesión para realizar esta operación");
        }
        return consultorDAO.buscarOCrear(nombre.toString());
    }
}
