package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebassitios;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorSitioWebTest {

    private static final String RUTA = "/api/sitios-web";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RepositorioSitioWeb repositorioSitio;

    @Autowired
    private TransactionTemplate transaccion;

    private String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private String crearClienteYEntrar(String documento, String correo) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Sitio");
        cuerpo.put("apellidos", "Prueba");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Carrera 7 # 40-62", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", "4111111111111111",
                "nombreTitular", "CLIENTE PRUEBA", "mesVencimiento", 12,
                "anioVencimiento", java.time.LocalDate.now().getYear() + 2));
        cuerpo.put("autorizacion", Map.of("versionPolitica", "2026.1", "aceptada", true));
        cuerpo.put("contrasenia", "Segura2026ok");
        mvc.perform(post("/api/clientes/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo))).andExpect(status().isCreated());
        return entrar(correo, "Segura2026ok");
    }

    private ResultActions con(MockHttpServletRequestBuilder peticion, String token, Object cuerpo) throws Exception {
        peticion.header("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(peticion);
    }

    private Map<String, Object> sitio(String nombre) {
        return Map.of("nombre", nombre, "plataforma", "UNIX", "idPaquete", 2, "idPlan", 2);
    }

    @Test
    void listaElCatalogoActivoConSusTarifas() throws Exception {
        String token = crearClienteYEntrar("7000000001", "sitio.uno@correo.co");
        con(get(RUTA + "/catalogo"), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.paquetes.length()").value(3))
                .andExpect(jsonPath("$.planes.length()").value(4))
                .andExpect(jsonPath("$.paquetes[?(@.nombre=='Chibcha-Oro')].tarifas.length()").value(4));
    }

    @Test
    void registraUnSitioYLoListaConSuValorDelPeriodo() throws Exception {
        String token = crearClienteYEntrar("7000000002", "sitio.dos@correo.co");
        con(post(RUTA), token, sitio("MiTienda")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("mitienda"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.paquete").value("Chibcha-Oro"))
                .andExpect(jsonPath("$.plan").value("Trimestral"))
                .andExpect(jsonPath("$.valorPeriodo.monto").value(139900.0))
                .andExpect(jsonPath("$.valorPeriodo.moneda").value("COP"));
        con(get(RUTA + "/mios"), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("mitienda"));
    }

    @Test
    void nombreRepetidoDelMismoClienteDa409PeroOtroClientePuedeUsarlo() throws Exception {
        String uno = crearClienteYEntrar("7000000003", "sitio.tres@correo.co");
        String otro = crearClienteYEntrar("7000000004", "sitio.cuatro@correo.co");
        con(post(RUTA), uno, sitio("repetido")).andExpect(status().isCreated());
        con(post(RUTA), uno, sitio("Repetido")).andExpect(status().isConflict());
        con(post(RUTA), otro, sitio("repetido")).andExpect(status().isCreated());
        con(get(RUTA + "/mios"), otro, null).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void ignoraUnIdClienteEnElCuerpo() throws Exception {
        String token = crearClienteYEntrar("7000000005", "sitio.cinco@correo.co");
        Map<String, Object> cuerpo = new LinkedHashMap<>(sitio("propio"));
        cuerpo.put("idCliente", 1);
        con(post(RUTA), token, cuerpo).andExpect(status().isCreated());
        con(get(RUTA + "/mios"), token, null).andExpect(jsonPath("$.length()").value(1));
        String laura = entrar("laura.gomez@correo.co", "Chibcha2026*");
        con(get(RUTA + "/mios"), laura, null).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("tiendalaura"));
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        String token = crearClienteYEntrar("7000000006", "sitio.seis@correo.co");
        con(post(RUTA), token, Map.of("nombre", "", "plataforma", "UNIX", "idPaquete", 2, "idPlan", 2))
                .andExpect(status().isBadRequest());
        con(post(RUTA), token, Map.of("nombre", "x", "plataforma", "MAC", "idPaquete", 2, "idPlan", 2))
                .andExpect(status().isBadRequest());
        con(post(RUTA), token, Map.of("nombre", "x", "plataforma", "UNIX", "idPaquete", 99, "idPlan", 2))
                .andExpect(status().isBadRequest());
        con(post(RUTA), token, Map.of("nombre", "x", "plataforma", "UNIX", "idPaquete", 2))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exigeSesionYUnEmpleadoRecibe403() throws Exception {
        mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        String empleado = entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
        con(get(RUTA + "/catalogo"), empleado, null).andExpect(status().isForbidden());
        con(post(RUTA), empleado, sitio("nuevo")).andExpect(status().isForbidden());
    }

    private int crearSitio(String token, String nombre) throws Exception {
        String cuerpo = con(post(RUTA), token, sitio(nombre)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    @Test
    void modificaPaquetePlanYPlataformaDeSuSitio() throws Exception {
        String token = crearClienteYEntrar("7000000007", "sitio.siete@correo.co");
        int id = crearSitio(token, "cambiante");
        con(put(RUTA + "/" + id), token, Map.of("plataforma", "windows", "idPaquete", 1, "idPlan", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plataforma").value("WINDOWS"))
                .andExpect(jsonPath("$.paquete").value("Chibcha-Plata"))
                .andExpect(jsonPath("$.plan").value("Mensual"));
        con(get(RUTA + "/mios"), token, null).andExpect(jsonPath("$[0].plataforma").value("WINDOWS"))
                .andExpect(jsonPath("$[0].plan").value("Mensual"));
    }

    @Test
    void unSitioAjenoDa404YNoSeModifica() throws Exception {
        String dueno = crearClienteYEntrar("7000000008", "sitio.ocho@correo.co");
        String intruso = crearClienteYEntrar("7000000009", "sitio.nueve@correo.co");
        int id = crearSitio(dueno, "privado");
        con(put(RUTA + "/" + id), intruso, Map.of("plataforma", "WINDOWS")).andExpect(status().isNotFound());
        con(put(RUTA + "/99999"), intruso, Map.of("plataforma", "WINDOWS")).andExpect(status().isNotFound());
        con(get(RUTA + "/mios"), dueno, null).andExpect(jsonPath("$[0].plataforma").value("UNIX"));
    }

    @Test
    void unSitioDadoDeBajaDa409() throws Exception {
        String token = crearClienteYEntrar("7000000010", "sitio.diez@correo.co");
        int id = crearSitio(token, "caido");
        transaccion.executeWithoutResult(e -> {
            SitioWeb sitio = repositorioSitio.buscarPorId(id).orElseThrow();
            sitio.darDeBaja();
            repositorioSitio.actualizar(sitio);
        });
        con(put(RUTA + "/" + id), token, Map.of("plataforma", "WINDOWS")).andExpect(status().isConflict());
    }

    @Test
    void rechazaCambiosInvalidosYPermisos() throws Exception {
        String token = crearClienteYEntrar("7000000011", "sitio.once@correo.co");
        int id = crearSitio(token, "validando");
        con(put(RUTA + "/" + id), token, Map.of()).andExpect(status().isBadRequest());
        con(put(RUTA + "/" + id), token, Map.of("plataforma", "MAC")).andExpect(status().isBadRequest());
        con(put(RUTA + "/" + id), token, Map.of("idPaquete", 99)).andExpect(status().isBadRequest());
        con(put(RUTA + "/" + id), token, Map.of("idPlan", 99)).andExpect(status().isBadRequest());
        mvc.perform(put(RUTA + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        String empleado = entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
        con(put(RUTA + "/" + id), empleado, Map.of("plataforma", "WINDOWS")).andExpect(status().isForbidden());
    }
}
