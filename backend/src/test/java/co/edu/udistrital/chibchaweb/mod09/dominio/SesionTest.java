package co.edu.udistrital.chibchaweb.mod09.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.junit.jupiter.api.Test;

class SesionTest {

    private final FechaHora inicio = new FechaHora(new Fecha(2026, 12, 1), 10, 0, 0);

    @Test
    void estaActivaSinCierreYAntesDelVencimiento() {
        Sesion sesion = new Sesion("t", inicio, inicio.sumarMinutos(15));
        assertTrue(sesion.estaActiva(inicio));
        assertTrue(sesion.estaActiva(inicio.sumarMinutos(14)));
    }

    @Test
    void dejaDeEstarActivaEnElInstanteDelVencimiento() {
        Sesion sesion = new Sesion("t", inicio, inicio.sumarMinutos(15));
        assertFalse(sesion.estaActiva(inicio.sumarMinutos(15)));
        assertFalse(sesion.estaActiva(inicio.sumarMinutos(16)));
    }

    @Test
    void cerradaNoEstaActivaYElCierreNoSeSobrescribe() {
        Sesion sesion = new Sesion("t", inicio, inicio.sumarMinutos(15));
        sesion.cerrar(inicio.sumarMinutos(2));
        sesion.cerrar(inicio.sumarMinutos(5));
        assertFalse(sesion.estaActiva(inicio.sumarMinutos(3)));
        assertEquals(inicio.sumarMinutos(2), sesion.getCierre());
    }
}
