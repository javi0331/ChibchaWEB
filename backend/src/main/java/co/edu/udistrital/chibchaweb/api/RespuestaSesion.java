package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.empleados.Empleado;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.trv01.FechaHora;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RespuestaSesion(String token, String nombre, String nombreCompleto, String correo, String telefono,
                              String rol, List<String> roles, String vencimiento) {

    private static final List<String> PRIORIDAD_ROLES = List.of("ADMINISTRADOR", "RESPONSABLE_FINANCIERO",
            "AGENTE_SOPORTE", "EMPLEADO", "DISTRIBUIDOR", "CLIENTE", "CONTRATANTE");

    public static RespuestaSesion de(String token, CuentaUsuario cuenta, FechaHora vencimiento) {
        List<String> roles = cuenta.getRoles().stream().map(Rol::getNombre).sorted().toList();
        String rolPrincipal = PRIORIDAD_ROLES.stream().filter(roles::contains).findFirst()
                .orElse(roles.isEmpty() ? null : roles.get(0));
        return new RespuestaSesion(token, nombreCorto(cuenta), nombreCompleto(cuenta), cuenta.getNombreUsuario(),
                telefono(cuenta), rolPrincipal, roles, vencimiento == null ? null : vencimiento.toString());
    }

    private static String telefono(CuentaUsuario cuenta) {
        if (cuenta.getTitularEmpleado() != null) {
            return cuenta.getTitularEmpleado().getTelefono();
        }
        return cuenta.getTitularContratante() == null ? null : cuenta.getTitularContratante().getTelefono();
    }

    private static String nombreCompleto(CuentaUsuario cuenta) {
        if (cuenta.getTitularEmpleado() != null) {
            return cuenta.getTitularEmpleado().obtenerNombreCompleto();
        }
        return cuenta.getTitularContratante() == null ? cuenta.getNombreUsuario()
                : cuenta.getTitularContratante().obtenerNombreCompleto();
    }

    private static String nombreCorto(CuentaUsuario cuenta) {
        Empleado empleado = cuenta.getTitularEmpleado();
        if (empleado != null) {
            return primeraPalabra(empleado.getNombres()) + " " + primeraPalabra(empleado.getApellidos());
        }
        if (cuenta.getTitularContratante() instanceof Cliente cliente) {
            return primeraPalabra(cliente.getNombres()) + " " + primeraPalabra(cliente.getApellidos());
        }
        return nombreCompleto(cuenta);
    }

    private static String primeraPalabra(String texto) {
        return texto.trim().split("\\s+")[0];
    }
}
