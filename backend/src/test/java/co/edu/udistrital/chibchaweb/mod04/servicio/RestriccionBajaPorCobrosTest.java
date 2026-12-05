package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.servicio.RestriccionBajaCliente;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestriccionBajaPorCobrosTest {

    private RepositorioOrdenCobro repositorio;
    private RestriccionBajaCliente restriccion;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioOrdenCobro.class);
        restriccion = new RestriccionBajaPorCobros(repositorio);
    }

    @Test
    void impideLaBajaConOrdenesPendientes() {
        when(repositorio.buscarPendientesPorPagador(7)).thenReturn(List.of(mock(OrdenCobro.class)));
        Optional<String> impedimento = restriccion.obtenerImpedimento(7);
        assertTrue(impedimento.isPresent());
        assertTrue(impedimento.get().contains("órdenes de cobro pendientes"));
    }

    @Test
    void permiteLaBajaSinOrdenesPendientes() {
        when(repositorio.buscarPendientesPorPagador(7)).thenReturn(List.of());
        assertEquals(Optional.empty(), restriccion.obtenerImpedimento(7));
    }

    @Test
    void noAfectaAUnClienteAjeno() {
        when(repositorio.buscarPendientesPorPagador(7)).thenReturn(List.of(mock(OrdenCobro.class)));
        when(repositorio.buscarPendientesPorPagador(8)).thenReturn(List.of());
        assertTrue(restriccion.obtenerImpedimento(7).isPresent());
        assertEquals(Optional.empty(), restriccion.obtenerImpedimento(8));
    }

    @Test
    void rechazaUnClienteNulo() {
        assertThrows(IllegalArgumentException.class, () -> restriccion.obtenerImpedimento(null));
    }
}
