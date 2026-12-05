package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.servicio.ServicioComision;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ControladorComision {

    private static final String MENSAJE_NO_DISPONIBLE = "Servicio no disponible, reintente más tarde.";
    private static final String MENSAJE_NO_ENCONTRADO = "No encontramos liquidaciones para ese distribuidor.";

    private final ServicioComision servicioComision;
    private final ServicioAutenticacion servicioAutenticacion;

    public ControladorComision(ServicioComision servicioComision, ServicioAutenticacion servicioAutenticacion) {
        this.servicioComision = servicioComision;
        this.servicioAutenticacion = servicioAutenticacion;
    }

    @RequierePermiso(CodigosPermiso.CALCULAR_COMISIONES)
    @PostMapping("/comisiones/calcular")
    public RespuestaCalculoComisiones calcular(@RequestParam(required = false) String desde,
                                               @RequestParam(required = false) String hasta) {
        if (desde == null || desde.isBlank() || hasta == null || hasta.isBlank()) {
            throw new IllegalArgumentException("Indica las dos fechas del periodo, desde y hasta.");
        }
        Periodo periodo = new Periodo(convertirFecha(desde), convertirFecha(hasta));
        return new RespuestaCalculoComisiones(periodo.getInicio().toString(), periodo.getFin().toString(),
                servicioComision.calcularComisiones(periodo));
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_COMISIONES, CodigosPermiso.CALCULAR_COMISIONES})
    @GetMapping("/comisiones/liquidaciones")
    public List<VistaLiquidacion> consultar(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                            @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                            @RequestParam(required = false) Integer idDistribuidor,
                                            @RequestParam(required = false) String estado) {
        Integer distribuidor = idDistribuidor;
        if (!servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.CALCULAR_COMISIONES)) {
            if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu rol no puede consultar liquidaciones.");
            }
            if (idDistribuidor != null && !idDistribuidor.equals(cuenta.getIdTitular())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, MENSAJE_NO_ENCONTRADO);
            }
            distribuidor = cuenta.getIdTitular();
        }
        return servicioComision.consultarLiquidaciones(distribuidor, convertirEstado(estado)).stream()
                .map(VistaLiquidacion::de)
                .toList();
    }

    @RequierePermiso(CodigosPermiso.APROBAR_LIQUIDACION)
    @GetMapping("/comisiones/calculadas")
    public List<VistaLiquidacion> listarCalculadas() {
        return servicioComision.listarCalculadas().stream().map(VistaLiquidacion::de).toList();
    }

    @RequierePermiso(CodigosPermiso.APROBAR_LIQUIDACION)
    @PostMapping("/comisiones/liquidaciones/{id}/aprobar")
    public VistaLiquidacion aprobar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                    @PathVariable Integer id) {
        if (cuenta.getTipoTitular() != TipoTitular.EMPLEADO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un empleado puede aprobar liquidaciones.");
        }
        return VistaLiquidacion.de(servicioComision.aprobarLiquidacion(id, cuenta.getIdTitular()));
    }

    @RequierePermiso(CodigosPermiso.GIRAR_CHEQUE)
    @GetMapping("/comisiones/aprobadas-sin-cheque")
    public List<VistaLiquidacion> listarAprobadasSinCheque() {
        return servicioComision.listarAprobadasSinCheque().stream().map(VistaLiquidacion::de).toList();
    }

    @RequierePermiso(CodigosPermiso.GIRAR_CHEQUE)
    @PostMapping("/comisiones/liquidaciones/{id}/cheque")
    @ResponseStatus(HttpStatus.CREATED)
    public VistaCheque generarCheque(@PathVariable Integer id) {
        try {
            return VistaCheque.de(servicioComision.generarCheque(id));
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, MENSAJE_NO_DISPONIBLE);
        }
    }

    private static EstadoLiquidacion convertirEstado(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return EstadoLiquidacion.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El estado debe ser uno de CONTABILIZADA, CALCULADA, APROBADA, GIRADA o ANULADA.");
        }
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
