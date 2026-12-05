package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoContratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoDominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.servicio.RestriccionBajaCliente;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasbajas;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorBajaTest {

    private static final String RUTA_SITIOS = "/api/sitios-web";
    private static final String RUTA_PERFIL = "/api/clientes/mi-perfil";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RepositorioSitioWeb repositorioSitio;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean(name = "restriccionBajaPorCobros")
    private RestriccionBajaCliente restriccionSimulada;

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
        cuerpo.put("nombres", "Baja");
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

    private int crearSitio(String token, String nombre) throws Exception {
        String cuerpo = con(post(RUTA_SITIOS), token,
                Map.of("nombre", nombre, "plataforma", "UNIX", "idPaquete", 2, "idPlan", 2))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    private void agregarDominio(int idSitio, String nombre, EstadoDominio estado) {
        transaccion.executeWithoutResult(e -> {
            SitioWeb sitio = repositorioSitio.buscarPorId(idSitio).orElseThrow();
            Dominio dominio = new Dominio(nombre, new Fecha(2026, 1, 1), new Fecha(2027, 1, 1));
            dominio.cambiarEstado(estado);
            sitio.agregarDominio(dominio);
            repositorioSitio.actualizar(sitio);
        });
    }

    private Cliente cliente(String documento) {
        return transaccion.execute(e -> repositorioCliente.buscarPorDocumento(TipoDocumento.CC, documento).orElseThrow());
    }

    @Test
    void daDeBajaUnSitioYAvisaCuandoEsElUltimo() throws Exception {
        String token = crearClienteYEntrar("8000000001", "baja.uno@correo.co");
        int primero = crearSitio(token, "primero");
        int segundo = crearSitio(token, "segundo");
        con(delete(RUTA_SITIOS + "/" + primero), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(primero))
                .andExpect(jsonPath("$.estado").value("DADO_DE_BAJA"))
                .andExpect(jsonPath("$.ultimoSitio").value(false));
        con(delete(RUTA_SITIOS + "/" + segundo), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.ultimoSitio").value(true));
    }

    @Test
    void elHistoricoDelSitioSeConserva() throws Exception {
        String token = crearClienteYEntrar("8000000002", "baja.dos@correo.co");
        int id = crearSitio(token, "historico");
        con(delete(RUTA_SITIOS + "/" + id), token, null).andExpect(status().isOk());
        con(get(RUTA_SITIOS + "/mios"), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("historico"))
                .andExpect(jsonPath("$[0].estado").value("DADO_DE_BAJA"));
        Integer filas = jdbc.queryForObject("select count(*) from sitio_web where id = ?", Integer.class, id);
        assertEquals(1, filas);
    }

    @Test
    void unSitioYaDadoDeBajaDa409() throws Exception {
        String token = crearClienteYEntrar("8000000003", "baja.tres@correo.co");
        int id = crearSitio(token, "repetida");
        con(delete(RUTA_SITIOS + "/" + id), token, null).andExpect(status().isOk());
        con(delete(RUTA_SITIOS + "/" + id), token, null).andExpect(status().isConflict());
    }

    @Test
    void unSitioAjenoOInexistenteDa404YNoSeToca() throws Exception {
        String dueno = crearClienteYEntrar("8000000004", "baja.cuatro@correo.co");
        String intruso = crearClienteYEntrar("8000000005", "baja.cinco@correo.co");
        int id = crearSitio(dueno, "privado");
        con(delete(RUTA_SITIOS + "/" + id), intruso, null).andExpect(status().isNotFound());
        con(delete(RUTA_SITIOS + "/99999"), intruso, null).andExpect(status().isNotFound());
        con(get(RUTA_SITIOS + "/mios"), dueno, null).andExpect(jsonPath("$[0].estado").value("ACTIVO"));
    }

    @Test
    void exigeSesionYUnEmpleadoRecibe403() throws Exception {
        mvc.perform(delete(RUTA_SITIOS + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(delete(RUTA_PERFIL)).andExpect(status().isUnauthorized());
        String empleado = entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
        con(delete(RUTA_SITIOS + "/1"), empleado, null).andExpect(status().isForbidden());
        con(delete(RUTA_PERFIL), empleado, null).andExpect(status().isForbidden());
    }

    @Test
    void daDeBajaAlClienteDestruyeSusMediosDePagoYCierraLaSesion() throws Exception {
        String token = crearClienteYEntrar("8000000006", "baja.seis@correo.co");
        int id = crearSitio(token, "unico");
        Cliente antes = cliente("8000000006");
        assertEquals(1, jdbc.queryForObject("select count(*) from medio_pago where id_titular = ?", Integer.class,
                antes.getId()));
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isConflict());
        con(delete(RUTA_SITIOS + "/" + id), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.ultimoSitio").value(true));
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isNoContent());
        con(get(RUTA_PERFIL), token, null).andExpect(status().isUnauthorized());
        Cliente despues = cliente("8000000006");
        assertEquals(EstadoContratante.INACTIVO, despues.getEstado());
        assertEquals(0, jdbc.queryForObject("select count(*) from medio_pago where id_titular = ?", Integer.class,
                antes.getId()));
        assertEquals(1, jdbc.queryForObject("select count(*) from sitio_web where id_titular = ?", Integer.class,
                antes.getId()));
        assertEquals(1, jdbc.queryForObject("select count(*) from cliente where id = ?", Integer.class, antes.getId()));
    }

    @Test
    void unClienteDadoDeBajaNoPuedeVolverAIniciarSesionYNoSeLeDiceElMotivo() throws Exception {
        String token = crearClienteYEntrar("8000000010", "baja.diez@correo.co");
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isNoContent());
        assertEquals("INACTIVA", jdbc.queryForObject("select estado from cuenta_usuario where nombre_usuario = ?",
                String.class, "baja.diez@correo.co"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "baja.diez@correo.co", "contrasenia", "Segura2026ok"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos."));
    }

    @Test
    void losDominiosActivosImpidenLaBajaDelCliente() throws Exception {
        String token = crearClienteYEntrar("8000000007", "baja.siete@correo.co");
        int id = crearSitio(token, "condominio");
        agregarDominio(id, "condominio.com.co", EstadoDominio.ACTIVO);
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No puedes darte de baja mientras tengas dominios activos."));
        con(delete(RUTA_SITIOS + "/" + id), token, null).andExpect(status().isOk());
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No puedes darte de baja mientras tengas dominios activos."));
        con(get(RUTA_PERFIL), token, null).andExpect(status().isOk());
        assertEquals(EstadoContratante.ACTIVO, cliente("8000000007").getEstado());
    }

    @Test
    void unDominioCanceladoNoImpideLaBajaDelCliente() throws Exception {
        String token = crearClienteYEntrar("8000000008", "baja.ocho@correo.co");
        int id = crearSitio(token, "cancelado");
        agregarDominio(id, "cancelado.com.co", EstadoDominio.CANCELADO);
        con(delete(RUTA_SITIOS + "/" + id), token, null).andExpect(status().isOk());
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isNoContent());
    }

    @Test
    void unaRestriccionSimuladaImpideLaBajaDelCliente() throws Exception {
        String token = crearClienteYEntrar("8000000009", "baja.nueve@correo.co");
        when(restriccionSimulada.obtenerImpedimento(anyInt())).thenReturn(Optional.of("Tienes tickets abiertos."));
        con(delete(RUTA_PERFIL), token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Tienes tickets abiertos."));
        assertEquals(EstadoContratante.ACTIVO, cliente("8000000009").getEstado());
        assertTrue(jdbc.queryForObject("select count(*) from medio_pago where id_titular = ?", Integer.class,
                cliente("8000000009").getId()) > 0);
        con(get(RUTA_PERFIL), token, null).andExpect(status().isOk());
    }
}
