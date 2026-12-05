package co.edu.udistrital.chibchaweb.mod01.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class ContratanteMediosPagoTest {

    private static TarjetaVisa tarjeta(String numero) {
        return new TarjetaVisa(numero, "LAURA GOMEZ", 12, FechaHora.ahora().getFecha().getAnio() + 2);
    }

    private static Cliente cliente() {
        return new Cliente(TipoDocumento.CC, "1020304050", "Laura", "Gomez", "Laura@Correo.co", "+573001234567",
                new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                tarjeta("4111111111111111"), new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
    }

    static void asignarId(MedioPago medio, int id) throws Exception {
        Field campo = MedioPago.class.getDeclaredField("id");
        campo.setAccessible(true);
        campo.set(medio, id);
    }

    @Test
    void elMedioVigenteEsElPrimeroValidoYEstaVacioSiVencieron() {
        Cliente cliente = cliente();
        cliente.agregarMedioPago(tarjeta("4012888888881881"));
        assertEquals("**** 1111", ((TarjetaCredito) cliente.obtenerMedioPagoVigente().orElseThrow())
                .obtenerNumeroEnmascarado());

        int anioPasado = FechaHora.ahora().getFecha().getAnio() - 1;
        Cliente vencido = new Cliente(TipoDocumento.CC, "1020304051", "Pedro", "Gomez", "pedro@correo.co",
                "+573001234567", new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa("4111111111111111", "PEDRO GOMEZ", 12, anioPasado),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        assertTrue(vencido.obtenerMedioPagoVigente().isEmpty());
        vencido.darDeBaja();
        assertTrue(vencido.obtenerMedioPagoVigente().isEmpty());
    }

    @Test
    void noRetiraElUnicoMedioDeUnPerfilActivo() throws Exception {
        Cliente cliente = cliente();
        asignarId(cliente.getMediosPago().get(0), 1);
        assertThrows(IllegalStateException.class, () -> cliente.retirarMedioPago(1));
        assertEquals(1, cliente.getMediosPago().size());
    }

    @Test
    void retiraUnMedioCuandoQuedaOtro() throws Exception {
        Cliente cliente = cliente();
        cliente.agregarMedioPago(tarjeta("4012888888881881"));
        asignarId(cliente.getMediosPago().get(0), 1);
        asignarId(cliente.getMediosPago().get(1), 2);
        cliente.retirarMedioPago(1);
        assertEquals(1, cliente.getMediosPago().size());
        assertEquals(2, cliente.getMediosPago().get(0).getId());
    }

    @Test
    void rechazaRetirarUnMedioQueNoExiste() {
        assertThrows(NoSuchElementException.class, () -> cliente().retirarMedioPago(99));
    }

    @Test
    void registraAutorizacionSoloSiCambiaLaVersion() {
        Cliente cliente = cliente();
        cliente.registrarAutorizacion(new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        assertEquals(1, cliente.getAutorizaciones().size());
        cliente.registrarAutorizacion(new AutorizacionTratamientoDatos("2027.1", FechaHora.ahora()));
        assertEquals(2, cliente.getAutorizaciones().size());
    }

    @Test
    void cambiaDireccionSoloSiEsValida() {
        Cliente cliente = cliente();
        assertThrows(IllegalArgumentException.class, () -> cliente.cambiarDireccion(new Direccion("x", "y", "z", "1", "CO")));
        assertEquals("Bogota", cliente.getDireccion().getCiudad());
    }
}
