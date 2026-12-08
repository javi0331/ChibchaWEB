package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import org.junit.jupiter.api.Test;

class TarjetaConEspaciosTest {

    private static TarjetaCredito construir(String franquicia, String numero) {
        int anio = FechaHora.ahora().getFecha().getAnio() + 2;
        return ControladorCliente.tarjeta(franquicia, new DatosRegistroCliente.DatosTarjeta(franquicia, numero,
                "LAURA GOMEZ", 12, anio));
    }

    @Test
    void visaConEspaciosSeAcepta() {
        TarjetaCredito t = construir("VISA", "4111 1111 1111 1111");
        assertInstanceOf(TarjetaVisa.class, t);
        assertTrue(t.esValido());
        assertEquals("4111111111111111", t.obtenerNumeroCompleto());
    }

    @Test
    void mastercardConEspaciosYGuionesSeAcepta() {
        assertTrue(construir("MASTERCARD", "5306 9171 7498 7979").esValido());
        assertTrue(construir("MASTERCARD", "5306-9171-7498-7979").esValido());
        assertInstanceOf(TarjetaMastercard.class, construir("MASTERCARD", "5306 9171 7498 7979"));
    }

    @Test
    void mastercardDeLaSerieDosSeAcepta() {
        assertTrue(construir("MASTERCARD", "2223 0031 2200 3222").esValido());
        assertFalse(construir("MASTERCARD", "2221 0000 0000 0000").esValido());
        assertFalse(construir("MASTERCARD", "2721 0000 0000 0007").esValido());
    }

    @Test
    void dinersConEspaciosSeAcepta() {
        TarjetaCredito t = construir("DINERS", "3056 9309 0259 04");
        assertInstanceOf(TarjetaDiners.class, t);
        assertTrue(t.esValido());
        assertEquals("30569309025904", t.obtenerNumeroCompleto());
    }
}
