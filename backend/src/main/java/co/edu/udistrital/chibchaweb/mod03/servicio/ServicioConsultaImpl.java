package co.edu.udistrital.chibchaweb.mod03.servicio;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ServicioConsultaImpl implements ServicioConsulta {

    private static final int TICKETS_POR_CONSULTA = 100;

    private final ServicioCliente servicioCliente;
    private final ServicioEmpleado servicioEmpleado;
    private final ServicioDistribuidor servicioDistribuidor;
    private final ServicioCobro servicioCobro;
    private final ServicioComision servicioComision;
    private final ServicioTicket servicioTicket;
    private final ServicioEnrutamiento servicioEnrutamiento;

    public ServicioConsultaImpl(ServicioCliente servicioCliente, ServicioEmpleado servicioEmpleado,
                                ServicioDistribuidor servicioDistribuidor, ServicioCobro servicioCobro,
                                ServicioComision servicioComision, ServicioTicket servicioTicket,
                                ServicioEnrutamiento servicioEnrutamiento) {
        this.servicioCliente = servicioCliente;
        this.servicioEmpleado = servicioEmpleado;
        this.servicioDistribuidor = servicioDistribuidor;
        this.servicioCobro = servicioCobro;
        this.servicioComision = servicioComision;
        this.servicioTicket = servicioTicket;
        this.servicioEnrutamiento = servicioEnrutamiento;
    }

    @Override
    public List<Cliente> consultarClientes(CriterioBusquedaCliente criterio) {
        exigir(criterio, "El criterio de búsqueda es obligatorio.");
        return servicioCliente.buscar(criterio);
    }

    @Override
    public List<Empleado> consultarEmpleados(CriterioBusquedaEmpleado criterio) {
        exigir(criterio, "El criterio de búsqueda es obligatorio.");
        return servicioEmpleado.buscar(criterio);
    }

    @Override
    public List<Distribuidor> consultarDistribuidores(CriterioBusquedaDistribuidor criterio) {
        exigir(criterio, "El criterio de búsqueda es obligatorio.");
        return servicioDistribuidor.buscar(criterio);
    }

    @Override
    public Optional<Cliente> consultarDetalleCliente(Integer idCliente) {
        exigir(idCliente, "Indica el cliente.");
        return servicioCliente.buscarPorId(idCliente);
    }

    @Override
    public List<Pago> consultarPagos(Integer idContratante) {
        exigir(idContratante, "Indica el cliente o distribuidor.");
        return servicioCobro.consultarHistorico(idContratante, null);
    }

    @Override
    public List<Ticket> consultarTickets(Integer idContratante) {
        exigir(idContratante, "Indica el cliente o distribuidor.");
        CriterioBusquedaTicket criterio = new CriterioBusquedaTicket(1);
        criterio.setTamanioPagina(TICKETS_POR_CONSULTA);
        criterio.setIdContratante(idContratante);
        return servicioTicket.consultar(criterio);
    }

    @Override
    public Optional<Empleado> consultarDetalleEmpleado(Integer idEmpleado) {
        exigir(idEmpleado, "Indica el empleado.");
        return servicioEmpleado.buscarPorId(idEmpleado);
    }

    @Override
    public Optional<NivelSoporte> consultarNivelAgente(Integer idAgente) {
        exigir(idAgente, "Indica el agente.");
        return servicioEnrutamiento.buscarNivelDeAgente(idAgente);
    }

    @Override
    public List<Ticket> consultarTicketsAtendidos(Integer idAgente) {
        exigir(idAgente, "Indica el agente.");
        CriterioBusquedaTicket criterio = new CriterioBusquedaTicket(1);
        criterio.setTamanioPagina(TICKETS_POR_CONSULTA);
        criterio.setIdAgente(idAgente);
        return servicioTicket.consultar(criterio);
    }

    @Override
    public Optional<Distribuidor> consultarDetalleDistribuidor(Integer idDistribuidor) {
        exigir(idDistribuidor, "Indica el distribuidor.");
        return servicioDistribuidor.buscarPorId(idDistribuidor);
    }

    @Override
    public List<LiquidacionComision> consultarLiquidaciones(Integer idDistribuidor) {
        exigir(idDistribuidor, "Indica el distribuidor.");
        return servicioComision.consultarLiquidaciones(idDistribuidor, null);
    }

    private static void exigir(Object valor, String mensaje) {
        if (valor == null) {
            throw new IllegalArgumentException(mensaje);
        }
    }
}
