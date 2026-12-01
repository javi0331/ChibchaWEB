package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Dinero {

    private BigDecimal monto;

    private String codigoMoneda;

    protected Dinero() {
    }

    public Dinero(BigDecimal monto, String codigoMoneda) {
        if (monto == null || monto.signum() < 0) {
            throw new IllegalArgumentException("El monto no puede ser negativo.");
        }
        if (codigoMoneda == null || !codigoMoneda.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("La moneda debe ser un código ISO 4217 de tres letras.");
        }
        this.monto = monto.setScale(2, RoundingMode.HALF_UP);
        this.codigoMoneda = codigoMoneda;
    }

    public Dinero sumar(Dinero otro) {
        if (!codigoMoneda.equals(otro.codigoMoneda)) {
            throw new IllegalArgumentException("No se pueden sumar monedas distintas.");
        }
        return new Dinero(monto.add(otro.monto), codigoMoneda);
    }

    public Dinero multiplicar(BigDecimal factor) {
        return new Dinero(monto.multiply(factor), codigoMoneda);
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public String getCodigoMoneda() {
        return codigoMoneda;
    }
}
