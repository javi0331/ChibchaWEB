package co.edu.udistrital.chibchaweb.mod01.dominio;

public class CriterioBusquedaCliente {

    public static final int TAMANIO_PAGINA_PREDETERMINADO = 20;
    public static final int TAMANIO_PAGINA_MAXIMO = 100;

    private String numeroDocumento;

    private String nombre;

    private String correo;

    private Boolean soloDirectos = false;

    private String codigoPais;

    private EstadoContratante estado;

    private Integer idDistribuidor;

    private Integer pagina = 1;

    private Integer tamanioPagina = TAMANIO_PAGINA_PREDETERMINADO;

    public CriterioBusquedaCliente(Integer pagina) {
        if (pagina == null || pagina < 1) {
            throw new IllegalArgumentException("La página debe ser un entero mayor o igual a 1.");
        }
        this.pagina = pagina;
    }

    public Boolean estaVacio() {
        return numeroDocumento == null && nombre == null && correo == null && !soloDirectos && codigoPais == null && estado == null
                && idDistribuidor == null;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public Boolean getSoloDirectos() {
        return soloDirectos;
    }

    public void setSoloDirectos(Boolean soloDirectos) {
        this.soloDirectos = soloDirectos != null && soloDirectos;
    }

    public String getCodigoPais() {
        return codigoPais;
    }

    public void setCodigoPais(String codigoPais) {
        this.codigoPais = codigoPais;
    }

    public EstadoContratante getEstado() {
        return estado;
    }

    public void setEstado(EstadoContratante estado) {
        this.estado = estado;
    }

    public Integer getIdDistribuidor() {
        return idDistribuidor;
    }

    public void setIdDistribuidor(Integer idDistribuidor) {
        this.idDistribuidor = idDistribuidor;
    }

    public Integer getPagina() {
        return pagina;
    }

    public Integer getTamanioPagina() {
        return tamanioPagina;
    }

    public void setTamanioPagina(Integer tamanioPagina) {
        if (tamanioPagina == null || tamanioPagina < 1 || tamanioPagina > TAMANIO_PAGINA_MAXIMO) {
            throw new IllegalArgumentException(
                    "El tamaño de página debe ser un entero entre 1 y " + TAMANIO_PAGINA_MAXIMO + ".");
        }
        this.tamanioPagina = tamanioPagina;
    }
}
