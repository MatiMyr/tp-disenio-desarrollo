package ar.edu.utn.frsf.capitalhumano.dao;

import java.util.List;

import ar.edu.utn.frsf.capitalhumano.dominio.Competencia;

public interface CompetenciaDAO {

    void guardar(Competencia competencia);

    void actualizar(Competencia competencia);

    void eliminar(String codigo);

    Competencia buscarPorCodigo(String codigo);

    List<Competencia> buscarPorNombre(String nombre);

    List<Competencia> buscarTodas();

    /** Indica si ya hay una competencia (incluso dada de baja) con ese código o nombre. */
    boolean existeCodigoONombre(String codigo, String nombre);

    boolean estaEnUso(String codigo);
}
