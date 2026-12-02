package co.edu.udistrital.chibchaweb.mod02.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ServicioEmpleadoImpl implements ServicioEmpleado {

    private static final Pattern DOCUMENTO = Pattern.compile("^[A-Za-z0-9]{5,20}$");
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+[.][^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+[1-9][0-9]{6,14}$");

    private final RepositorioEmpleado repositorioEmpleado;

    public ServicioEmpleadoImpl(RepositorioEmpleado repositorioEmpleado) {
        this.repositorioEmpleado = repositorioEmpleado;
    }

    @Override
    @Transactional
    public Empleado crear(Empleado empleado) {
        if (empleado == null) {
            throw new IllegalArgumentException("El empleado es obligatorio.");
        }
        if (empleado.getTipoDocumento() == null) {
            throw new IllegalArgumentException("Indica el tipo de documento.");
        }
        exigirPatron(empleado.getNumeroDocumento(), DOCUMENTO,
                "El número de documento debe tener de 5 a 20 letras o números.");
        exigirTexto(empleado.getNombres(), 80, "Los nombres son obligatorios y admiten hasta 80 caracteres.");
        exigirTexto(empleado.getApellidos(), 80, "Los apellidos son obligatorios y admiten hasta 80 caracteres.");
        exigirPatron(empleado.getCorreo(), CORREO, "El correo no tiene un formato válido.");
        if (empleado.getCorreo().length() > 254) {
            throw new IllegalArgumentException("El correo es demasiado largo.");
        }
        exigirPatron(empleado.getTelefono(), TELEFONO,
                "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.");
        exigirTexto(empleado.getCargo(), 60, "El cargo es obligatorio y admite hasta 60 caracteres.");
        exigirTexto(empleado.getArea(), 60, "El área es obligatoria y admite hasta 60 caracteres.");
        if (empleado instanceof AgenteSoporte agente) {
            exigirTexto(agente.getEspecialidad(), 60,
                    "La especialidad es obligatoria y admite hasta 60 caracteres.");
        }
        if (empleado.getFechaIngreso() == null) {
            throw new IllegalArgumentException("Indica la fecha de ingreso.");
        }
        if (FechaHora.ahora().getFecha().esAnterior(empleado.getFechaIngreso())) {
            throw new IllegalArgumentException("La fecha de ingreso no puede ser futura.");
        }
        if (repositorioEmpleado.buscarPorDocumento(empleado.getTipoDocumento(), empleado.getNumeroDocumento())
                .isPresent()) {
            throw new IllegalStateException("Ya existe un empleado con ese documento.");
        }
        return repositorioEmpleado.guardar(empleado);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Empleado> buscarPorId(Integer idEmpleado) {
        return repositorioEmpleado.buscarPorId(idEmpleado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Empleado> buscar(CriterioBusquedaEmpleado criterio) {
        if (criterio == null) {
            throw new IllegalArgumentException("El criterio de búsqueda es obligatorio.");
        }
        return repositorioEmpleado.buscarPorCriterio(criterio);
    }

    private static void exigirTexto(String valor, int maximo, String mensaje) {
        if (valor == null || valor.isBlank() || valor.length() > maximo) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private static void exigirPatron(String valor, Pattern patron, String mensaje) {
        if (valor == null || !patron.matcher(valor).matches()) {
            throw new IllegalArgumentException(mensaje);
        }
    }
}
