package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod07.dominio.ConstructorCadenaSoporte;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionSoporte {

    @Bean
    public ConstructorCadenaSoporte constructorCadenaSoporte() {
        return new ConstructorCadenaSoporte();
    }
}
