package co.edu.udistrital.chibchaweb.mod09.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.Sesion;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasautenticacion;DB_CLOSE_DELAY=-1",
        "chibchaweb.argon2.iteraciones=1",
        "chibchaweb.argon2.memoria-kb=64"})
@ActiveProfiles("h2")
class ServicioAutenticacionImplTest {

    private static final String CONTRASENIA = "Segura2026ok";
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(70000);

    @Autowired
    private ServicioAutenticacionImpl servicio;

    @Autowired
    private ServicioControlAcceso controlAcceso;

    @Autowired
    private JdbcTemplate jdbc;

    private String crear(String rol) {
        int n = CONSECUTIVO.incrementAndGet();
        String correo = "prueba" + n + "@correo.co";
        TipoTitular tipo = rol.equals("CLIENTE") || rol.equals("DISTRIBUIDOR")
                ? TipoTitular.CONTRATANTE : TipoTitular.EMPLEADO;
        controlAcceso.crearCuenta(n, tipo, correo, CONTRASENIA, rol);
        return correo;
    }

    private static String huella(String token) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
    }

    private Integer intentos(String correo) {
        return jdbc.queryForObject("select intentos_fallidos from cuenta_usuario where nombre_usuario = ?", Integer.class, correo);
    }

    private String estado(String correo) {
        return jdbc.queryForObject("select estado from cuenta_usuario where nombre_usuario = ?", String.class, correo);
    }

    @Test
    void entraConCredencialesCorrectasYReiniciaLosIntentos() {
        String correo = crear("CLIENTE");
        assertTrue(servicio.autenticar(correo, "mala").isEmpty());
        assertTrue(servicio.autenticar(correo, "mala").isEmpty());
        assertEquals(2, intentos(correo));
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isPresent());
        assertEquals(0, intentos(correo));
    }

    @Test
    void elQuintoIntentoFallidoSeguidoBloqueaYSeguirSinEsperaNoEntra() {
        String correo = crear("CLIENTE");
        for (int i = 0; i < 4; i++) {
            assertTrue(servicio.autenticar(correo, "mala").isEmpty());
            assertEquals("ACTIVA", estado(correo));
        }
        assertEquals(ExcepcionAutenticacion.CUENTA_BLOQUEADA, assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, "mala")).getMessage());
        assertEquals("BLOQUEADA", estado(correo));
        assertEquals(5, intentos(correo));
        assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, CONTRASENIA));
        assertEquals(5, intentos(correo));
    }

    private Object fechaBloqueo(String correo) {
        return jdbc.queryForObject("select fecha_bloqueo from cuenta_usuario where nombre_usuario = ?", Object.class, correo);
    }

    private void retrocederBloqueo(String correo, int minutos) {
        jdbc.update("update cuenta_usuario set fecha_bloqueo = ? where nombre_usuario = ?",
                java.sql.Timestamp.from(java.time.Instant.now().minus(minutos, java.time.temporal.ChronoUnit.MINUTES)), correo);
    }

    private String bloquear() {
        String correo = crear("CLIENTE");
        for (int i = 0; i < 4; i++) {
            assertTrue(servicio.autenticar(correo, "mala").isEmpty());
        }
        assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, "mala"));
        return correo;
    }

    @Test
    void cincoFallosBloqueanYFijanLaFechaDeBloqueo() {
        String correo = bloquear();
        assertEquals("BLOQUEADA", estado(correo));
        assertNotNull(fechaBloqueo(correo));
    }

    @Test
    void duranteElBloqueoNiLaContraseniaCorrectaEntra() {
        String correo = bloquear();
        retrocederBloqueo(correo, 14);
        assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, CONTRASENIA));
        assertEquals("BLOQUEADA", estado(correo));
        assertEquals(5, intentos(correo));
    }

    @Test
    void pasadosQuinceMinutosEntraYQuedaActivaConIntentosEnCero() {
        String correo = bloquear();
        retrocederBloqueo(correo, 16);
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isPresent());
        assertEquals("ACTIVA", estado(correo));
        assertEquals(0, intentos(correo));
        assertNull(fechaBloqueo(correo));
    }

    @Test
    void pasadosQuinceMinutosUnaContraseniaMalaReiniciaElConteoEnUno() {
        String correo = bloquear();
        retrocederBloqueo(correo, 16);
        assertTrue(servicio.autenticar(correo, "mala").isEmpty());
        assertEquals("ACTIVA", estado(correo));
        assertEquals(1, intentos(correo));
        assertNull(fechaBloqueo(correo));
    }

    @Test
    void unaCuentaBloqueadaSinFechaSigueBloqueada() {
        String correo = bloquear();
        jdbc.update("update cuenta_usuario set fecha_bloqueo = null where nombre_usuario = ?", correo);
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isEmpty());
        assertEquals("BLOQUEADA", estado(correo));
        assertEquals(5, intentos(correo));
    }

    @Test
    void unAciertoEntreLosFallosReiniciaLaCuenta() {
        String correo = crear("CLIENTE");
        for (int i = 0; i < 4; i++) {
            servicio.autenticar(correo, "mala");
        }
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isPresent());
        for (int i = 0; i < 4; i++) {
            servicio.autenticar(correo, "mala");
        }
        assertEquals("ACTIVA", estado(correo));
    }

    @Test
    void ningunCasoDeFalloSeDistingueEnLaRespuesta() {
        String bloqueada = crear("CLIENTE");
        jdbc.update("update cuenta_usuario set estado = 'BLOQUEADA', intentos_fallidos = 5 where nombre_usuario = ?", bloqueada);
        String inactiva = crear("CLIENTE");
        jdbc.update("update cuenta_usuario set estado = 'INACTIVA' where nombre_usuario = ?", inactiva);
        String activa = crear("CLIENTE");
        List<Optional<Sesion>> resultados = List.of(
                servicio.autenticar("noexiste@correo.co", CONTRASENIA),
                servicio.autenticar(bloqueada, CONTRASENIA),
                servicio.autenticar(inactiva, CONTRASENIA),
                servicio.autenticar(activa, "equivocada"),
                servicio.autenticar(null, null),
                servicio.autenticar(activa, null));
        resultados.forEach(r -> assertTrue(r.isEmpty()));
        assertEquals("BLOQUEADA", estado(bloqueada));
        assertEquals("INACTIVA", estado(inactiva));
        assertEquals(5, intentos(bloqueada));
        assertEquals(0, intentos(inactiva));
    }

    @Test
    void laContraseniaSeCalculaTambienParaUnUsuarioInexistente() {
        assertTrue(servicio.autenticar("fantasma@correo.co", CONTRASENIA).isEmpty());
        assertEquals(0, jdbc.queryForObject("select count(*) from cuenta_usuario where nombre_usuario = 'fantasma@correo.co'", Integer.class));
    }

    @Test
    void elIdentificadorPersistidoEsElSha256DelTokenQueRecibeElCliente() throws Exception {
        String correo = crear("CLIENTE");
        Sesion sesion = servicio.autenticar(correo, CONTRASENIA).orElseThrow();
        String token = sesion.getIdentificador();
        List<String> guardados = jdbc.queryForList(
                "select s.identificador from sesion s join cuenta_usuario c on c.id = s.id_cuenta where c.nombre_usuario = ?",
                String.class, correo);
        assertEquals(List.of(huella(token)), guardados);
        assertNotEquals(token, guardados.get(0));
        assertEquals(0, jdbc.queryForObject("select count(*) from sesion where identificador = ?", Integer.class, token));
        assertTrue(servicio.consultarSesion(token).isPresent());
        assertTrue(servicio.consultarSesion(huella(token)).isEmpty());
    }

    @Test
    void cadaSesionTieneUnTokenDistinto() {
        String correo = crear("CLIENTE");
        String uno = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        String dos = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        assertNotEquals(uno, dos);
        assertTrue(uno.length() >= 40);
    }

    @ParameterizedTest
    @CsvSource({"EMPLEADO,15", "AGENTE_SOPORTE,15", "RESPONSABLE_FINANCIERO,15", "ADMINISTRADOR,15",
        "CLIENTE,30", "DISTRIBUIDOR,30"})
    void laSesionVenceSegunElEntornoDelRol(String rol, int minutos) {
        String correo = crear(rol);
        Sesion sesion = servicio.autenticar(correo, CONTRASENIA).orElseThrow();
        assertEquals(sesion.getInicio().sumarMinutos(minutos), sesion.getVencimiento());
    }

    @Test
    void verificaElPermisoPorRolYPorRolPadre() {
        String admin = crear("ADMINISTRADOR");
        String cliente = crear("CLIENTE");
        String agente = crear("AGENTE_SOPORTE");
        String tAdmin = servicio.autenticar(admin, CONTRASENIA).orElseThrow().getIdentificador();
        String tCliente = servicio.autenticar(cliente, CONTRASENIA).orElseThrow().getIdentificador();
        String tAgente = servicio.autenticar(agente, CONTRASENIA).orElseThrow().getIdentificador();
        assertTrue(servicio.verificarPermiso(tAdmin, "MOD09.GESTIONAR_ROLES"));
        assertTrue(servicio.verificarPermiso(tAdmin, "MOD05.ENVIAR_SOLICITUD"));
        assertFalse(servicio.verificarPermiso(tAdmin, "MOD04.COBRAR"));
        assertFalse(servicio.verificarPermiso(tAdmin, "MOD01.GESTIONAR_PERFIL_PROPIO"));
        assertTrue(servicio.verificarPermiso(tCliente, "MOD01.GESTIONAR_SITIOS"));
        assertTrue(servicio.verificarPermiso(tCliente, "MOD05.SOLICITAR_DOMINIO"));
        assertFalse(servicio.verificarPermiso(tCliente, "MOD05.ENVIAR_SOLICITUD"));
        assertFalse(servicio.verificarPermiso(tCliente, "CLIENTE"));
        assertTrue(servicio.verificarPermiso(tAgente, "MOD07.ATENDER"));
        assertTrue(servicio.verificarPermiso(tAgente, "MOD05.SOLICITAR_DOMINIO"));
        assertFalse(servicio.verificarPermiso(tAgente, "MOD09.GESTIONAR_ROLES"));
    }

    @Test
    void sinSesionVigenteNoHayPermisos() {
        String correo = crear("ADMINISTRADOR");
        String token = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        assertTrue(servicio.verificarPermiso(token, "MOD09.GESTIONAR_ROLES"));
        assertFalse(servicio.verificarPermiso("token-inventado", "MOD09.GESTIONAR_ROLES"));
        assertFalse(servicio.verificarPermiso(null, "MOD09.GESTIONAR_ROLES"));
        assertFalse(servicio.verificarPermiso(token, null));
        servicio.cerrarSesion(token);
        assertFalse(servicio.verificarPermiso(token, "MOD09.GESTIONAR_ROLES"));
    }

    @Test
    void cerrarDosVecesOConTokenDesconocidoNoFallaYNoAfectaOtrasSesiones() {
        String correo = crear("ADMINISTRADOR");
        String primero = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        String segundo = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        servicio.cerrarSesion(primero);
        servicio.cerrarSesion(primero);
        servicio.cerrarSesion("token-inventado");
        servicio.cerrarSesion(null);
        assertTrue(servicio.consultarSesion(primero).isEmpty());
        assertTrue(servicio.consultarSesion(segundo).isPresent());
    }

    @Test
    void unaSesionVencidaOUnaCuentaInactivaNoTienenPermisos() {
        String vencida = crear("ADMINISTRADOR");
        String tVencida = servicio.autenticar(vencida, CONTRASENIA).orElseThrow().getIdentificador();
        jdbc.update("update sesion set vencimiento = dateadd('MINUTE', -20, current_timestamp) "
                + "where id_cuenta = (select id from cuenta_usuario where nombre_usuario = ?)", vencida);
        assertFalse(servicio.verificarPermiso(tVencida, "MOD09.GESTIONAR_ROLES"));
        String inactiva = crear("ADMINISTRADOR");
        String tInactiva = servicio.autenticar(inactiva, CONTRASENIA).orElseThrow().getIdentificador();
        jdbc.update("update cuenta_usuario set estado = 'INACTIVA' where nombre_usuario = ?", inactiva);
        assertFalse(servicio.verificarPermiso(tInactiva, "MOD09.GESTIONAR_ROLES"));
    }

    @Test
    void desactivarLaCuentaDelTitularImpideEntrar() {
        int n = CONSECUTIVO.incrementAndGet();
        String correo = "baja" + n + "@correo.co";
        controlAcceso.crearCuenta(n, TipoTitular.CONTRATANTE, correo, CONTRASENIA, "CLIENTE");
        String token = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        controlAcceso.desactivarCuenta(n, TipoTitular.CONTRATANTE);
        assertEquals("INACTIVA", estado(correo));
        assertTrue(servicio.autenticar(correo, CONTRASENIA).isEmpty());
        assertTrue(servicio.consultarSesion(token).isEmpty());
    }

    @Test
    void laPurgaBorraLasSesionesCerradasYVencidasYConservaLasVigentes() {
        String correo = crear("ADMINISTRADOR");
        String cerrada = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        String vencida = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        String vigente = servicio.autenticar(correo, CONTRASENIA).orElseThrow().getIdentificador();
        servicio.cerrarSesion(cerrada);
        try {
            jdbc.update("update sesion set vencimiento = dateadd('MINUTE', -20, current_timestamp) where identificador = ?",
                    huella(vencida));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        Integer antes = jdbc.queryForObject("select count(*) from sesion", Integer.class);
        Integer borradas = servicio.purgarSesiones();
        Integer despues = jdbc.queryForObject("select count(*) from sesion", Integer.class);
        assertTrue(borradas >= 2);
        assertEquals(antes - borradas, despues);
        assertTrue(servicio.consultarSesion(vigente).isPresent());
        assertTrue(servicio.consultarSesion(cerrada).isEmpty());
        assertTrue(servicio.consultarSesion(vencida).isEmpty());
        assertEquals(0, jdbc.queryForObject("select count(*) from sesion s join cuenta_usuario c on c.id = s.id_cuenta "
                + "where c.nombre_usuario = ? and (s.cierre is not null or s.vencimiento < current_timestamp)",
                Integer.class, correo));
    }

    @Test
    void losFallosConcurrentesBloqueanExactamenteAlQuinto() throws Exception {
        String correo = crear("CLIENTE");
        int hilos = 12;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Boolean>> futuros = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            futuros.add(pool.submit(() -> {
                salida.await();
                try {
                    return servicio.autenticar(correo, "equivocada").isPresent();
                } catch (ExcepcionAutenticacion e) {
                    return false;
                }
            }));
        }
        salida.countDown();
        for (Future<Boolean> futuro : futuros) {
            assertFalse(futuro.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();
        assertEquals("BLOQUEADA", estado(correo));
        assertEquals(5, intentos(correo));
        assertThrows(ExcepcionAutenticacion.class, () -> servicio.autenticar(correo, CONTRASENIA));
    }

    @Test
    void cuatroFallosConcurrentesNoPierdenNingunConteo() throws Exception {
        String correo = crear("CLIENTE");
        int hilos = 4;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Boolean>> futuros = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            futuros.add(pool.submit(() -> {
                salida.await();
                return servicio.autenticar(correo, "equivocada").isPresent();
            }));
        }
        salida.countDown();
        for (Future<Boolean> futuro : futuros) {
            futuro.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertEquals(4, intentos(correo));
        assertEquals("ACTIVA", estado(correo));
    }

    @Test
    void elVencimientoNoRetrocedeConRelojDeLaPrueba() {
        String correo = crear("CLIENTE");
        Sesion sesion = servicio.autenticar(correo, CONTRASENIA).orElseThrow();
        assertTrue(FechaHora.ahora().esAnterior(sesion.getVencimiento()));
    }
}
