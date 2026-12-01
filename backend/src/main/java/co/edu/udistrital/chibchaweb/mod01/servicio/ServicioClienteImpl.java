package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class ServicioClienteImpl implements ServicioCliente {

    private final RepositorioCliente repositorioCliente;

    public ServicioClienteImpl(RepositorioCliente repositorioCliente) {
        this.repositorioCliente = repositorioCliente;
    }

    @Override
    @Transactional
    public Cliente crear(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente es obligatorio.");
        }
        if (cliente.getDireccion() == null || !cliente.getDireccion().esValida()) {
            throw new IllegalArgumentException("La dirección no es válida.");
        }
        if (cliente.getMediosPago().isEmpty()) {
            throw new IllegalArgumentException("El cliente necesita un medio de pago.");
        }
        for (MedioPago medioPago : cliente.getMediosPago()) {
            if (!medioPago.esValido()) {
                throw new IllegalArgumentException("El medio de pago no es válido.");
            }
        }
        if (repositorioCliente.buscarPorDocumento(cliente.getTipoDocumento(), cliente.getNumeroDocumento()).isPresent()) {
            throw new IllegalStateException("Ya existe un cliente con ese documento.");
        }
        return repositorioCliente.guardar(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Cliente> buscarPorId(Integer idCliente) {
        return repositorioCliente.buscarPorId(idCliente);
    }
}
