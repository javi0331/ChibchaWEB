package co.edu.udistrital.chibchaweb.mod09.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasbaseinaccesible;DB_CLOSE_DELAY=-1",
        "chibchaweb.contingencia.ruta=target/contingencia-pruebas/base-inaccesible.log"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@Import(ContingenciaBaseInaccesibleTest.BaseInaccesible.class)
class ContingenciaBaseInaccesibleTest {

    private static final Path ARCHIVO = Path.of("target/contingencia-pruebas/base-inaccesible.log");
    private static final String MAESTRA = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String NUMERO_TARJETA = "4111111111111111";
    private static final String DOCUMENTO = "8300000001";
    private static final String CORREO = "inaccesible.uno@correo.co";
    private static final long LIMITE_MILISEGUNDOS = 6000;

    static class BaseConmutable extends DelegatingDataSource {

        private final HikariDataSource inaccesible;
        private volatile boolean caida;

        BaseConmutable(DataSource real, HikariDataSource inaccesible) {
            super(real);
            this.inaccesible = inaccesible;
        }

        void caer() {
            caida = true;
        }

        void levantar() {
            caida = false;
        }

        @Override
        public Connection getConnection() throws SQLException {
            return caida ? inaccesible.getConnection() : super.getConnection();
        }

        @Override
        public Connection getConnection(String usuario, String clave) throws SQLException {
            return caida ? inaccesible.getConnection(usuario, clave) : super.getConnection(usuario, clave);
        }
    }

    static class ConmutadorDeBase implements BeanPostProcessor, PriorityOrdered {

        private final Environment entorno;

        ConmutadorDeBase(Environment entorno) {
            this.entorno = entorno;
        }

        @Override
        public Object postProcessAfterInitialization(Object bean, String nombre) throws BeansException {
            if (bean instanceof DataSource real && "dataSource".equals(nombre)) {
                return new BaseConmutable(real, BaseInaccesible.baseSinServidor(entorno));
            }
            return bean;
        }

        @Override
        public int getOrder() {
            return Ordered.HIGHEST_PRECEDENCE;
        }
    }

    @TestConfiguration
    static class BaseInaccesible {

        @Bean
        @Primary
        AlmacenClaves almacenClavesPrueba() {
            return new AlmacenClavesEntorno("P_", nombre -> "P_CIFRADO".equals(nombre) ? MAESTRA : null);
        }

        @Bean
        static ConmutadorDeBase conmutadorDeBase(Environment entorno) {
            return new ConmutadorDeBase(entorno);
        }

        static HikariDataSource baseSinServidor(Environment entorno) {
            Integer segundos = entorno.getRequiredProperty("chibchaweb.contingencia.timeout-segundos", Integer.class);
            HikariConfig configuracion = new HikariConfig();
            configuracion.setJdbcUrl("jdbc:postgresql://localhost:" + puertoCerrado() + "/ChibchaWEB?currentSchema=chibchaweb"
                    + "&connectTimeout=" + segundos + "&socketTimeout=" + segundos);
            configuracion.setUsername("sin_servidor");
            configuracion.setPassword("sin_servidor");
            configuracion.setConnectionTimeout(entorno.getRequiredProperty("spring.datasource.hikari.connection-timeout",
                    Long.class));
            configuracion.setInitializationFailTimeout(-1);
            return new HikariDataSource(configuracion);
        }

        private static int puertoCerrado() {
            try (ServerSocket socket = new ServerSocket(0)) {
                return socket.getLocalPort();
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo reservar un puerto para la prueba.", e);
            }
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private GestorArchivoContingencia gestor;

    @Autowired
    private ServicioSincronizacion sincronizacion;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @Autowired
    private RepositorioCuentaUsuario repositorioCuenta;

    @Autowired
    private ServicioControlAcceso controlAcceso;

    @Autowired
    private Environment entorno;

    private BaseConmutable base() {
        return (BaseConmutable) ((LazyConnectionDataSourceProxy) dataSource).getTargetDataSource();
    }

    @BeforeEach
    void limpiarArchivo() throws IOException {
        base().levantar();
        Files.deleteIfExists(ARCHIVO);
    }

    @AfterEach
    void levantarBase() {
        base().levantar();
    }

    private Map<String, Object> datosRegistro(String documento, String correo) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Inaccesible");
        cuerpo.put("apellidos", "Prueba");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Carrera 7 # 40-62", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", NUMERO_TARJETA,
                "nombreTitular", "CLIENTE INACCESIBLE", "mesVencimiento", 12,
                "anioVencimiento", LocalDate.now().getYear() + 2));
        cuerpo.put("autorizacion", Map.of("versionPolitica", "2026.1", "aceptada", true));
        cuerpo.put("contrasenia", "Segura2026ok");
        return cuerpo;
    }

    private ResultActions registrar() throws Exception {
        return registrar(DOCUMENTO, CORREO);
    }

    private ResultActions registrar(String documento, String correo) throws Exception {
        return mvc.perform(post("/api/clientes/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(datosRegistro(documento, correo))));
    }

    @Test
    void elTiempoDeEsperaDeLaConexionNoSuperaLaDeteccionDeCinco() {
        Long espera = entorno.getRequiredProperty("spring.datasource.hikari.connection-timeout", Long.class);
        assertTrue(espera <= 5000, "connection-timeout de Hikari: " + espera);
    }

    @Test
    void registroConLaBaseInaccesibleResponde202EnMenosDeSeisSegundosConLineaCifrada() throws Exception {
        base().caer();

        long inicio = System.nanoTime();
        String respuesta = registrar()
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_SINCRONIZACION"))
                .andExpect(jsonPath("$.idOperacion").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        long milisegundos = Duration.ofNanos(System.nanoTime() - inicio).toMillis();
        assertTrue(milisegundos < LIMITE_MILISEGUNDOS, "la respuesta tardo " + milisegundos + " ms");
        assertFalse(respuesta.contains(NUMERO_TARJETA));

        assertTrue(Files.exists(ARCHIVO));
        String texto = Files.readString(ARCHIVO);
        assertTrue(texto.contains("ENC("));
        assertFalse(texto.contains(NUMERO_TARJETA));
        assertFalse(texto.contains("Segura2026ok"));
        assertFalse(texto.contains(DOCUMENTO));
        assertFalse(texto.contains(CORREO));

        List<RegistroContingencia> pendientes = gestor.leerPendientes();
        assertEquals(1, pendientes.size());
        assertEquals("Cliente", pendientes.get(0).getEntidad());
        assertEquals(TipoOperacion.CREAR, pendientes.get(0).getTipoOperacion());
        assertTrue(pendientes.get(0).getContenido().contains(NUMERO_TARJETA));
    }

    @Test
    void alVolverLaBaseElClienteAparecePorSincronizacionUnaSolaVez() throws Exception {
        base().caer();
        registrar().andExpect(status().isAccepted());
        base().levantar();

        assertEquals(1, sincronizacion.sincronizar());
        assertEquals(0, sincronizacion.sincronizar());
        assertTrue(repositorioCliente.buscarPorDocumento(TipoDocumento.CC, DOCUMENTO).isPresent());
        assertFalse(sincronizacion.hayPendientes());
    }

    @Test
    void elArchivoCifradoLlevaLaCuentaSinContraseniaNiHashEnClaro() throws Exception {
        base().caer();
        registrar("8300000002", "cuenta.cifrada@correo.co").andExpect(status().isAccepted());

        String texto = Files.readString(ARCHIVO);
        assertTrue(texto.contains("ENC("));
        assertFalse(texto.contains("Segura2026ok"));
        assertFalse(texto.contains("argon2"));
        assertFalse(texto.contains("hashContrasenia"));
        String contenido = gestor.leerPendientes().get(0).getContenido();
        assertFalse(contenido.contains("Segura2026ok"));
        String hash = json.readTree(contenido).get("cuenta").get("hashContrasenia").asText();
        assertFalse(hash.isBlank());
        assertFalse(texto.contains(hash));
        assertTrue(contenido.contains("salContrasenia"));
    }

    @Test
    void trasSincronizarExistenClienteYCuentaYElClienteIniciaSesionConSuContraseniaOriginal() throws Exception {
        base().caer();
        registrar("8300000003", "sesion.tras.sync@correo.co").andExpect(status().isAccepted());
        base().levantar();

        assertEquals(1, sincronizacion.sincronizar());
        assertTrue(repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8300000003").isPresent());
        assertTrue(repositorioCuenta.buscarPorNombreUsuario("sesion.tras.sync@correo.co").isPresent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "sesion.tras.sync@correo.co",
                                "contrasenia", "Segura2026ok"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void sincronizarDosVecesNoDuplicaClienteNiCuenta() throws Exception {
        base().caer();
        registrar("8300000004", "doble.sync@correo.co").andExpect(status().isAccepted());
        base().levantar();

        assertEquals(1, sincronizacion.sincronizar());
        Integer idCliente = repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8300000004").orElseThrow().getId();
        Integer idCuenta = repositorioCuenta.buscarPorNombreUsuario("doble.sync@correo.co").orElseThrow().getId();
        assertEquals(0, sincronizacion.sincronizar());
        assertEquals(idCliente, repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8300000004").orElseThrow().getId());
        assertEquals(idCuenta, repositorioCuenta.buscarPorNombreUsuario("doble.sync@correo.co").orElseThrow().getId());
    }

    @Test
    void siLaCuentaFallaAlSincronizarNoQuedaElClienteYElRegistroPasaAConflicto() throws Exception {
        base().caer();
        registrar("8300000005", "correo.ocupado@correo.co").andExpect(status().isAccepted());
        base().levantar();
        controlAcceso.crearCuenta(990005, TipoTitular.EMPLEADO, "correo.ocupado@correo.co", "Otra2026claveok",
                "EMPLEADO");

        assertEquals(0, sincronizacion.sincronizar());
        assertFalse(repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "8300000005").isPresent());
        assertFalse(sincronizacion.hayPendientes());
    }
}
