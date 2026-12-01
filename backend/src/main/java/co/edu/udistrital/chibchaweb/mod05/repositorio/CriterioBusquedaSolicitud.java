package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CriterioBusquedaSolicitud {

    private final List<Integer> idsCliente = new ArrayList<>();
    private Integer idRegistrador;
    private EstadoSolicitud estado;
    private Periodo periodo;
    private Integer pagina = 1;
    private Integer tamanioPagina = 20;

    public CriterioBusquedaSolicitud(Integer pagina) {
        this.pagina = pagina == null || pagina < 1 ? 1 : pagina;
    }

    public void agregarCliente(Integer idCliente) {
        if (!idsCliente.contains(idCliente)) {
            idsCliente.add(idCliente);
        }
    }

    public Boolean estaVacio() {
        return idsCliente.isEmpty() && idRegistrador == null && estado == null && periodo == null;
    }

    public List<Integer> getIdsCliente() {
        return Collections.unmodifiableList(idsCliente);
    }

    public Integer getIdRegistrador() {
        return idRegistrador;
    }

    public void setIdRegistrador(Integer idRegistrador) {
        this.idRegistrador = idRegistrador;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public void setEstado(EstadoSolicitud estado) {
        this.estado = estado;
    }

    public Periodo getPeriodo() {
        return periodo;
    }

    public void setPeriodo(Periodo periodo) {
        this.periodo = periodo;
    }

    public Integer getPagina() {
        return pagina;
    }

    public Integer getTamanioPagina() {
        return tamanioPagina;
    }

    public void setTamanioPagina(Integer tamanioPagina) {
        this.tamanioPagina = tamanioPagina;
    }
}
