package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;

public record RespuestaCreacionEmpleado(Integer id, String nombres, String apellidos, String correo, String cargo,
                                        String area, String estado, String fechaIngreso, String especialidad,
                                        String nombreUsuario, String rol) {

    public static RespuestaCreacionEmpleado de(Empleado empleado, String nombreUsuario, String rol) {
        String especialidad = empleado instanceof AgenteSoporte agente ? agente.getEspecialidad() : null;
        return new RespuestaCreacionEmpleado(empleado.getId(), empleado.getNombres(), empleado.getApellidos(),
                empleado.getCorreo(), empleado.getCargo(), empleado.getArea(), empleado.getEstado().name(),
                empleado.getFechaIngreso().toString(), especialidad, nombreUsuario, rol);
    }
}
