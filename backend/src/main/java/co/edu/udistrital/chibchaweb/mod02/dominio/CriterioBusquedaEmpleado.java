package co.edu.udistrital.chibchaweb.mod02.dominio;

public class CriterioBusquedaEmpleado {

    private String numeroDocumento;

    private String nombre;

    private String cargo;

    private EstadoEmpleado estado;

    private Integer pagina = 1;

    private Integer tamanioPagina = 20;

    public CriterioBusquedaEmpleado(Integer pagina) {
        if (pagina == null || pagina < 1) {
            throw new IllegalArgumentException("La página debe ser un entero mayor o igual a 1.");
        }
        this.pagina = pagina;
    }

    public Boolean estaVacio() {
        return numeroDocumento == null && nombre == null && cargo == null && estado == null;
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

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public EstadoEmpleado getEstado() {
        return estado;
    }

    public void setEstado(EstadoEmpleado estado) {
        this.estado = estado;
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
