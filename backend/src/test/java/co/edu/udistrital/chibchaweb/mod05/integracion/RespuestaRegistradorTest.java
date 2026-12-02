package co.edu.udistrital.chibchaweb.mod05.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import org.junit.jupiter.api.Test;

class RespuestaRegistradorTest {

    private static final Fecha VENCIMIENTO = new Fecha(2027, 12, 2);

    @Test
    void laFechaDeVencimientoSoloAplicaALasAprobadas() {
        RespuestaRegistrador aprobada = new RespuestaRegistrador("SD-2026-000100", EstadoSolicitud.APROBADA, "1000",
                "Aprobada", VENCIMIENTO);
        assertTrue(aprobada.esAprobada());
        assertEquals(VENCIMIENTO, aprobada.getFechaVencimiento().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new RespuestaRegistrador("SD-2026-000100",
                EstadoSolicitud.RECHAZADA, "2000", "Rechazada", VENCIMIENTO));
        assertThrows(IllegalArgumentException.class, () -> new RespuestaRegistrador("SD-2026-000100",
                EstadoSolicitud.EN_TRAMITE, "1001", "En tramite", VENCIMIENTO));
    }

    @Test
    void sinFechaDeVencimientoSeAceptaEnCualquierEstado() {
        RespuestaRegistrador rechazada = new RespuestaRegistrador("SD-2026-000100", EstadoSolicitud.RECHAZADA, "2000",
                "Rechazada", null);
        assertFalse(rechazada.esAprobada());
        assertTrue(rechazada.getFechaVencimiento().isEmpty());
        assertTrue(new RespuestaRegistrador("SD-2026-000100", EstadoSolicitud.APROBADA, "1000", "Aprobada", null)
                .getFechaVencimiento().isEmpty());
    }
}
