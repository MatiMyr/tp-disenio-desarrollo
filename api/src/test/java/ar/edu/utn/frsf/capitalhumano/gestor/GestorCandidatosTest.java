package ar.edu.utn.frsf.capitalhumano.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import ar.edu.utn.frsf.capitalhumano.config.ErroresValidacionException;
import ar.edu.utn.frsf.capitalhumano.config.ReglaNegocioException;
import ar.edu.utn.frsf.capitalhumano.dao.CandidatoDAO;
import ar.edu.utn.frsf.capitalhumano.dao.ResultadoImportacion;
import ar.edu.utn.frsf.capitalhumano.dominio.Candidato;
import ar.edu.utn.frsf.capitalhumano.dominio.TipoDocumento;
import ar.edu.utn.frsf.capitalhumano.dto.CandidatoGestionDTO;
import ar.edu.utn.frsf.capitalhumano.dto.EstadisticaImportacionDTO;
import ar.edu.utn.frsf.capitalhumano.externo.IImportadorCandidatos;

@ExtendWith(MockitoExtension.class)
class GestorCandidatosTest {

    @Mock
    private CandidatoDAO candidatoDAO;

    @Mock
    private IImportadorCandidatos importador;

    @InjectMocks
    private GestorCandidatos gestor;

    private final InputStream archivo = new ByteArrayInputStream(new byte[0]);

    private Candidato candidato(int nro, String apellido) {
        Candidato c = new Candidato();
        c.setNroCandidato(nro);
        c.setApellido(apellido);
        c.setNombre("Ana");
        c.setTipoDocumento(TipoDocumento.DNI);
        c.setNroDocumento("3000000" + nro);
        return c;
    }

    @Test
    void buscarCandidatos_convierteLosCandidatosEnDTOs() {
        when(candidatoDAO.buscarPorCriterios("Perez", null, null))
                .thenReturn(List.of(candidato(1, "Perez")));

        List<CandidatoGestionDTO> resultado = gestor.buscarCandidatos("Perez", null, null);

        assertEquals(List.of(new CandidatoGestionDTO(1, "Perez", "Ana", "DNI", "30000001")), resultado);
    }

    @Test
    void importarCandidatos_devuelveLaEstadisticaDelDAO() {
        List<Candidato> leidos = List.of(candidato(1, "Perez"), candidato(2, "Gomez"));
        ResultadoImportacion resultado = new ResultadoImportacion();
        resultado.setCandidatosCreados(1);
        resultado.setCandidatosActualizados(1);
        resultado.setCandidatosEliminados(0);
        when(importador.leer(archivo)).thenReturn(leidos);
        when(candidatoDAO.importar(leidos)).thenReturn(resultado);

        EstadisticaImportacionDTO dto = gestor.importarCandidatos(archivo);

        assertEquals(new EstadisticaImportacionDTO(1, 1, 0), dto);
    }

    @Test
    void importarCandidatos_rechazaNrosDeCandidatoRepetidosEnElArchivo() {
        when(importador.leer(archivo))
                .thenReturn(List.of(candidato(1, "Perez"), candidato(1, "Gomez"), candidato(2, "Lopez")));

        ErroresValidacionException e = assertThrows(ErroresValidacionException.class,
                () -> gestor.importarCandidatos(archivo));

        assertEquals(1, e.getErrores().size());
        assertTrue(e.getErrores().get(0).contains("1"));
        verify(candidatoDAO, never()).importar(any());
    }

    @Test
    void importarCandidatos_siElArchivoEsInvalidoNoTocaLaBaseDeDatos() {
        when(importador.leer(archivo)).thenThrow(new ErroresValidacionException("archivo inválido"));

        assertThrows(ErroresValidacionException.class, () -> gestor.importarCandidatos(archivo));

        verifyNoInteractions(candidatoDAO);
    }

    @Test
    void importarCandidatos_documentoDeOtroCandidatoEsReglaDeNegocio() {
        List<Candidato> leidos = List.of(candidato(1, "Perez"));
        when(importador.leer(archivo)).thenReturn(leidos);
        when(candidatoDAO.importar(leidos)).thenThrow(new DuplicateKeyException("documento repetido"));

        assertThrows(ReglaNegocioException.class, () -> gestor.importarCandidatos(archivo));
    }
}
