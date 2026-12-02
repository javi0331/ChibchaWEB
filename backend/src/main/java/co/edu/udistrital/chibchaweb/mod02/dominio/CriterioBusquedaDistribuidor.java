package co.edu.udistrital.chibchaweb.mod02.dominio;

public class CriterioBusquedaDistribuidor {

    private String razonSocial;

    private String nit;

    private String codigoPais;

    private CategoriaDistribuidor categoria;

    private Integer pagina = 1;

    private Integer tamanioPagina = 20;

    public CriterioBusquedaDistribuidor(Integer pagina) {
        if (pagina == null || pagina < 1) {
            throw new IllegalArgumentException("La página debe ser un entero mayor o igual a 1.");
        }
        this.pagina = pagina;
    }

    public Boolean estaVacio() {
        return razonSocial == null && nit == null && codigoPais == null && categoria == null;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getNit() {
        return nit;
    }

    public void setNit(String nit) {
        this.nit = nit;
    }

    public String getCodigoPais() {
        return codigoPais;
    }

    public void setCodigoPais(String codigoPais) {
        this.codigoPais = codigoPais;
    }

    public CategoriaDistribuidor getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaDistribuidor categoria) {
        this.categoria = categoria;
    }

    public Integer getPagina() {
        return pagina;
    }

    public Integer getTamanioPagina() {
        return tamanioPagina;
    }

    public void setTamanioPagina(Integer tamanioPagina) {
        if (tamanioPagina == null || tamanioPagina < 1) {
            throw new IllegalArgumentException("El tamaño de página debe ser un entero mayor o igual a 1.");
        }
        this.tamanioPagina = tamanioPagina;
    }
}
