package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioEnrutamiento;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/niveles-soporte")
public class ControladorNivelSoporte {

    private final ServicioEnrutamiento servicioEnrutamiento;

    public ControladorNivelSoporte(ServicioEnrutamiento servicioEnrutamiento) {
        this.servicioEnrutamiento = servicioEnrutamiento;
    }

    @RequierePermiso(CodigosPermiso.ASIGNAR_NIVEL)
    @PutMapping("/{idNivel}/agentes/{idAgente}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void asignarAgente(@PathVariable Integer idNivel, @PathVariable Integer idAgente) {
        servicioEnrutamiento.asignarNivelAgente(idAgente, idNivel);
    }
}
