package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ServicioSitioWebImpl implements ServicioSitioWeb {

    private final RepositorioSitioWeb repositorioSitioWeb;
    private final RepositorioCliente repositorioCliente;

    public ServicioSitioWebImpl(RepositorioSitioWeb repositorioSitioWeb, RepositorioCliente repositorioCliente) {
        this.repositorioSitioWeb = repositorioSitioWeb;
        this.repositorioCliente = repositorioCliente;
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
}
