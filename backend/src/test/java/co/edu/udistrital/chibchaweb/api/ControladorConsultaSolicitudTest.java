package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasconsultasolicitud;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorConsultaSolicitudTest extends BaseApiSolicitudes {

    private JsonNode consultar(String token, String consulta) throws Exception {
        return leer(token, RUTA + consulta);
    }

    private int idSemilla(String estado) throws Exception {
        return consultar(administrador(), "?estado=" + estado).get(0).get("id").asInt();
    }

    @Test
    void elEmpleadoVeTodasLasSolicitudes() throws Exception {
        JsonNode todas = consultar(administrador(), "");
        assertTrue(todas.size() >= 3);
        assertEquals("Laura Marcela Gómez Ruiz", todas.get(0).get("solicitante").asText());
    }

    @Test
    void elClienteSoloVeLasSuyas() throws Exception {
        registrarClienteNuevo("8100000001", "otro.cliente@consulta.co");
        String otro = entrar("otro.cliente@consulta.co", CONTRASENIA);
        assertEquals(0, consultar(otro, "").size());
        String token = laura();
        int idLaura = idLaura(token);
        JsonNode propias = consultar(token, "");
        assertTrue(propias.size() >= 3);
        propias.forEach(s -> assertEquals(idLaura, s.get("idSolicitante").asInt()));
        assertEquals(0, consultar(otro, "?idCliente=" + idLaura).size());
        consultar(token, "?idCliente=99999").forEach(s -> assertEquals(idLaura, s.get("idSolicitante").asInt()));
    }

    @Test
    void unClienteNoPuedeLeerLaSolicitudDeOtro() throws Exception {
        int id = idSemilla("APROBADA");
        registrarClienteNuevo("8100000002", "curioso@consulta.co");
        String curioso = entrar("curioso@consulta.co", CONTRASENIA);
        mvc.perform(get(RUTA + "/" + id).header("Authorization", "Bearer " + curioso))
                .andExpect(status().isNotFound());
        mvc.perform(get(RUTA + "/" + id).header("Authorization", "Bearer " + laura()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));
        mvc.perform(get(RUTA + "/" + id).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isOk());
        mvc.perform(get(RUTA + "/99999").header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isNotFound());
    }

    @Test
    void elDistribuidorSoloVeLasSolicitudesDeSuCartera() throws Exception {
        int conCartera = crearDistribuidor("903000001", "con.cartera@consulta.co");
        crearDistribuidor("903000002", "sin.cartera@consulta.co");
        crearDistribuidor("903000003", "ajeno@consulta.co");
        asociar(conCartera, idLaura(laura()));
        String tokenCon = entrar("con.cartera@consulta.co", CONTRASENIA);
        String tokenSin = entrar("sin.cartera@consulta.co", CONTRASENIA);
        int idAprobada = idSemilla("APROBADA");

        assertTrue(consultar(tokenCon, "").size() >= 3);
        assertEquals(0, consultar(tokenSin, "").size());
        assertEquals(0, consultar(tokenSin, "?estado=APROBADA").size());
        assertEquals(0, consultar(tokenSin, "?idCliente=" + idLaura(laura())).size());
        mvc.perform(get(RUTA + "/" + idAprobada).header("Authorization", "Bearer " + tokenCon))
                .andExpect(status().isOk());
        mvc.perform(get(RUTA + "/" + idAprobada).header("Authorization", "Bearer " + tokenSin))
                .andExpect(status().isNotFound());
        assertEquals(1, consultar(tokenCon, "?estado=APROBADA").size());
        assertEquals(0, consultar(tokenCon, "?idCliente=99999").size());
    }

    @Test
    void filtraPorEstadoRegistradorYPeriodo() throws Exception {
        String admin = administrador();
        JsonNode aprobadas = consultar(admin, "?estado=aprobada");
        assertEquals(1, aprobadas.size());
        assertEquals("sugamuxi.co", aprobadas.get(0).get("nombreDominio").asText());
        int dominet = idRegistrador(admin, "DomiNet Global");
        JsonNode deDominet = consultar(admin, "?idRegistrador=" + dominet);
        assertEquals(2, deDominet.size());
        deDominet.forEach(s -> assertEquals(dominet, s.get("idRegistrador").asInt()));
        JsonNode enOctubre = consultar(admin, "?desde=2026-10-01&hasta=2026-10-31");
        assertEquals(2, enOctubre.size());
        assertEquals(1, consultar(admin, "?desde=2026-10-14&hasta=2026-10-14").size());
        assertEquals(0, consultar(admin, "?desde=2025-01-01&hasta=2025-12-31").size());
        assertEquals(1, consultar(admin, "?estado=APROBADA&idRegistrador=" + idRegistroAndino(admin)).size());
        assertEquals(0, consultar(admin, "?estado=RECHAZADA&idRegistrador=" + idRegistroAndino(admin)).size());
    }

    @Test
    void paginaLosResultados() throws Exception {
        String admin = administrador();
        List<Integer> primera = ids(consultar(admin, "?tamanio=1&pagina=1"));
        List<Integer> segunda = ids(consultar(admin, "?tamanio=1&pagina=2"));
        assertEquals(1, primera.size());
        assertEquals(1, segunda.size());
        assertFalse(primera.equals(segunda));
        assertEquals(0, consultar(admin, "?tamanio=1&pagina=500").size());
        assertEquals(ids(consultar(admin, "?pagina=1")), ids(consultar(admin, "?pagina=0")));
    }

    @Test
    void rechazaCriteriosInvalidos() throws Exception {
        String admin = administrador();
        for (String consulta : new String[] {"?estado=INEXISTENTE", "?desde=2026-10-01", "?hasta=2026-10-01",
                "?desde=ayer&hasta=hoy", "?desde=2026-10-31&hasta=2026-10-01", "?tamanio=0", "?tamanio=101",
                "?pagina=abc", "?idCliente=xyz"}) {
            mvc.perform(get(RUTA + consulta).header("Authorization", "Bearer " + admin))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void sinSesionNoSeConsulta() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA).header("Authorization", "Bearer falso")).andExpect(status().isUnauthorized());
    }
}
