package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasconsultaticketsapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorConsultaTicketsTest extends BaseApiTickets {

    private static final String ACCION_INTERNA = "Se reviso la zona DNS con el proveedor";
    private static final String COMUNICACION = "Se aviso al cliente por telefono";

    private Set<Integer> idsDe(JsonNode lista) {
        Set<Integer> ids = new HashSet<>();
        lista.forEach(ticket -> ids.add(ticket.get("id").asInt()));
        return ids;
    }

    private void seguimiento(String token, int idTicket, String tipo, String descripcion) throws Exception {
        mvc.perform(post(RUTA_TICKETS + "/" + idTicket + "/seguimientos").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("tipo", tipo, "descripcion", descripcion))))
                .andExpect(status().isCreated());
    }

    private JsonNode listar(String token, String consulta) throws Exception {
        return leer(token, RUTA_TICKETS + consulta);
    }

    @Test
    void elClienteSoloListaSusTicketsAunqueIndiqueAOtro() throws Exception {
        String laura = laura();
        int propio = radicarEn(laura, idSitioLaura(laura), "Correo");
        int idOtro = registrarClienteNuevo("1099200001", "consulta.otro@correo.co");
        String otro = entrar("consulta.otro@correo.co", CONTRASENIA);
        int ajeno = radicarEn(otro, crearSitio(otro, "sitioconsultaotro"), "Correo");

        Set<Integer> deLaura = idsDe(listar(laura, ""));
        assertTrue(deLaura.contains(propio));
        assertFalse(deLaura.contains(ajeno));
        for (JsonNode ticket : listar(laura, "")) {
            assertEquals(idLaura(laura), ticket.get("idReportadoPor").asInt());
        }
        assertEquals(Set.of(ajeno), idsDe(listar(otro, "")));
        assertEquals(0, listar(laura, "?idCliente=" + idOtro).size());
        assertEquals(deLaura, idsDe(listar(laura, "?idCliente=" + idLaura(laura))));
    }

    @Test
    void elEmpleadoVeTodosYFiltraPorClienteEstadoNivelYConsecutivo() throws Exception {
        String laura = laura();
        int idOtro = registrarClienteNuevo("1099200002", "consulta.dos@correo.co");
        String otro = entrar("consulta.dos@correo.co", CONTRASENIA);
        int deLaura = radicarEn(laura, idSitioLaura(laura), "Correo");
        int deOtro = radicarEn(otro, crearSitio(otro, "sitioconsultados"), "DNS y dominios");
        String empleado = administrador();

        Set<Integer> todos = idsDe(listar(empleado, "?tamanio=100"));
        assertTrue(todos.containsAll(Set.of(deLaura, deOtro)));
        assertEquals(Set.of(deOtro), idsDe(listar(empleado, "?idCliente=" + idOtro)));
        assertEquals(Set.of(deOtro), idsDe(listar(empleado, "?idCliente=" + idOtro + "&estado=abierto")));
        assertEquals(0, listar(empleado, "?idCliente=" + idOtro + "&estado=CERRADO").size());
        assertEquals(Set.of(deOtro), idsDe(listar(empleado, "?idCliente=" + idOtro + "&nivel=n2")));
        assertEquals(0, listar(empleado, "?idCliente=" + idOtro + "&nivel=N1").size());
        String consecutivo = leer(empleado, RUTA_TICKETS + "/" + deLaura).get("consecutivo").asText();
        JsonNode porConsecutivo = listar(empleado, "?consecutivo=" + consecutivo);
        assertEquals(Set.of(deLaura), idsDe(porConsecutivo));
        assertEquals(consecutivo, porConsecutivo.get(0).get("consecutivo").asText());
        assertFalse(porConsecutivo.get(0).has("seguimientos"));
    }

    @Test
    void filtraPorAgenteYPorPeriodo() throws Exception {
        int agente = agenteEnNivel("N1");
        String laura = laura();
        int asignado = radicarEn(laura, idSitioLaura(laura), "Correo");
        String empleado = administrador();

        assertTrue(idsDe(listar(empleado, "?idAgente=" + agente)).contains(asignado));
        assertEquals(0, listar(empleado, "?idAgente=" + agente + "&idCliente=999999").size());
        assertTrue(idsDe(listar(empleado, "?desde=2000-01-01&hasta=2999-12-31&tamanio=100")).contains(asignado));
        assertEquals(0, listar(empleado, "?desde=2000-01-01&hasta=2000-12-31").size());
        assertEquals("ASIGNADO", listar(empleado, "?idAgente=" + agente).get(0).get("estado").asText());
    }

    @Test
    void pagina() throws Exception {
        String laura = laura();
        int primero = radicarEn(laura, idSitioLaura(laura), "Correo");
        int segundo = radicarEn(laura, idSitioLaura(laura), "Correo");
        String empleado = administrador();

        JsonNode paginaUno = listar(empleado, "?idCliente=" + idLaura(laura) + "&tamanio=1&pagina=1");
        JsonNode paginaDos = listar(empleado, "?idCliente=" + idLaura(laura) + "&tamanio=1&pagina=2");
        assertEquals(1, paginaUno.size());
        assertEquals(1, paginaDos.size());
        assertEquals(segundo, paginaUno.get(0).get("id").asInt());
        assertEquals(primero, paginaDos.get(0).get("id").asInt());
        assertEquals(1, listar(empleado, "?tamanio=1").size());
    }

    @Test
    void validaLosParametros() throws Exception {
        String empleado = administrador();
        for (String consulta : List.of("?estado=NO_EXISTE", "?desde=2026-01-01", "?hasta=2026-01-01",
                "?desde=ayer&hasta=hoy", "?desde=2026-02-01&hasta=2026-01-01", "?tamanio=0", "?tamanio=101")) {
            mvc.perform(get(RUTA_TICKETS + consulta).header("Authorization", "Bearer " + empleado))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(RUTA_TICKETS + "?idCliente=abc").header("Authorization", "Bearer " + empleado))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elClienteNoVeLasAccionesInternasYElPersonalSi() throws Exception {
        int agente = agenteEnNivel("N1");
        String laura = laura();
        int id = radicarEn(laura, idSitioLaura(laura), "Correo");
        String tokenAgente = tokenAgente(agente);
        seguimiento(tokenAgente, id, "ACCION", ACCION_INTERNA);
        seguimiento(tokenAgente, id, "COMUNICACION", COMUNICACION);
        mvc.perform(post(RUTA_TICKETS + "/" + id + "/escalamiento").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenAgente)
                        .content(json.writeValueAsString(Map.of("motivo", "Requiere un especialista en DNS"))))
                .andExpect(status().isOk());

        JsonNode paraElCliente = leer(laura, RUTA_TICKETS + "/" + id).get("seguimientos");
        assertEquals(2, paraElCliente.size());
        assertEquals("COMUNICACION", paraElCliente.get(0).get("tipo").asText());
        assertEquals("ESCALAMIENTO", paraElCliente.get(1).get("tipo").asText());
        paraElCliente.forEach(s -> assertFalse(s.has("registradoPor")));
        assertFalse(paraElCliente.toString().contains(ACCION_INTERNA));
        assertFalse(paraElCliente.toString().contains("especialista en DNS"));
        assertEquals(VistaTicket.TEXTO_ESCALAMIENTO_CLIENTE, paraElCliente.get(1).get("descripcion").asText());

        JsonNode paraElPersonal = leer(administrador(), RUTA_TICKETS + "/" + id).get("seguimientos");
        assertEquals(3, paraElPersonal.size());
        assertEquals("ACCION", paraElPersonal.get(0).get("tipo").asText());
        assertEquals("Requiere un especialista en DNS", paraElPersonal.get(2).get("descripcion").asText());
    }

    @Test
    void elAgenteSoloConsultaLosTicketsQueTieneAsignados() throws Exception {
        int agente = agenteEnNivel("N1");
        int otroAgente = crearAgente();
        String laura = laura();
        int id = radicarEn(laura, idSitioLaura(laura), "Correo");
        String propio = tokenAgente(agente);
        String ajeno = tokenAgente(otroAgente);
        seguimiento(propio, id, "ACCION", ACCION_INTERNA);

        assertEquals(Set.of(id), idsDe(listar(propio, "")));
        assertEquals(0, listar(propio, "?idAgente=" + otroAgente).size());
        assertEquals(0, listar(ajeno, "").size());
        assertEquals(0, listar(ajeno, "?idAgente=" + agente).size());
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + propio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seguimientos.length()").value(1));
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + ajeno))
                .andExpect(status().isNotFound());
    }

    @Test
    void exigeSesionYElDistribuidorSoloVeSusTickets() throws Exception {
        mvc.perform(get(RUTA_TICKETS)).andExpect(status().isUnauthorized());
        crearDistribuidor("9011112220", "consulta.distribuidor@correo.co");
        String distribuidor = entrar("consulta.distribuidor@correo.co", CONTRASENIA);
        mvc.perform(get(RUTA_TICKETS).header("Authorization", "Bearer " + distribuidor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(RUTA_TICKETS + "/1").header("Authorization", "Bearer " + distribuidor))
                .andExpect(status().isNotFound());
    }
}
