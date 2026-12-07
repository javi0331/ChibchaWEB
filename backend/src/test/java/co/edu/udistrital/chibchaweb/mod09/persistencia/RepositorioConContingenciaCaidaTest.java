package co.edu.udistrital.chibchaweb.mod09.persistencia;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.ConnectException;
import java.sql.SQLTransientConnectionException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;

class RepositorioConContingenciaCaidaTest {

    private static final String TIEMPO = "HikariPool-1 - Connection is not available, request timed out after 5000ms.";

    @Test
    void laSaturacionDelPoolSinFalloDeConexionNoEsCaida() {
        SQLTransientConnectionException saturacion = new SQLTransientConnectionException(TIEMPO);
        assertTrue(RepositorioConContingencia.esSaturacionDelPool(new CannotGetJdbcConnectionException("pool", saturacion)));
        assertFalse(RepositorioConContingencia.esCaida(new CannotGetJdbcConnectionException("pool", saturacion)));
    }

    @Test
    void elTiempoAgotadoConUnFalloDeConexionComoCausaSiEsCaida() {
        SQLTransientConnectionException caida = new SQLTransientConnectionException(TIEMPO, new ConnectException("rechazada"));
        assertFalse(RepositorioConContingencia.esSaturacionDelPool(new CannotGetJdbcConnectionException("bd", caida)));
        assertTrue(RepositorioConContingencia.esCaida(new CannotGetJdbcConnectionException("bd", caida)));
        assertTrue(RepositorioConContingencia.esCaida(new DataAccessResourceFailureException("bd")));
    }
}
