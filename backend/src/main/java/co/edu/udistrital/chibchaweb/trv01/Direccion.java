package co.edu.udistrital.chibchaweb.trv01;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class Direccion {

    @Column(length = 150)
    private String lineaDireccion;

    @Column(length = 80)
    private String ciudad;

    @Column(length = 80)
    private String region;

    @Column(length = 10)
    private String codigoPostal;

    @Column(length = 2)
    private String codigoPais;

    protected Direccion() {
    }

    public Direccion(String lineaDireccion, String ciudad, String region, String codigoPostal, String codigoPais) {
        this.lineaDireccion = lineaDireccion;
        this.ciudad = ciudad;
        this.region = region;
        this.codigoPostal = codigoPostal;
        this.codigoPais = codigoPais == null ? null : codigoPais.toUpperCase();
    }

    public Boolean esValida() {
        return noVacio(lineaDireccion) && noVacio(ciudad) && noVacio(region)
                && codigoPais != null && codigoPais.matches("[A-Z]{2}");
    }

    private static boolean noVacio(String texto) {
        return texto != null && !texto.isBlank();
    }

    public String getLineaDireccion() {
        return lineaDireccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getRegion() {
        return region;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public String getCodigoPais() {
        return codigoPais;
    }
}
