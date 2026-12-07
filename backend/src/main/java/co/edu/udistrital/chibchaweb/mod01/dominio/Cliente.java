package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Cliente extends Contratante {

    private String nombres;

    private String apellidos;

    private Integer idDistribuidor;

    private List<AutorizacionTratamientoDatos> autorizaciones = new ArrayList<>();

    private List<SitioWeb> sitiosWeb = new ArrayList<>();

    protected Cliente() {
    }

    public Cliente(TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos,
                   String correo, String telefono, Direccion direccion, MedioPago medioPago,
                   AutorizacionTratamientoDatos autorizacion) {
        super(tipoDocumento, numeroDocumento, correo, telefono, direccion,
                exigir(medioPago, "El cliente necesita al menos un medio de pago."));
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.autorizaciones.add(exigir(autorizacion, "El cliente necesita aceptar el tratamiento de datos."));
    }

    private static <T> T exigir(T valor, String mensaje) {
        if (valor == null) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor;
    }

    @Override
    public String obtenerNombreCompleto() {
        return nombres + " " + apellidos;
    }

    public void actualizarNombres(String nombres, String apellidos) {
        this.nombres = nombres;
        this.apellidos = apellidos;
    }

    public void registrarAutorizacion(AutorizacionTratamientoDatos autorizacion) {
        exigir(autorizacion, "La autorización es obligatoria.");
        boolean yaAceptada = autorizaciones.stream()
                .anyMatch(a -> a.getVersionPolitica().equals(autorizacion.getVersionPolitica()));
        if (!yaAceptada) {
            autorizaciones.add(autorizacion);
        }
    }

    public void agregarSitioWeb(SitioWeb sitioWeb) {
        sitioWeb.setTitular(this);
        sitiosWeb.add(sitioWeb);
    }

    public Boolean tieneDominiosActivos() {
        return sitiosWeb.stream()
                .flatMap(sitio -> sitio.getDominios().stream())
                .anyMatch(Dominio::estaActivo);
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public Integer getIdDistribuidor() {
        return idDistribuidor;
    }

    public List<AutorizacionTratamientoDatos> getAutorizaciones() {
        return Collections.unmodifiableList(autorizaciones);
    }

    public List<SitioWeb> getSitiosWeb() {
        return Collections.unmodifiableList(sitiosWeb);
    }
}
