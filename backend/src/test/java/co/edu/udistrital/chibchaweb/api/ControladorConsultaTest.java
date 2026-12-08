package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioEnrutamiento;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasconsulta;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ControladorConsultaTest {

    private static final String RUTA = "/api/consultas";
    private static final String CONTRASENIA = "Inicial2026ok";
    private static final String CONTRASENIA_SEMILLA = "Chibcha2026*";
    private static final String NUMERO_TARJETA = "4111111111111111";
    private static final String CORREO_ANDINA = "camila.torres@andinaweb.co";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private ServicioCliente servicioCliente;

    @Autowired
    private ServicioDistribuidor servicioDistribuidor;

    @Autowired
    private ServicioEnrutamiento servicioEnrutamiento;

    @Autowired
    private RepositorioNivelSoporte repositorioNivel;

    private int idAndina;
    private int idCaribe;
    private int idClienteAndina;
    private int idClienteCaribe;
    private int idAgente;
    private int idEmpleado;

    @BeforeAll
    void prepararDatos() throws Exception {
        idAndina = distribuidorPorNit("900123456-7");
        idCaribe = distribuidorPorNit("901234567-1");
        int anio = LocalDate.now(ZoneOffset.UTC).getYear() + 2;
        for (int i = 1; i <= 25; i++) {
            String pais = i >= 24 ? "EC" : "CO";
            Cliente cliente = servicioCliente.crear(new Cliente(TipoDocumento.CC, String.format("88%08d", i),
                    "Paginacion", "Prueba " + i, "pag" + i + "@consulta.co", "+573001112233",
                    new Direccion("Calle 1 # 2-3", "Ciudad", "Region", "110111", pais),
                    new TarjetaVisa(NUMERO_TARJETA, "PAGINACION PRUEBA", 12, anio),
                    new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora())));
            if (i <= 3) {
                servicioDistribuidor.asociarCliente(idAndina, cliente.getId());
            }
            if (i == 1) {
                idClienteAndina = cliente.getId();
            }
            if (i == 4) {
                servicioDistribuidor.asociarCliente(idCaribe, cliente.getId());
                idClienteCaribe = cliente.getId();
            }
        }
        String admin = administrador();
        idEmpleado = crearEmpleado(admin, "/api/empleados", "6200000001", "emp.consulta@chibcha.co", null);
        idAgente = crearEmpleado(admin, "/api/empleados/agentes-soporte", "6200000002", "agente.consulta@chibcha.co",
                "DNS");
        NivelSoporte n1 = repositorioNivel.listarTodos().stream().filter(n -> n.getCodigo().equals("N1"))
                .findFirst().orElseThrow();
        servicioEnrutamiento.asignarNivelAgente(idAgente, n1.getId());
    }

    private int distribuidorPorNit(String nit) {
        CriterioBusquedaDistribuidor criterio = new CriterioBusquedaDistribuidor(1);
        criterio.setNit(nit);
        return servicioDistribuidor.buscar(criterio).get(0).getId();
    }

    private int crearEmpleado(String token, String ruta, String documento, String correo, String especialidad)
            throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Persona");
        cuerpo.put("apellidos", "Consulta");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("area", "Operaciones");
        cuerpo.put("fechaIngreso", "2026-03-01");
        cuerpo.put("contrasenia", CONTRASENIA);
        if (especialidad == null) {
            cuerpo.put("cargo", "Analista");
        } else {
            cuerpo.put("especialidad", especialidad);
        }
        String respuesta = mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token).content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("id").asInt();
    }

    private String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private String administrador() throws Exception {
        return entrar("andres.mora@chibchaweb.com", CONTRASENIA_SEMILLA);
    }

    private String empleado() throws Exception {
        return entrar("emp.consulta@chibcha.co", CONTRASENIA);
    }

    private String agente() throws Exception {
        return entrar("agente.consulta@chibcha.co", CONTRASENIA);
    }

    private String distribuidor() throws Exception {
        return entrar(CORREO_ANDINA, CONTRASENIA_SEMILLA);
    }

    private String cliente() throws Exception {
        return entrar("laura.gomez@correo.co", CONTRASENIA_SEMILLA);
    }

    private ResultActions consultar(String token, String ruta) throws Exception {
        var peticion = get(RUTA + ruta);
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    private JsonNode lista(String token, String ruta) throws Exception {
        var respuesta = consultar(token, ruta).andReturn().getResponse();
        assertEquals(200, respuesta.getStatus(), ruta + " -> " + respuesta.getContentAsString());
        return json.readTree(respuesta.getContentAsString());
    }

    @Test
    void exigeSesionYPermisosDeConsulta() throws Exception {
        consultar(null, "/clientes").andExpect(status().isUnauthorized());
        consultar(cliente(), "/clientes").andExpect(status().isForbidden());
        consultar(cliente(), "/empleados").andExpect(status().isForbidden());
        consultar(cliente(), "/distribuidores").andExpect(status().isForbidden());
        consultar(distribuidor(), "/empleados").andExpect(status().isForbidden());
        consultar(agente(), "/clientes").andExpect(status().isOk());
    }

    @Test
    void buscaClientesPorCorreoYPuedeLimitarseALosDirectos() throws Exception {
        JsonNode porCorreo = lista(empleado(), "/clientes?correo=PAG7@consulta");
        assertEquals(1, porCorreo.size());
        assertEquals("pag7@consulta.co", porCorreo.get(0).get("correo").asText());
        assertEquals(0, lista(empleado(), "/clientes?correo=no.existe@nada").size());
        JsonNode directos = lista(empleado(), "/clientes?nombre=Paginacion&soloDirectos=true");
        assertEquals(20, directos.size());
        directos.forEach(c -> assertTrue(c.get("idDistribuidor").isNull()));
        assertEquals(1, lista(empleado(), "/clientes?nombre=Paginacion&soloDirectos=true&pagina=2").size());
        assertEquals(4, lista(empleado(), "/clientes?nombre=Paginacion&soloDirectos=false&idDistribuidor="
                + idAndina).size() + 1);
        consultar(empleado(), "/clientes?correo=" + "x".repeat(255)).andExpect(status().isBadRequest());
    }

    @Test
    void entregaPaginasDeVeinteRegistrosIgnorandoElTamanioPedido() throws Exception {
        JsonNode primera = lista(empleado(), "/clientes?nombre=Paginacion");
        assertEquals(20, primera.size());
        JsonNode segunda = lista(empleado(), "/clientes?nombre=Paginacion&pagina=2");
        assertEquals(5, segunda.size());
        assertEquals(0, lista(empleado(), "/clientes?nombre=Paginacion&pagina=3").size());
        assertEquals(20, lista(empleado(), "/clientes?nombre=Paginacion&tamanio=3").size());
        assertNotEquals(primera.get(0).get("id").asInt(), segunda.get(0).get("id").asInt());
    }

    @Test
    void validaLosParametrosDeBusqueda() throws Exception {
        String empleado = empleado();
        consultar(empleado, "/clientes?pagina=0").andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?pagina=-3").andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?pagina=abc").andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?nombre=" + "x".repeat(81)).andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?documento=" + "1".repeat(21)).andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?codigoPais=COL").andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?codigoPais=C1").andExpect(status().isBadRequest());
        consultar(empleado, "/clientes?estado=OTRO").andExpect(status().isBadRequest());
        consultar(empleado, "/empleados?pagina=0").andExpect(status().isBadRequest());
        consultar(empleado, "/empleados?cargo=" + "x".repeat(61)).andExpect(status().isBadRequest());
        consultar(empleado, "/distribuidores?pagina=0").andExpect(status().isBadRequest());
        consultar(empleado, "/distribuidores?razonSocial=" + "x".repeat(121)).andExpect(status().isBadRequest());
    }

    @Test
    void filtraClientesPorDocumentoNombrePaisYEstado() throws Exception {
        String empleado = empleado();
        JsonNode porDocumento = lista(empleado, "/clientes?documento=8800000007");
        assertEquals(1, porDocumento.size());
        assertEquals("Prueba 7", porDocumento.get(0).get("apellidos").asText());
        assertEquals(1, lista(empleado, "/clientes?nombre=paginacion PRUEBA 7").size());
        assertEquals(2, lista(empleado, "/clientes?nombre=Paginacion&codigoPais=ec").size());
        assertEquals(25, lista(empleado, "/clientes?nombre=Paginacion&estado=ACTIVO&pagina=1").size()
                + lista(empleado, "/clientes?nombre=Paginacion&estado=ACTIVO&pagina=2").size());
        assertEquals(0, lista(empleado, "/clientes?nombre=Paginacion&estado=INACTIVO").size());
        assertEquals(3, lista(empleado, "/clientes?idDistribuidor=" + idAndina).size());
    }

    @Test
    void trataLosFiltrosComoDatosYNoComoConsulta() throws Exception {
        String empleado = empleado();
        assertEquals(0, lista(empleado, "/clientes?nombre=' OR '1'='1").size());
        assertEquals(0, lista(empleado, "/clientes?nombre=%").size());
        assertEquals(0, lista(empleado, "/clientes?nombre=_").size());
        assertEquals(0, lista(empleado, "/clientes?documento=' OR '1'='1").size());
    }

    @Test
    void elDistribuidorSoloVeSuCarteraAunqueMandeOtroFiltro() throws Exception {
        String token = distribuidor();
        JsonNode propia = lista(token, "/clientes");
        assertEquals(3, propia.size());
        propia.forEach(c -> assertEquals(idAndina, c.get("idDistribuidor").asInt()));
        JsonNode suplantada = lista(token, "/clientes?idDistribuidor=" + idCaribe);
        assertEquals(3, suplantada.size());
        suplantada.forEach(c -> assertEquals(idAndina, c.get("idDistribuidor").asInt()));
        assertEquals(1, lista(token, "/clientes?nombre=Prueba 2").size());
        assertEquals(0, lista(token, "/clientes?documento=8800000004").size());
    }

    @Test
    void elDistribuidorSoloVeElDetalleDeSuCarteraSinTarjetas() throws Exception {
        String token = distribuidor();
        String cuerpo = consultar(token, "/clientes/" + idClienteAndina).andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil.id").value(idClienteAndina))
                .andExpect(jsonPath("$.idDistribuidor").value(idAndina))
                .andExpect(jsonPath("$.perfil.tarjetas").isEmpty())
                .andReturn().getResponse().getContentAsString();
        assertFalse(cuerpo.contains(NUMERO_TARJETA));
        assertFalse(cuerpo.contains("**** 1111"));
        consultar(token, "/clientes/" + idClienteCaribe).andExpect(status().isNotFound());
    }

    @Test
    void elDistribuidorNoAccedeAOtrasConsultas() throws Exception {
        String token = distribuidor();
        consultar(token, "/empleados").andExpect(status().isForbidden());
        consultar(token, "/empleados/" + idEmpleado).andExpect(status().isForbidden());
        consultar(token, "/distribuidores").andExpect(status().isForbidden());
        consultar(token, "/distribuidores/" + idAndina).andExpect(status().isForbidden());
        consultar(token, "/clientes/" + idClienteAndina + "/pagos").andExpect(status().isForbidden());
        consultar(token, "/clientes/" + idClienteAndina + "/tickets").andExpect(status().isForbidden());
    }

    @Test
    void elDetalleDelClienteMuestraSitiosYTarjetasEnmascaradas() throws Exception {
        String cuerpo = consultar(empleado(), "/clientes/" + idClienteAndina).andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil.numeroDocumento").value("8800000001"))
                .andExpect(jsonPath("$.perfil.tarjetas[0].numero").value("**** 1111"))
                .andExpect(jsonPath("$.sitiosWeb").isArray())
                .andReturn().getResponse().getContentAsString();
        assertFalse(cuerpo.contains(NUMERO_TARJETA));
        String listado = consultar(empleado(), "/clientes?nombre=Paginacion").andReturn().getResponse()
                .getContentAsString();
        assertFalse(listado.contains(NUMERO_TARJETA));
        assertFalse(listado.contains("tarjeta"));
        JsonNode laura = lista(empleado(), "/clientes?documento=1052345678");
        int idLaura = laura.get(0).get("id").asInt();
        consultar(empleado(), "/clientes/" + idLaura).andExpect(status().isOk())
                .andExpect(jsonPath("$.sitiosWeb[0].sitio.nombre").value("tiendalaura"))
                .andExpect(jsonPath("$.sitiosWeb[0].dominios").isArray());
    }

    @Test
    void consultaPagosYTicketsDeUnClienteYRechazaLosInexistentes() throws Exception {
        String empleado = empleado();
        assertEquals(0, lista(empleado, "/clientes/" + idClienteAndina + "/pagos").size());
        assertEquals(0, lista(empleado, "/clientes/" + idClienteAndina + "/tickets").size());
        consultar(empleado, "/clientes/999999").andExpect(status().isNotFound());
        consultar(empleado, "/clientes/999999/pagos").andExpect(status().isNotFound());
        consultar(empleado, "/clientes/999999/tickets").andExpect(status().isNotFound());
    }

    @Test
    void consultaEmpleadosYElNivelDeUnAgente() throws Exception {
        String empleado = empleado();
        JsonNode encontrados = lista(empleado, "/empleados?nombre=CONSULTA");
        assertTrue(encontrados.size() >= 2);
        consultar(empleado, "/empleados/" + idEmpleado).andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("emp.consulta@chibcha.co"));
        consultar(empleado, "/empleados/" + idAgente).andExpect(status().isOk())
                .andExpect(jsonPath("$.especialidad").value("DNS"));
        consultar(empleado, "/empleados/" + idAgente + "/nivel").andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("N1"));
        consultar(empleado, "/empleados/" + idEmpleado + "/nivel").andExpect(status().isNotFound());
        assertEquals(0, lista(empleado, "/empleados/" + idAgente + "/tickets").size());
        consultar(empleado, "/empleados/999999").andExpect(status().isNotFound());
        consultar(empleado, "/empleados/999999/tickets").andExpect(status().isNotFound());
    }

    @Test
    void consultaDistribuidoresConSuCarteraYSusLiquidaciones() throws Exception {
        String empleado = empleado();
        JsonNode encontrados = lista(empleado, "/distribuidores?nit=900123456-7");
        assertEquals(1, encontrados.size());
        assertEquals(idAndina, encontrados.get(0).get("id").asInt());
        assertTrue(lista(empleado, "/distribuidores?razonSocial=hosting").size() >= 1);
        consultar(empleado, "/distribuidores/" + idAndina).andExpect(status().isOk())
                .andExpect(jsonPath("$.distribuidor.totalClientes").value(3))
                .andExpect(jsonPath("$.cartera.length()").value(3))
                .andExpect(jsonPath("$.cartera[0].sitiosWeb").isArray());
        assertEquals(0, lista(empleado, "/distribuidores/" + idAndina + "/liquidaciones").size());
        assertEquals(0, lista(empleado, "/distribuidores/" + idAndina + "/pagos").size());
        assertEquals(0, lista(empleado, "/distribuidores/" + idAndina + "/tickets").size());
        consultar(empleado, "/distribuidores/999999").andExpect(status().isNotFound());
        consultar(empleado, "/distribuidores/999999/liquidaciones").andExpect(status().isNotFound());
    }

    @Test
    void elAdministradorYElAgenteHeredanLasConsultasDelEmpleado() throws Exception {
        assertTrue(lista(agente(), "/empleados").size() >= 1);
        String admin = administrador();
        assertEquals(3, lista(admin, "/clientes?idDistribuidor=" + idAndina).size());
        assertTrue(lista(admin, "/empleados").size() >= 1);
        assertTrue(lista(admin, "/distribuidores").size() >= 2);
    }
}
