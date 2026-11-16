package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/sitios-web")
public class ControladorSitioWeb {

    private final ServicioSitioWeb servicioSitioWeb;

    public ControladorSitioWeb(ServicioSitioWeb servicioSitioWeb) {
        this.servicioSitioWeb = servicioSitioWeb;
    }

    @GetMapping("/mios")
    public List<VistaSitioWeb> listarMios(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        if (!(cuenta.getTitularContratante() instanceof Cliente cliente)) {
            return List.of();
        }
        return servicioSitioWeb.buscarPorCliente(cliente.getId()).stream().map(VistaSitioWeb::de).toList();
    }
}
