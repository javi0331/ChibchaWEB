package co.edu.udistrital.chibchaweb.mod01.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DominioTest {

    private static Dominio dominio(String nombre) {
        return new Dominio(nombre, new Fecha(2026, 1, 1), new Fecha(2027, 1, 1));
    }

    private static Cliente cliente() {
        return new Cliente(TipoDocumento.CC, "123456", "Ana", "Perez", "ana@correo.co", "+573001112233",
                new Direccion("Calle 1 # 2-3", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa("4111111111111111", "ANA PEREZ", 12, 2035),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
    }

    private static SitioWeb sitio(String nombre) {
        return new SitioWeb(nombre, Plataforma.UNIX, new PaqueteHosting("Oro", "Pymes"), new PlanPago("Mensual", 1),
                new Fecha(2026, 12, 1));
    }

    @Test
    void naceActivoConNombreEnMinusculasYExtension() {
        Dominio d = dominio("Tienda.COM.co");
        assertEquals("tienda.com.co", d.getNombre());
        assertEquals(".com.co", d.obtenerExtension());
        assertTrue(d.estaActivo());
        d.cambiarEstado(EstadoDominio.VENCIDO);
        assertFalse(d.estaActivo());
    }

    @Test
    void rechazaNombreCortoYVigenciaInvertida() {
        assertThrows(IllegalArgumentException.class, () -> dominio("a.c"));
        assertThrows(IllegalArgumentException.class,
                () -> new Dominio("tienda.co", new Fecha(2027, 1, 1), new Fecha(2026, 1, 1)));
    }

    @Test
    void elClienteDetectaDominiosActivosEnCualquierSitio() {
        Cliente c = cliente();
        SitioWeb uno = sitio("uno");
        SitioWeb dos = sitio("dos");
        c.agregarSitioWeb(uno);
        c.agregarSitioWeb(dos);
        assertFalse(c.tieneDominiosActivos());
        Dominio cancelado = dominio("viejo.co");
        cancelado.cambiarEstado(EstadoDominio.CANCELADO);
        uno.agregarDominio(cancelado);
        assertFalse(c.tieneDominiosActivos());
        dos.agregarDominio(dominio("nuevo.co"));
        assertTrue(c.tieneDominiosActivos());
    }

    @Test
    void elSitioRetiraUnDominioPorId() {
        SitioWeb s = sitio("uno");
        Dominio d = dominio("tienda.co");
        ReflectionTestUtils.setField(d, "id", 3);
        s.agregarDominio(d);
        assertThrows(NoSuchElementException.class, () -> s.retirarDominio(4));
        s.retirarDominio(3);
        assertTrue(s.getDominios().isEmpty());
    }

    @Test
    void laBajaDelContratanteDestruyeSusMediosDePagoYNoSeRepite() {
        Cliente c = cliente();
        c.darDeBaja();
        assertFalse(c.estaActivo());
        assertTrue(c.getMediosPago().isEmpty());
        assertThrows(IllegalStateException.class, c::darDeBaja);
    }

    @Test
    void laBajaDelSitioNoSeRepite() {
        SitioWeb s = sitio("uno");
        s.darDeBaja();
        assertEquals(EstadoSitioWeb.DADO_DE_BAJA, s.getEstado());
        assertThrows(IllegalStateException.class, s::darDeBaja);
        assertThrows(IllegalStateException.class, () -> s.agregarDominio(dominio("tienda.co")));
    }
}
