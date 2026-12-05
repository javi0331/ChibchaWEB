package co.edu.udistrital.chibchaweb.mod07.dominio;

public class CategoriaProblema {

    public static final int NOMBRE_MAXIMO = 60;
    public static final int DESCRIPCION_MAXIMA = 300;

    private Integer id;

    private String nombre;

    private String descripcion;

    private Prioridad prioridadSugerida;

    private Boolean activa;

    private NivelSoporte nivelInicial;

    protected CategoriaProblema() {
    }

    public CategoriaProblema(String nombre, String descripcion, Prioridad prioridadSugerida, NivelSoporte nivelInicial) {
        if (nombre == null || nombre.isBlank() || nombre.strip().length() > NOMBRE_MAXIMO) {
            throw new IllegalArgumentException("El nombre de la categoría debe tener entre 1 y " + NOMBRE_MAXIMO
                    + " caracteres.");
        }
        if (descripcion == null || descripcion.isBlank() || descripcion.strip().length() > DESCRIPCION_MAXIMA) {
            throw new IllegalArgumentException("La descripción de la categoría debe tener entre 1 y "
                    + DESCRIPCION_MAXIMA + " caracteres.");
        }
        if (prioridadSugerida == null) {
            throw new IllegalArgumentException("La categoría requiere su prioridad sugerida.");
        }
        if (nivelInicial == null) {
            throw new IllegalArgumentException("La categoría requiere su nivel inicial.");
        }
        this.nombre = nombre.strip();
        this.descripcion = descripcion.strip();
        this.prioridadSugerida = prioridadSugerida;
        this.nivelInicial = nivelInicial;
        this.activa = true;
    }

    public void cambiarNivelInicial(NivelSoporte nivel) {
        if (nivel == null) {
            throw new IllegalArgumentException("Elige el nivel inicial de la categoría.");
        }
        this.nivelInicial = nivel;
    }

    public void desactivar() {
        this.activa = false;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Prioridad getPrioridadSugerida() {
        return prioridadSugerida;
    }

    public Boolean getActiva() {
        return activa;
    }

    public NivelSoporte getNivelInicial() {
        return nivelInicial;
    }
}
