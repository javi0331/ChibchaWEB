package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod03.servicio.ServicioConsulta;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.transaction.support.TransactionTemplate;

@RestController
@RequestMapping("/api")
public class ControladorCobro {

    private static final String MENSAJE_NO_ENCONTRADA = "No encontramos esa orden de cobro.";
    private static final String MENSAJE_HISTORICO_NO_ENCONTRADO = "No encontramos pagos para ese cliente.";

    private static final int TAMANIO_BUSQUEDA = 10;

    private final ServicioCobro servicioCobro;
    private final ServicioAutenticacion servicioAutenticacion;
    private final Clock reloj;
    private final ServicioConsulta servicioConsulta;
    private final TransactionTemplate transaccion;

    public ControladorCobro(ServicioCobro servicioCobro, ServicioAutenticacion servicioAutenticacion, Clock reloj,
                            ServicioConsulta servicioConsulta, TransactionTemplate transaccion) {
        this.transaccion = transaccion;
        this.servicioConsulta = servicioConsulta;
        this.servicioCobro = servicioCobro;
        this.servicioAutenticacion = servicioAutenticacion;
        this.reloj = reloj;
    }

    @RequierePermiso(CodigosPermiso.COBRAR)
    @PostMapping("/cobros/ciclo")
    public RespuestaCicloCobro generarCiclo(@RequestParam(required = false) String fecha) {
        Fecha fechaCiclo = fechaDelDisparo(fecha);
        return new RespuestaCicloCobro(fechaCiclo.toString(), servicioCobro.generarOrdenesDelCiclo(fechaCiclo));
    }

    @RequierePermiso(CodigosPermiso.COBRAR)
    @PostMapping("/cobros/cobrar")
    public RespuestaCobroPendientes cobrarPendientes(@RequestParam(required = false) String fecha) {
        Fecha fechaCobro = fechaDelDisparo(fecha);
        List<OrdenPrevia> previas = transaccion.execute(estado -> servicioCobro.consultarOrdenes(null, null).stream()
                .filter(orden -> !fechaCobro.esAnterior(orden.getFechaGeneracion()))
                .map(orden -> new OrdenPrevia(orden.getId(), orden.getPagos().stream()
                        .map(Pago::getReferenciaTransaccion).collect(Collectors.toSet())))
                .toList());
        Integer pagadas = servicioCobro.cobrarPendientes(fechaCobro);
        List<VistaResultadoCobro> resultados = transaccion.execute(estado -> previas.stream()
                .map(this::resultadoDe)
                .toList());
        return new RespuestaCobroPendientes(fechaCobro.toString(), pagadas, resultados);
    }

    private record OrdenPrevia(Integer id, Set<String> referencias) {
    }

    private VistaResultadoCobro resultadoDe(OrdenPrevia previa) {
        OrdenCobro orden = servicioCobro.buscarOrdenPorId(previa.id()).orElseThrow();
        List<Pago> pagos = orden.getPagos();
        Optional<Pago> nuevo = pagos.stream()
                .filter(pago -> !previa.referencias().contains(pago.getReferenciaTransaccion()))
                .max(Comparator.comparing(Pago::getId));
        Optional<Pago> resuelto = pagos.stream()
                .filter(pago -> previa.referencias().contains(pago.getReferenciaTransaccion()))
                .max(Comparator.comparing(Pago::getId));
        return nuevo.or(() -> resuelto).map(VistaResultadoCobro::de)
                .orElseGet(() -> VistaResultadoCobro.sinIntento(orden));
    }

    @RequierePermiso(CodigosPermiso.COBRAR)
    @GetMapping("/cobros/pagos")
    public List<VistaResultadoCobro> listarPagos(@RequestParam(required = false) String estado,
                                                 @RequestParam(required = false) String desde,
                                                 @RequestParam(required = false) String hasta) {
        EstadoPago filtro = null;
        if (estado != null && !estado.isBlank()) {
            try {
                filtro = EstadoPago.valueOf(estado.trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("El estado debe ser APROBADO, RECHAZADO o EN_VERIFICACION.");
            }
        }
        EstadoPago estadoFiltro = filtro;
        Periodo periodo = periodo(desde, hasta);
        return transaccion.execute(tx -> servicioCobro.consultarPagos(estadoFiltro, periodo).stream()
                .map(VistaResultadoCobro::de)
                .toList());
    }

    private Fecha fechaDelDisparo(String texto) {
        LocalDate hoy = LocalDate.now(reloj);
        Fecha fechaHoy = new Fecha(hoy.getYear(), hoy.getMonthValue(), hoy.getDayOfMonth());
        if (texto == null || texto.isBlank()) {
            return fechaHoy;
        }
        Fecha fecha = convertirFecha(texto);
        if (fechaHoy.esAnterior(fecha)) {
            throw new IllegalArgumentException("La fecha del disparo no puede ser posterior a hoy.");
        }
        return fecha;
    }

    @RequierePermiso(CodigosPermiso.COBRAR)
    @PostMapping("/ordenes-cobro/{id}/cobrar")
    public VistaPago cobrarUna(@PathVariable Integer id) {
        OrdenCobro orden = servicioCobro.buscarOrdenPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADA));
        if (!orden.estaPendiente()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La orden ya no está pendiente de cobro.");
        }
        return servicioCobro.cobrarOrden(id)
                .map(VistaPago::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "El pagador no tiene una tarjeta vigente para el cobro."));
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_PAGOS, CodigosPermiso.COBRAR})
    @GetMapping("/ordenes-cobro")
    public List<VistaOrdenCobro> consultar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                           @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                           @RequestParam(required = false) Integer idPagador,
                                           @RequestParam(required = false) String desde,
                                           @RequestParam(required = false) String hasta) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        Integer pagador = idPagador;
        if (!alcance.todos()) {
            if (idPagador != null && !idPagador.equals(alcance.idPagador())) {
                return List.of();
            }
            pagador = alcance.idPagador();
        }
        return servicioCobro.consultarOrdenes(pagador, periodo(desde, hasta)).stream()
                .map(VistaOrdenCobro::de)
                .toList();
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_PAGOS, CodigosPermiso.COBRAR})
    @GetMapping("/ordenes-cobro/{id}")
    public VistaOrdenCobro consultarUna(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                        @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                        @PathVariable Integer id) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        return servicioCobro.buscarOrdenPorId(id)
                .filter(orden -> alcance.todos() || orden.getPagador().getId().equals(alcance.idPagador()))
                .map(VistaOrdenCobro::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADA));
    }

    @RequierePermiso(CodigosPermiso.COBRAR)
    @GetMapping("/cobros/pagadores")
    public List<VistaPagadorBusqueda> buscarPagadores(
            @RequestParam @NotBlank(message = "Escribe un nombre, documento o correo.")
            @Size(max = 254, message = "La búsqueda admite hasta 254 caracteres.") String texto) {
        String buscado = texto.trim();
        if (buscado.isEmpty()) {
            throw new IllegalArgumentException("Escribe un nombre, documento o correo.");
        }
        List<VistaPagadorBusqueda> encontrados = new ArrayList<>();
        CriterioBusquedaCliente clientes = new CriterioBusquedaCliente(1);
        clientes.setTamanioPagina(TAMANIO_BUSQUEDA);
        CriterioBusquedaDistribuidor distribuidores = new CriterioBusquedaDistribuidor(1);
        distribuidores.setTamanioPagina(TAMANIO_BUSQUEDA);
        if (buscado.contains("@")) {
            clientes.setCorreo(buscado);
        } else if (buscado.chars().allMatch(c -> Character.isLetterOrDigit(c) && c < 128)
                && buscado.chars().anyMatch(Character::isDigit)) {
            clientes.setNumeroDocumento(buscado);
            distribuidores.setNit(buscado);
        } else {
            clientes.setNombre(buscado);
            distribuidores.setRazonSocial(buscado);
        }
        servicioConsulta.consultarClientes(clientes).forEach(c -> encontrados.add(VistaPagadorBusqueda.de(c)));
        if (!buscado.contains("@")) {
            servicioConsulta.consultarDistribuidores(distribuidores)
                    .forEach(d -> encontrados.add(VistaPagadorBusqueda.de(d)));
        }
        return encontrados;
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_PAGOS, CodigosPermiso.COBRAR})
    @GetMapping("/cobros/historico")
    public List<VistaPago> consultarHistorico(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                              @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                              @RequestParam(required = false) Integer idContratante,
                                              @RequestParam(required = false) String desde,
                                              @RequestParam(required = false) String hasta) {
        Alcance alcance = alcanceDe(sesion, cuenta);
        Integer contratante = idContratante;
        if (!alcance.todos()) {
            if (idContratante != null && !idContratante.equals(alcance.idPagador())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_HISTORICO_NO_ENCONTRADO);
            }
            contratante = alcance.idPagador();
        }
        if (contratante == null) {
            throw new IllegalArgumentException("Indica el cliente o distribuidor a consultar.");
        }
        return servicioCobro.consultarHistorico(contratante, periodo(desde, hasta)).stream()
                .map(VistaPago::de)
                .toList();
    }

    @RequierePermiso(CodigosPermiso.COBRAR)
    @PostMapping("/pagos/{referencia}/verificacion")
    public VistaPago verificarPago(@PathVariable String referencia) {
        return VistaPago.de(servicioCobro.actualizarPagoEnVerificacion(referencia));
    }

    private record Alcance(boolean todos, Integer idPagador) {
    }

    private Alcance alcanceDe(String sesion, CuentaUsuario cuenta) {
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.COBRAR)) {
            return new Alcance(true, null);
        }
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.CONSULTAR_PAGOS)
                && cuenta.getTipoTitular() == TipoTitular.CONTRATANTE) {
            return new Alcance(false, cuenta.getIdTitular());
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu rol no puede consultar órdenes de cobro.");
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
}
