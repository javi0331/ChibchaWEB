package co.edu.udistrital.chibchaweb.mod09.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasrecuperacionsinenlace;DB_CLOSE_DELAY=-1",
        "chibchaweb.recuperacion.mostrar-enlace=false",
        "chibchaweb.argon2.iteraciones=1",
        "chibchaweb.argon2.memoria-kb=64"})
@ActiveProfiles("h2")
class ServicioRecuperacionSinEnlaceTest {

    @Autowired
    private ServicioAutenticacion servicio;

    @Autowired
    private ServicioControlAcceso controlAcceso;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void conLaBanderaApagadaNuncaSaleElEnlaceNiSeEmiteToken() {
        controlAcceso.crearCuenta(95001, TipoTitular.CONTRATANTE, "sinenlace@correo.co", "Segura2026ok", "CLIENTE");
        assertTrue(servicio.solicitarRecuperacion("sinenlace@correo.co").isEmpty());
        assertEquals(0, jdbc.queryForObject("select count(*) from token_recuperacion", Integer.class));
    }
}
