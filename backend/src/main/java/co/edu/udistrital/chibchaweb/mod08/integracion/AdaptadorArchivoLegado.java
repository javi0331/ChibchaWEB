package co.edu.udistrital.chibchaweb.mod08.integracion;

import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.dominio.TipoRegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AdaptadorArchivoLegado implements FuenteDatosLegados {

    private static final Pattern NOMBRE_CAMPO = Pattern.compile("[A-Za-z][A-Za-z0-9_]{0,39}");
    private static final Pattern NUMERO = Pattern.compile("[+-]?\\d+([.,]\\d+)?");
    private static final Pattern FECHA = Pattern.compile("\\d{4}-\\d{2}-\\d{2}([T ]\\d{2}:\\d{2}(:\\d{2})?(Z|[+-]\\d{2}:?\\d{2})?)?");
    private static final String SEPARADOR_CONTENIDO = ";";

    private final String separador;
    private final String codificacion;
    private final ExportacionSistemaLegado exportacion;

    public AdaptadorArchivoLegado(ExportacionSistemaLegado exportacion,
                                  @Value("${chibchaweb.migracion.separador:;}") String separador,
                                  @Value("${chibchaweb.migracion.codificacion:UTF-8}") String codificacion) {
        if (separador == null || separador.length() != 1) {
            throw new IllegalArgumentException("El separador debe ser un solo carácter.");
        }
        this.exportacion = exportacion;
        this.separador = separador;
        this.codificacion = codificacion;
    }

    @Override
    public List<RegistroLegado> leer(String nombreArchivo) {
        return leerConRechazos(nombreArchivo).registros();
    }

    @Override
    public synchronized ResultadoLectura leerConRechazos(String nombreArchivo) {
        List<RegistroLegado> registros = new ArrayList<>();
        List<LineaRechazada> rechazadas = new ArrayList<>();
        exportacion.abrir(nombreArchivo, codificacion);
        try {
            int numeroLinea = 0;
            while (true) {
                numeroLinea++;
                Optional<String> linea;
                try {
                    linea = exportacion.leerLinea();
                } catch (ExportacionSistemaLegado.LineaLegadaIlegible e) {
                    rechazadas.add(new LineaRechazada(numeroLinea, e.getMessage()));
                    continue;
                }
                if (linea.isEmpty()) {
                    break;
                }
                if (linea.get().isBlank()) {
                    continue;
                }
                try {
                    registros.add(convertirLinea(numeroLinea, linea.get()));
                } catch (LineaMalFormada e) {
                    rechazadas.add(new LineaRechazada(numeroLinea, e.getMessage()));
                }
            }
        } finally {
            exportacion.cerrar();
        }
        return new ResultadoLectura(List.copyOf(registros), List.copyOf(rechazadas));
    }

    private RegistroLegado convertirLinea(Integer numeroLinea, String linea) {
        for (int i = 0; i < linea.length(); i++) {
            if (Character.isISOControl(linea.charAt(i)) && linea.charAt(i) != '\t') {
                throw new LineaMalFormada("La línea contiene caracteres de control.");
            }
        }
        String[] partes = linea.split(Pattern.quote(separador), -1);
        if (partes.length < 2) {
            throw new LineaMalFormada("La línea no tiene tipo y clave legada.");
        }
        TipoRegistroLegado tipo = tipo(partes[0]);
        String clave = neutralizar(partes[1].trim());
        if (clave.isEmpty() || clave.length() > RegistroLegado.LONGITUD_MAXIMA_CLAVE) {
            throw new LineaMalFormada("La clave legada está vacía o es demasiado larga.");
        }
        Set<String> vistos = new HashSet<>();
        List<String> campos = new ArrayList<>();
        for (int i = 2; i < partes.length; i++) {
            if (partes[i].isBlank()) {
                continue;
            }
            int igual = partes[i].indexOf('=');
            String nombre = igual > 0 ? partes[i].substring(0, igual).trim() : "";
            if (!NOMBRE_CAMPO.matcher(nombre).matches()) {
                throw new LineaMalFormada("El campo " + (i - 1) + " no tiene el formato nombre=valor.");
            }
            if (!vistos.add(nombre.toLowerCase(Locale.ROOT))) {
                throw new LineaMalFormada("El campo " + nombre + " está repetido.");
            }
            String valor = partes[i].substring(igual + 1).trim();
            if (!SEPARADOR_CONTENIDO.equals(separador) && valor.contains(SEPARADOR_CONTENIDO)) {
                throw new LineaMalFormada("El campo " + nombre + " contiene el carácter reservado ';'.");
            }
            campos.add(nombre + "=" + neutralizar(valor));
        }
        return new RegistroLegado(numeroLinea, tipo, clave, String.join(SEPARADOR_CONTENIDO, campos));
    }

    private TipoRegistroLegado tipo(String texto) {
        try {
            return TipoRegistroLegado.valueOf(texto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new LineaMalFormada("El tipo de registro no es reconocido.");
        }
    }

    private static String neutralizar(String valor) {
        if (valor.isEmpty()) {
            return valor;
        }
        char primero = valor.charAt(0);
        boolean peligroso = primero == '=' || primero == '+' || primero == '-' || primero == '@';
        if (peligroso && !NUMERO.matcher(valor).matches() && !FECHA.matcher(valor).matches()) {
            return "'" + valor;
        }
        return valor;
    }

    private static class LineaMalFormada extends RuntimeException {

        LineaMalFormada(String mensaje) {
            super(mensaje);
        }
    }
}
