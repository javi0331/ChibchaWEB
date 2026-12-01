package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Cliente extends Contratante {

    private String nombres;

    private String apellidos;

    private List<SitioWeb> sitiosWeb = new ArrayList<>();

    protected Cliente() {
    }

    public Cliente(TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos,
                   String correo, String telefono, Direccion direccion, Fecha fechaRegistro) {
        super(tipoDocumento, numeroDocumento, correo, telefono, direccion, fechaRegistro);
        this.nombres = nombres;
        this.apellidos = apellidos;
    }

    @Override
    public String obtenerNombreCompleto() {
        return nombres + " " + apellidos;
    }

    public void actualizarNombres(String nombres, String apellidos) {
        this.nombres = nombres;
        this.apellidos = apellidos;
    }

    public void agregarSitioWeb(SitioWeb sitioWeb) {
        sitioWeb.setTitular(this);
        sitiosWeb.add(sitioWeb);
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public List<SitioWeb> getSitiosWeb() {
        return Collections.unmodifiableList(sitiosWeb);
    }
}
