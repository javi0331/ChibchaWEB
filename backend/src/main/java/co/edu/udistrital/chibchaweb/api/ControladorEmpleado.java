package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.EstadoEmpleado;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioEnrutamiento;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@RestController
@RequestMapping("/api/empleados")
public class ControladorEmpleado {

    private static final String ROL_EMPLEADO = "EMPLEADO";
    private static final String ROL_AGENTE = "AGENTE_SOPORTE";
    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";
    private static final Set<String> ROLES_PERMITIDOS = Set.of(ROL_EMPLEADO, "RESPONSABLE_FINANCIERO", ROL_ADMINISTRADOR);

    private final ServicioEmpleado servicioEmpleado;
    private final ServicioControlAcceso servicioControlAcceso;
    private final ServicioEnrutamiento servicioEnrutamiento;

    public ControladorEmpleado(ServicioEmpleado servicioEmpleado, ServicioControlAcceso servicioControlAcceso,
                              ServicioEnrutamiento servicioEnrutamiento) {
        this.servicioEmpleado = servicioEmpleado;
        this.servicioControlAcceso = servicioControlAcceso;
        this.servicioEnrutamiento = servicioEnrutamiento;
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_EMPLEADOS)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RespuestaCreacionEmpleado crear(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                           @Valid @RequestBody DatosEmpleado datos) {
        String rol = datos.rol() == null || datos.rol().isBlank() ? ROL_EMPLEADO : datos.rol().trim().toUpperCase();
        if (!ROLES_PERMITIDOS.contains(rol)) {
            throw new IllegalArgumentException("El rol debe ser EMPLEADO, RESPONSABLE_FINANCIERO o ADMINISTRADOR; los agentes de soporte se crean con su especialidad.");
        }
        if (ROL_ADMINISTRADOR.equals(rol) && !esAdministrador(cuenta)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un administrador puede crear a otro administrador.");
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
        RespuestaCreacionEmpleado respuesta = registrar(agente, datos.contrasenia(), ROL_AGENTE);
        if (datos.idNivel() != null) {
            servicioEnrutamiento.asignarNivelAgente(respuesta.id(), datos.idNivel());
        }
        return respuesta;
    }

    private RespuestaCreacionEmpleado registrar(Empleado empleado, String contrasenia, String rol) {
        Empleado creado = servicioEmpleado.crear(empleado);
        servicioControlAcceso.crearCuenta(creado.getId(), TipoTitular.EMPLEADO, creado.getCorreo(), contrasenia, rol);
        return RespuestaCreacionEmpleado.de(creado, creado.getCorreo(), rol);
    }

    private static boolean esAdministrador(CuentaUsuario cuenta) {
        return cuenta.getRoles().stream().map(Rol::getNombre).anyMatch(ROL_ADMINISTRADOR::equals);
    }

    private static Fecha fecha(LocalDate fecha) {
        return new Fecha(fecha.getYear(), fecha.getMonthValue(), fecha.getDayOfMonth());
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_EMPLEADOS)
    @GetMapping
    public List<VistaEmpleado> listar(
            @RequestParam(required = false) @Size(max = 20, message = "El documento admite hasta 20 caracteres.") String documento,
            @RequestParam(required = false) @Size(max = 80, message = "El nombre admite hasta 80 caracteres.") String nombre,
            @RequestParam(required = false) @Size(max = 60, message = "El cargo admite hasta 60 caracteres.") String cargo,
            @RequestParam(required = false) EstadoEmpleado estado,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "La página debe ser mayor o igual a 1.") Integer pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño de página debe ser mayor o igual a 1.")
            @Max(value = 50, message = "El tamaño de página admite hasta 50.") Integer tamanio) {
        CriterioBusquedaEmpleado criterio = new CriterioBusquedaEmpleado(pagina);
        criterio.setTamanioPagina(tamanio);
        criterio.setNumeroDocumento(texto(documento));
        criterio.setNombre(texto(nombre));
        criterio.setCargo(texto(cargo));
        criterio.setEstado(estado);
        return servicioEmpleado.buscar(criterio).stream().map(VistaEmpleado::de).toList();
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_EMPLEADOS)
    @GetMapping("/{id}")
    public VistaEmpleado consultar(@PathVariable Integer id) {
        return servicioEmpleado.buscarPorId(id).map(VistaEmpleado::de)
                .orElseThrow(() -> new NoSuchElementException("El empleado no existe."));
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
