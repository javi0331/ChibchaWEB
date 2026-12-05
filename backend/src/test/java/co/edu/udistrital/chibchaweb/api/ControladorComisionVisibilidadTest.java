package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasvisibilidadcomision;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorComisionVisibilidadTest extends BaseApiComisiones {

    @Test
    void elDistribuidorSoloVeLasLiquidacionesAprobadasGiradasOAnuladas() throws Exception {
        int idDistribuidor = distribuidorConUnPagoPendiente("905400001", "a@visibilidad.co", "8950000001",
                "cliente.a@visibilidad.co", "visibilidada");
        String tokenDistribuidor = entrar("a@visibilidad.co", CONTRASENIA);
        String tokenFinanciero = crearEmpleado("6900000001", "pilar.visibilidad@chibcha.co", "RESPONSABLE_FINANCIERO");
        cobrarYCalcular(tokenFinanciero, tokenDistribuidor);
        int idLiquidacion = idLiquidacionDe(tokenFinanciero, idDistribuidor);
        assertEquals("CALCULADA", leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor=" + idDistribuidor).get(0)
                .get("estado").asText());

        assertEquals(0, leer(tokenDistribuidor, LIQUIDACIONES).size());
        assertEquals(0, leer(tokenDistribuidor, LIQUIDACIONES + "?estado=CALCULADA").size());

        mvc.perform(post(LIQUIDACIONES + "/" + idLiquidacion + "/aprobar")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        String cuerpo = mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode aprobadas = json.readTree(cuerpo);
        assertEquals(1, aprobadas.size());
        assertEquals("APROBADA", aprobadas.get(0).get("estado").asText());
        assertFalse(cuerpo.contains("Beneficiario"));
        assertFalse(cuerpo.contains("4111"));
        assertFalse(cuerpo.contains("aprobador"));
        assertEquals(0, leer(tokenDistribuidor, LIQUIDACIONES + "?estado=CALCULADA").size());
        assertEquals(1, leer(tokenDistribuidor, LIQUIDACIONES + "?estado=aprobada").size());

        mvc.perform(post(LIQUIDACIONES + "/" + idLiquidacion + "/cheque")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isCreated());
        JsonNode giradas = leer(tokenDistribuidor, LIQUIDACIONES);
        assertEquals(1, giradas.size());
        assertEquals("GIRADA", giradas.get(0).get("estado").asText());
    }
}
