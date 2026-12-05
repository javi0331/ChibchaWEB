package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioEnrutamiento;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioTicket;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class ControladorTicket {

    private static final String PROVISIONAL = "TK-PENDIENTE";
    private static final String MENSAJE_NO_ENCONTRADO = "No encontramos ese ticket.";
    private static final String MENSAJE_SOLO_AGENTE_ASIGNADO = "Solo el agente asignado al ticket puede hacerlo.";
    private static final String MENSAJE_SOLO_CLIENTES = "Solo los clientes pueden registrar tickets de soporte.";

    private final ServicioTicket servicioTicket;
    private final ServicioEnrutamiento servicioEnrutamiento;
    private final ServicioSitioWeb servicioSitioWeb;
    private final ResolutorTitular resolutorTitular;

    public ControladorTicket(ServicioTicket servicioTicket, ServicioEnrutamiento servicioEnrutamiento,
                             ServicioSitioWeb servicioSitioWeb, ResolutorTitular resolutorTitular) {
        this.servicioTicket = servicioTicket;
        this.servicioEnrutamiento = servicioEnrutamiento;
        this.servicioSitioWeb = servicioSitioWeb;
        this.resolutorTitular = resolutorTitular;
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

    @RequierePermiso({CodigosPermiso.CONSULTAR_TICKETS, CodigosPermiso.RADICAR_TICKET})
    @GetMapping("/{id}")
    public VistaTicket consultarUno(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                    @PathVariable Integer id) {
        return servicioTicket.buscarPorId(id)
                .filter(ticket -> puedeVer(cuenta, ticket))
                .map(VistaTicket::de)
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

    private static boolean puedeVer(CuentaUsuario cuenta, Ticket ticket) {
        if (cuenta.getTipoTitular() == TipoTitular.EMPLEADO) {
            return true;
        }
        return cuenta.getTipoTitular() == TipoTitular.CONTRATANTE
                && ticket.getReportadoPor().getId().equals(cuenta.getIdTitular());
    }
}
