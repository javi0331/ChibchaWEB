package co.edu.udistrital.chibchaweb.mod08.externo;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ExportacionSistemaLegado {

    private static final String MENSAJE_NO_DISPONIBLE = "El archivo no está disponible en la carpeta de migración.";

    private final Path directorioBase;
    private final long tamanoMaximoBytes;
    private final int lineasMaximas;
    private final int longitudMaximaLinea;

    private InputStream flujo;
    private Charset codificacion;
    private long bytesLeidos;
    private int lineasLeidas;
    private boolean primeraLinea;

    public ExportacionSistemaLegado(
            @Value("${chibchaweb.migracion.carpeta-entrada:./migracion-entrada}") String carpetaEntrada,
            @Value("${chibchaweb.migracion.tamano-maximo-bytes:5242880}") Long tamanoMaximoBytes,
            @Value("${chibchaweb.migracion.lineas-maximas:50000}") Integer lineasMaximas,
            @Value("${chibchaweb.migracion.longitud-maxima-linea:2000}") Integer longitudMaximaLinea) {
        this.directorioBase = Path.of(carpetaEntrada).toAbsolutePath().normalize();
        this.tamanoMaximoBytes = tamanoMaximoBytes;
        this.lineasMaximas = lineasMaximas;
        this.longitudMaximaLinea = longitudMaximaLinea;
    }

    public void abrir(String nombreArchivo, String codificacion) {
        if (flujo != null) {
            throw new IllegalStateException("Ya hay un archivo legado abierto.");
        }
        Path real = resolver(nombreArchivo);
        Charset juego;
        try {
            juego = Charset.forName(codificacion);
        } catch (RuntimeException e) {
            throw new ArchivoLegadoInvalido("La codificación indicada no es válida.");
        }
        try {
            if (Files.size(real) > tamanoMaximoBytes) {
                throw new ArchivoLegadoInvalido("El archivo supera el tamaño máximo permitido de "
                        + tamanoMaximoBytes + " bytes.");
            }
            this.flujo = new BufferedInputStream(Files.newInputStream(real));
        } catch (IOException e) {
            throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
        }
        this.codificacion = juego;
        this.bytesLeidos = 0;
        this.lineasLeidas = 0;
        this.primeraLinea = true;
    }

    public Optional<String> leerLinea() {
        if (flujo == null) {
            throw new IllegalStateException("No hay un archivo legado abierto.");
        }
        try {
            ByteArrayOutputStream acumulado = new ByteArrayOutputStream();
            boolean excedida = false;
            boolean algunByte = false;
            int actual;
            while ((actual = flujo.read()) != -1) {
                algunByte = true;
                contarByte();
                if (actual == '\n') {
                    break;
                }
                if (acumulado.size() > longitudMaximaLinea * 4) {
                    excedida = true;
                } else {
                    acumulado.write(actual);
                }
            }
            if (!algunByte) {
                return Optional.empty();
            }
            lineasLeidas++;
            if (lineasLeidas > lineasMaximas) {
                throw new ArchivoLegadoInvalido("El archivo supera el máximo de " + lineasMaximas + " líneas.");
            }
            byte[] bytes = acumulado.toByteArray();
            int fin = bytes.length;
            if (fin > 0 && bytes[fin - 1] == '\r') {
                fin--;
            }
            boolean inicial = primeraLinea;
            primeraLinea = false;
            if (excedida) {
                throw new LineaLegadaIlegible("La línea supera la longitud máxima permitida.");
            }
            String linea = decodificar(bytes, fin);
            if (inicial && !linea.isEmpty() && linea.charAt(0) == '﻿') {
                linea = linea.substring(1);
            }
            if (linea.length() > longitudMaximaLinea) {
                throw new LineaLegadaIlegible("La línea supera la longitud máxima permitida.");
            }
            return Optional.of(linea);
        } catch (IOException e) {
            throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
        }
    }

    public void cerrar() {
        if (flujo != null) {
            try {
                flujo.close();
            } catch (IOException e) {
                throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
            } finally {
                flujo = null;
            }
        }
    }

    private void contarByte() {
        bytesLeidos++;
        if (bytesLeidos > tamanoMaximoBytes) {
            throw new ArchivoLegadoInvalido("El archivo supera el tamaño máximo permitido de "
                    + tamanoMaximoBytes + " bytes.");
        }
    }

    private String decodificar(byte[] bytes, int longitud) {
        try {
            return codificacion.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes, 0, longitud))
                    .toString();
        } catch (CharacterCodingException e) {
            throw new LineaLegadaIlegible("La línea contiene bytes que no son " + codificacion.name() + " válido.");
        }
    }

    private Path resolver(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.isBlank() || nombreArchivo.indexOf('\0') >= 0) {
            throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
        }
        try {
            Path pedido = Path.of(nombreArchivo);
            if (pedido.isAbsolute() || pedido.getRoot() != null) {
                throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
            }
            Path candidato = directorioBase.resolve(pedido).normalize();
            if (!candidato.startsWith(directorioBase)) {
                throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
            }
            Path baseReal = directorioBase.toRealPath();
            Path real = candidato.toRealPath();
            if (!real.startsWith(baseReal) || !Files.isRegularFile(real)) {
                throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
            }
            return real;
        } catch (NoSuchFileException e) {
            throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
        } catch (IOException | RuntimeException e) {
            if (e instanceof ArchivoLegadoInvalido invalido) {
                throw invalido;
            }
            throw new ArchivoLegadoInvalido(MENSAJE_NO_DISPONIBLE);
        }
    }

    public static class ArchivoLegadoInvalido extends RuntimeException {

        public ArchivoLegadoInvalido(String mensaje) {
            super(mensaje);
        }
    }

    public static class LineaLegadaIlegible extends RuntimeException {

        public LineaLegadaIlegible(String mensaje) {
            super(mensaje);
        }
    }
}
