package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.configuracion.ConfiguracionReloj;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class RelojPrueba {

    public static final LocalDate HOY_SIMULADO = LocalDate.now(ZoneOffset.UTC).plusDays(1);

    @Bean
    @Primary
    public Clock relojDePrueba(@Value("${prueba.reloj.dias:1}") int dias) {
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC).plusDays(dias);
        return Clock.fixed(hoy.atTime(12, 0).atZone(ConfiguracionReloj.ZONA_COLOMBIA).toInstant(),
                ConfiguracionReloj.ZONA_COLOMBIA);
    }
}
