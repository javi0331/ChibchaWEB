package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoContratante;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.EstadoEmpleado;
import co.edu.udistrital.chibchaweb.mod03.servicio.ServicioConsulta;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/consultas")
public class ControladorConsulta {

    private static final int PAGINA_MAXIMA = 100000;
    private static final String MENSAJE_PAGINA = "La página debe ser mayor o igual a 1.";
    private static final String MENSAJE_PAIS = "El país debe ser un código ISO de 2 letras.";
    private static final String MENSAJE_SIN_CARTERA = "Tu cuenta no tiene una cartera de clientes.";
    private static final String MENSAJE_SOLO_DISTRIBUIDOR = "Esta consulta es solo para distribuidores.";
    private static final String MENSAJE_CLIENTE = "El cliente no existe.";
    private static final String MENSAJE_EMPLEADO = "El empleado no existe.";
    private static final String MENSAJE_DISTRIBUIDOR = "El distribuidor no existe.";

    private final ServicioConsulta servicioConsulta;
    private final ServicioAutenticacion servicioAutenticacion;
    private final TransactionTemplate transaccion;

    public ControladorConsulta(ServicioConsulta servicioConsulta, ServicioAutenticacion servicioAutenticacion,
                               TransactionTemplate transaccion) {
        this.servicioConsulta = servicioConsulta;
        this.servicioAutenticacion = servicioAutenticacion;
        this.transaccion = transaccion;
    }

    private record Alcance(boolean todos, Integer idDistribuidor) {
    }

    private Alcance alcanceClientes(String sesion, CuentaUsuario cuenta) {
        if (servicioAutenticacion.verificarPermiso(sesion, CodigosPermiso.CONSULTAR_CLIENTES)) {
            return new Alcance(true, null);
        }
        if (cuenta.getTipoTitular() == TipoTitular.CONTRATANTE
                && servicioConsulta.consultarDetalleDistribuidor(cuenta.getIdTitular()).isPresent()) {
            return new Alcance(false, cuenta.getIdTitular());
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, MENSAJE_SIN_CARTERA);
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_CLIENTES, CodigosPermiso.CONSULTAR_CARTERA})
    @GetMapping("/clientes")
    public List<VistaClienteResumen> listarClientes(
            @RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
            @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
            @RequestParam(required = false) @Size(max = 20, message = "El documento admite hasta 20 caracteres.") String documento,
            @RequestParam(required = false) @Size(max = 80, message = "El nombre admite hasta 80 caracteres.") String nombre,
            @RequestParam(required = false) @Size(max = 254, message = "El correo admite hasta 254 caracteres.") String correo,
            @RequestParam(required = false) @Size(max = 2, message = MENSAJE_PAIS) @Pattern(regexp = "^[A-Za-z]*$", message = MENSAJE_PAIS) String codigoPais,
            @RequestParam(required = false) EstadoContratante estado,
            @RequestParam(required = false) Integer idDistribuidor,
            @RequestParam(required = false) Boolean soloDirectos,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = MENSAJE_PAGINA) @Max(value = PAGINA_MAXIMA, message = MENSAJE_PAGINA) Integer pagina) {
        Alcance alcance = alcanceClientes(sesion, cuenta);
        CriterioBusquedaCliente criterio = new CriterioBusquedaCliente(pagina);
        criterio.setNumeroDocumento(texto(documento));
        criterio.setNombre(texto(nombre));
        criterio.setCorreo(texto(correo));
        criterio.setSoloDirectos(soloDirectos);
        criterio.setCodigoPais(texto(codigoPais) == null ? null : texto(codigoPais).toUpperCase());
        criterio.setEstado(estado);
        criterio.setIdDistribuidor(alcance.todos() ? idDistribuidor : alcance.idDistribuidor());
        return transaccion.execute(estadoTransaccion -> servicioConsulta.consultarClientes(criterio).stream()
                .map(VistaClienteResumen::de).toList());
    }

    @RequierePermiso({CodigosPermiso.CONSULTAR_CLIENTES, CodigosPermiso.CONSULTAR_CARTERA})
    @GetMapping("/clientes/{id}")
    public VistaDetalleCliente detalleCliente(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion,
                                              @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                              @PathVariable Integer id) {
        Alcance alcance = alcanceClientes(sesion, cuenta);
        return transaccion.execute(estado -> {
            Cliente cliente = servicioConsulta.consultarDetalleCliente(id)
                    .filter(c -> alcance.todos() || alcance.idDistribuidor().equals(c.getIdDistribuidor()))
                    .orElseThrow(() -> new NoSuchElementException(MENSAJE_CLIENTE));
            return VistaDetalleCliente.de(cliente, alcance.todos());
        });
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_CLIENTES)
    @GetMapping("/clientes/{id}/pagos")
    public List<VistaPago> pagosCliente(@PathVariable Integer id) {
        exigirCliente(id);
        return servicioConsulta.consultarPagos(id).stream().map(VistaPago::de).toList();
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_CLIENTES)
    @GetMapping("/clientes/{id}/tickets")
    public List<VistaTicketResumen> ticketsCliente(@PathVariable Integer id) {
        exigirCliente(id);
        return transaccion.execute(estado -> servicioConsulta.consultarTickets(id).stream()
                .map(VistaTicketResumen::de).toList());
    }

    private void exigirCliente(Integer id) {
        if (servicioConsulta.consultarDetalleCliente(id).isEmpty()) {
            throw new NoSuchElementException(MENSAJE_CLIENTE);
        }
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_EMPLEADOS)
    @GetMapping("/empleados")
    public List<VistaEmpleado> listarEmpleados(
            @RequestParam(required = false) @Size(max = 20, message = "El documento admite hasta 20 caracteres.") String documento,
            @RequestParam(required = false) @Size(max = 80, message = "El nombre admite hasta 80 caracteres.") String nombre,
            @RequestParam(required = false) @Size(max = 60, message = "El cargo admite hasta 60 caracteres.") String cargo,
            @RequestParam(required = false) EstadoEmpleado estado,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = MENSAJE_PAGINA) @Max(value = PAGINA_MAXIMA, message = MENSAJE_PAGINA) Integer pagina) {
        CriterioBusquedaEmpleado criterio = new CriterioBusquedaEmpleado(pagina);
        criterio.setNumeroDocumento(texto(documento));
        criterio.setNombre(texto(nombre));
        criterio.setCargo(texto(cargo));
        criterio.setEstado(estado);
        return transaccion.execute(estadoTransaccion -> servicioConsulta.consultarEmpleados(criterio).stream()
                .map(VistaEmpleado::de).toList());
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_EMPLEADOS)
    @GetMapping("/empleados/{id}")
    public VistaEmpleado detalleEmpleado(@PathVariable Integer id) {
        return transaccion.execute(estado -> servicioConsulta.consultarDetalleEmpleado(id)
                .map(VistaEmpleado::de)
                .orElseThrow(() -> new NoSuchElementException(MENSAJE_EMPLEADO)));
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_EMPLEADOS)
    @GetMapping("/empleados/{id}/nivel")
    public VistaNivelSoporte nivelAgente(@PathVariable Integer id) {
        exigirEmpleado(id);
        return transaccion.execute(estado -> servicioConsulta.consultarNivelAgente(id)
                .map(VistaNivelSoporte::de)
                .orElseThrow(() -> new NoSuchElementException("El empleado no tiene un nivel de soporte asignado.")));
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_EMPLEADOS)
    @GetMapping("/empleados/{id}/tickets")
    public List<VistaTicketResumen> ticketsAtendidos(@PathVariable Integer id) {
        exigirEmpleado(id);
        return transaccion.execute(estado -> servicioConsulta.consultarTicketsAtendidos(id).stream()
                .map(VistaTicketResumen::de).toList());
    }

    private void exigirEmpleado(Integer id) {
        if (servicioConsulta.consultarDetalleEmpleado(id).isEmpty()) {
            throw new NoSuchElementException(MENSAJE_EMPLEADO);
        }
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_DISTRIBUIDORES)
    @GetMapping("/distribuidores")
    public List<VistaDistribuidor> listarDistribuidores(
            @RequestParam(required = false) @Size(max = 120, message = "La razón social admite hasta 120 caracteres.") String razonSocial,
            @RequestParam(required = false) @Size(max = 20, message = "El NIT admite hasta 20 caracteres.") String nit,
            @RequestParam(required = false) @Size(max = 2, message = MENSAJE_PAIS) @Pattern(regexp = "^[A-Za-z]*$", message = MENSAJE_PAIS) String codigoPais,
            @RequestParam(required = false) CategoriaDistribuidor categoria,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = MENSAJE_PAGINA) @Max(value = PAGINA_MAXIMA, message = MENSAJE_PAGINA) Integer pagina) {
        CriterioBusquedaDistribuidor criterio = new CriterioBusquedaDistribuidor(pagina);
        criterio.setRazonSocial(texto(razonSocial));
        criterio.setNit(texto(nit));
        criterio.setCodigoPais(texto(codigoPais) == null ? null : texto(codigoPais).toUpperCase());
        criterio.setCategoria(categoria);
        return transaccion.execute(estado -> servicioConsulta.consultarDistribuidores(criterio).stream()
                .map(VistaDistribuidor::resumen).toList());
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_DISTRIBUIDORES)
    @GetMapping("/distribuidores/{id}")
    public VistaDetalleDistribuidor detalleDistribuidor(@PathVariable Integer id) {
        return transaccion.execute(estado -> servicioConsulta.consultarDetalleDistribuidor(id)
                .map(VistaDetalleDistribuidor::de)
                .orElseThrow(() -> new NoSuchElementException(MENSAJE_DISTRIBUIDOR)));
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_DISTRIBUIDORES)
    @GetMapping("/distribuidores/{id}/liquidaciones")
    public List<VistaLiquidacion> liquidacionesDistribuidor(@PathVariable Integer id) {
        exigirDistribuidor(id);
        return transaccion.execute(estado -> servicioConsulta.consultarLiquidaciones(id).stream()
                .map(VistaLiquidacion::de).toList());
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_DISTRIBUIDORES)
    @GetMapping("/distribuidores/{id}/pagos")
    public List<VistaPago> pagosDistribuidor(@PathVariable Integer id) {
        exigirDistribuidor(id);
        return servicioConsulta.consultarPagos(id).stream().map(VistaPago::de).toList();
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_DISTRIBUIDORES)
    @GetMapping("/distribuidores/{id}/tickets")
    public List<VistaTicketResumen> ticketsDistribuidor(@PathVariable Integer id) {
        exigirDistribuidor(id);
        return transaccion.execute(estado -> servicioConsulta.consultarTickets(id).stream()
                .map(VistaTicketResumen::de).toList());
    }

    private void exigirDistribuidor(Integer id) {
        if (servicioConsulta.consultarDetalleDistribuidor(id).isEmpty()) {
            throw new NoSuchElementException(MENSAJE_DISTRIBUIDOR);
        }
    }

    private Integer idDistribuidorPropio(CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() == TipoTitular.CONTRATANTE
                && servicioConsulta.consultarDetalleDistribuidor(cuenta.getIdTitular()).isPresent()) {
            return cuenta.getIdTitular();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, MENSAJE_SOLO_DISTRIBUIDOR);
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_PAGOS)
    @GetMapping("/mis-pagos")
    public List<VistaPago> misPagos(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        return servicioConsulta.consultarPagos(idDistribuidorPropio(cuenta)).stream().map(VistaPago::de).toList();
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_TICKETS)
    @GetMapping("/mis-tickets")
    public List<VistaTicketResumen> misTickets(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        Integer id = idDistribuidorPropio(cuenta);
        return transaccion.execute(estado -> servicioConsulta.consultarTickets(id).stream()
                .map(VistaTicketResumen::de).toList());
    }

    @RequierePermiso(CodigosPermiso.CONSULTAR_COMISIONES)
    @GetMapping("/mis-liquidaciones")
    public List<VistaLiquidacion> misLiquidaciones(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        Integer id = idDistribuidorPropio(cuenta);
        return transaccion.execute(estado -> servicioConsulta.consultarLiquidaciones(id).stream()
                .filter(l -> ControladorComision.ESTADOS_VISIBLES_AL_DISTRIBUIDOR.contains(l.getEstado()))
                .map(VistaLiquidacion::de).toList());
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
