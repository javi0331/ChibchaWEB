package co.edu.udistrital.chibchaweb.mod09.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.configuracion.ConfiguracionContingencia;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GestorArchivoContingenciaTest {

    private static final String MAESTRA = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String PAN = "4111111111111111";
    private static final String CONTENIDO =
            "{\"id\":7,\"nombre\":\"Ana\",\"tarjeta\":{\"numero\":\"" + PAN + "\",\"cvv\":\"123\"},\"nota\":\"pago 5500-0000-0000-0004\"}";

    @TempDir
    Path carpeta;

    private final AlmacenClavesEntorno almacen = new AlmacenClavesEntorno("P_", n -> "P_CIFRADO".equals(n) ? MAESTRA : null);
    private Path ruta;

    @BeforeEach
    void preparar() {
        ruta = carpeta.resolve("sub").resolve("contingencia.log");
    }

    private GestorArchivoContingencia gestor(AlgoritmoCifrado algoritmo) {
        GestorArchivoContingencia gestor = new GestorArchivoContingencia(ruta.toString(), algoritmo, algoritmo.obtenerNombre(), almacen);
        gestor.registrarAlgoritmo(new CifradoAes256());
        gestor.registrarAlgoritmo(new CifradoChaCha20());
        gestor.registrarAlgoritmo(new CifradoTripleDes());
        gestor.registrarAlgoritmo(new CifradoTwofish());
        return gestor;
    }

    private String archivo() throws IOException {
        return Files.readString(ruta);
    }

    @Test
    void elArchivoNoContieneElNumeroNiElCvvEnClaroYSeRecuperaAlLeer() throws IOException {
        for (AlgoritmoCifrado algoritmo : List.of(new CifradoAes256(), new CifradoChaCha20(), new CifradoTripleDes(), new CifradoTwofish())) {
            Files.deleteIfExists(ruta);
            GestorArchivoContingencia gestor = gestor(algoritmo);
            RegistroContingencia escrito = gestor.escribir("Cliente", TipoOperacion.CREAR, CONTENIDO).orElseThrow();
            String texto = archivo();
            assertFalse(texto.contains(PAN));
            assertFalse(texto.contains("5500-0000-0000-0004"));
            assertFalse(texto.contains("\"cvv\":\"123\""));
            assertTrue(texto.contains("\"nombreAlgoritmo\":\"" + algoritmo.obtenerNombre() + "\""));
            assertFalse(texto.contains("Ana"));
            assertFalse(escrito.getContenido().contains(PAN));
            List<RegistroContingencia> leidos = gestor.leerPendientes();
            assertEquals(1, leidos.size());
            assertEquals(CONTENIDO, leidos.get(0).getContenido());
            assertEquals(escrito.getIdOperacion(), leidos.get(0).getIdOperacion());
            assertEquals(algoritmo.obtenerNombre(), leidos.get(0).getNombreAlgoritmo());
        }
    }

    @Test
    void contenidoQueNoEsJsonSeCifraCompleto() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        gestor.escribir("Pago", TipoOperacion.ACTUALIZAR, "tarjeta " + PAN + " vence 12/30");
        assertFalse(archivo().contains(PAN));
        assertEquals("tarjeta " + PAN + " vence 12/30", gestor.leerPendientes().get(0).getContenido());
    }

    @Test
    void unTextoQueImitaElMarcadorDeCifradoSobreviveElViaje() {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        String contenido = "{\"nota\":\"ENC(hola)\",\"precio\":1.5}";
        gestor.escribir("Cliente", TipoOperacion.CREAR, contenido);
        assertEquals(contenido, gestor.leerPendientes().get(0).getContenido());
    }

    @Test
    void mantieneElOrdenYMarcaEstados() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            ids.add(gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"n\":" + i + "}").orElseThrow().getIdOperacion());
        }
        assertEquals(ids, gestor.leerPendientes().stream().map(RegistroContingencia::getIdOperacion).toList());
        gestor.marcarSincronizado(ids.get(1));
        gestor.marcarEnConflicto(ids.get(3));
        gestor.marcarSincronizado(ids.get(1));
        assertEquals(List.of(ids.get(0), ids.get(2), ids.get(4)),
                gestor.leerPendientes().stream().map(RegistroContingencia::getIdOperacion).toList());
        assertEquals(1, gestor.leerPorEstado(EstadoRegistroContingencia.EN_CONFLICTO).size());
        assertThrows(IllegalArgumentException.class, () -> gestor.marcarSincronizado("no-existe"));
        assertEquals(1, gestor.depurarSincronizados());
        assertEquals(5, archivo().lines().count());
        assertEquals(List.of(ids.get(0), ids.get(2), ids.get(4)),
                gestor.leerPendientes().stream().map(RegistroContingencia::getIdOperacion).toList());
        assertEquals(1, gestor.leerPorEstado(EstadoRegistroContingencia.EN_CONFLICTO).size());
    }

    @Test
    void elEstadoPersisteAlReabrirElArchivo() {
        GestorArchivoContingencia primero = gestor(new CifradoAes256());
        String id = primero.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":1}").orElseThrow().getIdOperacion();
        primero.marcarSincronizado(id);
        assertTrue(gestor(new CifradoAes256()).leerPendientes().isEmpty());
    }

    @Test
    void cambiarDeAlgoritmoConservaLosRegistrosAnteriores() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        gestor.escribir("Cliente", TipoOperacion.CREAR, CONTENIDO);
        gestor.establecerAlgoritmo(new CifradoChaCha20(), "ChaCha20");
        gestor.escribir("Cliente", TipoOperacion.ACTUALIZAR, CONTENIDO);
        List<RegistroContingencia> leidos = gestor.leerPendientes();
        assertEquals(List.of("AES-256", "ChaCha20"), leidos.stream().map(RegistroContingencia::getNombreAlgoritmo).toList());
        assertTrue(leidos.stream().allMatch(r -> CONTENIDO.equals(r.getContenido())));
        assertFalse(archivo().contains(PAN));
    }

    @Test
    void sinClaveNoEscribeNadaYDevuelveVacio() {
        AlmacenClaves roto = id -> {
            throw new IllegalStateException("sin clave");
        };
        GestorArchivoContingencia gestor = new GestorArchivoContingencia(ruta.toString(), new CifradoAes256(), "AES-256", roto);
        assertTrue(gestor.escribir("Cliente", TipoOperacion.CREAR, CONTENIDO).isEmpty());
        assertFalse(Files.exists(ruta));
    }

    @Test
    void ignoraUnaLineaTruncadaAlFinalYSigueEscribiendo() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":1}");
        Files.writeString(ruta, "{\"op\":\"REGISTRO\",\"idOp", java.nio.file.StandardOpenOption.APPEND);
        gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":2}");
        assertEquals(2, gestor.leerPendientes().size());
    }

    @Test
    void escriturasConcurrentesNoSeIntercalan() throws Exception {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        int hilos = 8;
        int porHilo = 25;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        List<Future<?>> tareas = new ArrayList<>();
        for (int h = 0; h < hilos; h++) {
            int hilo = h;
            tareas.add(pool.submit(() -> {
                for (int i = 0; i < porHilo; i++) {
                    gestor.escribir("Cliente", TipoOperacion.CREAR,
                            "{\"hilo\":" + hilo + ",\"i\":" + i + ",\"relleno\":\"" + "z".repeat(500) + "\",\"tarjeta\":\"" + PAN + "\"}");
                }
            }));
        }
        for (Future<?> tarea : tareas) {
            tarea.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        String texto = archivo();
        assertEquals(hilos * porHilo, texto.lines().count());
        assertFalse(texto.contains(PAN));
        List<RegistroContingencia> leidos = gestor.leerPendientes();
        assertEquals(hilos * porHilo, leidos.size());
        assertEquals(hilos * porHilo, leidos.stream().map(RegistroContingencia::getIdOperacion).distinct().count());
        int[] ultimo = new int[hilos];
        java.util.Arrays.fill(ultimo, -1);
        for (RegistroContingencia r : leidos) {
            String c = r.getContenido();
            int hilo = Integer.parseInt(c.substring(c.indexOf("\"hilo\":") + 7, c.indexOf(",\"i\"")));
            int i = Integer.parseInt(c.substring(c.indexOf("\"i\":") + 4, c.indexOf(",\"relleno\"")));
            assertEquals(ultimo[hilo] + 1, i);
            ultimo[hilo] = i;
        }
    }

    @Test
    void laConfiguracionSeleccionaElAlgoritmoPorPropiedad() throws IOException {
        ConfiguracionContingencia configuracion = new ConfiguracionContingencia();
        for (String nombre : List.of("AES-256", "ChaCha20", "3DES", "Twofish", "twofish")) {
            Files.deleteIfExists(ruta);
            GestorArchivoContingencia gestor = configuracion.gestorArchivoContingencia(almacen, ruta.toString(), nombre, 1000);
            gestor.escribir("Cliente", TipoOperacion.CREAR, CONTENIDO);
            assertTrue(archivo().toLowerCase().contains("\"nombrealgoritmo\":\"" + nombre.toLowerCase() + "\""));
            assertEquals(CONTENIDO, gestor.leerPendientes().get(0).getContenido());
        }
        assertThrows(IllegalStateException.class, () -> configuracion.gestorArchivoContingencia(almacen, ruta.toString(), "Blowfish", 1000));
    }

    @Test
    void unaLineaInyectadaOModificadaSinEtiquetaValidaSeIgnora() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":1}");
        String valida = archivo().lines().findFirst().orElseThrow();
        String json = valida.substring(0, valida.indexOf('\t'));
        String etiqueta = valida.substring(valida.indexOf('\t') + 1);
        String inyectada = json.replaceFirst("\"idOperacion\":\"[^\"]+\"", "\"idOperacion\":\"inyectado\"");
        Files.writeString(ruta, inyectada + "\n", java.nio.file.StandardOpenOption.APPEND);
        Files.writeString(ruta, inyectada + "\tAAAA\n", java.nio.file.StandardOpenOption.APPEND);
        Files.writeString(ruta, inyectada + "\t" + etiqueta + "\n", java.nio.file.StandardOpenOption.APPEND);
        Files.writeString(ruta, "{\"op\":\"ESTADO\",\"secuencia\":99,\"idOperacion\":\"x\",\"estado\":\"SINCRONIZADO\"}\n",
                java.nio.file.StandardOpenOption.APPEND);
        List<RegistroContingencia> leidos = gestor(new CifradoAes256()).leerPendientes();
        assertEquals(1, leidos.size());
        assertEquals("{\"a\":1}", leidos.get(0).getContenido());
    }

    @Test
    void unEstadoInyectadoNoCambiaElEstadoDeUnRegistro() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        String id = gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":1}").orElseThrow().getIdOperacion();
        Files.writeString(ruta, "{\"op\":\"ESTADO\",\"secuencia\":50,\"idOperacion\":\"" + id
                + "\",\"estado\":\"SINCRONIZADO\"}\n", java.nio.file.StandardOpenOption.APPEND);
        assertEquals(1, gestor(new CifradoAes256()).leerPendientes().size());
    }

    @Test
    void unaLineaYaDepuradaNoSeReaplicaSiSeVuelveAInyectar() throws IOException {
        GestorArchivoContingencia gestor = gestor(new CifradoAes256());
        String id = gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":1}").orElseThrow().getIdOperacion();
        String lineaVieja = archivo().lines().findFirst().orElseThrow();
        gestor.marcarSincronizado(id);
        gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":2}");
        assertEquals(1, gestor.depurarSincronizados());
        Files.writeString(ruta, lineaVieja + "\n", java.nio.file.StandardOpenOption.APPEND);
        List<RegistroContingencia> leidos = gestor(new CifradoAes256()).leerPendientes();
        assertEquals(1, leidos.size());
        assertEquals("{\"a\":2}", leidos.get(0).getContenido());
        gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"a\":3}");
        assertEquals(2, gestor(new CifradoAes256()).leerPendientes().size());
    }

    @Test
    void alLlegarAlTopeNoEscribeYAlLiberarCupoVuelveAEscribir() {
        GestorArchivoContingencia gestor = new GestorArchivoContingencia(ruta.toString(), new CifradoAes256(), "AES-256", almacen, 3);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ids.add(gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"n\":" + i + "}").orElseThrow().getIdOperacion());
        }
        assertTrue(gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"n\":3}").isEmpty());
        assertEquals(3, gestor.leerPendientes().size());
        gestor.marcarSincronizado(ids.get(0));
        assertTrue(gestor.escribir("Cliente", TipoOperacion.CREAR, "{\"n\":4}").isPresent());
        assertThrows(IllegalArgumentException.class,
                () -> new GestorArchivoContingencia(ruta.toString(), new CifradoAes256(), "AES-256", almacen, 0));
    }

    @Test
    void siElAlgoritmoDejaUnDatoSensibleEnClaroNoEscribeNada() {
        AlgoritmoCifrado sinCifrar = new AlgoritmoCifrado() {
            @Override
            public String obtenerNombre() {
                return "AES-256";
            }

            @Override
            public String cifrar(String textoPlano, String clave) {
                return textoPlano;
            }

            @Override
            public String descifrar(String textoCifrado, String clave) {
                return textoCifrado;
            }
        };
        GestorArchivoContingencia gestor = new GestorArchivoContingencia(ruta.toString(), sinCifrar, "AES-256", almacen);
        assertTrue(gestor.escribir("Cliente", TipoOperacion.CREAR, CONTENIDO).isEmpty());
        assertTrue(gestor.escribir("Pago", TipoOperacion.CREAR, "{\"tarjeta\":{\"numero\":\"99887766\"}}").isEmpty());
        assertFalse(Files.exists(ruta));
    }

    @Test
    void elArchivoNuevoQuedaSoloParaElPropietarioEnWindows() throws IOException {
        gestor(new CifradoAes256()).escribir("Cliente", TipoOperacion.CREAR, "{\"a\":1}");
        java.nio.file.attribute.AclFileAttributeView vista =
                Files.getFileAttributeView(ruta, java.nio.file.attribute.AclFileAttributeView.class);
        org.junit.jupiter.api.Assumptions.assumeTrue(vista != null && !ruta.getFileSystem().supportedFileAttributeViews().contains("posix"));
        List<java.nio.file.attribute.AclEntry> acl = vista.getAcl();
        assertEquals(1, acl.size());
        assertEquals(Files.getOwner(ruta), acl.get(0).principal());
    }
}
