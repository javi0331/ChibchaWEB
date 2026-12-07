package co.edu.udistrital.chibchaweb.mod08.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class RegistroLegado {

    public static final int LONGITUD_MAXIMA_CLAVE = 100;
    public static final String CAMPO_NUMERO = "numero";

    private Integer id;

    private Integer numeroLinea;

    private TipoRegistroLegado tipo;

    private String claveLegada;

    private String contenido;

    private Clasificacion clasificacion = Clasificacion.SIN_VALIDAR;

    private Boolean consolidado = false;

    private List<Inconsistencia> inconsistencias = new ArrayList<>();

    private transient Map<String, String> campos;

    protected RegistroLegado() {
    }

    public RegistroLegado(Integer numeroLinea, TipoRegistroLegado tipo, String claveLegada, String contenido) {
        if (numeroLinea == null || numeroLinea < 1) {
            throw new IllegalArgumentException("El número de línea debe ser mayor o igual a 1.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El registro requiere su tipo.");
        }
        if (claveLegada == null || claveLegada.isBlank() || claveLegada.length() > LONGITUD_MAXIMA_CLAVE) {
            throw new IllegalArgumentException("El registro requiere su clave legada de hasta "
                    + LONGITUD_MAXIMA_CLAVE + " caracteres.");
        }
        if (contenido == null) {
            throw new IllegalArgumentException("El registro requiere su contenido.");
        }
        this.numeroLinea = numeroLinea;
        this.tipo = tipo;
        this.claveLegada = claveLegada;
        this.contenido = contenido;
    }

    public Optional<String> obtenerCampo(String nombre) {
        if (nombre == null) {
            return Optional.empty();
        }
        String valor = campos().get(nombre.trim().toLowerCase(Locale.ROOT));
        return valor == null || valor.isBlank() ? Optional.empty() : Optional.of(valor);
    }

    public void agregarInconsistencia(Inconsistencia inconsistencia) {
        if (inconsistencia == null) {
            throw new IllegalArgumentException("Indica la inconsistencia que se registra.");
        }
        boolean repetida = inconsistencias.stream()
                .anyMatch(existente -> existente.getRegla().getCodigo().equals(inconsistencia.getRegla().getCodigo()));
        if (!repetida) {
            inconsistencias.add(inconsistencia);
        }
    }

    public void clasificar() {
        Clasificacion peor = Clasificacion.CONFIABLE;
        for (Inconsistencia inconsistencia : inconsistencias) {
            Clasificacion siFalla = inconsistencia.getRegla().getClasificacionSiFalla();
            if (siFalla.esPeorQue(peor)) {
                peor = siFalla;
            }
        }
        this.clasificacion = peor;
    }

    public void marcarConsolidado() {
        if (clasificacion != Clasificacion.CONFIABLE) {
            throw new IllegalStateException("Solo se consolidan los registros CONFIABLE.");
        }
        this.consolidado = true;
    }

    public String obtenerContenidoEnmascarado() {
        String[] pares = contenido.split(";", -1);
        for (int i = 0; i < pares.length; i++) {
            int igual = pares[i].indexOf('=');
            if (igual > 0 && pares[i].substring(0, igual).trim().equalsIgnoreCase(CAMPO_NUMERO)) {
                pares[i] = pares[i].substring(0, igual + 1) + enmascarar(pares[i].substring(igual + 1));
            }
        }
        return String.join(";", pares);
    }

    private static String enmascarar(String valor) {
        boolean soloDigitos = valor.length() >= 4 && valor.chars().allMatch(c -> c >= '0' && c <= '9');
        return soloDigitos ? "****" + valor.substring(valor.length() - 4) : "****";
    }

    private Map<String, String> campos() {
        if (campos == null) {
            Map<String, String> leidos = new LinkedHashMap<>();
            for (String par : contenido.split(";", -1)) {
                int igual = par.indexOf('=');
                if (igual > 0) {
                    leidos.putIfAbsent(par.substring(0, igual).trim().toLowerCase(Locale.ROOT), par.substring(igual + 1));
                }
            }
            campos = leidos;
        }
        return campos;
    }

    public Integer getId() {
        return id;
    }

    public Integer getNumeroLinea() {
        return numeroLinea;
    }

    public TipoRegistroLegado getTipo() {
        return tipo;
    }

    public String getClaveLegada() {
        return claveLegada;
    }

    public String getContenido() {
        return contenido;
    }

    public Clasificacion getClasificacion() {
        return clasificacion;
    }

    public Boolean getConsolidado() {
        return consolidado;
    }

    public List<Inconsistencia> getInconsistencias() {
        return Collections.unmodifiableList(inconsistencias);
    }

    @Override
    public String toString() {
        return "RegistroLegado[linea=" + numeroLinea + ", tipo=" + tipo + ", clave=" + claveLegada
                + ", clasificacion=" + clasificacion + "]";
    }
}
