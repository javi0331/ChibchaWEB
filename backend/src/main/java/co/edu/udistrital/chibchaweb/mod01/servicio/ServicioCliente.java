package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import java.util.Optional;

public interface ServicioCliente {

    Cliente crear(Cliente cliente);

    Cliente actualizar(Cliente cliente);

    void agregarMedioPago(Integer idCliente, MedioPago medioPago);

    void retirarMedioPago(Integer idCliente, Integer idMedioPago);

    void darDeBaja(Integer idCliente);

    Optional<Cliente> buscarPorId(Integer idCliente);

    Optional<Cliente> buscarPorIdParaActualizar(Integer idCliente);
}
