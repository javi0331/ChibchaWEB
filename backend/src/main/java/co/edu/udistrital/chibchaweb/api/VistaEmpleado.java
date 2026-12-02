package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;

public record VistaEmpleado(Integer id, String tipoDocumento, String nombres, String apellidos, String correo,
                            String telefono, String cargo, String area, String estado, String fechaIngreso,
                            String especialidad, Boolean habilitado) {

    public static VistaEmpleado de(Empleado e) {
        boolean agente = e instanceof AgenteSoporte;
        return new VistaEmpleado(e.getId(), e.getTipoDocumento().name(), e.getNombres(), e.getApellidos(),
                e.getCorreo(), e.getTelefono(), e.getCargo(), e.getArea(), e.getEstado().name(),
                e.getFechaIngreso().toString(), agente ? ((AgenteSoporte) e).getEspecialidad() : null,
                agente ? ((AgenteSoporte) e).estaHabilitado() : null);
    }
}
