package co.edu.udistrital.chibchaweb.mod05.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import java.util.List;
import org.junit.jupiter.api.Test;

class CriterioBusquedaSolicitudTest {

    @Test
    void naceVacioConPaginaUnoYVeinteRegistros() {
        CriterioBusquedaSolicitud criterio = new CriterioBusquedaSolicitud(null);
        assertTrue(criterio.estaVacio());
        assertEquals(1, criterio.getPagina());
        assertEquals(20, criterio.getTamanioPagina());
        assertEquals(1, new CriterioBusquedaSolicitud(0).getPagina());
        assertEquals(3, new CriterioBusquedaSolicitud(3).getPagina());
    }

    @Test
    void cualquierFiltroLoDejaDeSerVacio() {
        CriterioBusquedaSolicitud conCliente = new CriterioBusquedaSolicitud(1);
        conCliente.agregarCliente(7);
        conCliente.agregarCliente(7);
        conCliente.agregarCliente(9);
        assertFalse(conCliente.estaVacio());
        assertEquals(List.of(7, 9), conCliente.getIdsCliente());
        assertThrows(UnsupportedOperationException.class, () -> conCliente.getIdsCliente().add(1));

        CriterioBusquedaSolicitud conEstado = new CriterioBusquedaSolicitud(1);
        conEstado.setEstado(EstadoSolicitud.APROBADA);
        assertFalse(conEstado.estaVacio());

        CriterioBusquedaSolicitud conRegistrador = new CriterioBusquedaSolicitud(1);
        conRegistrador.setIdRegistrador(2);
        assertFalse(conRegistrador.estaVacio());

        CriterioBusquedaSolicitud conPeriodo = new CriterioBusquedaSolicitud(1);
        conPeriodo.setPeriodo(new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 12, 31)));
        assertFalse(conPeriodo.estaVacio());
    }
}
