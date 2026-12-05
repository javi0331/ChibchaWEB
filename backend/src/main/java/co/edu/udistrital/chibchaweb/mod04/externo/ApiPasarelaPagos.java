package co.edu.udistrital.chibchaweb.mod04.externo;

import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class ApiPasarelaPagos {

    public static final String TERMINACION_APROBADA = "1111";
    public static final String TERMINACION_FONDOS_INSUFICIENTES = "0002";
    public static final String TERMINACION_NO_AUTORIZADA = "0005";
    public static final String TERMINACION_EN_VERIFICACION = "9999";
    public static final int CONSULTAS_PARA_RESOLVER = 2;

    private static final String APROBADO = "00";
    private static final String EN_VERIFICACION = "09";
    private static final String FONDOS_INSUFICIENTES = "51";
    private static final String NO_AUTORIZADA = "05";
    private static final String NO_ENCONTRADA = "25";

    private final Map<String, Transaccion> transacciones = new ConcurrentHashMap<>();

    private static final class Transaccion {

        private final String terminacion;
        private final String autorizacion;
        private final AtomicInteger consultas = new AtomicInteger();

        private Transaccion(String terminacion, String autorizacion) {
            this.terminacion = terminacion;
            this.autorizacion = autorizacion;
        }
    }

    public String autorizarCargo(String numeroTarjeta, Integer mesVencimiento, Integer anioVencimiento, double monto,
                                 String moneda, String referencia, String comercio) {
        if (numeroTarjeta == null || !numeroTarjeta.matches("[0-9]{13,19}")) {
            throw new IllegalArgumentException("La pasarela recibió un número de tarjeta inválido.");
        }
        if (referencia == null || referencia.isBlank() || comercio == null || comercio.isBlank()) {
            throw new IllegalArgumentException("La pasarela requiere referencia y comercio.");
        }
        if (!(monto > 0) || moneda == null || mesVencimiento == null || anioVencimiento == null) {
            throw new IllegalArgumentException("La pasarela recibió datos de cargo incompletos.");
        }
        String terminacion = numeroTarjeta.substring(numeroTarjeta.length() - 4);
        Transaccion transaccion = transacciones.computeIfAbsent(referencia,
                r -> new Transaccion(terminacion, derivarAutorizacion(r)));
        return responder(transaccion, false);
    }

    public String consultarTransaccion(String referencia, String comercio) {
        if (referencia == null || referencia.isBlank() || comercio == null || comercio.isBlank()) {
            throw new IllegalArgumentException("La pasarela requiere referencia y comercio.");
        }
        Transaccion transaccion = transacciones.get(referencia);
        if (transaccion == null) {
            return NO_ENCONTRADA + "||Transacción no encontrada.";
        }
        return responder(transaccion, true);
    }

    private static String responder(Transaccion transaccion, boolean esConsulta) {
        switch (transaccion.terminacion) {
            case TERMINACION_FONDOS_INSUFICIENTES:
                return FONDOS_INSUFICIENTES + "||Fondos insuficientes.";
            case TERMINACION_NO_AUTORIZADA:
                return NO_AUTORIZADA + "||Transacción no autorizada por el emisor.";
            case TERMINACION_EN_VERIFICACION:
                int consultas = esConsulta ? transaccion.consultas.incrementAndGet() : transaccion.consultas.get();
                if (consultas >= CONSULTAS_PARA_RESOLVER) {
                    return aprobado(transaccion);
                }
                return EN_VERIFICACION + "||Transacción en verificación por el emisor.";
            default:
                return aprobado(transaccion);
        }
    }

    private static String aprobado(Transaccion transaccion) {
        return APROBADO + "|" + transaccion.autorizacion + "|Transacción aprobada.";
    }

    private static String derivarAutorizacion(String referencia) {
        return String.format("AUT%06d", Math.floorMod(referencia.hashCode(), 1_000_000));
    }
}
