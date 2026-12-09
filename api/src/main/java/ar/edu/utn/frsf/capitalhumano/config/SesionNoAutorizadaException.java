package ar.edu.utn.frsf.capitalhumano.config;

/** El pedido no trae una sesión válida o la sesión no alcanza para ese recurso. */
public class SesionNoAutorizadaException extends RuntimeException {

    public SesionNoAutorizadaException(String mensaje) {
        super(mensaje);
    }
}
