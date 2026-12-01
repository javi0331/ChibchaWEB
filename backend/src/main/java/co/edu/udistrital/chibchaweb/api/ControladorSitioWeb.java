package co.edu.udistrital.chibchaweb.api;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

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

    @GetMapping("/mios")
    public List<VistaSitioWeb> listarMios(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
            return List.of();
        }
        Integer idCliente = cuenta.getIdTitular();
        return transaccion.execute(estado ->
                servicioSitioWeb.buscarPorCliente(idCliente).stream().map(VistaSitioWeb::de).toList());
    }

    @GetMapping("/catalogo")
    public VistaCatalogo catalogo(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        idCliente(cuenta);
        return transaccion.execute(estado ->
                VistaCatalogo.de(servicioCatalogo.listarPaquetesActivos(), servicioCatalogo.listarPlanesActivos()));
    }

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
