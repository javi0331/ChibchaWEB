package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionBasica;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionPremium;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionComision {

    @Bean
    public PoliticaComision politicaComisionBasica() {
        return new PoliticaComisionBasica();
    }

    @Bean
    public PoliticaComision politicaComisionPremium() {
        return new PoliticaComisionPremium();
    }
}
