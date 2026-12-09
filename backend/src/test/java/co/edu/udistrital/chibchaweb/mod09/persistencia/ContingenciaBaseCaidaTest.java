package co.edu.udistrital.chibchaweb.mod09.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.persistencia.MapeadorCliente;
import co.edu.udistrital.chibchaweb.mod01.persistencia.MapeadorSitioWeb;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebascontingenciacaida;DB_CLOSE_DELAY=-1",
        "chibchaweb.contingencia.ruta=target/contingencia-pruebas/base-caida.log",
        "chibchaweb.contingencia.maximo-pendientes=3"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@Import(ContingenciaBaseCaidaTest.ClavesPrueba.class)
class ContingenciaBaseCaidaTest {

    private static final Path ARCHIVO = Path.of("target/contingencia-pruebas/base-caida.log");
    private static final String MAESTRA = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String CONTRASENIA = "Segura2026ok";
    private static final String NUMERO_TARJETA = "4111111111111111";

    @TestConfiguration
    static class ClavesPrueba {

        @Bean
        @Primary
        AlmacenClaves almacenClavesPrueba() {
            return new AlmacenClavesEntorno("P_", nombre -> "P_CIFRADO".equals(nombre) ? MAESTRA : null);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private GestorArchivoContingencia gestor;

    @Autowired
    private ServicioSincronizacion sincronizacion;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @Autowired
    private RepositorioSitioWeb repositorioSitioWeb;

    @Autowired
    private RepositorioClienteProxy proxyCliente;

    @Autowired
    private RepositorioCuentaUsuario repositorioCuenta;

    @Autowired
    private TransactionTemplate transaccion;

    @MockitoSpyBean
    private MapeadorCliente mapeadorCliente;

    @MockitoSpyBean
    private MapeadorSitioWeb mapeadorSitioWeb;

    @BeforeEach
    void limpiarArchivo() throws IOException {
        Files.deleteIfExists(ARCHIVO);
    }

    private void caerBaseDeClientes() {
        DataAccessResourceFailureException caida = new DataAccessResourceFailureException("base caida");
        doThrow(caida).when(mapeadorCliente).buscarPorDocumento(any(), any());
        doThrow(caida).when(mapeadorCliente).guardar(any());
        doThrow(caida).when(mapeadorCliente).buscarPorId(any());
    }

    private void caerEscrituraDeSitios() {
        DataAccessResourceFailureException caida = new DataAccessResourceFailureException("base caida");
        doThrow(caida).when(mapeadorSitioWeb).guardar(any());
        doThrow(caida).when(mapeadorSitioWeb).actualizar(any());
    }

    private Map<String, Object> datosRegistro(String documento, String correo) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Caida");
        cuerpo.put("apellidos", "Prueba");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Carrera 7 # 40-62", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", NUMERO_TARJETA,
                "nombreTitular", "CLIENTE CAIDA", "mesVencimiento", 12,
                "anioVencimiento", LocalDate.now().getYear() + 2));
        cuerpo.put("autorizacion", Map.of("versionPolitica", "2026.1", "aceptada", true));
        cuerpo.put("contrasenia", CONTRASENIA);
        return cuerpo;
    }

    private ResultActions registrar(Map<String, Object> cuerpo) throws Exception {
        return mvc.perform(post("/api/clientes/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo)));
    }

    private String entrar(String correo) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", CONTRASENIA))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private ResultActions con(MockHttpServletRequestBuilder peticion, String token, Object cuerpo) throws Exception {
        peticion.header("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(peticion);
    }

    private static Map<String, Object> sitio(String nombre) {
        return Map.of("nombre", nombre, "plataforma", "UNIX", "idPaquete", 2, "idPlan", 2);
    }

    private String archivo() throws IOException {
        return Files.readString(ARCHIVO);
    }

    @Test
    void registroDeClienteConLaBaseCaidaQuedaCifradoEnElArchivoYSeReintegraUnaSolaVez() throws Exception {
        caerBaseDeClientes();

        String respuesta = registrar(datosRegistro("8100000001", "caida.uno@correo.co"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_SINCRONIZACION"))
                .andExpect(jsonPath("$.idOperacion").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains(NUMERO_TARJETA));
        assertFalse(respuesta.contains(CONTRASENIA));

        assertTrue(Files.exists(ARCHIVO));
        String texto = archivo();
        assertFalse(texto.contains(NUMERO_TARJETA));
        assertFalse(texto.contains(CONTRASENIA));
        assertTrue(texto.contains("ENC("));
        assertFalse(texto.contains("8100000001"));
        assertFalse(texto.contains("caida.uno@correo.co"));

        List<RegistroContingencia> pendientes = gestor.leerPendientes();
        assertEquals(1, pendientes.size());
        RegistroContingencia registro = pendientes.get(0);
        assertEquals("Cliente", registro.getEntidad());
        assertEquals(TipoOperacion.CREAR, registro.getTipoOperacion());
        assertEquals(json.readTree(respuesta).get("idOperacion").asText(), registro.getIdOperacion());
        assertTrue(registro.getContenido().contains(NUMERO_TARJETA));

        assertEquals(0, sincronizacion.sincronizar());
        assertTrue(sincronizacion.hayPendientes());

        Mockito.reset(mapeadorCliente);

        assertEquals(1, sincronizacion.sincronizar());
        assertFalse(sincronizacion.hayPendientes());
        Optional<Cliente> creado = repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8100000001");
        assertTrue(creado.isPresent());
        transaccion.executeWithoutResult(estado -> {
            Cliente cliente = repositorioCliente.buscarPorId(creado.get().getId()).orElseThrow();
            assertEquals(1, cliente.getMediosPago().size());
            assertEquals("**** 1111", ((TarjetaCredito) cliente.getMediosPago().get(0)).obtenerNumeroEnmascarado());
            assertEquals(1, cliente.getAutorizaciones().size());
        });

        assertEquals(0, sincronizacion.sincronizar());
        assertEquals(Boolean.TRUE, transaccion.execute(estado -> proxyCliente.reintegrar(registro)));
        assertEquals(creado.get().getId(), repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8100000001")
                .orElseThrow().getId());
        assertEquals(1, gestor.leerPorEstado(EstadoRegistroContingencia.SINCRONIZADO).size());
    }

    @Test
    void sitiosCreadosConLaEscrituraCaidaSeReintegranEnOrdenYSinDuplicados() throws Exception {
        String respuesta = registrar(datosRegistro("8100000002", "caida.dos@correo.co"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer idCliente = json.readTree(respuesta).get("id").asInt();
        String token = entrar("caida.dos@correo.co");
        assertFalse(Files.exists(ARCHIVO));

        caerEscrituraDeSitios();
        String primera = con(post("/api/sitios-web"), token, sitio("primero")).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_SINCRONIZACION"))
                .andReturn().getResponse().getContentAsString();
        con(post("/api/sitios-web"), token, sitio("segundo")).andExpect(status().isAccepted());
        con(get("/api/sitios-web/mios"), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        List<RegistroContingencia> pendientes = gestor.leerPendientes();
        assertEquals(2, pendientes.size());
        assertEquals(json.readTree(primera).get("idOperacion").asText(), pendientes.get(0).getIdOperacion());
        assertTrue(pendientes.stream().allMatch(r -> r.getEntidad().equals("SitioWeb")));
        assertFalse(archivo().contains(NUMERO_TARJETA));

        Mockito.reset(mapeadorSitioWeb);

        assertEquals(2, sincronizacion.sincronizar());
        List<SitioWeb> sitios = repositorioSitioWeb.buscarPorCliente(idCliente);
        assertEquals(2, sitios.size());
        SitioWeb primero = sitios.stream().filter(s -> s.getNombre().equals("primero")).findFirst().orElseThrow();
        SitioWeb segundo = sitios.stream().filter(s -> s.getNombre().equals("segundo")).findFirst().orElseThrow();
        assertTrue(primero.getId() < segundo.getId());
        con(get("/api/sitios-web/mios"), token, null).andExpect(jsonPath("$.length()").value(2));

        assertEquals(0, sincronizacion.sincronizar());
        assertEquals(2, repositorioSitioWeb.buscarPorCliente(idCliente).size());
        for (RegistroContingencia registro : pendientes) {
            assertEquals(Boolean.TRUE, transaccion.execute(estado -> repositorioSitioWebProxy().reintegrar(registro)));
        }
        assertEquals(2, repositorioSitioWeb.buscarPorCliente(idCliente).size());
    }

    private RepositorioSitioWebProxy repositorioSitioWebProxy() {
        return (RepositorioSitioWebProxy) repositorioSitioWeb;
    }

    @Test
    void unRegistroQueChocaConOtroClienteQuedaEnConflictoSinDuplicar() throws Exception {
        caerBaseDeClientes();
        registrar(datosRegistro("8100000003", "caida.tres@correo.co")).andExpect(status().isAccepted());
        Mockito.reset(mapeadorCliente);
        registrar(datosRegistro("8100000003", "otra.persona@correo.co")).andExpect(status().isCreated());

        assertEquals(0, sincronizacion.sincronizar());
        assertFalse(sincronizacion.hayPendientes());
        assertEquals(1, gestor.leerPorEstado(EstadoRegistroContingencia.EN_CONFLICTO).size());
        assertEquals("otra.persona@correo.co", repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8100000003")
                .orElseThrow().getCorreo());
    }

    @Test
    void laLecturaConLaBaseCaidaDa503EnVezDeUnErrorInterno() throws Exception {
        registrar(datosRegistro("8100000004", "caida.cuatro@correo.co")).andExpect(status().isCreated());
        String token = entrar("caida.cuatro@correo.co");
        doThrow(new DataAccessResourceFailureException("base caida")).when(mapeadorSitioWeb).buscarPorCliente(any());

        con(get("/api/sitios-web/mios"), token, null).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        assertFalse(Files.exists(ARCHIVO));
    }

    @Test
    void elContenidoDelArchivoSeDescifraConLosMismosDatosDeTarjeta() throws Exception {
        caerBaseDeClientes();
        registrar(datosRegistro("8100000005", "caida.cinco@correo.co")).andExpect(status().isAccepted());
        JsonNode contenido = json.readTree(gestor.leerPendientes().get(0).getContenido());
        assertNotNull(contenido.get("tarjetas"));
        assertEquals(NUMERO_TARJETA, contenido.get("tarjetas").get(0).get("numero").asText());
        assertEquals("VISA", contenido.get("tarjetas").get(0).get("franquicia").asText());
    }

    private ObjectNode contenidoPendienteConCuenta(String documento, String correo) throws Exception {
        caerBaseDeClientes();
        registrar(datosRegistro(documento, correo)).andExpect(status().isAccepted());
        return (ObjectNode) json.readTree(gestor.leerPendientes().get(0).getContenido());
    }

    private Set<String> rolesDeCuenta(String correo) {
        return transaccion.execute(estado -> repositorioCuenta.buscarPorNombreUsuario(correo).orElseThrow()
                .getRoles().stream().map(Rol::getNombre).collect(Collectors.toSet()));
    }

    @Test
    void elRolDelArchivoDeContingenciaSeIgnoraYLaCuentaCreadaEsSoloCliente() throws Exception {
        ObjectNode contenido = contenidoPendienteConCuenta("8100000006", "caida.seis@correo.co");
        assertFalse(contenido.get("cuenta").has("rol"));
        contenido.put("numeroDocumento", "8100000007");
        contenido.put("correo", "falsificado@correo.co");
        ((ObjectNode) contenido.get("cuenta")).put("rol", "ADMINISTRADOR");
        gestor.escribir("Cliente", TipoOperacion.CREAR, contenido.toString());
        Mockito.reset(mapeadorCliente);

        assertEquals(2, sincronizacion.sincronizar());
        assertEquals(Set.of("CLIENTE"), rolesDeCuenta("falsificado@correo.co"));
        assertEquals(Set.of("CLIENTE"), rolesDeCuenta("caida.seis@correo.co"));
    }

    @Test
    void unRegistroSinCuentaQuedaEnConflictoSinCrearElClienteNiPerderLaCredencial() throws Exception {
        ObjectNode contenido = contenidoPendienteConCuenta("8100000008", "caida.ocho@correo.co");
        Mockito.reset(mapeadorCliente);
        contenido.put("numeroDocumento", "8100000009");
        contenido.put("correo", "sincuenta@correo.co");
        contenido.remove("cuenta");
        gestor.escribir("Cliente", TipoOperacion.CREAR, contenido.toString());

        assertEquals(1, sincronizacion.sincronizar());
        assertEquals(1, gestor.leerPorEstado(EstadoRegistroContingencia.EN_CONFLICTO).size());
        assertTrue(repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8100000009").isEmpty());
    }

    @Test
    void unClienteExistenteSinCuentaConElMismoCorreoQuedaEnConflicto() throws Exception {
        ObjectNode contenido = contenidoPendienteConCuenta("8100000010", "caida.diez@correo.co");
        Mockito.reset(mapeadorCliente);
        contenido.put("numeroDocumento", "8100000011");
        contenido.put("correo", "huerfano@correo.co");
        contenido.remove("cuenta");
        transaccion.executeWithoutResult(estado -> proxyCliente.guardar(clienteHuerfano()));
        gestor.escribir("Cliente", TipoOperacion.CREAR, contenido.toString());

        assertEquals(1, sincronizacion.sincronizar());
        assertEquals(1, gestor.leerPorEstado(EstadoRegistroContingencia.EN_CONFLICTO).size());
        assertTrue(repositorioCuenta.buscarPorNombreUsuario("huerfano@correo.co").isEmpty());
    }

    private static Cliente clienteHuerfano() {
        return new Cliente(TipoDocumento.CC, "8100000011", "Huerfano", "Prueba", "huerfano@correo.co", "+573001112233",
                new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa(NUMERO_TARJETA, "CLIENTE HUERFANO", 12, LocalDate.now().getYear() + 2),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
    }

    @Test
    void alLlegarAlTopeDelArchivoElProxyResponde503EnVezDe202() throws Exception {
        caerBaseDeClientes();
        for (int i = 1; i <= 3; i++) {
            registrar(datosRegistro("820000000" + i, "tope" + i + "@correo.co")).andExpect(status().isAccepted());
        }
        registrar(datosRegistro("8200000009", "tope9@correo.co")).andExpect(status().isServiceUnavailable());
        assertEquals(3, gestor.leerPendientes().size());
    }
}
