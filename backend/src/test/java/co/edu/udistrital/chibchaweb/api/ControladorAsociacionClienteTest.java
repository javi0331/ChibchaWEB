package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasasociacion;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorAsociacionClienteTest {

    private static final String CONTRASENIA = "Inicial2026ok";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private String administrador() throws Exception {
        return entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
    }

    private int crearDistribuidor(String nit, String correo) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("nit", nit);
        cuerpo.put("razonSocial", "Distribuciones " + nit);
        cuerpo.put("nombreContacto", "Camila Torres");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+576011234567");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Calle 100 # 15-20", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("beneficiarioCheque", "Distribuciones SAS");
        cuerpo.put("contrasenia", CONTRASENIA);
        String respuesta = mvc.perform(post("/api/distribuidores").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("id").asInt();
    }

    private int registrarCliente(String documento, String correo) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Nuevo");
        cuerpo.put("apellidos", "Cliente");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Carrera 7 # 40-62", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", "4111111111111111", "nombreTitular", "NUEVO CLIENTE",
                "mesVencimiento", 12, "anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2));
        cuerpo.put("autorizacion", Map.of("versionPolitica", "2026.1", "aceptada", true));
        cuerpo.put("contrasenia", CONTRASENIA);
        String respuesta = mvc.perform(post("/api/clientes/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("id").asInt();
    }

    private ResultActions asociar(String token, int idDistribuidor, Object idCliente) throws Exception {
        var peticion = post("/api/distribuidores/" + idDistribuidor + "/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("idCliente", idCliente)));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    @Test
    void elEmpleadoAsociaUnClienteDirectoYLaCarteraLoRefleja() throws Exception {
        int distribuidor = crearDistribuidor("902000001", "uno@asoc.co");
        int cliente = registrarCliente("7000000001", "cliente.uno@asoc.co");
        asociar(administrador(), distribuidor, cliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(distribuidor))
                .andExpect(jsonPath("$.totalClientes").value(1))
                .andExpect(jsonPath("$.totalDominiosActivos").value(0))
                .andExpect(jsonPath("$.categoria").value("BASICO"))
                .andExpect(jsonPath("$.cartera.length()").value(1))
                .andExpect(jsonPath("$.cartera[0].id").value(cliente))
                .andExpect(jsonPath("$.cartera[0].numeroDocumento").value("7000000001"))
                .andExpect(jsonPath("$.cartera[0].dominiosActivos").value(0));
        mvc.perform(get("/api/distribuidores/" + distribuidor).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartera.length()").value(1))
                .andExpect(jsonPath("$.cartera[0].correo").value("cliente.uno@asoc.co"));
        asociar(administrador(), distribuidor, cliente).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClientes").value(1));
    }

    @Test
    void rechazaClienteYaAsociadoAOtroDistribuidor() throws Exception {
        int uno = crearDistribuidor("902000002", "dos@asoc.co");
        int otro = crearDistribuidor("902000003", "tres@asoc.co");
        int cliente = registrarCliente("7000000002", "cliente.dos@asoc.co");
        String admin = administrador();
        asociar(admin, uno, cliente).andExpect(status().isOk());
        asociar(admin, otro, cliente).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El cliente ya pertenece a la cartera de otro distribuidor."));
        asociar(admin, uno, cliente).andExpect(status().isOk()).andExpect(jsonPath("$.totalClientes").value(1));
    }

    @Test
    void rechazaDistribuidorOClienteInexistentesYDatosInvalidos() throws Exception {
        int distribuidor = crearDistribuidor("902000004", "cuatro@asoc.co");
        int cliente = registrarCliente("7000000003", "cliente.tres@asoc.co");
        String admin = administrador();
        asociar(admin, 99999, cliente).andExpect(status().isNotFound());
        asociar(admin, distribuidor, 99999).andExpect(status().isNotFound());
        mvc.perform(post("/api/distribuidores/" + distribuidor + "/clientes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + admin).content("{}"))
                .andExpect(status().isBadRequest());
        asociar(admin, distribuidor, -1).andExpect(status().isBadRequest());
    }

    @Test
    void rechazaClienteDadoDeBaja() throws Exception {
        int distribuidor = crearDistribuidor("902000005", "cinco@asoc.co");
        int cliente = registrarCliente("7000000004", "cliente.cuatro@asoc.co");
        String token = entrar("cliente.cuatro@asoc.co", CONTRASENIA);
        mvc.perform(delete("/api/clientes/mi-perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        asociar(administrador(), distribuidor, cliente).andExpect(status().isConflict());
    }

    @Test
    void soloElEmpleadoConPermisoAsocia() throws Exception {
        int distribuidor = crearDistribuidor("902000006", "seis@asoc.co");
        int cliente = registrarCliente("7000000005", "cliente.cinco@asoc.co");
        asociar(null, distribuidor, cliente).andExpect(status().isUnauthorized());
        asociar(entrar("cliente.cinco@asoc.co", CONTRASENIA), distribuidor, cliente)
                .andExpect(status().isForbidden());
        asociar(entrar("seis@asoc.co", CONTRASENIA), distribuidor, cliente).andExpect(status().isForbidden());
        asociar(administrador(), distribuidor, cliente).andExpect(status().isOk());
    }

    private ResultActions reclasificar(String token, int idDistribuidor) throws Exception {
        var peticion = post("/api/distribuidores/" + idDistribuidor + "/reclasificacion");
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    @Test
    void reclasificaConElUmbralConfiguradoYSoloConPermiso() throws Exception {
        int distribuidor = crearDistribuidor("902000007", "siete@asoc.co");
        int cliente = registrarCliente("7000000006", "cliente.seis@asoc.co");
        String admin = administrador();
        asociar(admin, distribuidor, cliente).andExpect(status().isOk());
        reclasificar(admin, distribuidor).andExpect(status().isOk())
                .andExpect(jsonPath("$.cambio").value(false))
                .andExpect(jsonPath("$.totalDominiosActivos").value(0))
                .andExpect(jsonPath("$.umbral").value(100))
                .andExpect(jsonPath("$.categoriaAnterior").value("BASICO"))
                .andExpect(jsonPath("$.categoriaNueva").value("BASICO"))
                .andExpect(jsonPath("$.fechaVigenciaCategoria").isNotEmpty())
                .andExpect(jsonPath("$.distribuidor.categoria").value("BASICO"))
                .andExpect(jsonPath("$.distribuidor.totalDominiosActivos").value(0));
        reclasificar(admin, 99999).andExpect(status().isNotFound());
        reclasificar(null, distribuidor).andExpect(status().isUnauthorized());
        reclasificar(entrar("cliente.seis@asoc.co", CONTRASENIA), distribuidor).andExpect(status().isForbidden());
        reclasificar(entrar("siete@asoc.co", CONTRASENIA), distribuidor).andExpect(status().isForbidden());
    }
}
