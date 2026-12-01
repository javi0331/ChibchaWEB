package co.edu.udistrital.chibchaweb.mod01.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioClienteImplTest {

    private RepositorioCliente repositorio;
    private ServicioClienteImpl servicio;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioCliente.class);
        servicio = new ServicioClienteImpl(repositorio);
        when(repositorio.buscarPorDocumento(any(), any())).thenReturn(Optional.empty());
        when(repositorio.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static Direccion direccionValida() {
        return new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO");
    }

    private static TarjetaVisa tarjeta(String numero) {
        return new TarjetaVisa(numero, "LAURA GOMEZ", 12, FechaHora.ahora().getFecha().getAnio() + 2);
    }

    private static Cliente cliente(Direccion direccion, TarjetaVisa tarjeta) {
        return new Cliente(TipoDocumento.CC, "1020304050", "Laura", "Gomez", "Laura@Correo.co", "+573001234567",
                direccion, tarjeta, new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
    }

    @Test
    void creaElClienteValido() {
        Cliente nuevo = cliente(direccionValida(), tarjeta("4111111111111111"));
        assertSame(nuevo, servicio.crear(nuevo));
        verify(repositorio).guardar(nuevo);
        assertEquals("laura@correo.co", nuevo.getCorreo());
        assertEquals(1, nuevo.getAutorizaciones().size());
        assertEquals(1, nuevo.getMediosPago().size());
        assertSame(nuevo, nuevo.getMediosPago().get(0).getTitular());
    }

    @Test
    void rechazaDireccionInvalida() {
        Cliente nuevo = cliente(new Direccion("Calle", "B", "C", "12", "CO"), tarjeta("4111111111111111"));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(nuevo));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaMedioDePagoInvalido() {
        Cliente nuevo = cliente(direccionValida(), tarjeta("4111111111111112"));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(nuevo));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaDocumentoYaRegistrado() {
        Cliente nuevo = cliente(direccionValida(), tarjeta("4111111111111111"));
        when(repositorio.buscarPorDocumento(TipoDocumento.CC, "1020304050")).thenReturn(Optional.of(nuevo));
        assertThrows(IllegalStateException.class, () -> servicio.crear(nuevo));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void elClienteExigeMedioDePagoYAutorizacion() {
        AutorizacionTratamientoDatos autorizacion = new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora());
        assertThrows(IllegalArgumentException.class, () -> new Cliente(TipoDocumento.CC, "1020304050", "L", "G",
                "a@b.co", "+573001234567", direccionValida(), null, autorizacion));
        assertThrows(IllegalArgumentException.class, () -> new Cliente(TipoDocumento.CC, "1020304050", "L", "G",
                "a@b.co", "+573001234567", direccionValida(), tarjeta("4111111111111111"), null));
    }

    private static void asignarIdMedio(co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago medio, int id) throws Exception {
        java.lang.reflect.Field campo = co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago.class.getDeclaredField("id");
        campo.setAccessible(true);
        campo.set(medio, id);
    }

    private Cliente existente(int idTarjetas) throws Exception {
        Cliente c = cliente(direccionValida(), tarjeta("4111111111111111"));
        java.lang.reflect.Field id = co.edu.udistrital.chibchaweb.mod01.dominio.Contratante.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(c, 7);
        when(repositorio.buscarPorId(7)).thenReturn(Optional.of(c));
        when(repositorio.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        return c;
    }

    @Test
    void actualizaUnClienteValido() throws Exception {
        Cliente c = existente(0);
        c.actualizarNombres("Laura Maria", "Gomez");
        assertSame(c, servicio.actualizar(c));
        verify(repositorio).actualizar(c);
    }

    @Test
    void noActualizaConNombresVaciosNiClienteSinId() throws Exception {
        Cliente c = existente(0);
        c.actualizarNombres(" ", "Gomez");
        assertThrows(IllegalArgumentException.class, () -> servicio.actualizar(c));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.actualizar(cliente(direccionValida(), tarjeta("4111111111111111"))));
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void agregaUnaTarjetaValidaYRechazaUnaInvalida() throws Exception {
        Cliente c = existente(0);
        servicio.agregarMedioPago(7, tarjeta("4012888888881881"));
        assertEquals(2, c.getMediosPago().size());
        verify(repositorio).actualizar(c);
        assertThrows(IllegalArgumentException.class, () -> servicio.agregarMedioPago(7, tarjeta("4111111111111112")));
        assertEquals(2, c.getMediosPago().size());
    }

    @Test
    void noAgregaTarjetaAUnClienteInexistente() {
        when(repositorio.buscarPorId(99)).thenReturn(Optional.empty());
        assertThrows(java.util.NoSuchElementException.class, () -> servicio.agregarMedioPago(99, tarjeta("4111111111111111")));
        assertThrows(java.util.NoSuchElementException.class, () -> servicio.retirarMedioPago(99, 1));
    }

    @Test
    void noRetiraLaUnicaTarjetaDelClienteActivo() throws Exception {
        Cliente c = existente(0);
        asignarIdMedio(c.getMediosPago().get(0), 5);
        assertThrows(IllegalStateException.class, () -> servicio.retirarMedioPago(7, 5));
        verify(repositorio, never()).actualizar(any());
    }
}
