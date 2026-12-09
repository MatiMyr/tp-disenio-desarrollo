package ar.edu.utn.frsf.capitalhumano.dominio;

import ar.edu.utn.frsf.capitalhumano.util.Textos;

/**
 * Patron Factory: unico lugar donde se arma un {@link Factor} nuevo a partir de
 * los datos del alta (CU017). Normaliza los textos para que el gestor no
 * repita esa logica.
 */
public final class FabricaFactor {

    private FabricaFactor() {
    }

    /**
     * Crea un factor sin eliminar y asociado a la competencia.
     *
     * @param descripcion opcional: si viene vacia queda en {@code null}
     */
    public static Factor crear(String codigo, String nombre, String descripcion, int nroOrden,
            Competencia competencia) {
        Factor factor = new Factor(Textos.enMayusculas(codigo), Textos.enMayusculas(nombre));
        factor.setDescripcion(descripcion == null || descripcion.isBlank() ? null : Textos.enMayusculas(descripcion));
        factor.setNroOrden(nroOrden);
        factor.setEliminado(false);
        factor.setCompetencia(competencia);
        return factor;
    }
}
