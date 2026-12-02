package co.edu.udistrital.chibchaweb.mod05.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class SolicitudDominio {

    public static final int PERIODO_MINIMO = 1;
    public static final int PERIODO_MAXIMO = 10;
    public static final int CODIGO_AUTORIZACION_MAXIMO = 50;

    private Integer id;

    private String numero;

    private TipoSolicitud tipo;

    private String nombreDominio;

    private Integer periodoAnios;

    private String codigoAutorizacionTransferencia;

    private EstadoSolicitud estado;

    private FechaHora fechaSolicitud;

    private FechaHora fechaEnvio;

    private String acuseRecibo;

    private FechaHora fechaRespuesta;

    private String codigoRespuesta;

    private String mensajeRespuesta;

    private Cliente solicitante;

    private SitioWeb sitioWeb;

    private Registrador registrador;

    private Map<TipoContacto, ContactoDominio> contactos = new HashMap<>();

    protected SolicitudDominio() {
    }

    public SolicitudDominio(String numero, TipoSolicitud tipo, String nombreDominio, Integer periodoAnios,
                            Cliente solicitante, SitioWeb sitioWeb, Registrador registrador, ContactoDominio titular) {
        if (periodoAnios == null || periodoAnios < PERIODO_MINIMO || periodoAnios > PERIODO_MAXIMO) {
            throw new IllegalArgumentException("El periodo debe estar entre 1 y 10 años.");
        }
        if (titular == null || titular.getTipo() != TipoContacto.TITULAR) {
            throw new IllegalArgumentException("La solicitud requiere el contacto titular.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("Elige si la solicitud es de registro o de transferencia.");
        }
        if (nombreDominio == null || nombreDominio.isBlank()) {
            throw new IllegalArgumentException("Escribe el nombre de dominio.");
        }
        if (solicitante == null) {
            throw new IllegalArgumentException("La solicitud requiere el cliente solicitante.");
        }
        if (sitioWeb == null) {
            throw new IllegalArgumentException("La solicitud requiere el sitio web.");
        }
        if (registrador == null) {
            throw new IllegalArgumentException("La solicitud requiere el registrador.");
        }
        this.numero = numero;
        this.tipo = tipo;
        this.nombreDominio = nombreDominio.trim().toLowerCase();
        this.periodoAnios = periodoAnios;
        this.solicitante = solicitante;
        this.sitioWeb = sitioWeb;
        this.registrador = registrador;
        this.estado = EstadoSolicitud.REGISTRADA;
        agregarContacto(titular);
    }

    public void agregarContacto(ContactoDominio contacto) {
        contacto.setSolicitud(this);
        contactos.put(contacto.getTipo(), contacto);
    }

    public Optional<ContactoDominio> obtenerContacto(TipoContacto tipoContacto) {
        return Optional.ofNullable(contactos.get(tipoContacto));
    }

    public String obtenerExtension() {
        int punto = nombreDominio.indexOf('.');
        return punto < 0 ? "" : nombreDominio.substring(punto);
    }

    public void registrarEnvio(String acuseRecibo, FechaHora fechaEnvio) {
        if (estado != EstadoSolicitud.REGISTRADA) {
            throw new IllegalStateException("Solo se puede enviar una solicitud en estado REGISTRADA.");
        }
        this.acuseRecibo = acuseRecibo;
        this.fechaEnvio = fechaEnvio;
        this.estado = EstadoSolicitud.ENVIADA;
    }

    public void registrarRespuesta(EstadoSolicitud estado, String codigoRespuesta, String mensajeRespuesta,
                                   FechaHora fechaRespuesta) {
        if (!estaEnCurso() || this.estado == EstadoSolicitud.REGISTRADA) {
            throw new IllegalStateException("Solo se registra la respuesta de una solicitud enviada o en trámite.");
        }
        if (estado == EstadoSolicitud.REGISTRADA || estado == EstadoSolicitud.ENVIADA) {
            throw new IllegalArgumentException("La respuesta del registrador debe ser EN_TRAMITE, APROBADA o RECHAZADA.");
        }
        this.estado = estado;
        this.codigoRespuesta = codigoRespuesta;
        this.mensajeRespuesta = mensajeRespuesta;
        this.fechaRespuesta = fechaRespuesta;
    }

    public Boolean estaEnCurso() {
        return estado == EstadoSolicitud.REGISTRADA || estado == EstadoSolicitud.ENVIADA
                || estado == EstadoSolicitud.EN_TRAMITE;
    }

    public void verificarReglas() {
        if (tipo == null) {
            throw new IllegalArgumentException("Elige si la solicitud es de registro o de transferencia.");
        }
        if (!contactos.containsKey(TipoContacto.TITULAR)) {
            throw new IllegalArgumentException("La solicitud requiere el contacto titular.");
        }
        boolean sinCodigo = codigoAutorizacionTransferencia == null || codigoAutorizacionTransferencia.isBlank();
        if (tipo == TipoSolicitud.TRANSFERENCIA && sinCodigo) {
            throw new IllegalArgumentException(
                    "La transferencia requiere el código de autorización que entrega el proveedor actual.");
        }
    }

    public Integer getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public TipoSolicitud getTipo() {
        return tipo;
    }

    public String getNombreDominio() {
        return nombreDominio;
    }

    public Integer getPeriodoAnios() {
        return periodoAnios;
    }

    public String getCodigoAutorizacionTransferencia() {
        return codigoAutorizacionTransferencia;
    }

    public void setCodigoAutorizacionTransferencia(String codigoAutorizacionTransferencia) {
        if (codigoAutorizacionTransferencia == null || codigoAutorizacionTransferencia.isBlank()) {
            this.codigoAutorizacionTransferencia = null;
            return;
        }
        String limpio = codigoAutorizacionTransferencia.strip();
        if (limpio.length() > CODIGO_AUTORIZACION_MAXIMO) {
            throw new IllegalArgumentException("El código de autorización admite hasta " + CODIGO_AUTORIZACION_MAXIMO
                    + " caracteres.");
        }
        this.codigoAutorizacionTransferencia = limpio;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public FechaHora getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(FechaHora fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public FechaHora getFechaEnvio() {
        return fechaEnvio;
    }

    public String getAcuseRecibo() {
        return acuseRecibo;
    }

    public FechaHora getFechaRespuesta() {
        return fechaRespuesta;
    }

    public String getCodigoRespuesta() {
        return codigoRespuesta;
    }

    public String getMensajeRespuesta() {
        return mensajeRespuesta;
    }

    public Cliente getSolicitante() {
        return solicitante;
    }

    public SitioWeb getSitioWeb() {
        return sitioWeb;
    }

    public Registrador getRegistrador() {
        return registrador;
    }

    public Map<TipoContacto, ContactoDominio> getContactos() {
        Map<TipoContacto, ContactoDominio> copia = new EnumMap<>(TipoContacto.class);
        copia.putAll(contactos);
        return Collections.unmodifiableMap(copia);
    }
}
