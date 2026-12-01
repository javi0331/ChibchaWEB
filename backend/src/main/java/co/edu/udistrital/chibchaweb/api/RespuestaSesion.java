package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RespuestaSesion(String token, String nombre, String nombreCompleto, String correo, String telefono,
                              String rol, List<String> roles, String vencimiento) {

    private static final List<String> PRIORIDAD_ROLES = List.of("ADMINISTRADOR", "RESPONSABLE_FINANCIERO",
            "AGENTE_SOPORTE", "EMPLEADO", "DISTRIBUIDOR", "CLIENTE", "CONTRATANTE");

    public static RespuestaSesion de(String token, CuentaUsuario cuenta, ResolutorTitular.DatosTitular titular,
                                     FechaHora vencimiento) {
        List<String> roles = cuenta.getRoles().stream().map(Rol::getNombre).sorted().toList();
        String rolPrincipal = PRIORIDAD_ROLES.stream().filter(roles::contains).findFirst()
                .orElse(roles.isEmpty() ? null : roles.get(0));
        return new RespuestaSesion(token, titular.nombre(), titular.nombreCompleto(), cuenta.getNombreUsuario(),
                titular.telefono(), rolPrincipal, roles, vencimiento == null ? null : vencimiento.toString());
    }
}
