package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/empleados")
public class ControladorEmpleado {

    private static final String ROL_EMPLEADO = "EMPLEADO";
    private static final String ROL_AGENTE = "AGENTE_SOPORTE";
    private static final Set<String> ROLES_PERMITIDOS = Set.of(ROL_EMPLEADO, "RESPONSABLE_FINANCIERO");

    private final ServicioEmpleado servicioEmpleado;
    private final ServicioControlAcceso servicioControlAcceso;

    public ControladorEmpleado(ServicioEmpleado servicioEmpleado, ServicioControlAcceso servicioControlAcceso) {
        this.servicioEmpleado = servicioEmpleado;
        this.servicioControlAcceso = servicioControlAcceso;
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_EMPLEADOS)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RespuestaCreacionEmpleado crear(@Valid @RequestBody DatosEmpleado datos) {
        String rol = datos.rol() == null || datos.rol().isBlank() ? ROL_EMPLEADO : datos.rol().trim().toUpperCase();
        if (!ROLES_PERMITIDOS.contains(rol)) {
            throw new IllegalArgumentException("El rol debe ser EMPLEADO o RESPONSABLE_FINANCIERO.");
        }
        Empleado empleado = new Empleado(datos.tipoDocumento(), datos.numeroDocumento().trim(),
                datos.nombres().trim(), datos.apellidos().trim(), datos.correo().trim(), datos.telefono(),
                datos.cargo().trim(), datos.area().trim(), fecha(datos.fechaIngreso()));
        return registrar(empleado, datos.contrasenia(), rol);
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_EMPLEADOS)
    @PostMapping("/agentes-soporte")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RespuestaCreacionEmpleado crearAgente(@Valid @RequestBody DatosAgenteSoporte datos) {
        AgenteSoporte agente = new AgenteSoporte(datos.tipoDocumento(), datos.numeroDocumento().trim(),
                datos.nombres().trim(), datos.apellidos().trim(), datos.correo().trim(), datos.telefono(),
                datos.area().trim(), fecha(datos.fechaIngreso()), datos.especialidad().trim());
        return registrar(agente, datos.contrasenia(), ROL_AGENTE);
    }

    private RespuestaCreacionEmpleado registrar(Empleado empleado, String contrasenia, String rol) {
        Empleado creado = servicioEmpleado.crear(empleado);
        servicioControlAcceso.crearCuenta(creado.getId(), TipoTitular.EMPLEADO, creado.getCorreo(), contrasenia, rol);
        return RespuestaCreacionEmpleado.de(creado, creado.getCorreo(), rol);
    }

    private static Fecha fecha(LocalDate fecha) {
        return new Fecha(fecha.getYear(), fecha.getMonthValue(), fecha.getDayOfMonth());
    }
}
