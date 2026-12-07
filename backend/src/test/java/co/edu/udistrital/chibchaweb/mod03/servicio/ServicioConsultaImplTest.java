package co.edu.udistrital.chibchaweb.mod03.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.servicio.ServicioComision;
import co.edu.udistrital.chibchaweb.mod07.dominio.CriterioBusquedaTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioEnrutamiento;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioTicket;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ServicioConsultaImplTest {

    private ServicioCliente servicioCliente;
    private ServicioEmpleado servicioEmpleado;
    private ServicioDistribuidor servicioDistribuidor;
    private ServicioCobro servicioCobro;
    private ServicioComision servicioComision;
    private ServicioTicket servicioTicket;
    private ServicioEnrutamiento servicioEnrutamiento;
    private ServicioConsultaImpl servicio;

    @BeforeEach
    void preparar() {
        servicioCliente = mock(ServicioCliente.class);
        servicioEmpleado = mock(ServicioEmpleado.class);
        servicioDistribuidor = mock(ServicioDistribuidor.class);
        servicioCobro = mock(ServicioCobro.class);
        servicioComision = mock(ServicioComision.class);
        servicioTicket = mock(ServicioTicket.class);
        servicioEnrutamiento = mock(ServicioEnrutamiento.class);
        servicio = new ServicioConsultaImpl(servicioCliente, servicioEmpleado, servicioDistribuidor, servicioCobro,
                servicioComision, servicioTicket, servicioEnrutamiento);
    }

    @Test
    void consultaClientesConElCriterioRecibidoIncluidaLaCartera() {
        CriterioBusquedaCliente criterio = new CriterioBusquedaCliente(2);
        criterio.setIdDistribuidor(7);
        List<Cliente> esperados = List.of(mock(Cliente.class));
        when(servicioCliente.buscar(criterio)).thenReturn(esperados);
        assertSame(esperados, servicio.consultarClientes(criterio));
        verify(servicioCliente).buscar(criterio);
    }

    @Test
    void consultaEmpleadosYDistribuidoresPorSusServicios() {
        CriterioBusquedaEmpleado empleados = new CriterioBusquedaEmpleado(1);
        CriterioBusquedaDistribuidor distribuidores = new CriterioBusquedaDistribuidor(1);
        List<Empleado> listaEmpleados = List.of(mock(Empleado.class));
        List<Distribuidor> listaDistribuidores = List.of(mock(Distribuidor.class));
        when(servicioEmpleado.buscar(empleados)).thenReturn(listaEmpleados);
        when(servicioDistribuidor.buscar(distribuidores)).thenReturn(listaDistribuidores);
        assertSame(listaEmpleados, servicio.consultarEmpleados(empleados));
        assertSame(listaDistribuidores, servicio.consultarDistribuidores(distribuidores));
    }

    @Test
    void rechazaCriteriosNulosSinTocarOtrosModulos() {
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarClientes(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarEmpleados(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarDistribuidores(null));
        verifyNoInteractions(servicioCliente, servicioEmpleado, servicioDistribuidor);
    }

    @Test
    void rechazaIdentificadoresNulos() {
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarDetalleCliente(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarPagos(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarTickets(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarDetalleEmpleado(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarNivelAgente(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarTicketsAtendidos(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarDetalleDistribuidor(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarLiquidaciones(null));
        verifyNoInteractions(servicioCobro, servicioComision, servicioTicket, servicioEnrutamiento);
    }

    @Test
    void armaLasVistasDetalladasConLosServiciosDuenosDeCadaDato() {
        Optional<Cliente> cliente = Optional.of(mock(Cliente.class));
        Optional<Empleado> empleado = Optional.of(mock(Empleado.class));
        Optional<Distribuidor> distribuidor = Optional.of(mock(Distribuidor.class));
        Optional<NivelSoporte> nivel = Optional.empty();
        List<Pago> pagos = List.of(mock(Pago.class));
        List<LiquidacionComision> liquidaciones = List.of(mock(LiquidacionComision.class));
        when(servicioCliente.buscarPorId(3)).thenReturn(cliente);
        when(servicioEmpleado.buscarPorId(4)).thenReturn(empleado);
        when(servicioDistribuidor.buscarPorId(5)).thenReturn(distribuidor);
        when(servicioEnrutamiento.buscarNivelDeAgente(4)).thenReturn(nivel);
        when(servicioCobro.consultarHistorico(any(), isNull())).thenReturn(pagos);
        when(servicioComision.consultarLiquidaciones(5, null)).thenReturn(liquidaciones);
        assertSame(cliente, servicio.consultarDetalleCliente(3));
        assertSame(empleado, servicio.consultarDetalleEmpleado(4));
        assertSame(distribuidor, servicio.consultarDetalleDistribuidor(5));
        assertSame(nivel, servicio.consultarNivelAgente(4));
        assertSame(pagos, servicio.consultarPagos(3));
        assertSame(liquidaciones, servicio.consultarLiquidaciones(5));
        verify(servicioCobro).consultarHistorico(3, null);
    }

    @Test
    void consultaTicketsDelContratanteYDelAgenteConElCriterioCorrecto() {
        List<Ticket> tickets = List.of(mock(Ticket.class));
        when(servicioTicket.consultar(any())).thenReturn(tickets);
        assertSame(tickets, servicio.consultarTickets(9));
        assertSame(tickets, servicio.consultarTicketsAtendidos(11));
        ArgumentCaptor<CriterioBusquedaTicket> captor = ArgumentCaptor.forClass(CriterioBusquedaTicket.class);
        verify(servicioTicket, org.mockito.Mockito.times(2)).consultar(captor.capture());
        CriterioBusquedaTicket porContratante = captor.getAllValues().get(0);
        CriterioBusquedaTicket porAgente = captor.getAllValues().get(1);
        assertEquals(9, porContratante.getIdContratante());
        assertEquals(null, porContratante.getIdAgente());
        assertEquals(11, porAgente.getIdAgente());
        assertEquals(null, porAgente.getIdContratante());
        assertEquals(1, porContratante.getPagina());
        assertTrue(porContratante.getTamanioPagina() >= 1);
    }

    @Test
    void elCriterioDeClientesValidaPaginaYTamanio() {
        assertThrows(IllegalArgumentException.class, () -> new CriterioBusquedaCliente(0));
        assertThrows(IllegalArgumentException.class, () -> new CriterioBusquedaCliente(null));
        CriterioBusquedaCliente criterio = new CriterioBusquedaCliente(1);
        assertEquals(20, criterio.getTamanioPagina());
        assertTrue(criterio.estaVacio());
        assertThrows(IllegalArgumentException.class, () -> criterio.setTamanioPagina(0));
        assertThrows(IllegalArgumentException.class, () -> criterio.setTamanioPagina(101));
        criterio.setIdDistribuidor(1);
        assertEquals(false, criterio.estaVacio());
    }
}
