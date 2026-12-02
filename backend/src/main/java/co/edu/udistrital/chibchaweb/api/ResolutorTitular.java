package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.repositorio.RepositorioEmpleado;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;

@Component
public class ResolutorTitular {

    public record DatosTitular(String nombre, String nombreCompleto, String telefono) {
    }

    private final ServicioCliente servicioCliente;
    private final RepositorioEmpleado repositorioEmpleado;

    public ResolutorTitular(ServicioCliente servicioCliente, RepositorioEmpleado repositorioEmpleado) {
        this.servicioCliente = servicioCliente;
        this.repositorioEmpleado = repositorioEmpleado;
    }

    public Optional<Cliente> cliente(CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
            return Optional.empty();
        }
        return servicioCliente.buscarPorId(cuenta.getIdTitular());
    }

    public static Integer idContratante(CuentaUsuario cuenta, String mensajeSiNoEsCliente) {
        if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, mensajeSiNoEsCliente);
        }
        return cuenta.getIdTitular();
    }

    public DatosTitular datos(CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() == TipoTitular.EMPLEADO) {
            Optional<Empleado> empleado = repositorioEmpleado.buscarPorId(cuenta.getIdTitular());
            if (empleado.isPresent()) {
                Empleado e = empleado.get();
                return new DatosTitular(primeraPalabra(e.getNombres()) + " " + primeraPalabra(e.getApellidos()),
                        e.obtenerNombreCompleto(), e.getTelefono());
            }
        }
        Optional<Cliente> cliente = cliente(cuenta);
        if (cliente.isPresent()) {
            Cliente c = cliente.get();
            return new DatosTitular(primeraPalabra(c.getNombres()) + " " + primeraPalabra(c.getApellidos()),
                    c.obtenerNombreCompleto(), c.getTelefono());
        }
        return new DatosTitular(cuenta.getNombreUsuario(), cuenta.getNombreUsuario(), null);
    }

    private static String primeraPalabra(String texto) {
        return texto.trim().split("\s+")[0];
    }
}
