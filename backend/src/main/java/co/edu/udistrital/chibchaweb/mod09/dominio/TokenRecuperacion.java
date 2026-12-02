package co.edu.udistrital.chibchaweb.mod09.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class TokenRecuperacion {

    private Integer id;

    private String valorHash;

    private FechaHora fechaExpiracion;

    private Boolean usado;

    protected TokenRecuperacion() {
    }

    public TokenRecuperacion(String valorHash, FechaHora fechaExpiracion) {
        if (valorHash == null || valorHash.isBlank() || fechaExpiracion == null) {
            throw new IllegalArgumentException("El token necesita su valor cifrado y su fecha de expiracion.");
        }
        this.valorHash = valorHash;
        this.fechaExpiracion = fechaExpiracion;
        this.usado = false;
    }

    public Boolean estaVigente(FechaHora fecha) {
        return !usado && fecha.esAnterior(fechaExpiracion);
    }

    public Boolean coincideValor(String valorHashCandidato) {
        return valorHashCandidato != null && MessageDigest.isEqual(
                valorHash.getBytes(StandardCharsets.UTF_8), valorHashCandidato.getBytes(StandardCharsets.UTF_8));
    }

    public void marcarUsado() {
        usado = true;
    }

    public Integer getId() {
        return id;
    }

    public String getValorHash() {
        return valorHash;
    }

    public FechaHora getFechaExpiracion() {
        return fechaExpiracion;
    }

    public Boolean getUsado() {
        return usado;
    }
}
