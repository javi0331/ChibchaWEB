package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Dinero {

    public static final int ESCALA_MONTO_DOS_DECIMALES_HALF_UP = 2;
    public static final RoundingMode REDONDEO_MONTO_HALF_UP = RoundingMode.HALF_UP;
    private static final String MONEDA_PESOS = "COP";
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final long LIMITE_ENTERO_LETRAS = 1_000_000_000_000L;
    private static final String[] UNIDADES = {"CERO", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO",
            "NUEVE", "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE", "DIECIOCHO",
            "DIECINUEVE", "VEINTE", "VEINTIUNO", "VEINTIDÓS", "VEINTITRÉS", "VEINTICUATRO", "VEINTICINCO",
            "VEINTISÉIS", "VEINTISIETE", "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] DECENAS = {"", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA",
            "OCHENTA", "NOVENTA"};
    private static final String[] CENTENAS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS",
            "QUINIENTOS", "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};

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
        this.monto = monto.setScale(ESCALA_MONTO_DOS_DECIMALES_HALF_UP, REDONDEO_MONTO_HALF_UP);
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

    public String enLetras() {
        if (!MONEDA_PESOS.equals(codigoMoneda)) {
            throw new IllegalStateException("El valor en letras solo está disponible para pesos colombianos (COP).");
        }
        BigDecimal entero = monto.setScale(0, RoundingMode.DOWN);
        if (entero.compareTo(BigDecimal.valueOf(LIMITE_ENTERO_LETRAS)) >= 0) {
            throw new IllegalStateException("El monto excede el límite para escribirlo en letras.");
        }
        long pesos = entero.longValueExact();
        int centavos = monto.subtract(entero).multiply(CIEN).intValueExact();
        StringBuilder texto = new StringBuilder(pesos == 1 ? "UN" : apocopar(palabras(pesos)));
        if (pesos == 0) {
            texto = new StringBuilder("CERO");
        }
        if (pesos != 0 && pesos % 1_000_000 == 0) {
            texto.append(" DE");
        }
        texto.append(pesos == 1 ? " PESO" : " PESOS");
        if (centavos > 0) {
            texto.append(" CON ").append(centavos == 1 ? "UN" : apocopar(palabras(centavos)))
                    .append(centavos == 1 ? " CENTAVO" : " CENTAVOS");
        }
        return texto.append(" M/CTE").toString();
    }

    private static String palabras(long numero) {
        if (numero < 1000) {
            return palabrasMenorDeMil((int) numero);
        }
        if (numero < 1_000_000) {
            long miles = numero / 1000;
            String cabeza = miles == 1 ? "MIL" : apocopar(palabrasMenorDeMil((int) miles)) + " MIL";
            long resto = numero % 1000;
            return resto == 0 ? cabeza : cabeza + " " + palabrasMenorDeMil((int) resto);
        }
        long millones = numero / 1_000_000;
        String cabeza = millones == 1 ? "UN MILLÓN" : apocopar(palabras(millones)) + " MILLONES";
        long resto = numero % 1_000_000;
        return resto == 0 ? cabeza : cabeza + " " + palabras(resto);
    }

    private static String palabrasMenorDeMil(int numero) {
        if (numero == 0) {
            return "";
        }
        if (numero == 100) {
            return "CIEN";
        }
        int centena = numero / 100;
        int resto = numero % 100;
        StringBuilder texto = new StringBuilder(CENTENAS[centena]);
        if (resto == 0) {
            return texto.toString();
        }
        if (centena > 0) {
            texto.append(' ');
        }
        if (resto < 30) {
            return texto.append(UNIDADES[resto]).toString();
        }
        texto.append(DECENAS[resto / 10]);
        if (resto % 10 != 0) {
            texto.append(" Y ").append(UNIDADES[resto % 10]);
        }
        return texto.toString();
    }

    private static String apocopar(String texto) {
        if (texto.endsWith("VEINTIUNO")) {
            return texto.substring(0, texto.length() - "VEINTIUNO".length()) + "VEINTIÚN";
        }
        if (texto.endsWith("UNO")) {
            return texto.substring(0, texto.length() - "UNO".length()) + "UN";
        }
        return texto;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public String getCodigoMoneda() {
        return codigoMoneda;
    }
}
