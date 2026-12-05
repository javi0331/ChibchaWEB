package co.edu.udistrital.chibchaweb.mod07.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;

public class CriterioBusquedaTicket {

    private String consecutivo;
    private Integer idContratante;
    private Integer idAgente;
    private EstadoTicket estado;
    private String codigoNivel;
    private Periodo periodo;
    private Integer pagina = 1;
    private Integer tamanioPagina = 20;

    public CriterioBusquedaTicket(Integer pagina) {
        this.pagina = pagina == null || pagina < 1 ? 1 : pagina;
    }

    public Boolean estaVacio() {
        return consecutivo == null && idContratante == null && idAgente == null && estado == null
                && codigoNivel == null && periodo == null;
    }

    public String getConsecutivo() {
        return consecutivo;
    }

    public void setConsecutivo(String consecutivo) {
        this.consecutivo = consecutivo;
    }

    public Integer getIdContratante() {
        return idContratante;
    }

    public void setIdContratante(Integer idContratante) {
        this.idContratante = idContratante;
    }

    public Integer getIdAgente() {
        return idAgente;
    }

    public void setIdAgente(Integer idAgente) {
        this.idAgente = idAgente;
    }

    public EstadoTicket getEstado() {
        return estado;
    }

    public void setEstado(EstadoTicket estado) {
        this.estado = estado;
    }

    public String getCodigoNivel() {
        return codigoNivel;
    }

    public void setCodigoNivel(String codigoNivel) {
        this.codigoNivel = codigoNivel;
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
