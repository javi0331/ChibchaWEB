package co.edu.udistrital.chibchaweb.mod04.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;

public class LineaCobro {

    public static final int CONCEPTO_MAXIMO = 150;

    private Integer id;

    private String concepto;

    private Fecha periodoInicio;

    private Fecha periodoFin;

    private Dinero valor;

    private SitioWeb sitioWeb;

    private OrdenCobro orden;

    protected LineaCobro() {
    }

    public LineaCobro(SitioWeb sitioWeb, Periodo periodo, Dinero valor, String concepto) {
        if (sitioWeb == null) {
            throw new IllegalArgumentException("La línea de cobro requiere un sitio web.");
        }
        if (periodo == null) {
            throw new IllegalArgumentException("La línea de cobro requiere un periodo.");
        }
        if (valor == null) {
            throw new IllegalArgumentException("La línea de cobro requiere un valor.");
        }
        String limpio = concepto == null ? "" : concepto.strip();
        if (limpio.isEmpty() || limpio.length() > CONCEPTO_MAXIMO) {
            throw new IllegalArgumentException("El concepto debe tener entre 1 y " + CONCEPTO_MAXIMO + " caracteres.");
        }
        this.sitioWeb = sitioWeb;
        this.periodoInicio = periodo.getInicio();
        this.periodoFin = periodo.getFin();
        this.valor = valor;
        this.concepto = limpio;
    }

    void asignarOrden(OrdenCobro orden) {
        this.orden = orden;
    }

    public Integer getId() {
        return id;
    }

    public String getConcepto() {
        return concepto;
    }

    public Periodo getPeriodo() {
        return new Periodo(periodoInicio, periodoFin);
    }

    public Dinero getValor() {
        return valor;
    }

    public SitioWeb getSitioWeb() {
        return sitioWeb;
    }

    public OrdenCobro getOrden() {
        return orden;
    }
}
