package co.edu.udistrital.chibchaweb.mod02.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;

public class AgenteSoporte extends Empleado {

    private static final String CARGO_AGENTE = "Agente de soporte técnico";

    private String especialidad;

    private Boolean habilitado;

    protected AgenteSoporte() {
    }

    public AgenteSoporte(TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos,
                         String correo, String telefono, String area, Fecha fechaIngreso, String especialidad) {
        super(tipoDocumento, numeroDocumento, nombres, apellidos, correo, telefono, CARGO_AGENTE, area,
                fechaIngreso);
        this.especialidad = especialidad;
        this.habilitado = true;
    }

    public void habilitar() {
        this.habilitado = true;
    }

    public void deshabilitar() {
        this.habilitado = false;
    }

    public Boolean estaHabilitado() {
        return estaActivo() && habilitado;
    }

    public String getEspecialidad() {
        return especialidad;
    }

    public Boolean getHabilitado() {
        return habilitado;
    }
}
