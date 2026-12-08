package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.BaseDatosNoDisponible;
import co.edu.udistrital.chibchaweb.mod09.dominio.OperacionPendienteSincronizacion;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.math.BigDecimal;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLTimeoutException;
import java.sql.SQLTransientConnectionException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public abstract class RepositorioConContingencia {

    private static final Logger REGISTRO = LoggerFactory.getLogger(RepositorioConContingencia.class);
    private static final String MENSAJE_NO_DISPONIBLE = "El servicio no esta disponible en este momento. Intenta de nuevo mas tarde.";

    private static final HibernateJpaDialect TRADUCTOR = new HibernateJpaDialect();
    private static final Object MARCA_CAIDA = new Object();

    protected static final ObjectMapper JSON = new ObjectMapper();

    private final GestorArchivoContingencia gestor;
    private final Integer tiempoMaximoEsperaSegundos;
    private final EntityManager entityManager;

    protected RepositorioConContingencia(GestorArchivoContingencia gestor, Integer tiempoMaximoEsperaSegundos,
                                         EntityManager entityManager) {
        this.gestor = gestor;
        this.tiempoMaximoEsperaSegundos = tiempoMaximoEsperaSegundos;
        this.entityManager = entityManager;
    }

    public abstract String obtenerEntidad();

    public abstract Boolean reintegrar(RegistroContingencia registro);

    public Integer getTiempoMaximoEsperaSegundos() {
        return tiempoMaximoEsperaSegundos;
    }

    protected String registrarPendiente(TipoOperacion tipoOperacion, String contenido) {
        return gestor.escribir(obtenerEntidad(), tipoOperacion, contenido)
                .map(RegistroContingencia::getIdOperacion)
                .orElseThrow(() -> new BaseDatosNoDisponible(MENSAJE_NO_DISPONIBLE));
    }

    protected <T> T escribir(Supplier<T> operacion, TipoOperacion tipoOperacion, Supplier<String> contenido) {
        if (caidaDetectadaEnTransaccion()) {
            throw new OperacionPendienteSincronizacion(registrarPendiente(tipoOperacion,
                    serializar(contenido, new BaseDatosNoDisponible(MENSAJE_NO_DISPONIBLE))));
        }
        try {
            T resultado = operacion.get();
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                entityManager.flush();
            }
            return resultado;
        } catch (RuntimeException e) {
            RuntimeException error = traducir(e);
            if (!esCaida(error)) {
                throw error;
            }
            recordarCaidaEnTransaccion();
            REGISTRO.warn("Base de datos no disponible en {} ({}); la operacion pasa al archivo de contingencia.",
                    obtenerEntidad(), error.getClass().getSimpleName());
            throw new OperacionPendienteSincronizacion(registrarPendiente(tipoOperacion, serializar(contenido, error)));
        }
    }

    protected <T> T leer(Supplier<T> operacion) {
        if (caidaDetectadaEnTransaccion()) {
            throw new BaseDatosNoDisponible(MENSAJE_NO_DISPONIBLE);
        }
        try {
            return operacion.get();
        } catch (RuntimeException e) {
            if (!esCaida(e)) {
                throw e;
            }
            recordarCaidaEnTransaccion();
            throw new BaseDatosNoDisponible(MENSAJE_NO_DISPONIBLE, e);
        }
    }

    protected <T> T leerOmitiendoCaida(Supplier<T> operacion, T valorSiCaida) {
        if (caidaDetectadaEnTransaccion()) {
            return valorSiCaida;
        }
        try {
            return operacion.get();
        } catch (RuntimeException e) {
            if (!esCaida(e)) {
                throw e;
            }
            recordarCaidaEnTransaccion();
            REGISTRO.warn("Base de datos no disponible en {} ({}); la verificacion queda para la sincronizacion.",
                    obtenerEntidad(), e.getClass().getSimpleName());
            return valorSiCaida;
        }
    }

    private static boolean caidaDetectadaEnTransaccion() {
        return TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.hasResource(MARCA_CAIDA);
    }

    private static void recordarCaidaEnTransaccion() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()
                || TransactionSynchronizationManager.hasResource(MARCA_CAIDA)) {
            return;
        }
        TransactionSynchronizationManager.bindResource(MARCA_CAIDA, Boolean.TRUE);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                TransactionSynchronizationManager.unbindResourceIfPossible(MARCA_CAIDA);
            }
        });
    }

    private static RuntimeException traducir(RuntimeException error) {
        if (error instanceof PersistenceException persistencia) {
            DataAccessException traducido = TRADUCTOR.translateExceptionIfPossible(persistencia);
            return traducido != null ? traducido : error;
        }
        return error;
    }

    private static String serializar(Supplier<String> contenido, RuntimeException causa) {
        try {
            return contenido.get();
        } catch (RuntimeException e) {
            throw new BaseDatosNoDisponible(MENSAJE_NO_DISPONIBLE, causa);
        }
    }

    static boolean esSaturacionDelPool(Throwable error) {
        Set<Throwable> vistos = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable actual = error; actual != null && vistos.add(actual); actual = actual.getCause()) {
            if (actual instanceof SQLTransientConnectionException && actual.getCause() == null
                    && actual.getMessage() != null && actual.getMessage().contains("request timed out")) {
                return true;
            }
        }
        return false;
    }

    static boolean esCaida(Throwable error) {
        if (esSaturacionDelPool(error)) {
            return false;
        }
        Set<Throwable> vistos = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable actual = error; actual != null && vistos.add(actual); actual = actual.getCause()) {
            if (actual instanceof DataAccessResourceFailureException
                    || actual instanceof CannotCreateTransactionException
                    || actual instanceof CannotGetJdbcConnectionException
                    || actual instanceof QueryTimeoutException
                    || actual instanceof TransientDataAccessResourceException
                    || actual instanceof SQLTransientConnectionException
                    || actual instanceof SQLNonTransientConnectionException
                    || actual instanceof SQLTimeoutException
                    || actual instanceof ConnectException
                    || actual instanceof SocketTimeoutException) {
                return true;
            }
            if (actual instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
                return true;
            }
        }
        return false;
    }

    protected static ObjectNode objeto() {
        return JSON.createObjectNode();
    }

    protected static JsonNode leerJson(String contenido) {
        try {
            return JSON.readTree(contenido);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("El contenido del registro de contingencia no es valido.");
        }
    }

    protected static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor == null || valor.isNull() ? null : valor.asText();
    }

    protected static Integer entero(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor == null || valor.isNull() ? null : valor.asInt();
    }

    protected static ObjectNode requerido(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        if (valor == null || !valor.isObject()) {
            throw new IllegalArgumentException("Falta el campo " + campo + " en el registro de contingencia.");
        }
        return (ObjectNode) valor;
    }

    protected static void poner(ObjectNode nodo, String campo, Fecha fecha) {
        nodo.put(campo, fecha == null ? null : fecha.toString());
    }

    protected static void poner(ObjectNode nodo, String campo, FechaHora fechaHora) {
        nodo.put(campo, fechaHora == null ? null : fechaHora.toString());
    }

    protected static Fecha fecha(JsonNode nodo, String campo) {
        String valor = texto(nodo, campo);
        if (valor == null) {
            return null;
        }
        LocalDate fecha = LocalDate.parse(valor);
        return new Fecha(fecha.getYear(), fecha.getMonthValue(), fecha.getDayOfMonth());
    }

    protected static FechaHora fechaHora(JsonNode nodo, String campo) {
        String valor = texto(nodo, campo);
        if (valor == null) {
            return null;
        }
        OffsetDateTime momento = OffsetDateTime.parse(valor);
        return new FechaHora(new Fecha(momento.getYear(), momento.getMonthValue(), momento.getDayOfMonth()),
                momento.getHour(), momento.getMinute(), momento.getSecond());
    }

    protected static ObjectNode nodoDireccion(Direccion direccion) {
        ObjectNode nodo = objeto();
        nodo.put("lineaDireccion", direccion.getLineaDireccion());
        nodo.put("ciudad", direccion.getCiudad());
        nodo.put("region", direccion.getRegion());
        nodo.put("codigoPostal", direccion.getCodigoPostal());
        nodo.put("codigoPais", direccion.getCodigoPais());
        return nodo;
    }

    protected static Direccion direccion(JsonNode nodo) {
        return new Direccion(texto(nodo, "lineaDireccion"), texto(nodo, "ciudad"), texto(nodo, "region"),
                texto(nodo, "codigoPostal"), texto(nodo, "codigoPais"));
    }

    protected static ObjectNode nodoDinero(Dinero dinero) {
        ObjectNode nodo = objeto();
        nodo.put("monto", dinero.getMonto().toPlainString());
        nodo.put("moneda", dinero.getCodigoMoneda());
        return nodo;
    }

    protected static Dinero dinero(JsonNode nodo) {
        return new Dinero(new BigDecimal(texto(nodo, "monto")), texto(nodo, "moneda"));
    }
}
