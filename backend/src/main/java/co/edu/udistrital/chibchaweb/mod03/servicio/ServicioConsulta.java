package co.edu.udistrital.chibchaweb.mod03.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import java.util.List;
import java.util.Optional;

public interface ServicioConsulta {

    List<Cliente> consultarClientes(CriterioBusquedaCliente criterio);

    List<Empleado> consultarEmpleados(CriterioBusquedaEmpleado criterio);

    List<Distribuidor> consultarDistribuidores(CriterioBusquedaDistribuidor criterio);

    Optional<Cliente> consultarDetalleCliente(Integer idCliente);

    List<Pago> consultarPagos(Integer idContratante);

    List<Ticket> consultarTickets(Integer idContratante);

    Optional<Empleado> consultarDetalleEmpleado(Integer idEmpleado);

    Optional<NivelSoporte> consultarNivelAgente(Integer idAgente);

    List<Ticket> consultarTicketsAtendidos(Integer idAgente);

    Optional<Distribuidor> consultarDetalleDistribuidor(Integer idDistribuidor);

    List<LiquidacionComision> consultarLiquidaciones(Integer idDistribuidor);
}
