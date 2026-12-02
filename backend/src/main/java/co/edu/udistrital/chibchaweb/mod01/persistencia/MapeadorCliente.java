package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public class MapeadorCliente implements RepositorioCliente {

    private final ClienteJpa clienteJpa;

    public MapeadorCliente(ClienteJpa clienteJpa) {
        this.clienteJpa = clienteJpa;
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        return clienteJpa.save(cliente);
    }

    @Override
    public Cliente actualizar(Cliente cliente) {
        return clienteJpa.save(cliente);
    }

    @Override
    public Optional<Cliente> buscarPorId(Integer id) {
        return clienteJpa.buscarPorId(id);
    }

    @Override
    public Optional<Cliente> buscarPorIdParaActualizar(Integer id) {
        return clienteJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public Optional<Cliente> buscarPorDocumento(TipoDocumento tipoDocumento, String numeroDocumento) {
        return clienteJpa.buscarPorDocumento(tipoDocumento, numeroDocumento);
    }
}
