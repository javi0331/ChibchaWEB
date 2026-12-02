package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod01.servicio.RestriccionBajaCliente;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class ConfiguracionRestriccionesBaja {

    @Bean
    public List<RestriccionBajaCliente> restriccionesBajaPorOmision() {
        return List.of();
    }
}
