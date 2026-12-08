package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasticketdistribuidor;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorTicketDistribuidorTest extends BaseApiComisiones {

    private static final String SITIOS_CARTERA = "/api/tickets/sitios-cartera";
    private static final String DESCRIPCION = "El servicio presenta fallas desde hace horas";

    private int primerSitioDe(String correoCliente) throws Exception {
        return leer(entrar(correoCliente, CONTRASENIA), "/api/sitios-web/mios").get(0).get("id").asInt();
    }

    private int categoria(String token) throws Exception {
        return leer(laura(), "/api/tickets/categorias").get(0).get("id").asInt();
    }

    private ResultActions radicarComo(String token, int idSitio) throws Exception {
        return mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .content(json.writeValueAsString(Map.of("idSitioWeb", idSitio, "idCategoria", categoria(token),
                        "descripcion", DESCRIPCION))));
    }

    @Test
    void elDistribuidorRadicaSobreUnSitioDeSuCarteraYVeSoloSuTicket() throws Exception {
        int idA = distribuidorConUnPagoPendiente("905600001", "a@tickdist.co", "8970000001", "cliente.a@tickdist.co",
                "tickdista");
        distribuidorConUnPagoPendiente("905600002", "b@tickdist.co", "8970000002", "cliente.b@tickdist.co",
                "tickdistb");
        String tokenA = entrar("a@tickdist.co", CONTRASENIA);
        String tokenB = entrar("b@tickdist.co", CONTRASENIA);
        int sitioA = primerSitioDe("cliente.a@tickdist.co");

        JsonNode sitios = leer(tokenA, SITIOS_CARTERA);
        assertEquals(1, sitios.size());
        assertEquals(sitioA, sitios.get(0).get("id").asInt());
        assertEquals("tickdista", sitios.get(0).get("nombre").asText());

        String cuerpo = radicarComo(tokenA, sitioA).andExpect(status().isCreated())
                .andExpect(jsonPath("$.idReportadoPor").value(idA))
                .andExpect(jsonPath("$.estado").value("ABIERTO"))
                .andReturn().getResponse().getContentAsString();
        int idTicket = json.readTree(cuerpo).get("id").asInt();

        JsonNode propios = leer(tokenA, "/api/consultas/mis-tickets");
        assertEquals(1, propios.size());
        assertEquals(idTicket, propios.get(0).get("id").asInt());
        assertEquals(0, leer(tokenB, "/api/consultas/mis-tickets").size());
        leer(tokenA, "/api/tickets/" + idTicket);
        mvc.perform(get("/api/tickets/" + idTicket).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        assertEquals(1, leer(tokenA, "/api/tickets").size());
    }

    @Test
    void elDistribuidorNoRadicaSobreSitiosAjenosNiInexistentes() throws Exception {
        distribuidorConUnPagoPendiente("905600003", "c@tickdist.co", "8970000003", "cliente.c@tickdist.co",
                "tickdistc");
        distribuidorConUnPagoPendiente("905600004", "d@tickdist.co", "8970000004", "cliente.d@tickdist.co",
                "tickdistd");
        String tokenC = entrar("c@tickdist.co", CONTRASENIA);
        String tokenLaura = laura();
        int sitioDeOtroDistribuidor = primerSitioDe("cliente.d@tickdist.co");
        int sitioSinCartera = idSitioLaura(tokenLaura);

        for (int ajeno : new int[] {sitioDeOtroDistribuidor, sitioSinCartera, 999999}) {
            int status = radicarComo(tokenC, ajeno).andReturn().getResponse().getStatus();
            assertTrue(status >= 400 && status < 500, "sitio " + ajeno + " respondio " + status);
        }
        assertEquals(0, leer(tokenC, "/api/consultas/mis-tickets").size());
        assertEquals(1, leer(tokenC, SITIOS_CARTERA).size());
        assertFalse(leer(tokenC, SITIOS_CARTERA).toString().contains("tickdistd"));
    }

    @Test
    void clienteYEmpleadoConservanSuComportamiento() throws Exception {
        distribuidorConUnPagoPendiente("905600005", "e@tickdist.co", "8970000005", "cliente.e@tickdist.co",
                "tickdiste");
        String tokenLaura = laura();
        String tokenCliente = entrar("cliente.e@tickdist.co", CONTRASENIA);
        radicarComo(tokenLaura, idSitioLaura(tokenLaura)).andExpect(status().isCreated());
        radicarComo(tokenLaura, primerSitioDe("cliente.e@tickdist.co")).andExpect(status().isBadRequest());
        radicarComo(tokenCliente, primerSitioDe("cliente.e@tickdist.co")).andExpect(status().isCreated());
        mvc.perform(get(SITIOS_CARTERA).header("Authorization", "Bearer " + tokenLaura))
                .andExpect(status().isForbidden());

        String empleado = crearEmpleado("6920000001", "emp.tickdist@chibcha.co", "EMPLEADO");
        radicarComo(empleado, idSitioLaura(tokenLaura)).andExpect(status().isForbidden());
        mvc.perform(get(SITIOS_CARTERA).header("Authorization", "Bearer " + empleado))
                .andExpect(status().isForbidden());
        mvc.perform(get(SITIOS_CARTERA)).andExpect(status().isUnauthorized());
    }
}
