package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCatalogo;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/sitios-web")
public class ControladorSitioWeb {

    private final ServicioSitioWeb servicioSitioWeb;
    private final ServicioCatalogo servicioCatalogo;
    private final TransactionTemplate transaccion;

    public ControladorSitioWeb(ServicioSitioWeb servicioSitioWeb, ServicioCatalogo servicioCatalogo,
                               TransactionTemplate transaccion) {
        this.servicioSitioWeb = servicioSitioWeb;
        this.servicioCatalogo = servicioCatalogo;
        this.transaccion = transaccion;
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_SITIOS)
    @GetMapping("/mios")
    public List<VistaSitioWeb> listarMios(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
            return List.of();
        }
        Integer idCliente = cuenta.getIdTitular();
        return transaccion.execute(estado ->
                servicioSitioWeb.buscarPorCliente(idCliente).stream().map(VistaSitioWeb::de).toList());
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_SITIOS)
    @GetMapping("/catalogo")
    public VistaCatalogo catalogo(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        idCliente(cuenta);
        return transaccion.execute(estado ->
                VistaCatalogo.de(servicioCatalogo.listarPaquetesActivos(), servicioCatalogo.listarPlanesActivos()));
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_SITIOS)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VistaSitioWeb registrar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                   @Valid @RequestBody DatosSitioWeb datos) {
        Integer idCliente = idCliente(cuenta);
        Plataforma plataforma = plataforma(datos.plataforma());
        return transaccion.execute(estado -> {
            PaqueteHosting paquete = servicioCatalogo.listarPaquetesActivos().stream()
                    .filter(p -> p.getId().equals(datos.idPaquete())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("El paquete elegido no está disponible."));
            PlanPago plan = servicioCatalogo.listarPlanesActivos().stream()
                    .filter(p -> p.getId().equals(datos.idPlan())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("El plan elegido no está disponible."));
            Fecha hoy = FechaHora.ahora().getFecha();
            SitioWeb sitio = new SitioWeb(datos.nombre().trim(), plataforma, paquete, plan, hoy);
            return VistaSitioWeb.de(servicioSitioWeb.registrar(idCliente, sitio));
        });
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_SITIOS)
    @PutMapping("/{id}")
    public VistaSitioWeb modificar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                   @PathVariable Integer id, @RequestBody DatosModificacionSitioWeb datos) {
        Integer idCliente = idCliente(cuenta);
        if (datos.idPaquete() == null && datos.idPlan() == null && datos.plataforma() == null) {
            throw new IllegalArgumentException("Indica al menos un cambio: paquete, plan o plataforma.");
        }
        Plataforma plataforma = datos.plataforma() == null ? null : plataforma(datos.plataforma());
        return transaccion.execute(estado -> {
            SitioWeb sitio = servicioSitioWeb.buscarPorCliente(idCliente).stream()
                    .filter(s -> s.getId().equals(id)).findFirst()
                    .orElseThrow(() -> new NoSuchElementException("El sitio web no existe."));
            if (datos.idPaquete() != null) {
                sitio.cambiarPaquete(servicioCatalogo.listarPaquetesActivos().stream()
                        .filter(p -> p.getId().equals(datos.idPaquete())).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("El paquete elegido no está disponible.")));
            }
            if (datos.idPlan() != null) {
                sitio.cambiarPlan(servicioCatalogo.listarPlanesActivos().stream()
                        .filter(p -> p.getId().equals(datos.idPlan())).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("El plan elegido no está disponible.")));
            }
            if (plataforma != null) {
                sitio.cambiarPlataforma(plataforma);
            }
            return VistaSitioWeb.de(servicioSitioWeb.actualizar(sitio));
        });
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_SITIOS)
    @DeleteMapping("/{id}")
    public RespuestaBajaSitioWeb darDeBaja(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                           @PathVariable Integer id) {
        Integer idCliente = idCliente(cuenta);
        return transaccion.execute(estado -> {
            SitioWeb sitio = servicioSitioWeb.buscarPorCliente(idCliente).stream()
                    .filter(s -> s.getId().equals(id)).findFirst()
                    .orElseThrow(() -> new NoSuchElementException("El sitio web no existe."));
            servicioSitioWeb.darDeBaja(sitio.getId());
            boolean ultimoSitio = servicioSitioWeb.buscarPorCliente(idCliente).stream()
                    .noneMatch(s -> s.getEstado() != EstadoSitioWeb.DADO_DE_BAJA);
            return new RespuestaBajaSitioWeb(sitio.getId(), sitio.getEstado().name(), ultimoSitio);
        });
    }

    private static Plataforma plataforma(String texto) {
        try {
            return Plataforma.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La plataforma debe ser WINDOWS o UNIX.");
        }
    }

    private static Integer idCliente(CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un cliente puede gestionar sus sitios web.");
        }
        return cuenta.getIdTitular();
    }
}
