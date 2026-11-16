package co.edu.udistrital.chibchaweb.mod05.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;
import co.edu.udistrital.chibchaweb.trv01.FechaHora;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKey;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Entity
@Table(name = "solicitud_dominio")
public class SolicitudDominio {

    public static final int PERIODO_MINIMO = 1;
    public static final int PERIODO_MAXIMO = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 14)
    private String numero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSolicitud tipo;

    @Column(nullable = false, length = 253)
    private String nombreDominio;

    @Column(nullable = false)
    private Integer periodoAnios;

    @Column(length = 64)
    private String codigoAutorizacionTransferencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(nullable = false)
    private FechaHora fechaSolicitud;

    private FechaHora fechaEnvio;

    @Column(length = 64)
    private String acuseRecibo;

    private FechaHora fechaRespuesta;

    @Column(length = 20)
    private String codigoRespuesta;

    @Column(length = 500)
    private String mensajeRespuesta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_solicitante", nullable = false)
    private Cliente solicitante;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_sitio_web", nullable = false)
    private SitioWeb sitioWeb;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_registrador", nullable = false)
    private Registrador registrador;

    @OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @MapKey(name = "tipo")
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
        if (!estaPendiente() || this.estado == EstadoSolicitud.REGISTRADA) {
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

    public Boolean estaPendiente() {
        return estado != EstadoSolicitud.APROBADA && estado != EstadoSolicitud.RECHAZADA;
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
        this.codigoAutorizacionTransferencia = codigoAutorizacionTransferencia;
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
