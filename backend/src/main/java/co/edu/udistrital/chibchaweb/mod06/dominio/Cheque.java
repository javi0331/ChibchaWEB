package co.edu.udistrital.chibchaweb.mod06.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;

public class Cheque {

    public static final int CONSECUTIVO_MAXIMO = 20;
    public static final int BENEFICIARIO_MAXIMO = 120;

    private Integer id;

    private String consecutivo;

    private String beneficiario;

    private Dinero valor;

    private Fecha fechaGiro;

    private EstadoCheque estado;

    private Fecha fechaEstado;

    private LiquidacionComision liquidacion;

    protected Cheque() {
    }

    public Cheque(String consecutivo, String beneficiario, Dinero valor, Fecha fechaGiro) {
        if (consecutivo == null || consecutivo.isBlank() || consecutivo.length() > CONSECUTIVO_MAXIMO) {
            throw new IllegalArgumentException("El consecutivo del cheque es obligatorio y admite hasta 20 caracteres.");
        }
        if (beneficiario == null || beneficiario.isBlank() || beneficiario.strip().length() > BENEFICIARIO_MAXIMO) {
            throw new IllegalArgumentException("El beneficiario es obligatorio y admite hasta 120 caracteres.");
        }
        if (valor == null || valor.getMonto().signum() <= 0) {
            throw new IllegalArgumentException("El valor del cheque debe ser mayor que cero.");
        }
        if (fechaGiro == null) {
            throw new IllegalArgumentException("La fecha de giro es obligatoria.");
        }
        this.consecutivo = consecutivo;
        this.beneficiario = beneficiario.strip();
        this.valor = valor;
        this.fechaGiro = fechaGiro;
        this.estado = EstadoCheque.GIRADO;
        this.fechaEstado = fechaGiro;
    }

    public Boolean valoresCoinciden() {
        boolean letrasCorrectas = valor.enLetras().equals(getValorEnLetras());
        boolean igualALiquidacion = liquidacion == null || liquidacion.getValorComision() == null
                || liquidacion.getValorComision().getCodigoMoneda().equals(valor.getCodigoMoneda())
                && liquidacion.getValorComision().getMonto().compareTo(valor.getMonto()) == 0;
        return letrasCorrectas && igualALiquidacion;
    }

    public Boolean puedeCambiarA(EstadoCheque nuevo) {
        if (nuevo == null) {
            return false;
        }
        return switch (estado) {
            case GIRADO -> nuevo == EstadoCheque.ENVIADO || nuevo == EstadoCheque.ANULADO;
            case ENVIADO -> nuevo == EstadoCheque.ENTREGADO || nuevo == EstadoCheque.ANULADO;
            case ENTREGADO -> nuevo == EstadoCheque.COBRADO || nuevo == EstadoCheque.ANULADO;
            case COBRADO, ANULADO -> false;
        };
    }

    public void cambiarEstado(EstadoCheque nuevo, Fecha fecha) {
        if (!puedeCambiarA(nuevo)) {
            throw new IllegalStateException("El cheque no puede pasar de " + estado + " a " + nuevo + ".");
        }
        if (fecha == null || fecha.esAnterior(fechaGiro)) {
            throw new IllegalArgumentException("La fecha del estado no puede ser anterior a la fecha de giro.");
        }
        this.estado = nuevo;
        this.fechaEstado = fecha;
    }

    void asignarLiquidacion(LiquidacionComision liquidacion) {
        this.liquidacion = liquidacion;
    }

    public Integer getId() {
        return id;
    }

    public String getConsecutivo() {
        return consecutivo;
    }

    public String getBeneficiario() {
        return beneficiario;
    }

    public Dinero getValor() {
        return valor;
    }

    public String getValorEnLetras() {
        return valor.enLetras();
    }

    public Fecha getFechaGiro() {
        return fechaGiro;
    }

    public EstadoCheque getEstado() {
        return estado;
    }

    public Fecha getFechaEstado() {
        return fechaEstado;
    }

    public LiquidacionComision getLiquidacion() {
        return liquidacion;
    }
}