package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.CriterioBusquedaTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.EstadoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioEnrutamiento;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioTicket;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class ControladorTicket {

    private static final String PROVISIONAL = "TK-PENDIENTE";
    private static final String MENSAJE_NO_ENCONTRADO = "No encontramos ese ticket.";
    private static final String MENSAJE_SOLO_AGENTE_ASIGNADO = "Solo el agente asignado al ticket puede hacerlo.";
    private static final String MENSAJE_SOLO_CLIENTES = "Solo los clientes pueden registrar tickets de soporte.";

    private static final int TAMANIO_PAGINA_MAXIMO = 100;
    private static final int TAMANIO_PAGINA_PREDETERMINADO = 20;

    private final ServicioTicket servicioTicket;
    private final ServicioEnrutamiento servicioEnrutamiento;
    private final ServicioSitioWeb servicioSitioWeb;
    private final ResolutorTitular resolutorTitular;
    private final ServicioAutenticacion servicioAutenticacion;

    public ControladorTicket(ServicioTicket servicioTicket, ServicioEnrutamiento servicioEnrutamiento,
                             ServicioSitioWeb servicioSitioWeb, ResolutorTitular resolutorTitular,
                             ServicioAutenticacion servicioAutenticacion) {
        this.servicioTicket = servicioTicket;
        this.servicioEnrutamiento = servicioEnrutamiento;
        this.servicioSitioWeb = servicioSitioWeb;
        this.resolutorTitular = resolutorTitular;
        this.servicioAutenticacion = servicioAutenticacion;
    }

    @RequierePermiso(CodigosPermiso.RADICAR_TICKET)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VistaTicket registrar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                 @Valid @RequestBody DatosTicket datos) {
        Cliente cliente = resolutorTitular.cliente(cuenta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, MENSAJE_SOLO_CLIENTES));
        SitioWeb sitio = servicioSitioWeb.buscarPorCliente(cliente.getId()).stream()
                .filter(propio -> propio.getId().equals(datos.idSitioWeb()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El sitio web elegido no pertenece al cliente."));
        CategoriaProblema categoria = servicioTicket.listarCategorias().stream()
                .filter(activa -> activa.getId().equals(datos.idCategoria()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("La categoría elegida no existe o no está activa."));
        Ticket ticket = new Ticket(PROVISIONAL, datos.descripcion(), cliente, sitio, categoria, FechaHora.ahora());
        return VistaTicket.de(servicioTicket.registrar(ticket));
    }

    @RequierePermiso(CodigosPermiso.RADICAR_TICKET)
    @GetMapping("/categorias")
    public List<VistaCategoriaProblema> categorias() {
        return servicioTicket.listarCategorias().stream().map(VistaCategoriaProblema::de).toList();
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_TICKETS, CodigosPermiso.RADICAR_TICKET, CodigosPermiso.ATENDER_TICKET})
    @GetMapping
    public List<VistaTicketResumen> consultar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                              @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                              @RequestParam(required = false) String consecutivo,
                                              @RequestParam(required = false) String estado,
                                              @RequestParam(required = false) String nivel,
                                              @RequestParam(required = false) Integer idAgente,
                                              @RequestParam(required = false) Integer idCliente,
                                              @RequestParam(required = false) String desde,
                                              @RequestParam(required = false) String hasta,
                                              @RequestParam(required = false) Integer pagina,
                                              @RequestParam(required = false) Integer tamanio) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        CriterioBusquedaTicket criterio = new CriterioBusquedaTicket(pagina);
        criterio.setTamanioPagina(tamanioPagina(tamanio));
        if (alcance.idContratante() != null) {
            if (idCliente != null && !idCliente.equals(alcance.idContratante())) {
                return List.of();
            }
            criterio.setIdContratante(alcance.idContratante());
            criterio.setIdAgente(idAgente);
        } else if (alcance.idAgente() != null) {
            if (idAgente != null && !idAgente.equals(alcance.idAgente())) {
                return List.of();
            }
            criterio.setIdAgente(alcance.idAgente());
            criterio.setIdContratante(idCliente);
        } else {
            criterio.setIdContratante(idCliente);
            criterio.setIdAgente(idAgente);
        }
        criterio.setConsecutivo(textoONulo(consecutivo));
        criterio.setCodigoNivel(textoONulo(nivel) == null ? null : nivel.trim().toUpperCase());
        if (textoONulo(estado) != null) {
            criterio.setEstado(convertirEstado(estado));
        }
        criterio.setPeriodo(periodo(desde, hasta));
        return servicioTicket.consultar(criterio).stream().map(VistaTicketResumen::de).toList();
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_TICKETS, CodigosPermiso.RADICAR_TICKET, CodigosPermiso.ATENDER_TICKET})
    @GetMapping("/{id}")
    public VistaTicket consultarUno(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                    @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                    @PathVariable Integer id) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        return servicioTicket.buscarPorId(id)
                .filter(alcance::admite)
                .map(ticket -> alcance.esCliente() ? VistaTicket.paraCliente(ticket) : VistaTicket.de(ticket))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADO));
    }

    @RequierePermiso(CodigosPermiso.ESCALAR_TICKET)
    @PostMapping("/{id}/escalamiento")
    public VistaTicket escalar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                               @PathVariable Integer id, @Valid @RequestBody DatosEscalamiento datos) {
        Integer idAgente = exigirAgenteAsignado(cuenta, id);
        servicioEnrutamiento.escalar(id, datos.motivo(), idAgente);
        return recargar(id);
    }

    @RequierePermiso(CodigosPermiso.ATENDER_TICKET)
    @PostMapping("/{id}/seguimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public VistaTicket registrarSeguimiento(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                            @PathVariable Integer id, @Valid @RequestBody DatosSeguimiento datos) {
        Integer idAgente = exigirAgenteAsignado(cuenta, id);
        SeguimientoTicket seguimiento = new SeguimientoTicket(datos.tipo(), datos.descripcion(),
                cuenta.getNombreUsuario(), FechaHora.ahora());
        servicioTicket.registrarSeguimiento(id, seguimiento, idAgente);
        return recargar(id);
    }

    @RequierePermiso(CodigosPermiso.CERRAR_TICKET)
    @PostMapping("/{id}/cierre")
    public VistaTicket cerrar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                              @PathVariable Integer id, @Valid @RequestBody DatosCierreTicket datos) {
        Integer idAgente = exigirAgenteAsignado(cuenta, id);
        servicioTicket.cerrar(id, datos.solucion(), idAgente);
        return recargar(id);
    }

    private Integer exigirAgenteAsignado(CuentaUsuario cuenta, Integer idTicket) {
        Ticket ticket = servicioTicket.buscarPorId(idTicket)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADO));
        boolean esElAgente = cuenta.getTipoTitular() == TipoTitular.EMPLEADO && ticket.getAgenteAsignado() != null
                && ticket.getAgenteAsignado().getId().equals(cuenta.getIdTitular());
        if (!esElAgente) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, MENSAJE_SOLO_AGENTE_ASIGNADO);
        }
        return cuenta.getIdTitular();
    }

    private VistaTicket recargar(Integer idTicket) {
        return servicioTicket.buscarPorId(idTicket).map(VistaTicket::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADO));
    }

    private record Alcance(Integer idContratante, Integer idAgente) {

        boolean esCliente() {
            return idContratante != null;
        }

        boolean admite(Ticket ticket) {
            if (idContratante != null) {
                return ticket.getReportadoPor().getId().equals(idContratante);
            }
            if (idAgente != null) {
                return ticket.getAgenteAsignado() != null && ticket.getAgenteAsignado().getId().equals(idAgente);
            }
            return true;
        }
    }

    private Alcance alcanceDe(String sesion, CuentaUsuario cuenta) {
        if (resolutorTitular.cliente(cuenta).isPresent()
                && (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.CONSULTAR_TICKETS)
                || servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.RADICAR_TICKET))) {
            return new Alcance(cuenta.getIdTitular(), null);
        }
        if (cuenta.getTipoTitular() == TipoTitular.EMPLEADO) {
            if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.ATENDER_TICKET)) {
                return new Alcance(null, cuenta.getIdTitular());
            }
            if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.CONSULTAR_TICKETS)) {
                return new Alcance(null, null);
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu rol no puede consultar tickets.");
    }

    private static String textoONulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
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

    private static EstadoTicket convertirEstado(String estado) {
        try {
            return EstadoTicket.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El estado \"" + estado + "\" no existe.");
        }
    }

    private static Periodo periodo(String desde, String hasta) {
        boolean sinDesde = textoONulo(desde) == null;
        boolean sinHasta = textoONulo(hasta) == null;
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
}
