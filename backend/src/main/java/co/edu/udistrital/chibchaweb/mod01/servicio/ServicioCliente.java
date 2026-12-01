package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import java.util.Optional;

public interface ServicioCliente {

    Cliente crear(Cliente cliente);

    Optional<Cliente> buscarPorId(Integer idCliente);
}
