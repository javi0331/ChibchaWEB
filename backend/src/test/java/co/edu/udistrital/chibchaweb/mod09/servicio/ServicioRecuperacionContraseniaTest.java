package co.edu.udistrital.chibchaweb.mod09.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.dominio.TokenRecuperacion;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasrecuperacion;DB_CLOSE_DELAY=-1",
        "chibchaweb.argon2.iteraciones=1",
        "chibchaweb.argon2.memoria-kb=64"})
@ActiveProfiles("h2")
class ServicioRecuperacionContraseniaTest {

    private static final String CONTRASENIA = "Segura2026ok";
    private static final String NUEVA = "Renovada2027ok";
    private static final String MARCA_TOKEN = "#token=";
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(80000);

    @Autowired
    private ServicioAutenticacion servicio;

    @Autowired
    private ServicioControlAcceso controlAcceso;

    @Autowired
    private ServicioAutenticacionImpl servicioImpl;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RepositorioCuentaUsuario repositorio;

    @Autowired
    private PlatformTransactionManager gestor;
    private String crear() {
        int n = CONSECUTIVO.incrementAndGet();
        String correo = "recupera" + n + "@correo.co";
        controlAcceso.crearCuenta(n, TipoTitular.CONTRATANTE, correo, CONTRASENIA, "CLIENTE");
        return correo;
    }

    private static String valor(String enlace) {
        return enlace.substring(enlace.indexOf(MARCA_TOKEN) + MARCA_TOKEN.length());
    }

    private void envejecer(String correo) {
        jdbc.update("update token_recuperacion set fecha_expiracion = dateadd('MINUTE', -2, fecha_expiracion) "
                + "where id_cuenta = (select id from cuenta_usuario where nombre_usuario = ?)", correo);
    }

    private String solicitar(String correo) {
        envejecer(correo);
        return valor(servicio.solicitarRecuperacion(correo).orElseThrow());
    }

    private static String huella(String token) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
    }

    private String estado(String correo) {
        return jdbc.queryForObject("select estado from cuenta_usuario where nombre_usuario = ?", String.class, correo);
    }

    private Integer intentos(String correo) {
        return jdbc.queryForObject("select intentos_fallidos from cuenta_usuario where nombre_usuario = ?", Integer.class, correo);
    }

    private void bloquear(String correo) {
        for (int i = 0; i < 4; i++) {
            assertTrue(servicio.autenticar(correo, "equivocada").isEmpty());
        }
        assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, "equivocada"));
        assertEquals("BLOQUEADA", estado(correo));
    }

    private static void assertEnlaceInvalido(Runnable accion) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, accion::run);
        assertEquals(ExcepcionAutenticacion.ENLACE_INVALIDO, e.getMessage());
    }

    @Test
    void desbloqueaLaCuentaBloqueadaYPermiteEntrarConLaNuevaContrasenia() {
        String correo = crear();
        bloquear(correo);
        assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, CONTRASENIA));
        String token = solicitar(correo);
        servicio.restablecerContrasenia(token, NUEVA);
        assertEquals("ACTIVA", estado(correo));
        assertEquals(0, intentos(correo));
        assertNull(jdbc.queryForObject("select fecha_bloqueo from cuenta_usuario where nombre_usuario = ?", Object.class, correo));
        assertTrue(servicio.autenticar(correo, NUEVA).isPresent());
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isEmpty());
    }

    @Test
    void elEnlaceUsaLaBaseConfiguradaYUnTokenDeAltaEntropia() {
        String correo = crear();
        String enlace = servicio.solicitarRecuperacion(correo).orElseThrow();
        assertTrue(enlace.startsWith("http://localhost:3000/restablecer" + MARCA_TOKEN));
        assertEquals(43, valor(enlace).length());
        assertTrue(valor(enlace).matches("[A-Za-z0-9_-]+"));
        assertFalse(solicitar(correo).equals(solicitar(correo)));
    }

    @Test
    void soloSeGuardaElHashSha256DelTokenYVenceEn30Minutos() throws Exception {
        String correo = crear();
        String token = solicitar(correo);
        List<String> guardados = jdbc.queryForList(
                "select t.valor_hash from token_recuperacion t join cuenta_usuario c on c.id = t.id_cuenta "
                + "where c.nombre_usuario = ?", String.class, correo);
        assertEquals(List.of(huella(token)), guardados);
        FechaHora antes = FechaHora.ahora();
        String hash = huella(token);
        TokenRecuperacion guardado = new TransactionTemplate(gestor).execute(estado -> repositorio.buscarPorToken(hash)
                .orElseThrow().getTokens().get(0));
        assertTrue(guardado.estaVigente(antes.sumarMinutos(29)));
        assertFalse(guardado.estaVigente(antes.sumarMinutos(31)));
    }

    @Test
    void elTokenSoloSirveUnaVez() {
        String correo = crear();
        String token = solicitar(correo);
        servicio.restablecerContrasenia(token, NUEVA);
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(token, "Otra2028claveok"));
        assertTrue(servicio.autenticar(correo, NUEVA).isPresent());
        assertTrue(servicio.autenticar(correo, "Otra2028claveok").isEmpty());
    }

    @Test
    void unTokenInventadoOVacioFalla() {
        String correo = crear();
        solicitar(correo);
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia("inventado", NUEVA));
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia("", NUEVA));
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(null, NUEVA));
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isPresent());
    }

    @Test
    void unTokenVencidoFalla() throws Exception {
        String correo = crear();
        String token = solicitar(correo);
        jdbc.update("update token_recuperacion set fecha_expiracion = dateadd('MINUTE', -1, current_timestamp) "
                + "where valor_hash = ?", huella(token));
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(token, NUEVA));
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isPresent());
    }

    @Test
    void laPurgaBorraLosTokensUsadosOVencidosYConservaElVigente() throws Exception {
        String correo = crear();
        String usado = solicitar(correo);
        String vencido = solicitar(correo);
        String vigente = solicitar(correo);
        jdbc.update("update token_recuperacion set fecha_expiracion = dateadd('MINUTE', -1, current_timestamp) "
                + "where valor_hash = ?", huella(vencido));
        servicioImpl.purgarSesiones();
        assertEquals(1, jdbc.queryForObject("select count(*) from token_recuperacion t join cuenta_usuario c "
                + "on c.id = t.id_cuenta where c.nombre_usuario = ?", Integer.class, correo));
        assertEquals(0, jdbc.queryForObject("select count(*) from token_recuperacion where valor_hash = ?",
                Integer.class, huella(usado)));
        servicio.restablecerContrasenia(vigente, NUEVA);
        assertTrue(servicio.autenticar(correo, NUEVA).isPresent());
    }

    @Test
    void unTokenNuevoInvalidaElAnterior() {
        String correo = crear();
        String primero = solicitar(correo);
        String segundo = solicitar(correo);
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(primero, NUEVA));
        servicio.restablecerContrasenia(segundo, NUEVA);
        assertTrue(servicio.autenticar(correo, NUEVA).isPresent());
    }

    @Test
    void laContraseniaDebeCumplirLaPoliticaYNoConsumeElToken() {
        String correo = crear();
        String token = solicitar(correo);
        assertThrows(IllegalArgumentException.class, () -> servicio.restablecerContrasenia(token, "corta"));
        assertThrows(IllegalArgumentException.class, () -> servicio.restablecerContrasenia(token, "todominusculas123"));
        assertThrows(IllegalArgumentException.class, () -> servicio.restablecerContrasenia(token, null));
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isPresent());
        servicio.restablecerContrasenia(token, NUEVA);
        assertTrue(servicio.autenticar(correo, NUEVA).isPresent());
    }

    @Test
    void restablecerCierraTodasLasSesionesAbiertas() {
        String correo = crear();
        String uno = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        String dos = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        assertTrue(servicio.consultarSesion(uno).isPresent());
        servicio.restablecerContrasenia(solicitar(correo), NUEVA);
        assertTrue(servicio.consultarSesion(uno).isEmpty());
        assertTrue(servicio.consultarSesion(dos).isEmpty());
        String nueva = servicio.autenticar(correo, NUEVA).orElseThrow().getIdentificador();
        assertTrue(servicio.consultarSesion(nueva).isPresent());
    }

    @Test
    void sinCuentaOConCuentaInactivaNoHayEnlaceNiRestablecimiento() {
        String senuelo = valor(servicio.solicitarRecuperacion("fantasma@correo.co").orElseThrow());
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(senuelo, NUEVA));
        assertEquals(43, valor(servicio.solicitarRecuperacion("   ").orElseThrow()).length());
        assertEquals(43, valor(servicio.solicitarRecuperacion(null).orElseThrow()).length());
        String correo = crear();
        String token = solicitar(correo);
        jdbc.update("update cuenta_usuario set estado = 'INACTIVA' where nombre_usuario = ?", correo);
        String inactivo = valor(servicio.solicitarRecuperacion(correo).orElseThrow());
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(inactivo, NUEVA));
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(token, NUEVA));
        assertEquals("INACTIVA", estado(correo));
    }

    @Test
    void dentroDeLos60SegundosNoSeEmiteNiSeInvalidaUnTokenNuevo() {
        String correo = crear();
        String primero = valor(servicio.solicitarRecuperacion(correo).orElseThrow());
        String senuelo = valor(servicio.solicitarRecuperacion(correo).orElseThrow());
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(senuelo, NUEVA));
        assertEquals(1, jdbc.queryForObject("select count(*) from token_recuperacion t join cuenta_usuario c "
                + "on c.id = t.id_cuenta where c.nombre_usuario = ?", Integer.class, correo));
        servicio.restablecerContrasenia(primero, NUEVA);
        assertTrue(servicio.autenticar(correo, NUEVA).isPresent());
    }

    @Test
    void pasadaLaVentanaSeEmiteUnTokenNuevo() {
        String correo = crear();
        servicio.solicitarRecuperacion(correo).orElseThrow();
        envejecer(correo);
        assertTrue(servicio.solicitarRecuperacion(correo).isPresent());
    }

    @Test
    void lasCuentasDePanelNuncaRecibenEnlace() {
        int n = CONSECUTIVO.incrementAndGet();
        String correo = "panel" + n + "@correo.co";
        controlAcceso.crearCuenta(n, TipoTitular.EMPLEADO, correo, CONTRASENIA, "ADMINISTRADOR");
        String senuelo = valor(servicio.solicitarRecuperacion(correo).orElseThrow());
        assertEnlaceInvalido(() -> servicio.restablecerContrasenia(senuelo, NUEVA));
        assertEquals(0, jdbc.queryForObject("select count(*) from token_recuperacion t join cuenta_usuario c "
                + "on c.id = t.id_cuenta where c.nombre_usuario = ?", Integer.class, correo));
    }

    @Test
    void elCorreoSeResuelveSinImportarMayusculasNiEspacios() {
        String correo = crear();
        assertTrue(servicio.solicitarRecuperacion("  " + correo.toUpperCase() + " ").isPresent());
    }

    @Test
    void conDosPeticionesConcurrentesElTokenSoloSeUsaUnaVez() throws Exception {
        String correo = crear();
        String token = solicitar(correo);
        int hilos = 6;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Boolean>> futuros = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            final int numero = i;
            futuros.add(pool.submit(() -> {
                salida.await();
                try {
                    servicio.restablecerContrasenia(token, "Concurre" + numero + "ok2027");
                    return true;
                } catch (IllegalArgumentException e) {
                    return false;
                }
            }));
        }
        salida.countDown();
        int exitosos = 0;
        for (Future<Boolean> futuro : futuros) {
            if (futuro.get(60, TimeUnit.SECONDS)) {
                exitosos++;
            }
        }
        pool.shutdown();
        assertEquals(1, exitosos);
    }
}
