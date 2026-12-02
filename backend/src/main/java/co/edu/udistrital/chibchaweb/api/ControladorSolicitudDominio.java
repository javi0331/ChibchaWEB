package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.servicio.ServicioRegistrador;
import co.edu.udistrital.chibchaweb.mod05.servicio.ServicioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/solicitudes-dominio")
public class ControladorSolicitudDominio {

    private static final int TAMANIO_PAGINA_MAXIMO = 100;
    private static final int TAMANIO_PAGINA_PREDETERMINADO = 20;
    private static final String MENSAJE_NO_ENCONTRADA = "No encontramos esa solicitud.";

    private final ServicioSolicitudDominio servicioSolicitud;
    private final ServicioRegistrador servicioRegistrador;
    private final ServicioSitioWeb servicioSitioWeb;
    private final ServicioCliente servicioCliente;
    private final ServicioDistribuidor servicioDistribuidor;
    private final ServicioAutenticacion servicioAutenticacion;
    private final ResolutorTitular resolutorTitular;
    private final TransactionTemplate transaccion;

    public ControladorSolicitudDominio(ServicioSolicitudDominio servicioSolicitud,
                                       ServicioRegistrador servicioRegistrador,
                                       ServicioSitioWeb servicioSitioWeb,
                                       ServicioCliente servicioCliente,
                                       ServicioDistribuidor servicioDistribuidor,
                                       ServicioAutenticacion servicioAutenticacion,
                                       ResolutorTitular resolutorTitular,
                                       TransactionTemplate transaccion) {
        this.servicioSolicitud = servicioSolicitud;
        this.servicioRegistrador = servicioRegistrador;
        this.servicioSitioWeb = servicioSitioWeb;
        this.servicioCliente = servicioCliente;
        this.servicioDistribuidor = servicioDistribuidor;
        this.servicioAutenticacion = servicioAutenticacion;
        this.resolutorTitular = resolutorTitular;
        this.transaccion = transaccion;
    }

    @RequierePermiso(CodigosPermiso.SOLICITAR_DOMINIO)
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

    @RequierePermiso({CodigosPermiso.SOLICITAR_DOMINIO, CodigosPermiso.ENVIAR_SOLICITUD})
    @GetMapping
    public List<VistaSolicitudDominio> consultar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                                 @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                                 @RequestParam(required = false) String estado,
                                                 @RequestParam(required = false) Integer idRegistrador,
                                                 @RequestParam(required = false) Integer idCliente,
                                                 @RequestParam(required = false) String desde,
                                                 @RequestParam(required = false) String hasta,
                                                 @RequestParam(required = false) Integer pagina,
                                                 @RequestParam(required = false) Integer tamanio) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        CriterioBusquedaSolicitud criterio = new CriterioBusquedaSolicitud(pagina);
        criterio.setTamanioPagina(tamanioPagina(tamanio));
        if (!alcance.todos()) {
            Set<Integer> permitidos = alcance.idsCliente();
            if (idCliente != null) {
                permitidos = permitidos.contains(idCliente) ? Set.of(idCliente) : Set.of();
            }
            if (permitidos.isEmpty()) {
                return List.of();
            }
            permitidos.forEach(criterio::agregarCliente);
        } else if (idCliente != null) {
            criterio.agregarCliente(idCliente);
        }
        if (estado != null && !estado.isBlank()) {
            criterio.setEstado(convertirEstado(estado));
        }
        criterio.setIdRegistrador(idRegistrador);
        criterio.setPeriodo(periodo(desde, hasta));
        return servicioSolicitud.consultar(criterio).stream().map(VistaSolicitudDominio::de).toList();
    }

    @RequierePermiso({CodigosPermiso.SOLICITAR_DOMINIO, CodigosPermiso.ENVIAR_SOLICITUD})
    @GetMapping("/{id}")
    public VistaSolicitudDominio consultarUna(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                              @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                              @PathVariable Integer id) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        return servicioSolicitud.buscarPorId(id)
                .filter(alcance::admite)
                .map(VistaSolicitudDominio::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADA));
    }

    @RequierePermiso(CodigosPermiso.ENVIAR_SOLICITUD)
    @PostMapping("/{id}/envio")
    public VistaSolicitudDominio enviar(@PathVariable Integer id) {
        servicioSolicitud.enviar(id);
        return servicioSolicitud.buscarPorId(id)
                .map(VistaSolicitudDominio::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADA));
    }

    private record Alcance(boolean todos, Set<Integer> idsCliente) {

        boolean admite(SolicitudDominio solicitud) {
            return todos || idsCliente.contains(solicitud.getSolicitante().getId());
        }
    }

    private Alcance alcanceDe(String sesion, CuentaUsuario cuenta) {
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.ENVIAR_SOLICITUD)) {
            return new Alcance(true, Set.of());
        }
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.SOLICITAR_DOMINIO)
                && cuenta.getTipoTitular() == TipoTitular.CONTRATANTE) {
            if (resolutorTitular.cliente(cuenta).isPresent()) {
                return new Alcance(false, Set.of(cuenta.getIdTitular()));
            }
            Optional<Set<Integer>> cartera = transaccion.execute(estado ->
                    servicioDistribuidor.buscarPorId(cuenta.getIdTitular())
                            .map(distribuidor -> distribuidor.getCartera().stream()
                                    .map(Cliente::getId)
                                    .collect(Collectors.toUnmodifiableSet())));
            if (cartera != null && cartera.isPresent()) {
                return new Alcance(false, cartera.get());
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu rol no puede consultar solicitudes de dominio.");
    }

    private Cliente resolverSolicitante(String sesion, CuentaUsuario cuenta, Integer idCliente) {
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.SOLICITAR_DOMINIO)) {
            Optional<Cliente> propio = resolutorTitular.cliente(cuenta);
            if (propio.isPresent()) {
                return propio.get();
            }
        }
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.ENVIAR_SOLICITUD)) {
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
        ContactoDominio contacto = new ContactoDominio(tipo, datos.nombre(), datos.correo(),
                datos.telefono().replaceAll("[\\s()-]", ""), solicitante.getDireccion());
        contacto.asignarOrganizacion(datos.organizacion());
        return contacto;
    }

    private static int tamanioPagina(Integer tamanio) {
        if (tamanio == null) {
            return TAMANIO_PAGINA_PREDETERMINADO;
        }
        if (tamanio < 1 || tamanio > TAMANIO_PAGINA_MAXIMO) {
            throw new IllegalArgumentException("El tamaño de página debe estar entre 1 y " + TAMANIO_PAGINA_MAXIMO + ".");
        }
        return tamanio;
    }

    private static Periodo periodo(String desde, String hasta) {
        boolean sinDesde = desde == null || desde.isBlank();
        boolean sinHasta = hasta == null || hasta.isBlank();
        if (sinDesde && sinHasta) {
            return null;
        }
        if (sinDesde || sinHasta) {
            throw new IllegalArgumentException("Indica las dos fechas del periodo, desde y hasta.");
        }
        return new Periodo(convertirFecha(desde), convertirFecha(hasta));
    }

    private static Fecha convertirFecha(String texto) {
        try {
            LocalDate fecha = LocalDate.parse(texto.trim());
            return new Fecha(fecha.getYear(), fecha.getMonthValue(), fecha.getDayOfMonth());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Las fechas deben tener el formato AAAA-MM-DD.");
        }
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
