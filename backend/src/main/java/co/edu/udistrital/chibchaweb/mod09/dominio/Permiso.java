package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.regex.Pattern;

public class Permiso {

    private static final Pattern FORMATO_CODIGO = Pattern.compile("^MOD0[1-9][.][A-Z_]+$");
    private static final Pattern FORMATO_MODULO = Pattern.compile("^MOD-0[1-9]$");

    private Integer id;

    private String codigo;

    private String descripcion;

    private String modulo;

    protected Permiso() {
    }

    public Permiso(String codigo, String descripcion, String modulo) {
        if (codigo == null || !FORMATO_CODIGO.matcher(codigo).matches()) {
            throw new IllegalArgumentException("El codigo del permiso debe tener el formato MODULO.OPERACION.");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("El permiso necesita una descripcion.");
        }
        if (modulo == null || !FORMATO_MODULO.matcher(modulo).matches()
                || !modulo.replace("-", "").equals(codigo.substring(0, codigo.indexOf('.')))) {
            throw new IllegalArgumentException("El modulo del permiso no corresponde a su codigo.");
        }
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.modulo = modulo;
    }

    public Integer getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getModulo() {
        return modulo;
    }
}
