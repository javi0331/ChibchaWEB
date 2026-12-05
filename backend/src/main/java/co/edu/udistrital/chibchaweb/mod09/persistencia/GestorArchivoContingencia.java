package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.OffsetDateTime;
import java.util.ArrayList;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GestorArchivoContingencia {

    private static final Logger REGISTRO = LoggerFactory.getLogger(GestorArchivoContingencia.class);
    private static final String PREFIJO_CIFRADO = "ENC(";
    private static final String SUFIJO_CIFRADO = ")";
    private static final String OP_REGISTRO = "REGISTRO";
    private static final String OP_ESTADO = "ESTADO";
    private static final Pattern POSIBLE_TARJETA = Pattern.compile("\\d(?:[ -]?\\d){12,18}");
    private static final Set<String> CAMPOS_SENSIBLES = Set.of("pan", "cvv", "cvc", "codigoseguridad");

    private final String rutaArchivo;
    private final AlmacenClaves almacenClaves;
    private final Map<String, AlgoritmoCifrado> algoritmosConocidos = new HashMap<>();
    private final ObjectMapper mapeador = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
    private AlgoritmoCifrado algoritmo;
    private String idClave;

    public GestorArchivoContingencia(String rutaArchivo, AlgoritmoCifrado algoritmo, String idClave,
                                     AlmacenClaves almacenClaves) {
        this.rutaArchivo = Objects.requireNonNull(rutaArchivo);
        this.almacenClaves = Objects.requireNonNull(almacenClaves);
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
            String clave = almacenClaves.obtenerClave(idClave);
            String protegido = protegerContenido(contenido, clave);
            RegistroContingencia registro = new RegistroContingencia(UUID.randomUUID().toString(), FechaHora.ahora(),
                    entidad, tipoOperacion, protegido, algoritmo.obtenerNombre(), idClave);
            anexar(aLinea(registro));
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
        for (RegistroContingencia almacenado : leerArchivo()) {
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
        List<RegistroContingencia> todos = leerArchivo();
        StringBuilder nuevo = new StringBuilder();
        int quitados = 0;
        for (RegistroContingencia registro : todos) {
            if (registro.getEstado() == EstadoRegistroContingencia.SINCRONIZADO) {
                quitados++;
            } else {
                nuevo.append(aLinea(registro)).append('\n');
            }
        }
        if (quitados == 0) {
            return 0;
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
        }
        return quitados;
    }

    private void cambiarEstado(String idOperacion, EstadoRegistroContingencia estado) {
        RegistroContingencia registro = leerArchivo().stream()
                .filter(r -> r.getIdOperacion().equals(idOperacion))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe el registro de contingencia " + idOperacion + "."));
        if (registro.getEstado() == estado) {
            return;
        }
        ObjectNode linea = mapeador.createObjectNode();
        linea.put("op", OP_ESTADO);
        linea.put("idOperacion", idOperacion);
        linea.put("estado", estado.name());
        try {
            anexar(linea.toString());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo actualizar el archivo de contingencia.", e);
        }
    }

    private String aLinea(RegistroContingencia registro) {
        ObjectNode linea = mapeador.createObjectNode();
        linea.put("op", OP_REGISTRO);
        linea.put("idOperacion", registro.getIdOperacion());
        linea.put("fechaHora", registro.getFechaHora().toString());
        linea.put("entidad", registro.getEntidad());
        linea.put("tipoOperacion", registro.getTipoOperacion().name());
        linea.put("contenido", registro.getContenido());
        linea.put("nombreAlgoritmo", registro.getNombreAlgoritmo());
        linea.put("idClave", registro.getIdClave());
        linea.put("estado", registro.getEstado().name());
        return linea.toString();
    }

    private List<RegistroContingencia> leerArchivo() {
        Path ruta = Path.of(rutaArchivo);
        if (!Files.exists(ruta)) {
            return List.of();
        }
        String texto;
        try {
            texto = new String(Files.readAllBytes(ruta), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de contingencia.", e);
        }
        Map<String, RegistroContingencia> porId = new LinkedHashMap<>();
        int numero = 0;
        for (String linea : texto.split("\n")) {
            numero++;
            if (linea.isBlank()) {
                continue;
            }
            try {
                JsonNode nodo = mapeador.readTree(linea);
                String operacion = nodo.path("op").asText();
                if (OP_REGISTRO.equals(operacion)) {
                    RegistroContingencia registro = desdeLinea(nodo);
                    porId.putIfAbsent(registro.getIdOperacion(), registro);
                } else if (OP_ESTADO.equals(operacion)) {
                    RegistroContingencia registro = porId.get(nodo.path("idOperacion").asText());
                    if (registro != null) {
                        aplicarEstado(registro, EstadoRegistroContingencia.valueOf(nodo.path("estado").asText()));
                    }
                } else {
                    REGISTRO.warn("Linea {} del archivo de contingencia con operacion desconocida.", numero);
                }
            } catch (JsonProcessingException | RuntimeException e) {
                REGISTRO.warn("Linea {} del archivo de contingencia ilegible.", numero);
            }
        }
        return new ArrayList<>(porId.values());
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
            } else {
                Files.createFile(ruta);
                File archivo = ruta.toFile();
                archivo.setReadable(false, false);
                archivo.setReadable(true, true);
                archivo.setWritable(false, false);
                archivo.setWritable(true, true);
            }
        } catch (FileAlreadyExistsException e) {
            return;
        }
    }

    private String protegerContenido(String contenido, String clave) {
        JsonNode raiz = leerContenido(contenido);
        if (raiz == null) {
            return envolver(contenido, clave);
        }
        return protegerNodo(raiz, clave).toString();
    }

    private JsonNode leerContenido(String contenido) {
        try {
            JsonNode raiz = mapeador.readTree(contenido);
            return raiz != null && raiz.isContainerNode() ? raiz : null;
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private JsonNode protegerNodo(JsonNode nodo, String clave) {
        if (nodo.isObject()) {
            ObjectNode resultado = mapeador.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> campos = nodo.fields();
            while (campos.hasNext()) {
                Map.Entry<String, JsonNode> campo = campos.next();
                if (esCampoSensible(campo.getKey())) {
                    resultado.put(campo.getKey(), envolver(campo.getValue().toString(), clave));
                } else {
                    resultado.set(campo.getKey(), protegerNodo(campo.getValue(), clave));
                }
            }
            return resultado;
        }
        if (nodo.isArray()) {
            ArrayNode resultado = mapeador.createArrayNode();
            for (JsonNode elemento : nodo) {
                resultado.add(protegerNodo(elemento, clave));
            }
            return resultado;
        }
        if (requiereCifrado(nodo)) {
            return new TextNode(envolver(nodo.toString(), clave));
        }
        return nodo;
    }

    private static boolean esCampoSensible(String nombre) {
        String normalizado = nombre.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return normalizado.contains("tarjeta") || CAMPOS_SENSIBLES.contains(normalizado);
    }

    private static boolean requiereCifrado(JsonNode hoja) {
        if (hoja.isTextual() && hoja.asText().startsWith(PREFIJO_CIFRADO)) {
            return true;
        }
        if (!hoja.isTextual() && !hoja.isNumber()) {
            return false;
        }
        Matcher coincidencia = POSIBLE_TARJETA.matcher(hoja.asText());
        while (coincidencia.find()) {
            if (cumpleLuhn(coincidencia.group().replaceAll("[ -]", ""))) {
                return true;
            }
        }
        return false;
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

    private String envolver(String claro, String clave) {
        return PREFIJO_CIFRADO + algoritmo.cifrar(claro, clave) + SUFIJO_CIFRADO;
    }

    private String desprotegerContenido(RegistroContingencia registro) {
        AlgoritmoCifrado usado = algoritmosConocidos.get(registro.getNombreAlgoritmo());
        if (usado == null) {
            throw new IllegalStateException("Algoritmo desconocido: " + registro.getNombreAlgoritmo());
        }
        String clave = almacenClaves.obtenerClave(registro.getIdClave());
        JsonNode raiz = leerContenido(registro.getContenido());
        if (raiz == null) {
            return abrir(registro.getContenido(), usado, clave);
        }
        return desprotegerNodo(raiz, usado, clave).toString();
    }

    private JsonNode desprotegerNodo(JsonNode nodo, AlgoritmoCifrado usado, String clave) {
        if (nodo.isObject()) {
            ObjectNode resultado = mapeador.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> campos = nodo.fields();
            while (campos.hasNext()) {
                Map.Entry<String, JsonNode> campo = campos.next();
                resultado.set(campo.getKey(), desprotegerNodo(campo.getValue(), usado, clave));
            }
            return resultado;
        }
        if (nodo.isArray()) {
            ArrayNode resultado = mapeador.createArrayNode();
            for (JsonNode elemento : nodo) {
                resultado.add(desprotegerNodo(elemento, usado, clave));
            }
            return resultado;
        }
        if (nodo.isTextual() && nodo.asText().startsWith(PREFIJO_CIFRADO)) {
            try {
                return mapeador.readTree(abrir(nodo.asText(), usado, clave));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Valor cifrado con formato invalido.");
            }
        }
        return nodo;
    }

    private static String abrir(String envuelto, AlgoritmoCifrado usado, String clave) {
        if (!envuelto.startsWith(PREFIJO_CIFRADO) || !envuelto.endsWith(SUFIJO_CIFRADO)) {
            throw new IllegalStateException("Valor cifrado con formato invalido.");
        }
        return usado.descifrar(envuelto.substring(PREFIJO_CIFRADO.length(), envuelto.length() - SUFIJO_CIFRADO.length()), clave);
    }
}
