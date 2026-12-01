package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.repositorio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.servicio.ServicioRegistrador;
import co.edu.udistrital.chibchaweb.mod05.servicio.ServicioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/solicitudes-dominio")
public class ControladorSolicitudDominio {

    private static final String CLIENTE = "CLIENTE";
    private static final String EMPLEADO = "EMPLEADO";
    private static final String ADMINISTRADOR = "ADMINISTRADOR";

    private final ServicioSolicitudDominio servicioSolicitud;
    private final ServicioRegistrador servicioRegistrador;
    private final ServicioSitioWeb servicioSitioWeb;
    private final ServicioCliente servicioCliente;
    private final ServicioAutenticacion servicioAutenticacion;
    private final ResolutorTitular resolutorTitular;

    public ControladorSolicitudDominio(ServicioSolicitudDominio servicioSolicitud,
                                       ServicioRegistrador servicioRegistrador,
                                       ServicioSitioWeb servicioSitioWeb,
                                       ServicioCliente servicioCliente,
                                       ServicioAutenticacion servicioAutenticacion,
                                       ResolutorTitular resolutorTitular) {
        this.servicioSolicitud = servicioSolicitud;
        this.servicioRegistrador = servicioRegistrador;
        this.servicioSitioWeb = servicioSitioWeb;
        this.servicioCliente = servicioCliente;
        this.servicioAutenticacion = servicioAutenticacion;
        this.resolutorTitular = resolutorTitular;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VistaSolicitudDominio registrar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                           @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                           @Valid @RequestBody DatosSolicitudDominio datos) {
        Cliente solicitante = resolverSolicitante(sesion, cuenta, datos.idCliente());
        String extension = normalizarExtension(datos.extension());
        String etiqueta = datos.nombre().trim().toLowerCase();
        if (etiqueta.endsWith(extension)) {
            etiqueta = etiqueta.substring(0, etiqueta.length() - extension.length());
        }

        SitioWeb sitioWeb = servicioSitioWeb.buscarPorCliente(solicitante.getId()).stream()
                .filter(sitio -> sitio.getId().equals(datos.idSitioWeb()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El sitio web elegido no pertenece al solicitante."));
        Registrador registrador = servicioRegistrador.buscarPorExtension(extension).stream()
                .filter(r -> r.getId().equals(datos.idRegistrador()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "El registrador elegido no está activo o no maneja la extensión " + extension + "."));

        ContactoDominio titular = contacto(TipoContacto.TITULAR, datos.titular(), solicitante);
        SolicitudDominio solicitud = new SolicitudDominio(null, datos.tipo(), etiqueta + extension,
                datos.periodoAnios(), solicitante, sitioWeb, registrador, titular);
        solicitud.setCodigoAutorizacionTransferencia(datos.codigoAutorizacion());
        Set<TipoContacto> tiposUsados = EnumSet.of(TipoContacto.TITULAR);
        if (datos.contactos() != null) {
            for (DatosSolicitudDominio.DatosContacto adicional : datos.contactos()) {
                if (adicional.tipo() == null || !tiposUsados.add(adicional.tipo())) {
                    throw new IllegalArgumentException("Cada tipo de contacto debe aparecer una sola vez.");
                }
                solicitud.agregarContacto(contacto(adicional.tipo(), adicional, solicitante));
            }
        }
        return VistaSolicitudDominio.de(servicioSolicitud.registrar(solicitud));
    }

    @GetMapping
    public List<VistaSolicitudDominio> consultar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                                 @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                                 @RequestParam(required = false) String estado,
                                                 @RequestParam(required = false) Integer pagina) {
        CriterioBusquedaSolicitud criterio = criterioPara(sesion, cuenta, pagina);
        if (estado != null && !estado.isBlank()) {
            criterio.setEstado(convertirEstado(estado));
        }
        return servicioSolicitud.consultar(criterio, null).stream().map(VistaSolicitudDominio::de).toList();
    }

    @PostMapping("/{id}/envio")
    public VistaSolicitudDominio enviar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                        @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                        @PathVariable Integer id) {
        if (!servicioAutenticacion.verificarPermiso(sesion, ADMINISTRADOR)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un administrador puede enviar solicitudes al registrador.");
        }
        servicioSolicitud.enviar(id);
        return consultarUna(sesion, cuenta, id);
    }

    @GetMapping("/{id}")
    public VistaSolicitudDominio consultarUna(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                              @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                              @PathVariable Integer id) {
        CriterioBusquedaSolicitud criterio = criterioPara(sesion, cuenta, 1);
        criterio.setTamanioPagina(Integer.MAX_VALUE);
        return servicioSolicitud.consultar(criterio, null).stream()
                .filter(s -> s.getId().equals(id))
                .findFirst()
                .map(VistaSolicitudDominio::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos esa solicitud."));
    }

    private CriterioBusquedaSolicitud criterioPara(String sesion, CuentaUsuario cuenta, Integer pagina) {
        CriterioBusquedaSolicitud criterio = new CriterioBusquedaSolicitud(pagina);
        if (servicioAutenticacion.verificarPermiso(sesion, ADMINISTRADOR)) {
            return criterio;
        }
        if (servicioAutenticacion.verificarPermiso(sesion, CLIENTE)
                && resolutorTitular.cliente(cuenta).isPresent()) {
            criterio.agregarCliente(cuenta.getIdTitular());
            return criterio;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu rol no puede consultar solicitudes de dominio.");
    }

    private Cliente resolverSolicitante(String sesion, CuentaUsuario cuenta, Integer idCliente) {
        if (servicioAutenticacion.verificarPermiso(sesion, CLIENTE)) {
            Optional<Cliente> propio = resolutorTitular.cliente(cuenta);
            if (propio.isPresent()) {
                return propio.get();
            }
        }
        if (servicioAutenticacion.verificarPermiso(sesion, EMPLEADO)) {
            if (idCliente == null) {
                throw new IllegalArgumentException("Indica el cliente a nombre de quien se registra la solicitud.");
            }
            return servicioCliente.buscarPorId(idCliente)
                    .orElseThrow(() -> new IllegalArgumentException("No existe el cliente indicado."));
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu rol no puede registrar solicitudes de dominio.");
    }

    private static ContactoDominio contacto(TipoContacto tipo, DatosSolicitudDominio.DatosContacto datos,
                                            Cliente solicitante) {
        String organizacion = datos.organizacion() == null || datos.organizacion().isBlank()
                ? null : datos.organizacion().trim();
        return new ContactoDominio(tipo, datos.nombre().trim(), organizacion, datos.correo().trim(),
                datos.telefono().replaceAll("[\\s()-]", ""), solicitante.getDireccion());
    }

    private static String normalizarExtension(String extension) {
        String limpia = extension.trim().toLowerCase();
        return limpia.startsWith(".") ? limpia : "." + limpia;
    }

    private static EstadoSolicitud convertirEstado(String estado) {
        try {
            return EstadoSolicitud.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El estado \"" + estado + "\" no existe.");
        }
    }
}
