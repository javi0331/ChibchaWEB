package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class ServicioClienteImpl implements ServicioCliente {

    private final RepositorioCliente repositorioCliente;
    private final List<RestriccionBajaCliente> restricciones;
    private final ServicioControlAcceso servicioControlAcceso;

    public ServicioClienteImpl(RepositorioCliente repositorioCliente, List<RestriccionBajaCliente> restricciones,
                               ServicioControlAcceso servicioControlAcceso) {
        this.servicioControlAcceso = servicioControlAcceso;
        this.repositorioCliente = repositorioCliente;
        this.restricciones = List.copyOf(restricciones);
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
        if (medioPago instanceof TarjetaCredito nueva && yaRegistrada(cliente, nueva)) {
            throw new IllegalStateException("Esa tarjeta ya está registrada en tu perfil.");
        }
        cliente.agregarMedioPago(medioPago);
        repositorioCliente.actualizar(cliente);
    }

    private static boolean yaRegistrada(Cliente cliente, TarjetaCredito nueva) {
        String numero = nueva.obtenerNumeroCompleto();
        return cliente.getMediosPago().stream()
                .filter(TarjetaCredito.class::isInstance)
                .map(m -> ((TarjetaCredito) m).obtenerNumeroCompleto())
                .anyMatch(existente -> existente != null && existente.equals(numero));
    }

    @Override
    @Transactional
    public void retirarMedioPago(Integer idCliente, Integer idMedioPago) {
        Cliente cliente = obtener(idCliente);
        cliente.retirarMedioPago(idMedioPago);
        repositorioCliente.actualizar(cliente);
    }

    @Override
    @Transactional
    public void darDeBaja(Integer idCliente) {
        Cliente cliente = obtener(idCliente);
        if (!cliente.estaActivo()) {
            throw new IllegalStateException("El perfil ya está dado de baja.");
        }
        for (RestriccionBajaCliente restriccion : restricciones) {
            Optional<String> impedimento = restriccion.obtenerImpedimento(idCliente);
            if (impedimento.isPresent()) {
                throw new IllegalStateException(impedimento.get());
            }
        }
        if (cliente.tieneDominiosActivos()) {
            throw new IllegalStateException("No puedes darte de baja mientras tengas dominios activos.");
        }
        boolean conSitiosVigentes = cliente.getSitiosWeb().stream()
                .anyMatch(sitio -> sitio.getEstado() != EstadoSitioWeb.DADO_DE_BAJA);
        if (conSitiosVigentes) {
            throw new IllegalStateException("Debes dar de baja todos tus sitios web antes de darte de baja.");
        }
        cliente.darDeBaja();
        repositorioCliente.actualizar(cliente);
        servicioControlAcceso.desactivarCuenta(idCliente, TipoTitular.CONTRATANTE);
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

    @Override
    @Transactional(readOnly = true)
    public List<Cliente> buscar(CriterioBusquedaCliente criterio) {
        if (criterio == null) {
            throw new IllegalArgumentException("El criterio de búsqueda es obligatorio.");
        }
        return repositorioCliente.buscarPorCriterio(criterio);
    }

    @Override
    @Transactional
    public Optional<Cliente> buscarPorIdParaActualizar(Integer idCliente) {
        return repositorioCliente.buscarPorIdParaActualizar(idCliente);
    }
}
