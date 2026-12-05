package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(RelojPrueba.class)
abstract class BaseApiSolicitudes {

    static final String RUTA = "/api/solicitudes-dominio";
    static final String CONTRASENIA = "Inicial2026ok";
    static final String CORREO_LAURA = "laura.gomez@correo.co";
    static final String CORREO_ADMIN = "andres.mora@chibchaweb.com";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    protected String laura() throws Exception {
        return entrar(CORREO_LAURA, "Chibcha2026*");
    }

    protected String administrador() throws Exception {
        return entrar(CORREO_ADMIN, "Chibcha2026*");
    }

    protected JsonNode leer(String token, String ruta) throws Exception {
        String cuerpo = mvc.perform(get(ruta).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo);
    }

    protected int idSitioLaura(String tokenLaura) throws Exception {
        return leer(tokenLaura, "/api/sitios-web/mios").get(0).get("id").asInt();
    }

    protected int idLaura(String tokenLaura) throws Exception {
        return leer(tokenLaura, "/api/clientes/mi-perfil").get("id").asInt();
    }

    protected int idRegistrador(String token, String nombre) throws Exception {
        for (JsonNode registrador : leer(token, "/api/registradores")) {
            if (registrador.get("nombre").asText().equals(nombre)) {
                return registrador.get("id").asInt();
            }
        }
        throw new IllegalStateException("No existe el registrador " + nombre);
    }

    protected int idRegistroAndino(String token) throws Exception {
        return idRegistrador(token, "Registro Andino S.A.S.");
    }

    protected Map<String, Object> contacto(String nombre) {
        Map<String, Object> contacto = new LinkedHashMap<>();
        contacto.put("nombre", nombre);
        contacto.put("organizacion", "Tienda SAS");
        contacto.put("correo", "titular@correo.co");
        contacto.put("telefono", "+57 300 123 4567");
        return contacto;
    }

    protected Map<String, Object> datos(int idSitio, int idRegistrador, String nombre, String extension) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipo", "REGISTRO");
        cuerpo.put("idSitioWeb", idSitio);
        cuerpo.put("nombre", nombre);
        cuerpo.put("extension", extension);
        cuerpo.put("idRegistrador", idRegistrador);
        cuerpo.put("periodoAnios", 2);
        cuerpo.put("titular", contacto("Laura Marcela Gomez Ruiz"));
        return cuerpo;
    }

    protected ResultActions registrar(String token, Map<String, Object> cuerpo) throws Exception {
        var peticion = post(RUTA).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    protected int registrarDeLaura(String nombre, String extension) throws Exception {
        String token = laura();
        String cuerpo = registrar(token, datos(idSitioLaura(token), idRegistroAndino(token), nombre, extension))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    protected int crearDistribuidor(String nit, String correo) throws Exception {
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

    protected int registrarClienteNuevo(String documento, String correo) throws Exception {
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

    protected void asociar(int idDistribuidor, int idCliente) throws Exception {
        mvc.perform(post("/api/distribuidores/" + idDistribuidor + "/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(Map.of("idCliente", idCliente))))
                .andExpect(status().isOk());
    }

    protected List<Integer> ids(JsonNode lista) {
        List<Integer> resultado = new ArrayList<>();
        lista.forEach(solicitud -> resultado.add(solicitud.get("id").asInt()));
        return resultado;
    }
}
