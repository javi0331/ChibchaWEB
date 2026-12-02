package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod05.servicio.ServicioRegistrador;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/registradores")
public class ControladorRegistrador {

    private final ServicioRegistrador servicioRegistrador;

    public ControladorRegistrador(ServicioRegistrador servicioRegistrador) {
        this.servicioRegistrador = servicioRegistrador;
    }

    @RequierePermiso({CodigosPermiso.SOLICITAR_DOMINIO, CodigosPermiso.GESTIONAR_REGISTRADORES})
    @GetMapping
    public List<VistaRegistrador> listar(@RequestParam(required = false) String extension) {
        var registradores = extension == null || extension.isBlank()
                ? servicioRegistrador.listarActivos()
                : servicioRegistrador.buscarPorExtension(extension);
        return registradores.stream().map(VistaRegistrador::de).toList();
    }
}
