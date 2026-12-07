package co.edu.udistrital.chibchaweb.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebassemilla;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class CargadorDatosSemillaTest {

    @Autowired
    private RepositorioNivelSoporte repositorioNivel;

    @Test
    void losNivelesDeSoporteQuedanConLosMismosIdsQueDatosSql() {
        List<NivelSoporte> niveles = repositorioNivel.listarTodos();
        assertEquals(3, niveles.size());
        NivelSoporte n1 = repositorioNivel.buscarPorId(1).orElseThrow();
        NivelSoporte n2 = repositorioNivel.buscarPorId(2).orElseThrow();
        NivelSoporte n3 = repositorioNivel.buscarPorId(3).orElseThrow();
        assertEquals("N1", n1.getCodigo());
        assertEquals("N2", n2.getCodigo());
        assertEquals("N3", n3.getCodigo());
        assertEquals(2, n1.getSiguiente().getId());
        assertEquals(3, n2.getSiguiente().getId());
        assertNull(n3.getSiguiente());
    }
}
