package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GestorArchivoContingencia {

    public static final int MAXIMO_PENDIENTES_POR_DEFECTO = 1000;

    private static final Logger REGISTRO = LoggerFactory.getLogger(GestorArchivoContingencia.class);
    private static final String PREFIJO_CIFRADO = "ENC(";
    private static final String SUFIJO_CIFRADO = ")";
    private static final String OP_REGISTRO = "REGISTRO";
    private static final String OP_ESTADO = "ESTADO";
    private static final String OP_MARCA = "MARCA";
    private static final char SEPARADOR_ETIQUETA = '\t';
    private static final String HMAC = "HmacSHA256";
    private static final int LARGO_MINIMO_VALOR_SENSIBLE = 6;
    private static final Pattern POSIBLE_TARJETA = Pattern.compile("\\d(?:[ -]?\\d){12,18}");
    private static final Set<String> CAMPOS_SENSIBLES = Set.of("pan", "numero", "cvv", "cvc", "codigoseguridad", "hashcontrasenia", "salcontrasenia");

    private static final class EstadoArchivo {
        final Map<String, RegistroContingencia> porId = new LinkedHashMap<>();
        final Map<String, Long> secuencias = new HashMap<>();
        long piso;
        long maxima;
        int descartadas;
    }

    private final String rutaArchivo;
    private final AlmacenClaves almacenClaves;
    private final int maximoPendientes;
    private final Map<String, AlgoritmoCifrado> algoritmosConocidos = new HashMap<>();
    private final ObjectMapper mapeador = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
    private AlgoritmoCifrado algoritmo;
    private String idClave;
    private EstadoArchivo copia;
    private long tamanoCopia = -1;
    private long modificadoCopia = -1;

    public GestorArchivoContingencia(String rutaArchivo, AlgoritmoCifrado algoritmo, String idClave,
                                     AlmacenClaves almacenClaves) {
        this(rutaArchivo, algoritmo, idClave, almacenClaves, MAXIMO_PENDIENTES_POR_DEFECTO);
    }

    public GestorArchivoContingencia(String rutaArchivo, AlgoritmoCifrado algoritmo, String idClave,
                                     AlmacenClaves almacenClaves, int maximoPendientes) {
        if (maximoPendientes < 1) {
            throw new IllegalArgumentException("El maximo de pendientes debe ser positivo.");
        }
        this.rutaArchivo = Objects.requireNonNull(rutaArchivo);
        this.almacenClaves = Objects.requireNonNull(almacenClaves);
        this.maximoPendientes = maximoPendientes;
        establecerAlgoritmo(algoritmo, idClave);
    }

    public synchronized void establecerAlgoritmo(AlgoritmoCifrado algoritmo, String idClave) {
        this.algoritmo = Objects.requireNonNull(algoritmo);
        this.idClave = Objects.requireNonNull(idClave);
        algoritmosConocidos.put(algoritmo.obtenerNombre(), algoritmo);
    }

    public synchronized void registrarAlgoritmo(AlgoritmoCifrado conocido) {
        algoritmosConocidos.put(conocido.obtenerNombre(), conocido);
    }

    public synchronized Optional<RegistroContingencia> escribir(String entidad, TipoOperacion tipoOperacion, String contenido) {
        if (entidad == null || entidad.isBlank() || tipoOperacion == null || contenido == null) {
            throw new IllegalArgumentException("Entidad, tipo de operacion y contenido son obligatorios.");
        }
        try {
            EstadoArchivo estado = estado();
            long ocupados = estado.porId.values().stream()
                    .filter(r -> r.getEstado() != EstadoRegistroContingencia.SINCRONIZADO).count();
            if (ocupados >= maximoPendientes) {
                REGISTRO.warn("El archivo de contingencia alcanzo el maximo de {} operaciones sin sincronizar.", maximoPendientes);
                return Optional.empty();
            }
            String clave = almacenClaves.obtenerClave(idClave);
            String protegido = PREFIJO_CIFRADO + algoritmo.cifrar(contenido, clave) + SUFIJO_CIFRADO;
            exigirSinSensiblesEnClaro(contenido, protegido);
            RegistroContingencia registro = new RegistroContingencia(UUID.randomUUID().toString(), FechaHora.ahora(),
                    entidad, tipoOperacion, protegido, algoritmo.obtenerNombre(), idClave);
            anexarFirmada(estado, aLinea(registro, estado.maxima + 1), claveIntegridad());
            return Optional.of(registro);
        } catch (IOException | RuntimeException e) {
            REGISTRO.warn("No se pudo escribir en el archivo de contingencia ({}).", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    public synchronized List<RegistroContingencia> leerPendientes() {
        return leerPorEstado(EstadoRegistroContingencia.PENDIENTE);
    }

    public synchronized List<RegistroContingencia> leerPorEstado(EstadoRegistroContingencia estado) {
        List<RegistroContingencia> resultado = new ArrayList<>();
        for (RegistroContingencia almacenado : estado().porId.values()) {
            if (almacenado.getEstado() != estado) {
                continue;
            }
            try {
                String claro = desprotegerContenido(almacenado);
                resultado.add(new RegistroContingencia(almacenado.getIdOperacion(), almacenado.getFechaHora(),
                        almacenado.getEntidad(), almacenado.getTipoOperacion(), claro, almacenado.getNombreAlgoritmo(),
                        almacenado.getIdClave(), almacenado.getEstado()));
            } catch (RuntimeException e) {
                REGISTRO.warn("No se pudo descifrar el registro {} de contingencia ({}).", almacenado.getIdOperacion(),
                        e.getClass().getSimpleName());
            }
        }
        return resultado;
    }

    public synchronized void marcarSincronizado(String idOperacion) {
        cambiarEstado(idOperacion, EstadoRegistroContingencia.SINCRONIZADO);
    }

    public synchronized void marcarEnConflicto(String idOperacion) {
        cambiarEstado(idOperacion, EstadoRegistroContingencia.EN_CONFLICTO);
    }

    public synchronized Integer depurarSincronizados() {
        EstadoArchivo estado = estado();
        int quitados = (int) estado.porId.values().stream()
                .filter(r -> r.getEstado() == EstadoRegistroContingencia.SINCRONIZADO).count();
        if (quitados == 0) {
            return 0;
        }
        byte[] claveMac = claveIntegridad();
        long piso = estado.maxima;
        ObjectNode marca = mapeador.createObjectNode();
        marca.put("op", OP_MARCA);
        marca.put("piso", piso);
        StringBuilder nuevo = new StringBuilder(firmada(marca, claveMac)).append('\n');
        long secuencia = piso;
        for (RegistroContingencia registro : estado.porId.values()) {
            if (registro.getEstado() != EstadoRegistroContingencia.SINCRONIZADO) {
                nuevo.append(firmada(aLinea(registro, ++secuencia), claveMac)).append('\n');
            }
        }
        try {
            Path ruta = Path.of(rutaArchivo);
            Path temporal = ruta.resolveSibling(ruta.getFileName() + ".tmp");
            Files.deleteIfExists(temporal);
            crearArchivoPrivado(temporal);
            Files.write(temporal, nuevo.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(temporal, ruta, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, ruta, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo depurar el archivo de contingencia.", e);
        } finally {
            copia = null;
        }
        return quitados;
    }

    private void cambiarEstado(String idOperacion, EstadoRegistroContingencia nuevoEstado) {
        EstadoArchivo estado = estado();
        RegistroContingencia registro = estado.porId.get(idOperacion);
        if (registro == null) {
            throw new IllegalArgumentException("No existe el registro de contingencia " + idOperacion + ".");
        }
        if (registro.getEstado() == nuevoEstado) {
            return;
        }
        ObjectNode linea = mapeador.createObjectNode();
        linea.put("op", OP_ESTADO);
        linea.put("secuencia", estado.maxima + 1);
        linea.put("idOperacion", idOperacion);
        linea.put("estado", nuevoEstado.name());
        try {
            anexarFirmada(estado, linea, claveIntegridad());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo actualizar el archivo de contingencia.", e);
        }
    }

    private ObjectNode aLinea(RegistroContingencia registro, long secuencia) {
        ObjectNode linea = mapeador.createObjectNode();
        linea.put("op", OP_REGISTRO);
        linea.put("secuencia", secuencia);
        linea.put("idOperacion", registro.getIdOperacion());
        linea.put("fechaHora", registro.getFechaHora().toString());
        linea.put("entidad", registro.getEntidad());
        linea.put("tipoOperacion", registro.getTipoOperacion().name());
        linea.put("contenido", registro.getContenido());
        linea.put("nombreAlgoritmo", registro.getNombreAlgoritmo());
        linea.put("idClave", registro.getIdClave());
        linea.put("estado", registro.getEstado().name());
        return linea;
    }

    private EstadoArchivo estado() {
        Path ruta = Path.of(rutaArchivo);
        if (!Files.exists(ruta)) {
            copia = null;
            return new EstadoArchivo();
        }
        try {
            long tamano = Files.size(ruta);
            long modificado = Files.getLastModifiedTime(ruta).toMillis();
            if (copia != null && tamano == tamanoCopia && modificado == modificadoCopia) {
                return copia;
            }
            byte[] claveMac;
            try {
                claveMac = claveIntegridad();
            } catch (RuntimeException e) {
                REGISTRO.warn("No se pudo obtener la clave de integridad del archivo de contingencia ({}).",
                        e.getClass().getSimpleName());
                return new EstadoArchivo();
            }
            EstadoArchivo leido = leerArchivo(ruta, claveMac);
            copia = leido;
            tamanoCopia = tamano;
            modificadoCopia = modificado;
            return leido;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de contingencia.", e);
        }
    }

    private EstadoArchivo leerArchivo(Path ruta, byte[] claveMac) throws IOException {
        String texto = new String(Files.readAllBytes(ruta), StandardCharsets.UTF_8);
        EstadoArchivo estado = new EstadoArchivo();
        for (String linea : texto.split("\n")) {
            if (linea.isBlank()) {
                continue;
            }
            JsonNode nodo = verificar(linea, claveMac);
            if (nodo == null || !aplicar(estado, nodo)) {
                estado.descartadas++;
            }
        }
        if (estado.descartadas > 0) {
            REGISTRO.warn("Se descartaron {} lineas del archivo de contingencia por ilegibles o sin etiqueta de integridad valida.",
                    estado.descartadas);
        }
        return estado;
    }

    private JsonNode verificar(String linea, byte[] claveMac) {
        int corte = linea.lastIndexOf(SEPARADOR_ETIQUETA);
        if (corte < 0) {
            return null;
        }
        String json = linea.substring(0, corte);
        byte[] recibida = linea.substring(corte + 1).trim().getBytes(StandardCharsets.UTF_8);
        byte[] esperada = etiqueta(json, claveMac).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(recibida, esperada)) {
            return null;
        }
        try {
            return mapeador.readTree(json);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private boolean aplicar(EstadoArchivo estado, JsonNode nodo) {
        try {
            String operacion = nodo.path("op").asText();
            if (OP_MARCA.equals(operacion)) {
                long piso = numero(nodo, "piso");
                estado.piso = Math.max(estado.piso, piso);
                estado.maxima = Math.max(estado.maxima, piso);
                return true;
            }
            long secuencia = numero(nodo, "secuencia");
            if (secuencia <= estado.piso) {
                return false;
            }
            if (OP_REGISTRO.equals(operacion)) {
                RegistroContingencia registro = desdeLinea(nodo);
                if (estado.porId.putIfAbsent(registro.getIdOperacion(), registro) != null) {
                    return false;
                }
                estado.secuencias.put(registro.getIdOperacion(), secuencia);
            } else if (OP_ESTADO.equals(operacion)) {
                String id = texto(nodo, "idOperacion");
                RegistroContingencia registro = estado.porId.get(id);
                if (registro == null || secuencia <= estado.secuencias.get(id)) {
                    return false;
                }
                aplicarEstado(registro, EstadoRegistroContingencia.valueOf(texto(nodo, "estado")));
                estado.secuencias.put(id, secuencia);
            } else {
                return false;
            }
            estado.maxima = Math.max(estado.maxima, secuencia);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static long numero(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        if (valor == null || !valor.canConvertToLong()) {
            throw new IllegalArgumentException("Falta el campo " + campo + ".");
        }
        return valor.asLong();
    }

    private static void aplicarEstado(RegistroContingencia registro, EstadoRegistroContingencia estado) {
        if (estado == EstadoRegistroContingencia.SINCRONIZADO) {
            registro.marcarSincronizado();
        } else if (estado == EstadoRegistroContingencia.EN_CONFLICTO) {
            registro.marcarEnConflicto();
        }
    }

    private static RegistroContingencia desdeLinea(JsonNode nodo) {
        OffsetDateTime momento = OffsetDateTime.parse(nodo.path("fechaHora").asText());
        FechaHora fechaHora = new FechaHora(new Fecha(momento.getYear(), momento.getMonthValue(), momento.getDayOfMonth()),
                momento.getHour(), momento.getMinute(), momento.getSecond());
        return new RegistroContingencia(
                texto(nodo, "idOperacion"),
                fechaHora,
                texto(nodo, "entidad"),
                TipoOperacion.valueOf(texto(nodo, "tipoOperacion")),
                texto(nodo, "contenido"),
                texto(nodo, "nombreAlgoritmo"),
                texto(nodo, "idClave"),
                EstadoRegistroContingencia.valueOf(texto(nodo, "estado")));
    }

    private static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        if (valor == null || !valor.isTextual()) {
            throw new IllegalArgumentException("Falta el campo " + campo + ".");
        }
        return valor.asText();
    }

    private byte[] claveIntegridad() {
        return Base64.getDecoder().decode(almacenClaves.obtenerClave(AlmacenClaves.ID_CLAVE_INTEGRIDAD));
    }

    private static String etiqueta(String json, byte[] claveMac) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(claveMac, HMAC));
            return Base64.getEncoder().encodeToString(mac.doFinal(json.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 no esta disponible.", e);
        }
    }

    private static String firmada(ObjectNode nodo, byte[] claveMac) {
        String json = nodo.toString();
        return json + SEPARADOR_ETIQUETA + etiqueta(json, claveMac);
    }

    private void anexarFirmada(EstadoArchivo estado, ObjectNode nodo, byte[] claveMac) throws IOException {
        anexar(firmada(nodo, claveMac));
        aplicar(estado, nodo);
        Path ruta = Path.of(rutaArchivo);
        copia = estado;
        tamanoCopia = Files.size(ruta);
        modificadoCopia = Files.getLastModifiedTime(ruta).toMillis();
    }

    private void anexar(String linea) throws IOException {
        Path ruta = Path.of(rutaArchivo);
        Path carpeta = ruta.toAbsolutePath().getParent();
        if (carpeta != null) {
            Files.createDirectories(carpeta);
        }
        if (!Files.exists(ruta)) {
            crearArchivoPrivado(ruta);
        }
        String prefijo = terminaEnSaltoDeLinea(ruta) ? "" : "\n";
        ByteBuffer datos = ByteBuffer.wrap((prefijo + linea + "\n").getBytes(StandardCharsets.UTF_8));
        try (FileChannel canal = FileChannel.open(ruta, StandardOpenOption.WRITE, StandardOpenOption.APPEND)) {
            while (datos.hasRemaining()) {
                canal.write(datos);
            }
            canal.force(true);
        }
    }

    private static boolean terminaEnSaltoDeLinea(Path ruta) throws IOException {
        try (RandomAccessFile archivo = new RandomAccessFile(ruta.toFile(), "r")) {
            long largo = archivo.length();
            if (largo == 0) {
                return true;
            }
            archivo.seek(largo - 1);
            return archivo.read() == '\n';
        }
    }

    private static void crearArchivoPrivado(Path ruta) throws IOException {
        try {
            if (ruta.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                Files.createFile(ruta, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
                return;
            }
            Files.createFile(ruta);
        } catch (FileAlreadyExistsException e) {
            return;
        }
        AclFileAttributeView vistaAcl = Files.getFileAttributeView(ruta, AclFileAttributeView.class);
        if (vistaAcl != null) {
            try {
                AclEntry soloPropietario = AclEntry.newBuilder()
                        .setType(AclEntryType.ALLOW)
                        .setPrincipal(Files.getOwner(ruta))
                        .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                        .build();
                vistaAcl.setAcl(List.of(soloPropietario));
                return;
            } catch (IOException | RuntimeException e) {
                REGISTRO.warn("No se pudieron restringir los permisos del archivo de contingencia ({}).",
                        e.getClass().getSimpleName());
            }
        }
        File archivo = ruta.toFile();
        archivo.setReadable(false, false);
        archivo.setReadable(true, true);
        archivo.setWritable(false, false);
        archivo.setWritable(true, true);
    }

    private void exigirSinSensiblesEnClaro(String contenido, String protegido) {
        List<String> valores = new ArrayList<>();
        JsonNode raiz = leerContenido(contenido);
        if (raiz == null) {
            agregarHoja(contenido, false, valores);
        } else {
            recolectarSensibles(raiz, false, valores);
        }
        for (String valor : valores) {
            if (valor.length() >= LARGO_MINIMO_VALOR_SENSIBLE && protegido.contains(valor)) {
                throw new IllegalStateException("Un dato sensible quedaria en claro en el archivo de contingencia.");
            }
        }
    }

    private JsonNode leerContenido(String contenido) {
        try {
            JsonNode raiz = mapeador.readTree(contenido);
            return raiz != null && raiz.isContainerNode() ? raiz : null;
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private static void recolectarSensibles(JsonNode nodo, boolean sensible, List<String> valores) {
        if (nodo.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> campos = nodo.fields();
            while (campos.hasNext()) {
                Map.Entry<String, JsonNode> campo = campos.next();
                recolectarSensibles(campo.getValue(), sensible || esCampoSensible(campo.getKey()), valores);
            }
        } else if (nodo.isArray()) {
            for (JsonNode elemento : nodo) {
                recolectarSensibles(elemento, sensible, valores);
            }
        } else if (nodo.isTextual() || nodo.isNumber()) {
            agregarHoja(nodo.asText(), sensible, valores);
        }
    }

    private static void agregarHoja(String texto, boolean sensible, List<String> valores) {
        if (sensible) {
            valores.add(texto);
        }
        Matcher coincidencia = POSIBLE_TARJETA.matcher(texto);
        while (coincidencia.find()) {
            if (cumpleLuhn(coincidencia.group().replaceAll("[ -]", ""))) {
                valores.add(coincidencia.group());
            }
        }
    }

    private static boolean esCampoSensible(String nombre) {
        String normalizado = nombre.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return normalizado.contains("tarjeta") || CAMPOS_SENSIBLES.contains(normalizado);
    }

    private static boolean cumpleLuhn(String digitos) {
        int suma = 0;
        boolean duplicar = false;
        for (int i = digitos.length() - 1; i >= 0; i--) {
            int digito = digitos.charAt(i) - '0';
            if (duplicar) {
                digito *= 2;
                if (digito > 9) {
                    digito -= 9;
                }
            }
            suma += digito;
            duplicar = !duplicar;
        }
        return suma % 10 == 0;
    }

    private String desprotegerContenido(RegistroContingencia registro) {
        AlgoritmoCifrado usado = algoritmosConocidos.get(registro.getNombreAlgoritmo());
        if (usado == null) {
            throw new IllegalStateException("Algoritmo desconocido: " + registro.getNombreAlgoritmo());
        }
        String envuelto = registro.getContenido();
        if (!envuelto.startsWith(PREFIJO_CIFRADO) || !envuelto.endsWith(SUFIJO_CIFRADO)) {
            throw new IllegalStateException("Valor cifrado con formato invalido.");
        }
        String clave = almacenClaves.obtenerClave(registro.getIdClave());
        return usado.descifrar(envuelto.substring(PREFIJO_CIFRADO.length(), envuelto.length() - SUFIJO_CIFRADO.length()), clave);
    }
}
