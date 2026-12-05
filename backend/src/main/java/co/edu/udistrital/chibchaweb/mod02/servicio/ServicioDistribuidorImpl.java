package co.edu.udistrital.chibchaweb.mod02.servicio;

import static co.edu.udistrital.chibchaweb.mod02.servicio.ValidacionesPerfil.exigirCorreo;
import static co.edu.udistrital.chibchaweb.mod02.servicio.ValidacionesPerfil.exigirPatron;
import static co.edu.udistrital.chibchaweb.mod02.servicio.ValidacionesPerfil.exigirTelefono;
import static co.edu.udistrital.chibchaweb.mod02.servicio.ValidacionesPerfil.exigirTexto;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ServicioDistribuidorImpl implements ServicioDistribuidor {

    private static final Pattern NIT = Pattern.compile("^[0-9]{5,15}(-[0-9])?$");

    private final RepositorioDistribuidor repositorioDistribuidor;
    private final ServicioCliente servicioCliente;
    private final Integer umbralPremium;

    public ServicioDistribuidorImpl(RepositorioDistribuidor repositorioDistribuidor, ServicioCliente servicioCliente,
                                    @Value("${chibchaweb.distribuidor.umbral-premium:100}") Integer umbralPremium) {
        if (umbralPremium == null || umbralPremium < 0) {
            throw new IllegalArgumentException("El umbral premium debe ser un entero mayor o igual a 0.");
        }
        this.repositorioDistribuidor = repositorioDistribuidor;
        this.servicioCliente = servicioCliente;
        this.umbralPremium = umbralPremium;
    }

    @Override
    @Transactional
    public Distribuidor crear(Distribuidor distribuidor) {
        if (distribuidor == null) {
            throw new IllegalArgumentException("El distribuidor es obligatorio.");
        }
        exigirPatron(distribuidor.getNumeroDocumento(), NIT,
                "El NIT debe tener de 5 a 15 dígitos, con dígito de verificación opcional.");
        exigirTexto(distribuidor.getRazonSocial(), 120, "La razón social es obligatoria y admite hasta 120 caracteres.");
        exigirTexto(distribuidor.getNombreContacto(), 80,
                "El nombre de contacto es obligatorio y admite hasta 80 caracteres.");
        exigirCorreo(distribuidor.getCorreo());
        exigirTelefono(distribuidor.getTelefono());
        exigirTexto(distribuidor.getBeneficiarioCheque(), 120,
                "El beneficiario del cheque es obligatorio y admite hasta 120 caracteres.");
        if (distribuidor.getDireccion() == null || !distribuidor.getDireccion().esValida()) {
            throw new IllegalArgumentException("La dirección no es válida.");
        }
        for (MedioPago medioPago : distribuidor.getMediosPago()) {
            if (!medioPago.esValido()) {
                throw new IllegalArgumentException("El medio de pago no es válido.");
            }
        }
        if (repositorioDistribuidor.buscarPorNit(distribuidor.getNumeroDocumento()).isPresent()) {
            throw new IllegalStateException("Ya existe un distribuidor con ese NIT.");
        }
        return repositorioDistribuidor.guardar(distribuidor);
    }

    @Override
    @Transactional
    public void asociarCliente(Integer idDistribuidor, Integer idCliente) {
        if (idCliente == null) {
            throw new IllegalArgumentException("Indica el cliente.");
        }
        Distribuidor distribuidor = obtener(idDistribuidor);
        if (!distribuidor.estaActivo()) {
            throw new IllegalStateException("El distribuidor está inactivo.");
        }
        Cliente cliente = servicioCliente.buscarPorIdParaActualizar(idCliente)
                .orElseThrow(() -> new NoSuchElementException("El cliente no existe."));
        if (!cliente.estaActivo()) {
            throw new IllegalStateException("El cliente está dado de baja.");
        }
        Optional<Distribuidor> actual = repositorioDistribuidor.buscarPorCliente(idCliente);
        if (actual.isPresent() && !actual.get().getId().equals(idDistribuidor)) {
            throw new IllegalStateException("El cliente ya pertenece a la cartera de otro distribuidor.");
        }
        distribuidor.agregarClienteCartera(cliente);
        distribuidor.recalcularCategoria(umbralPremium, FechaHora.ahora().getFecha());
        repositorioDistribuidor.actualizar(distribuidor);
    }

    @Override
    @Transactional
    public Boolean reclasificar(Integer idDistribuidor, Fecha fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("Indica la fecha de la reclasificación.");
        }
        Distribuidor distribuidor = obtener(idDistribuidor);
        Boolean cambio = distribuidor.recalcularCategoria(umbralPremium, fecha);
        if (cambio) {
            repositorioDistribuidor.actualizar(distribuidor);
        }
        return cambio;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Distribuidor> buscarPorId(Integer idDistribuidor) {
        return repositorioDistribuidor.buscarPorId(idDistribuidor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Distribuidor> buscar(CriterioBusquedaDistribuidor criterio) {
        if (criterio == null) {
            throw new IllegalArgumentException("El criterio de búsqueda es obligatorio.");
        }
        return repositorioDistribuidor.buscarPorCriterio(criterio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Distribuidor> buscarPorCliente(Integer idCliente) {
        if (idCliente == null) {
            throw new IllegalArgumentException("Indica el cliente.");
        }
        return repositorioDistribuidor.buscarPorCliente(idCliente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Distribuidor> listarActivos() {
        return repositorioDistribuidor.listarActivos();
    }

    private Distribuidor obtener(Integer idDistribuidor) {
        if (idDistribuidor == null) {
            throw new IllegalArgumentException("Indica el distribuidor.");
        }
        return repositorioDistribuidor.buscarPorId(idDistribuidor)
                .orElseThrow(() -> new NoSuchElementException("El distribuidor no existe."));
    }
}
