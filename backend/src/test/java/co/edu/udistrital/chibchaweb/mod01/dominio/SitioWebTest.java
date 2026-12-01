package co.edu.udistrital.chibchaweb.mod01.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SitioWebTest {

    private final PlanPago trimestral = new PlanPago("Trimestral", 3);
    private final PaqueteHosting oro = new PaqueteHosting("Chibcha-Oro", "Pymes");

    @Test
    void creaElSitioActivoConElProximoCobroEnLaFechaDeContratacion() {
        Fecha hoy = new Fecha(2026, 12, 1);
        SitioWeb sitio = new SitioWeb("MiTienda", Plataforma.UNIX, oro, trimestral, hoy);
        assertEquals(EstadoSitioWeb.ACTIVO, sitio.getEstado());
        assertEquals(hoy, sitio.getFechaProximoCobro());
        assertEquals("mitienda", sitio.getNombre());
    }

    @Test
    void calculaElValorDelPeriodoConLaTarifaDelPlan() {
        oro.fijarTarifa(trimestral, new Dinero(new BigDecimal("139900"), "COP"), new Fecha(2026, 1, 1));
        SitioWeb sitio = new SitioWeb("tienda", Plataforma.WINDOWS, oro, trimestral, new Fecha(2026, 12, 1));
        Dinero valor = sitio.calcularValorPeriodo();
        assertEquals(new BigDecimal("139900.00"), valor.getMonto());
        assertEquals("COP", valor.getCodigoMoneda());
    }

    @Test
    void sinTarifaNoHayValorDelPeriodo() {
        SitioWeb sitio = new SitioWeb("tienda", Plataforma.UNIX, oro, trimestral, new Fecha(2026, 12, 1));
        assertThrows(IllegalStateException.class, sitio::calcularValorPeriodo);
    }

    @Test
    void fijarTarifaDosVecesActualizaLaExistente() {
        oro.fijarTarifa(trimestral, new Dinero(new BigDecimal("100"), "COP"), new Fecha(2026, 1, 1));
        oro.fijarTarifa(trimestral, new Dinero(new BigDecimal("200"), "COP"), new Fecha(2026, 6, 1));
        assertEquals(1, oro.getTarifas().size());
        assertEquals(new BigDecimal("200.00"), oro.obtenerTarifa(trimestral).orElseThrow().getValor().getMonto());
    }

    @Test
    void clienteAgregaElSitioYQuedaComoTitular() {
        Cliente cliente = new Cliente(TipoDocumento.CC, "123456", "Ana", "Perez", "ana@correo.co", "+573001112233",
                new Direccion("Calle 1 # 2-3", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa("4111111111111111", "ANA PEREZ", 12, 2035),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        SitioWeb sitio = new SitioWeb("tienda", Plataforma.UNIX, oro, trimestral, new Fecha(2026, 12, 1));
        cliente.agregarSitioWeb(sitio);
        assertTrue(cliente.getSitiosWeb().contains(sitio));
        assertEquals(cliente, sitio.getTitular());
    }

    @Test
    void dineroRechazaMontoNegativoYMonedaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> new Dinero(new BigDecimal("-1"), "COP"));
        assertThrows(IllegalArgumentException.class, () -> new Dinero(BigDecimal.ONE, "cop"));
    }

    @Test
    void cambiaPaquetePlanYPlataformaSoloSiEstanActivos() {
        SitioWeb sitio = new SitioWeb("tienda", Plataforma.UNIX, oro, trimestral, new Fecha(2026, 12, 1));
        PaqueteHosting plata = new PaqueteHosting("Chibcha-Plata", "Basico");
        PlanPago mensual = new PlanPago("Mensual", 1);
        sitio.cambiarPaquete(plata);
        sitio.cambiarPlan(mensual);
        sitio.cambiarPlataforma(Plataforma.WINDOWS);
        assertEquals(plata, sitio.getPaquete());
        assertEquals(mensual, sitio.getPlan());
        assertEquals(Plataforma.WINDOWS, sitio.getPlataforma());
        plata.desactivar();
        mensual.desactivar();
        assertThrows(IllegalArgumentException.class, () -> sitio.cambiarPaquete(plata));
        assertThrows(IllegalArgumentException.class, () -> sitio.cambiarPlan(mensual));
    }

    @Test
    void unSitioDadoDeBajaNoSeModifica() {
        SitioWeb sitio = new SitioWeb("tienda", Plataforma.UNIX, oro, trimestral, new Fecha(2026, 12, 1));
        sitio.darDeBaja();
        assertThrows(IllegalStateException.class, () -> sitio.cambiarPlataforma(Plataforma.WINDOWS));
        assertThrows(IllegalStateException.class, () -> sitio.cambiarPaquete(oro));
    }
}
