package co.edu.udistrital.chibchaweb.mod01.dominio;

public class Direccion {

    private String lineaDireccion;

    private String ciudad;

    private String region;

    private String codigoPostal;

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
