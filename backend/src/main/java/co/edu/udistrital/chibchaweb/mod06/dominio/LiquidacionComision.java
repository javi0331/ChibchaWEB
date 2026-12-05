package co.edu.udistrital.chibchaweb.mod06.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import java.math.BigDecimal;

public class LiquidacionComision {

    private static final String PATRON_NUMERO = "LQ-[0-9]{4}-[0-9]{4}";

    private Integer id;

    private String numero;

    private Fecha periodoInicio;

    private Fecha periodoFin;

    private Integer numeroDominios;

    private Dinero baseComision;

    private CategoriaDistribuidor categoriaAplicada;

    private BigDecimal tasaAplicada;

    private Dinero valorComision;

    private EstadoLiquidacion estado;

    private Fecha fechaGeneracion;

    private Fecha fechaAprobacion;

    private Distribuidor distribuidor;

    private Empleado aprobador;

    private Cheque cheque;

    protected LiquidacionComision() {
    }

    public LiquidacionComision(String numero, Distribuidor distribuidor, Periodo periodo, Integer numeroDominios,
                               Dinero baseComision, Fecha fechaGeneracion) {
        if (numero == null || !numero.matches(PATRON_NUMERO)) {
            throw new IllegalArgumentException("El número de la liquidación debe tener el formato LQ-AAAA-NNNN.");
        }
        if (distribuidor == null || periodo == null || baseComision == null || fechaGeneracion == null) {
            throw new IllegalArgumentException("La liquidación requiere distribuidor, periodo, base y fecha de generación.");
        }
        if (numeroDominios == null || numeroDominios < 0) {
            throw new IllegalArgumentException("El número de dominios no puede ser negativo.");
        }
        this.numero = numero;
        this.distribuidor = distribuidor;
        this.periodoInicio = periodo.getInicio();
        this.periodoFin = periodo.getFin();
        this.numeroDominios = numeroDominios;
        this.baseComision = baseComision;
        this.fechaGeneracion = fechaGeneracion;
        this.estado = EstadoLiquidacion.CONTABILIZADA;
    }

    public void calcular(PoliticaComision politica) {
        exigirEstado(EstadoLiquidacion.CONTABILIZADA, "calcular");
        if (politica == null) {
            throw new IllegalArgumentException("El cálculo requiere una política de comisión.");
        }
        Dinero valor = politica.calcular(baseComision);
        this.categoriaAplicada = politica.obtenerCategoria();
        this.tasaAplicada = politica.obtenerTasa();
        this.valorComision = valor;
        this.estado = EstadoLiquidacion.CALCULADA;
    }

    public void aprobar(Empleado aprobador, Fecha fecha) {
        exigirEstado(EstadoLiquidacion.CALCULADA, "aprobar");
        if (aprobador == null || fecha == null) {
            throw new IllegalArgumentException("La aprobación requiere el aprobador y la fecha.");
        }
        if (valorComision == null || valorComision.getMonto().signum() <= 0) {
            throw new IllegalStateException("No se puede aprobar una liquidación con comisión en cero.");
        }
        this.aprobador = aprobador;
        this.fechaAprobacion = fecha;
        this.estado = EstadoLiquidacion.APROBADA;
    }

    public void asignarCheque(Cheque cheque) {
        if (!puedeGirarse()) {
            throw new IllegalStateException("La liquidación debe estar APROBADA y sin cheque para girarlo.");
        }
        if (cheque == null) {
            throw new IllegalArgumentException("El cheque es obligatorio.");
        }
        if (!cheque.coincideConValor(valorComision)) {
            throw new IllegalArgumentException("El valor del cheque no coincide con la comisión de la liquidación.");
        }
        this.cheque = cheque;
        cheque.asignarLiquidacion(this);
        this.estado = EstadoLiquidacion.GIRADA;
    }

    public Boolean puedeGirarse() {
        return estado == EstadoLiquidacion.APROBADA && cheque == null;
    }

    public void anular() {
        if (estado == EstadoLiquidacion.ANULADA) {
            throw new IllegalStateException("La liquidación ya está anulada.");
        }
        if (cheque != null) {
            if (cheque.getEstado() == EstadoCheque.COBRADO) {
                throw new IllegalStateException("No se puede anular una liquidación con cheque cobrado.");
            }
            if (cheque.puedeCambiarA(EstadoCheque.ANULADO)) {
                cheque.cambiarEstado(EstadoCheque.ANULADO, FechaHora.ahora().getFecha());
            }
        }
        this.estado = EstadoLiquidacion.ANULADA;
    }

    private void exigirEstado(EstadoLiquidacion esperado, String accion) {
        if (estado != esperado) {
            throw new IllegalStateException("No se puede " + accion + " una liquidación en estado " + estado + ".");
        }
    }

    public Integer getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public Periodo getPeriodo() {
        return new Periodo(periodoInicio, periodoFin);
    }

    public Integer getNumeroDominios() {
        return numeroDominios;
    }

    public Dinero getBaseComision() {
        return baseComision;
    }

    public CategoriaDistribuidor getCategoriaAplicada() {
        return categoriaAplicada;
    }

    public BigDecimal getTasaAplicada() {
        return tasaAplicada;
    }

    public Dinero getValorComision() {
        return valorComision;
    }

    public EstadoLiquidacion getEstado() {
        return estado;
    }

    public Fecha getFechaGeneracion() {
        return fechaGeneracion;
    }

    public Fecha getFechaAprobacion() {
        return fechaAprobacion;
    }

    public Distribuidor getDistribuidor() {
        return distribuidor;
    }

    public Empleado getAprobador() {
        return aprobador;
    }

    public Cheque getCheque() {
        return cheque;
    }
}