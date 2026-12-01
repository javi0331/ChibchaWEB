package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.NoSuchElementException;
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
    @Transactional
    public Cliente actualizar(Cliente cliente) {
        if (cliente == null || cliente.getId() == null) {
            throw new IllegalArgumentException("El cliente a actualizar debe existir.");
        }
        if (cliente.getNombres() == null || cliente.getNombres().isBlank() || cliente.getNombres().length() > 80) {
            throw new IllegalArgumentException("Los nombres son obligatorios y admiten hasta 80 caracteres.");
        }
        if (cliente.getApellidos() == null || cliente.getApellidos().length() > 80) {
            throw new IllegalArgumentException("Los apellidos admiten hasta 80 caracteres.");
        }
        if (cliente.getDireccion() == null || !cliente.getDireccion().esValida()) {
            throw new IllegalArgumentException("La dirección no es válida.");
        }
        for (MedioPago medioPago : cliente.getMediosPago()) {
            if (!medioPago.esValido()) {
                throw new IllegalArgumentException("El medio de pago no es válido.");
            }
        }
        return repositorioCliente.actualizar(cliente);
    }

    @Override
    @Transactional
    public void agregarMedioPago(Integer idCliente, MedioPago medioPago) {
        if (medioPago == null || !medioPago.esValido()) {
            throw new IllegalArgumentException("El medio de pago no es válido.");
        }
        Cliente cliente = obtener(idCliente);
        cliente.agregarMedioPago(medioPago);
        repositorioCliente.actualizar(cliente);
    }

    @Override
    @Transactional
    public void retirarMedioPago(Integer idCliente, Integer idMedioPago) {
        Cliente cliente = obtener(idCliente);
        cliente.retirarMedioPago(idMedioPago);
        repositorioCliente.actualizar(cliente);
    }

    private Cliente obtener(Integer idCliente) {
        return repositorioCliente.buscarPorId(idCliente)
                .orElseThrow(() -> new NoSuchElementException("El cliente no existe."));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Cliente> buscarPorId(Integer idCliente) {
        return repositorioCliente.buscarPorId(idCliente);
    }
}
