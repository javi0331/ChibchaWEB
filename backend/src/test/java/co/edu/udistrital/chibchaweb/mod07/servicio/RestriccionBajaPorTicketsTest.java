package co.edu.udistrital.chibchaweb.mod07.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.servicio.RestriccionBajaCliente;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestriccionBajaPorTicketsTest {

    private RepositorioTicket repositorio;
    private RestriccionBajaCliente restriccion;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioTicket.class);
        restriccion = new RestriccionBajaPorTickets(repositorio);
    }

    @Test
    void impideLaBajaConTicketsSinCerrar() {
        when(repositorio.contarAbiertosPorContratante(7)).thenReturn(2);
        Optional<String> impedimento = restriccion.obtenerImpedimento(7);
        assertTrue(impedimento.isPresent());
        assertTrue(impedimento.get().contains("tickets de soporte sin cerrar"));
    }

    @Test
    void permiteLaBajaSinTicketsSinCerrar() {
        when(repositorio.contarAbiertosPorContratante(7)).thenReturn(0);
        assertEquals(Optional.empty(), restriccion.obtenerImpedimento(7));
    }

    @Test
    void noAfectaAUnClienteAjeno() {
        when(repositorio.contarAbiertosPorContratante(7)).thenReturn(1);
        when(repositorio.contarAbiertosPorContratante(8)).thenReturn(0);
        assertTrue(restriccion.obtenerImpedimento(7).isPresent());
        assertEquals(Optional.empty(), restriccion.obtenerImpedimento(8));
    }

    @Test
    void rechazaUnClienteNulo() {
        assertThrows(IllegalArgumentException.class, () -> restriccion.obtenerImpedimento(null));
    }
}
