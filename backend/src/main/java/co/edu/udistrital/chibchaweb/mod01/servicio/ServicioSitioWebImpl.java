package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class ServicioSitioWebImpl implements ServicioSitioWeb {

    private final RepositorioSitioWeb repositorioSitioWeb;
    private final RepositorioCliente repositorioCliente;
    private final RepositorioPaqueteHosting repositorioPaquete;
    private final RepositorioPlanPago repositorioPlan;

    public ServicioSitioWebImpl(RepositorioSitioWeb repositorioSitioWeb, RepositorioCliente repositorioCliente,
                                RepositorioPaqueteHosting repositorioPaquete, RepositorioPlanPago repositorioPlan) {
        this.repositorioSitioWeb = repositorioSitioWeb;
        this.repositorioCliente = repositorioCliente;
        this.repositorioPaquete = repositorioPaquete;
        this.repositorioPlan = repositorioPlan;
    }

    @Override
    @Transactional
    public SitioWeb registrar(Integer idCliente, SitioWeb sitioWeb) {
        if (sitioWeb == null) {
            throw new IllegalArgumentException("El sitio web es obligatorio.");
        }
        String nombre = sitioWeb.getNombre();
        if (nombre == null || nombre.isBlank() || nombre.length() > 100) {
            throw new IllegalArgumentException("El nombre del sitio es obligatorio y admite hasta 100 caracteres.");
        }
        Cliente cliente = repositorioCliente.buscarPorId(idCliente)
                .orElseThrow(() -> new NoSuchElementException("El cliente no existe."));
        if (!sitioWeb.getPaquete().getActivo() || !sitioWeb.getPlan().getActivo()) {
            throw new IllegalArgumentException("El paquete y el plan deben estar activos.");
        }
        sitioWeb.calcularValorPeriodo();
        boolean repetido = repositorioSitioWeb.buscarPorCliente(idCliente).stream()
                .anyMatch(existente -> existente.getNombre().equalsIgnoreCase(nombre));
        if (repetido) {
            throw new IllegalStateException("Ya tienes un sitio con ese nombre.");
        }
        cliente.agregarSitioWeb(sitioWeb);
        return repositorioSitioWeb.guardar(sitioWeb);
    }

    @Override
    @Transactional
    public SitioWeb registrar(Integer idCliente, String nombre, Plataforma plataforma, Integer idPaquete,
                              Integer idPlan) {
        if (nombre == null) {
            throw new IllegalArgumentException("El nombre del sitio es obligatorio y admite hasta 100 caracteres.");
        }
        SitioWeb sitio = new SitioWeb(nombre.trim(), plataforma, paqueteActivo(idPaquete), planActivo(idPlan),
                FechaHora.ahora().getFecha());
        return registrar(idCliente, sitio);
    }

    @Override
    @Transactional
    public SitioWeb actualizar(Integer idCliente, Integer idSitioWeb, Integer idPaquete, Integer idPlan,
                               Plataforma plataforma) {
        SitioWeb sitio = propio(idCliente, idSitioWeb);
        if (idPaquete != null) {
            sitio.cambiarPaquete(paqueteActivo(idPaquete));
        }
        if (idPlan != null) {
            sitio.cambiarPlan(planActivo(idPlan));
        }
        if (plataforma != null) {
            sitio.cambiarPlataforma(plataforma);
        }
        return actualizar(sitio);
    }

    @Override
    @Transactional
    public SitioWeb darDeBaja(Integer idCliente, Integer idSitioWeb) {
        SitioWeb sitio = propio(idCliente, idSitioWeb);
        sitio.darDeBaja();
        return repositorioSitioWeb.actualizar(sitio);
    }

    private SitioWeb propio(Integer idCliente, Integer idSitioWeb) {
        return repositorioSitioWeb.buscarPorCliente(idCliente).stream()
                .filter(s -> s.getId().equals(idSitioWeb)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("El sitio web no existe."));
    }

    private PaqueteHosting paqueteActivo(Integer idPaquete) {
        return Optional.ofNullable(idPaquete).flatMap(repositorioPaquete::buscarPorId)
                .filter(PaqueteHosting::getActivo)
                .orElseThrow(() -> new IllegalArgumentException("El paquete elegido no está disponible."));
    }

    private PlanPago planActivo(Integer idPlan) {
        return Optional.ofNullable(idPlan).flatMap(repositorioPlan::buscarPorId)
                .filter(PlanPago::getActivo)
                .orElseThrow(() -> new IllegalArgumentException("El plan elegido no está disponible."));
    }

    @Override
    @Transactional
    public SitioWeb actualizar(SitioWeb sitioWeb) {
        if (sitioWeb == null || sitioWeb.getId() == null) {
            throw new IllegalArgumentException("El sitio web es obligatorio.");
        }
        SitioWeb guardado = repositorioSitioWeb.buscarPorId(sitioWeb.getId())
                .orElseThrow(() -> new NoSuchElementException("El sitio web no existe."));
        if (guardado.getEstado() == EstadoSitioWeb.DADO_DE_BAJA) {
            throw new IllegalStateException("Un sitio dado de baja no se puede modificar.");
        }
        sitioWeb.calcularValorPeriodo();
        return repositorioSitioWeb.actualizar(sitioWeb);
    }

    @Override
    @Transactional
    public void darDeBaja(Integer idSitioWeb) {
        SitioWeb sitioWeb = repositorioSitioWeb.buscarPorId(idSitioWeb)
                .orElseThrow(() -> new NoSuchElementException("El sitio web no existe."));
        sitioWeb.darDeBaja();
        repositorioSitioWeb.actualizar(sitioWeb);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SitioWeb> buscarPorCliente(Integer idCliente) {
        return repositorioSitioWeb.buscarPorCliente(idCliente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SitioWeb> listarPorCobrar(Fecha fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("Indica la fecha del ciclo de cobro.");
        }
        return repositorioSitioWeb.buscarPorCobrar(fecha);
    }

    @Override
    @Transactional
    public void registrarCobroGenerado(Integer idSitioWeb) {
        SitioWeb sitioWeb = repositorioSitioWeb.buscarPorId(idSitioWeb)
                .orElseThrow(() -> new NoSuchElementException("El sitio web no existe."));
        if (sitioWeb.getEstado() != EstadoSitioWeb.ACTIVO) {
            throw new IllegalStateException("Solo un sitio activo avanza su fecha de próximo cobro.");
        }
        sitioWeb.avanzarFechaProximoCobro();
        repositorioSitioWeb.actualizar(sitioWeb);
    }
}
