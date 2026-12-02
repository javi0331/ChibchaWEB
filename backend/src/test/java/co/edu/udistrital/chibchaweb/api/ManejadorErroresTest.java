package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import co.edu.udistrital.chibchaweb.mod01.persistencia.ExcepcionConfiguracionCifrado;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class ManejadorErroresTest {

    private final ManejadorErrores manejador = new ManejadorErrores();

    @Test
    void laConfiguracionDelCifradoNoFiltraSuDetalle() {
        ResponseEntity<RespuestaError> r = manejador.configuracion(
                new ExcepcionConfiguracionCifrado("Falta configurar chibchaweb.cifrado.clave"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, r.getStatusCode());
        assertEquals("No se pudo completar la operacion", r.getBody().mensaje());
    }

    @Test
    void losConflictosDeNegocioConservanSuMensaje() {
        ResponseEntity<RespuestaError> r = manejador.estadoInvalido(new IllegalStateException("El sitio esta dado de baja."));
        assertEquals(HttpStatus.CONFLICT, r.getStatusCode());
        assertEquals("El sitio esta dado de baja.", r.getBody().mensaje());
    }
}
