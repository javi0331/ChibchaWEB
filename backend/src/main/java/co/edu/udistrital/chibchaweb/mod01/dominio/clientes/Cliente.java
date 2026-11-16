package co.edu.udistrital.chibchaweb.mod01.dominio.clientes;

import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;
import co.edu.udistrital.chibchaweb.trv01.Direccion;
import co.edu.udistrital.chibchaweb.trv01.Fecha;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "cliente")
public class Cliente extends Contratante {

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @OneToMany(mappedBy = "titular")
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
