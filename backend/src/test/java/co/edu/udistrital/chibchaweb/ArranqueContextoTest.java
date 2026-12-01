package co.edu.udistrital.chibchaweb;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebas;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ArranqueContextoTest {

    @Test
    void elContextoArranca() {
    }
}
