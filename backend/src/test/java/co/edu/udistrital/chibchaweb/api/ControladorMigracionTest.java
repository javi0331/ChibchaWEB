package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod08.dominio.Clasificacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.EstadoLote;
import co.edu.udistrital.chibchaweb.mod08.dominio.Inconsistencia;
import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.dominio.RepositorioLoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado.ArchivoLegadoInvalido;
import co.edu.udistrital.chibchaweb.mod08.servicio.ServicioMigracion;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasmigracionapi;DB_CLOSE_DELAY=-1",
        "chibchaweb.migracion.tamano-maximo-bytes=20000"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorMigracionTest extends BaseApiSolicitudes {

    private static final Path CARPETA = crearCarpeta();
    private static final Path ARCHIVO_PRUEBA = Path.of("..", "docs", "datos-prueba", "exportacion_legado_prueba.csv");
    private static final String RUTA = "/api/migracion/lotes";
    private static final List<String> TARJETAS = List.of("4111111111111111", "4111111111111112",
            "5555555555554444", "36227206271667");
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger();

    private static final List<Integer> DUDOSOS = List.of(13, 19, 22);
    private static final Map<Integer, String> NO_CONFIABLES = Map.ofEntries(
            Map.entry(12, "R-INT-01"), Map.entry(14, "R-INT-01"), Map.entry(16, "R-MED-01"),
            Map.entry(18, "R-INT-01"), Map.entry(21, "R-MED-01"), Map.entry(23, "R-MED-01"),
            Map.entry(24, "R-INT-01"), Map.entry(25, "R-INT-01"), Map.entry(26, "R-INT-01"),
            Map.entry(27, "R-INT-01"), Map.entry(28, "R-INT-01"), Map.entry(29, "R-MED-01"),
            Map.entry(30, "R-INT-01"), Map.entry(31, "R-INT-01"));
    private static final Map<Integer, String> REGLA_DUDOSOS = Map.of(13, "R-VIG-01", 19, "R-PLA-01", 22, "R-PLA-01");

    @Autowired
    private RepositorioLoteMigracion repositorio;

    @MockitoSpyBean
    private RepositorioLoteMigracion repositorioEspia;

    @Autowired
    private ServicioMigracion servicioMigracion;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager entityManager;

    private record Resumen(Clasificacion clasificacion, Boolean consolidado, List<String> reglas, List<Integer> idsInconsistencias) {
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("chibchaweb.migracion.carpeta-entrada", CARPETA::toString);
    }

    private static Path crearCarpeta() {
        try {
            return Files.createTempDirectory("migracion-pruebas");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Integer> lineas(int... limites) {
        List<Integer> lineas = new ArrayList<>();
        for (int i = 0; i < limites.length; i += 2) {
            for (int linea = limites[i]; linea <= limites[i + 1]; linea++) {
                lineas.add(linea);
            }
        }
        return lineas;
    }

    private static List<Integer> lineasConfiables() {
        List<Integer> lineas = new ArrayList<>(lineas(1, 11, 15, 15, 17, 17, 20, 20, 34, 43));
        return lineas;
    }

    private String copiarArchivoPrueba() throws IOException {
        String nombre = "lote-" + CONSECUTIVO.incrementAndGet() + ".csv";
        Files.copy(ARCHIVO_PRUEBA, CARPETA.resolve(nombre));
        return nombre;
    }

    private ResultActions enviar(String token, String ruta, Object cuerpo) throws Exception {
        var peticion = post(ruta).contentType(MediaType.APPLICATION_JSON);
        if (cuerpo != null) {
            peticion = peticion.content(json.writeValueAsString(cuerpo));
        }
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    private ResultActions consultar(String token, String ruta) throws Exception {
        var peticion = get(ruta);
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    private ResultActions cargarArchivo(String token, String nombre) throws Exception {
        return enviar(token, RUTA, Map.of("nombreArchivo", nombre));
    }

    private int cargarPrueba(String token) throws Exception {
        String respuesta = cargarArchivo(token, copiarArchivoPrueba()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("lote").get("id").asInt();
    }

    private JsonNode validar(String token, int idLote) throws Exception {
        String respuesta = enviar(token, RUTA + "/" + idLote + "/validacion", null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta);
    }

    private Map<Integer, Resumen> resumenes(int idLote) {
        return transaccion.execute(estado -> {
            LoteMigracion lote = repositorio.buscarPorId(idLote).orElseThrow();
            Map<Integer, Resumen> resultado = new TreeMap<>();
            for (RegistroLegado registro : lote.getRegistros()) {
                List<String> reglas = registro.getInconsistencias().stream()
                        .map(i -> i.getRegla().getCodigo()).sorted().toList();
                List<Integer> ids = registro.getInconsistencias().stream().map(Inconsistencia::getId).toList();
                resultado.put(registro.getNumeroLinea(),
                        new Resumen(registro.getClasificacion(), registro.getConsolidado(), reglas, ids));
            }
            return resultado;
        });
    }

    private void verificarClasificacionCompleta(Map<Integer, Resumen> resumenes) {
        assertEquals(41, resumenes.size());
        assertFalse(resumenes.containsKey(32));
        assertFalse(resumenes.containsKey(33));
        for (Map.Entry<Integer, Resumen> entrada : resumenes.entrySet()) {
            int linea = entrada.getKey();
            Resumen resumen = entrada.getValue();
            if (lineasConfiables().contains(linea)) {
                assertEquals(Clasificacion.CONFIABLE, resumen.clasificacion(), "linea " + linea);
                assertTrue(resumen.reglas().isEmpty(), "linea " + linea);
            } else if (DUDOSOS.contains(linea)) {
                assertEquals(Clasificacion.DUDOSO, resumen.clasificacion(), "linea " + linea);
                assertEquals(List.of(REGLA_DUDOSOS.get(linea)), resumen.reglas(), "linea " + linea);
            } else {
                assertEquals(Clasificacion.NO_CONFIABLE, resumen.clasificacion(), "linea " + linea);
                assertEquals(List.of(NO_CONFIABLES.get(linea)), resumen.reglas(), "linea " + linea);
            }
        }
    }

    private long contar(String jpql, Object... parametros) {
        return transaccion.execute(estado -> {
            var consulta = entityManager.createQuery(jpql, Long.class);
            for (int i = 0; i < parametros.length; i++) {
                consulta.setParameter(i + 1, parametros[i]);
            }
            return consulta.getSingleResult();
        });
    }

    private long clientesMigrados() {
        return contar("select count(c) from Cliente c where c.numeroDocumento like ?1", "10900000%");
    }

    private long sitiosNuevos() {
        return contar("select count(s) from SitioWeb s where s.nombre in ?1",
                List.of("anaartesanias", "brunoconsultores", "fincaeljardin", "laurablog"));
    }

    @Test
    void cargaValidaYClasificaCadaLineaDelArchivoDePrueba() throws Exception {
        String admin = administrador();
        String respuesta = cargarArchivo(admin, copiarArchivoPrueba()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.lote.estado").value("CARGADO"))
                .andExpect(jsonPath("$.lote.totalLeidos").value(41))
                .andExpect(jsonPath("$.totalRechazadas").value(2))
                .andExpect(jsonPath("$.lineasRechazadas[0].numeroLinea").value(32))
                .andExpect(jsonPath("$.lineasRechazadas[1].numeroLinea").value(33))
                .andReturn().getResponse().getContentAsString();
        int idLote = json.readTree(respuesta).get("lote").get("id").asInt();
        JsonNode validado = validar(admin, idLote);
        assertEquals("VALIDADO", validado.get("estado").asText());
        assertEquals(41, validado.get("totalLeidos").asInt());
        assertEquals(24, validado.get("totalConfiables").asInt());
        assertEquals(3, validado.get("totalDudosos").asInt());
        assertEquals(14, validado.get("totalNoConfiables").asInt());
        assertEquals(0, validado.get("totalConsolidados").asInt());
        verificarClasificacionCompleta(resumenes(idLote));

        JsonNode inconsistencias = leer(admin, RUTA + "/" + idLote + "/inconsistencias");
        assertEquals(17, inconsistencias.size());
        List<Integer> lineasListadas = new ArrayList<>();
        inconsistencias.forEach(registro -> {
            lineasListadas.add(registro.get("numeroLinea").asInt());
            assertTrue(registro.get("inconsistencias").size() >= 1);
        });
        List<Integer> esperadas = new ArrayList<>(DUDOSOS);
        esperadas.addAll(NO_CONFIABLES.keySet());
        esperadas.sort(Integer::compare);
        assertEquals(esperadas, lineasListadas);
        assertEquals(41, leer(admin, RUTA + "/" + idLote).get("totalLeidos").asInt());
    }

    @Test
    void validarDosVecesNoReclasificaNiDuplicaInconsistencias() throws Exception {
        String admin = administrador();
        int idLote = cargarPrueba(admin);
        validar(admin, idLote);
        Map<Integer, Resumen> primera = resumenes(idLote);
        validar(admin, idLote);
        assertEquals(primera, resumenes(idLote));
    }

    @Test
    void validacionInterrumpidaGuardaElAvanceYReanudaSinDuplicar() throws Exception {
        String admin = administrador();
        int idLote = cargarPrueba(admin);
        doAnswer(invocacion -> {
            @SuppressWarnings("unchecked")
            List<ReglaValidacion> reales = (List<ReglaValidacion>) invocacion.callRealMethod();
            List<ReglaValidacion> conFalla = new ArrayList<>(reales);
            conFalla.add(new ReglaQueFalla(25));
            return conFalla;
        }).doCallRealMethod().when(repositorioEspia).listarReglas();

        enviar(admin, RUTA + "/" + idLote + "/validacion", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("25")))
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("simulada"))));
        JsonNode parcial = leer(admin, RUTA + "/" + idLote);
        assertEquals("CARGADO", parcial.get("estado").asText());
        assertEquals(24, parcial.get("ultimoRegistroProcesado").asInt());
        Map<Integer, Resumen> antes = resumenes(idLote);
        for (Map.Entry<Integer, Resumen> entrada : antes.entrySet()) {
            boolean procesada = entrada.getKey() <= 24;
            assertEquals(procesada, entrada.getValue().clasificacion() != Clasificacion.SIN_VALIDAR, "linea " + entrada.getKey());
        }

        JsonNode reanudado = validar(admin, idLote);
        assertEquals("VALIDADO", reanudado.get("estado").asText());
        assertEquals(43, reanudado.get("ultimoRegistroProcesado").asInt());
        Map<Integer, Resumen> despues = resumenes(idLote);
        verificarClasificacionCompleta(despues);
        for (Map.Entry<Integer, Resumen> entrada : antes.entrySet()) {
            if (entrada.getKey() <= 24) {
                assertTrue(despues.get(entrada.getKey()).idsInconsistencias()
                        .containsAll(entrada.getValue().idsInconsistencias()), "linea " + entrada.getKey());
            }
        }
        despues.forEach((linea, resumen) -> assertEquals(resumen.reglas().stream().distinct().toList(), resumen.reglas()));
    }

    @Test
    void consolidarCreaLoConfiableUnaSolaVezYCuadraLasCifrasDeControl() throws Exception {
        String admin = administrador();
        int idLote = cargarPrueba(admin);
        enviar(admin, RUTA + "/" + idLote + "/consolidacion", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
        validar(admin, idLote);
        long clientesAntes = contar("select count(c) from Cliente c");
        long lauraAntes = contar("select count(c) from Cliente c where c.numeroDocumento = ?1", "1052345678");
        long tiendaLauraAntes = contar("select count(s) from SitioWeb s where s.nombre = ?1", "tiendalaura");
        assertEquals(0, clientesMigrados());

        String cuerpo = enviar(admin, RUTA + "/" + idLote + "/consolidacion", null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode lote = json.readTree(cuerpo);
        assertEquals("CONSOLIDADO", lote.get("estado").asText());
        assertEquals(41, lote.get("totalLeidos").asInt());
        assertEquals(24, lote.get("totalConsolidados").asInt());
        assertEquals(3, lote.get("totalDudosos").asInt());
        assertEquals(14, lote.get("totalNoConfiables").asInt());
        assertTrue(lote.get("cuadraControl").asBoolean());
        assertEquals(lote.get("totalLeidos").asInt(), lote.get("totalConsolidados").asInt()
                + lote.get("totalDudosos").asInt() + lote.get("totalNoConfiables").asInt());

        Map<Integer, Resumen> registros = resumenes(idLote);
        registros.forEach((linea, resumen) -> assertEquals(resumen.clasificacion() == Clasificacion.CONFIABLE,
                resumen.consolidado(), "linea " + linea));
        assertEquals(clientesAntes + 5, contar("select count(c) from Cliente c"));
        assertEquals(5, clientesMigrados());
        assertEquals(lauraAntes, contar("select count(c) from Cliente c where c.numeroDocumento = ?1", "1052345678"));
        assertEquals(tiendaLauraAntes, contar("select count(s) from SitioWeb s where s.nombre = ?1", "tiendalaura"));
        assertEquals(4, sitiosNuevos());
        assertEquals(0, contar("select count(s) from SitioWeb s where s.nombre in ?1",
                List.of("cariaviajes", "diegosoto", "sitiohuerfano")));
        assertEquals(0, contar("select count(c) from Cliente c where c.numeroDocumento in ?1",
                List.of("1090000006", "1090000007")));
        int medios = transaccion.execute(estado -> ((Cliente) entityManager
                .createQuery("select c from Cliente c where c.numeroDocumento = ?1").setParameter(1, "1090000002")
                .getSingleResult()).getMediosPago().size());
        assertEquals(2, medios);

        String repetida = enviar(admin, RUTA + "/" + idLote + "/consolidacion", null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(json.readTree(cuerpo), json.readTree(repetida));
        assertEquals(clientesAntes + 5, contar("select count(c) from Cliente c"));
        assertEquals(4, sitiosNuevos());

        int segundo = cargarPrueba(admin);
        validar(admin, segundo);
        JsonNode segundoLote = json.readTree(enviar(admin, RUTA + "/" + segundo + "/consolidacion", null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(24, segundoLote.get("totalConsolidados").asInt());
        assertTrue(segundoLote.get("cuadraControl").asBoolean());
        assertEquals(clientesAntes + 5, contar("select count(c) from Cliente c"));
        assertEquals(5, clientesMigrados());
        assertEquals(4, sitiosNuevos());
    }

    @Test
    void soloElAdministradorOperaLaMigracion() throws Exception {
        String admin = administrador();
        int idLote = cargarPrueba(admin);
        String nombre = copiarArchivoPrueba();
        for (String token : new String[] {null, "token-falso", laura(), entrar("sofia.rincon@chibchaweb.com", "Chibcha2026*")}) {
            boolean sinSesion = token == null || token.equals("token-falso");
            var esperado = sinSesion ? status().isUnauthorized() : status().isForbidden();
            cargarArchivo(token, nombre).andExpect(esperado);
            enviar(token, RUTA + "/" + idLote + "/validacion", null).andExpect(esperado);
            enviar(token, RUTA + "/" + idLote + "/consolidacion", null).andExpect(esperado);
            consultar(token, RUTA + "/" + idLote).andExpect(esperado);
            consultar(token, RUTA + "/" + idLote + "/inconsistencias").andExpect(esperado);
        }
        assertEquals("CARGADO", leer(admin, RUTA + "/" + idLote).get("estado").asText());
        assertEquals(List.of("ADMINISTRADOR"), jdbc.queryForList("select distinct r.nombre from rol r "
                + "join rol_permiso rp on rp.id_rol = r.id join permiso p on p.id = rp.id_permiso "
                + "where p.codigo like 'MOD08.%'", String.class));
        assertEquals(3, jdbc.queryForObject("select count(*) from rol_permiso rp join permiso p on p.id = rp.id_permiso "
                + "where p.codigo like 'MOD08.%'", Integer.class));
        assertEquals(0, jdbc.queryForObject("select count(*) from rol where id_rol_padre = "
                + "(select id from rol where nombre = 'ADMINISTRADOR')", Integer.class));
    }

    @Test
    void loteInexistenteDaNoEncontrado() throws Exception {
        String admin = administrador();
        enviar(admin, RUTA + "/999999/validacion", null).andExpect(status().isNotFound());
        enviar(admin, RUTA + "/999999/consolidacion", null).andExpect(status().isNotFound());
        consultar(admin, RUTA + "/999999").andExpect(status().isNotFound());
        consultar(admin, RUTA + "/999999/inconsistencias").andExpect(status().isNotFound());
    }

    @Test
    void rechazaNombresMaliciososYArchivosInvalidos() throws Exception {
        String admin = administrador();
        Files.writeString(CARPETA.getParent().resolve("fuera.csv"), "CLIENTE;X-1;nombres=Fuera\n", StandardCharsets.UTF_8);
        for (String nombre : List.of("../fuera.csv", "..\\fuera.csv", "/etc/passwd.csv", "C:\\windows\\x.csv",
                "sub/dir.csv", "%2e%2e/fuera.csv", ".oculto.csv", "datos.exe", "datos", "datos.csv.exe", "a\u0000.csv",
                " ", "x".repeat(120) + ".csv")) {
            cargarArchivo(admin, nombre).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje").exists())
                    .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.not(
                            org.hamcrest.Matchers.containsString(CARPETA.toString()))));
        }
        enviar(admin, RUTA, Map.of()).andExpect(status().isBadRequest());
        cargarArchivo(admin, "no-existe.csv").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(CARPETA.toString()))));
        assertThrows(ArchivoLegadoInvalido.class, () -> servicioMigracion.cargar("../fuera.csv"));
        assertThrows(ArchivoLegadoInvalido.class, () -> servicioMigracion.cargar("..\\fuera.csv"));
        assertThrows(ArchivoLegadoInvalido.class, () -> servicioMigracion.cargar(CARPETA.getParent().resolve("fuera.csv").toString()));
    }

    @Test
    void rechazaArchivosDemasiadoGrandesOSinRegistrosLegibles() throws Exception {
        String admin = administrador();
        Files.writeString(CARPETA.resolve("grande.csv"), "CLIENTE;G-1;nombres=" + "a".repeat(25000) + "\n",
                StandardCharsets.UTF_8);
        cargarArchivo(admin, "grande.csv").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("supera")));
        Files.write(CARPETA.resolve("binario.csv"), new byte[] {(byte) 0xFF, (byte) 0xFE, 'A', '\n', (byte) 0xC3, 0x28, '\n'});
        cargarArchivo(admin, "binario.csv").andExpect(status().isBadRequest());
        Files.writeString(CARPETA.resolve("vacio.csv"), "", StandardCharsets.UTF_8);
        cargarArchivo(admin, "vacio.csv").andExpect(status().isBadRequest());
    }

    @Test
    void laLineaQueNoEsUtf8SeRechazaSinTumbarElResto() throws Exception {
        String admin = administrador();
        byte[] bueno = "CLIENTE;U-1;nombres=Uno\n".getBytes(StandardCharsets.UTF_8);
        byte[] malo = new byte[] {'C', 'L', 'I', 'E', 'N', 'T', 'E', ';', 'U', '-', '2', ';', 'n', '=', (byte) 0xC3, 0x28, '\n'};
        byte[] contenido = new byte[bueno.length + malo.length];
        System.arraycopy(bueno, 0, contenido, 0, bueno.length);
        System.arraycopy(malo, 0, contenido, bueno.length, malo.length);
        Files.write(CARPETA.resolve("mixto.csv"), contenido);
        cargarArchivo(admin, "mixto.csv").andExpect(status().isCreated())
                .andExpect(jsonPath("$.lote.totalLeidos").value(1))
                .andExpect(jsonPath("$.totalRechazadas").value(1))
                .andExpect(jsonPath("$.lineasRechazadas[0].numeroLinea").value(2))
                .andExpect(jsonPath("$.lineasRechazadas[0].motivo").value(org.hamcrest.Matchers.containsString("UTF-8")));
    }

    @Test
    void laTarjetaNuncaApareceEnLasRespuestasNiEnLaBaseDeDatos() throws Exception {
        String admin = administrador();
        String cargado = cargarArchivo(admin, copiarArchivoPrueba()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int idLote = json.readTree(cargado).get("lote").get("id").asInt();
        String validado = enviar(admin, RUTA + "/" + idLote + "/validacion", null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String consulta = consultar(admin, RUTA + "/" + idLote).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String inconsistencias = consultar(admin, RUTA + "/" + idLote + "/inconsistencias").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (String cuerpo : List.of(cargado, validado, consulta, inconsistencias)) {
            for (String tarjeta : TARJETAS) {
                assertFalse(cuerpo.contains(tarjeta), "La respuesta expone la tarjeta " + tarjeta.substring(12));
            }
        }
        assertTrue(inconsistencias.contains("numero=****1111") || inconsistencias.contains("numero=****1112"));
        assertTrue(inconsistencias.contains("**** 1112"));

        List<String> contenidos = jdbc.queryForList("select contenido from registro_legado", String.class);
        assertFalse(contenidos.isEmpty());
        for (String contenido : contenidos) {
            for (String tarjeta : TARJETAS) {
                assertFalse(contenido.contains(tarjeta));
            }
        }
        long cifradas = contenidos.stream().filter(c -> c.contains("numero=AES-256-GCM:")).count();
        assertTrue(cifradas >= 13);
        assertEquals(EstadoLote.VALIDADO, transaccion.execute(estado -> repositorio.buscarPorId(idLote).orElseThrow().getEstado()));
    }

    private static final String CLIENTE_LAURA = "CLIENTE;CLI-%1$s;tipoDocumento=CC;numeroDocumento=1052345678;"
            + "nombres=%2$s;apellidos=%3$s;correo=%4$s;telefono=+573001234567;direccion=Calle 11 # 10-35;"
            + "ciudad=Sogamoso;region=Boyaca;codigoPostal=152210;pais=CO;versionPolitica=2026.1;"
            + "fechaAutorizacion=2026-09-01\n"
            + "MEDIO_PAGO;MED-%1$s;clienteLegado=CLI-%1$s;franquicia=VISA;numero=4111111111111111;mes=12;anio=2035\n";

    private int cargarTexto(String token, String contenido) throws Exception {
        String nombre = "lote-" + CONSECUTIVO.incrementAndGet() + ".csv";
        Files.writeString(CARPETA.resolve(nombre), contenido, StandardCharsets.UTF_8);
        String respuesta = cargarArchivo(token, nombre).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("lote").get("id").asInt();
    }

    @Test
    void unDocumentoExistenteDeOtraPersonaNoSeEnganchaYQuedaNoConfiable() throws Exception {
        String admin = administrador();
        int ajeno = cargarTexto(admin, CLIENTE_LAURA.formatted("1", "Otra", "Persona", "otra@correo.co"));
        validar(admin, ajeno);
        JsonNode inconsistencias = leer(admin, RUTA + "/" + ajeno + "/inconsistencias");
        assertEquals(2, inconsistencias.size());
        JsonNode cliente = inconsistencias.get(0);
        assertEquals("CLI-1", cliente.get("claveLegada").asText());
        assertEquals("NO_CONFIABLE", cliente.get("clasificacion").asText());
        assertEquals("R-INT-01", cliente.get("inconsistencias").get(0).get("regla").asText());
        assertTrue(cliente.get("inconsistencias").get(0).get("detalle").asText().contains("otra persona"));

        int mismoCorreo = cargarTexto(admin, CLIENTE_LAURA.formatted("2", "Otro", "Nombre", "LAURA.GOMEZ@correo.co"));
        validar(admin, mismoCorreo);
        assertEquals(0, leer(admin, RUTA + "/" + mismoCorreo + "/inconsistencias").size());
        int mismosNombres = cargarTexto(admin, CLIENTE_LAURA.formatted("3", "laura  marcela", "GOMEZ RUIZ", "distinto@correo.co"));
        validar(admin, mismosNombres);
        assertEquals(0, leer(admin, RUTA + "/" + mismosNombres + "/inconsistencias").size());
    }

    @Test
    void noSeCargaDosVecesUnArchivoCuyoLotePendienteNoSeHaValidado() throws Exception {
        String admin = administrador();
        String nombre = copiarArchivoPrueba();
        String respuesta = cargarArchivo(admin, nombre).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int primero = json.readTree(respuesta).get("lote").get("id").asInt();
        cargarArchivo(admin, nombre).andExpect(status().isConflict());
        validar(admin, primero);
        cargarArchivo(admin, nombre).andExpect(status().isCreated());
    }

    @Test
    void validarYConsolidarBloqueanElLote() throws Exception {
        String admin = administrador();
        int idLote = cargarTexto(admin, CLIENTE_LAURA.formatted("9", "Laura Marcela", "Gomez Ruiz", "laura.gomez@correo.co"));
        validar(admin, idLote);
        enviar(admin, RUTA + "/" + idLote + "/consolidacion", null).andExpect(status().isOk());
        org.mockito.Mockito.verify(repositorioEspia, org.mockito.Mockito.atLeast(2)).buscarPorIdParaActualizar(idLote);
    }

    private static final class ReglaQueFalla extends ReglaValidacion {

        private final int lineaQueFalla;

        ReglaQueFalla(int lineaQueFalla) {
            super("R-PRUEBA-01", "Regla de prueba que falla en una línea", Clasificacion.DUDOSO);
            this.lineaQueFalla = lineaQueFalla;
        }

        @Override
        public Optional<String> evaluar(RegistroLegado registro, LoteMigracion lote) {
            if (registro.getNumeroLinea() == lineaQueFalla) {
                throw new IllegalStateException("falla simulada con detalle interno");
            }
            return Optional.empty();
        }
    }
}
