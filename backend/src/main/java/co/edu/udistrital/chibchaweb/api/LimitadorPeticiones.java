package co.edu.udistrital.chibchaweb.api;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LimitadorPeticiones {

    static final String MENSAJE = "Demasiadas solicitudes. Intenta de nuevo más tarde.";

    private static final int MAXIMO_CLAVES = 10000;
    private static final int LARGO_MAXIMO_CORREO = 254;
    private static final long MINUTO = 60_000L;
    private static final long HORA = 60 * MINUTO;
    private static final String CABECERA_REENVIO = "X-Forwarded-For";

    private final ConcurrentHashMap<String, ArrayDeque<Long>> eventos = new ConcurrentHashMap<>();
    private final Semaphore permisosHash;
    private final int loginPorIp;
    private final int loginPorCorreo;
    private final int recuperacionPorIp;
    private final int recuperacionPorCorreo;
    private final int restablecerPorIp;
    private final int registroPorIp;

    public LimitadorPeticiones(@Value("${chibchaweb.limite.login-ip-por-minuto:10}") int loginPorIp,
                               @Value("${chibchaweb.limite.login-ip-correo-por-15-minutos:10}") int loginPorCorreo,
                               @Value("${chibchaweb.limite.recuperacion-ip-por-minuto:5}") int recuperacionPorIp,
                               @Value("${chibchaweb.limite.recuperacion-correo-por-minuto:1}") int recuperacionPorCorreo,
                               @Value("${chibchaweb.limite.restablecer-ip-por-minuto:10}") int restablecerPorIp,
                               @Value("${chibchaweb.limite.registro-ip-por-hora:5}") int registroPorIp,
                               @Value("${chibchaweb.limite.hash-concurrentes:8}") int hashConcurrentes) {
        this.loginPorIp = loginPorIp;
        this.loginPorCorreo = loginPorCorreo;
        this.recuperacionPorIp = recuperacionPorIp;
        this.recuperacionPorCorreo = recuperacionPorCorreo;
        this.restablecerPorIp = restablecerPorIp;
        this.registroPorIp = registroPorIp;
        this.permisosHash = new Semaphore(hashConcurrentes);
    }

    public void exigirLogin(HttpServletRequest peticion, String correo) {
        String ip = direccion(peticion);
        exigir("login-ip:" + ip, loginPorIp, MINUTO);
        exigir("login-ip-correo:" + ip + "|" + normalizar(correo), loginPorCorreo, 15 * MINUTO);
    }

    public void exigirRecuperacion(HttpServletRequest peticion, String correo) {
        exigir("recuperacion-ip:" + direccion(peticion), recuperacionPorIp, MINUTO);
        exigir("recuperacion-correo:" + normalizar(correo), recuperacionPorCorreo, MINUTO);
    }

    public void exigirRestablecer(HttpServletRequest peticion) {
        exigir("restablecer-ip:" + direccion(peticion), restablecerPorIp, MINUTO);
    }

    public void exigirRegistro(HttpServletRequest peticion) {
        exigir("registro-ip:" + direccion(peticion), registroPorIp, HORA);
    }

    public <T> T conPermisoHash(Supplier<T> calculo) {
        if (!permisosHash.tryAcquire()) {
            throw rechazo();
        }
        try {
            return calculo.get();
        } finally {
            permisosHash.release();
        }
    }

    static String direccion(HttpServletRequest peticion) {
        String remota = peticion.getRemoteAddr();
        if (remota == null) {
            return "desconocida";
        }
        if (esLoopback(remota)) {
            String reenviado = peticion.getHeader(CABECERA_REENVIO);
            if (reenviado != null && !reenviado.isBlank()) {
                String[] entradas = reenviado.split(",");
                String ultima = entradas[entradas.length - 1].trim();
                if (!ultima.isEmpty() && ultima.length() <= 45) {
                    return ultima;
                }
            }
        }
        return remota;
    }

    private static boolean esLoopback(String direccion) {
        if (!direccion.matches("[0-9a-fA-F:.]+")) {
            return false;
        }
        try {
            return InetAddress.getByName(direccion).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    private static String normalizar(String correo) {
        String valor = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        return valor.length() > LARGO_MAXIMO_CORREO ? valor.substring(0, LARGO_MAXIMO_CORREO) : valor;
    }

    void exigir(String clave, int maximo, long ventanaMs) {
        long ahora = System.currentTimeMillis();
        if (!eventos.containsKey(clave) && eventos.size() >= MAXIMO_CLAVES) {
            limpiar();
            if (eventos.size() >= MAXIMO_CLAVES) {
                throw rechazo();
            }
        }
        ArrayDeque<Long> cola = eventos.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (cola) {
            while (!cola.isEmpty() && ahora - cola.peekFirst() >= ventanaMs) {
                cola.pollFirst();
            }
            if (cola.size() >= maximo) {
                throw rechazo();
            }
            cola.addLast(ahora);
        }
    }

    @Scheduled(fixedDelay = 60_000L, initialDelay = 60_000L)
    void limpiar() {
        long ahora = System.currentTimeMillis();
        eventos.entrySet().removeIf(entrada -> {
            ArrayDeque<Long> cola = entrada.getValue();
            synchronized (cola) {
                return cola.isEmpty() || ahora - cola.peekLast() >= HORA;
            }
        });
    }

    private static ResponseStatusException rechazo() {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, MENSAJE);
    }
}
