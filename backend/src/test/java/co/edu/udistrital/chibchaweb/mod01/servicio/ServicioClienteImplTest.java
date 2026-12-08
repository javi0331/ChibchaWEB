package co.edu.udistrital.chibchaweb.mod01.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoContratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoDominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioClienteImplTest {

    private RepositorioCliente repositorio;
    private ServicioClienteImpl servicio;
    private ServicioControlAcceso controlAcceso;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioCliente.class);
        controlAcceso = mock(ServicioControlAcceso.class);
        servicio = new ServicioClienteImpl(repositorio, java.util.List.of(), controlAcceso);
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
    void rechazaRegistrarDosVecesLaMismaTarjeta() throws Exception {
        Cliente c = existente(0);
        assertThrows(IllegalStateException.class, () -> servicio.agregarMedioPago(7, tarjeta("4111111111111111")));
        assertEquals(1, c.getMediosPago().size());
        verify(repositorio, never()).actualizar(any());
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

    private SitioWeb sitioDe(Cliente c, String nombre) {
        PaqueteHosting paquete = new PaqueteHosting("Chibcha-Oro", "Pymes");
        PlanPago plan = new PlanPago("Mensual", 1);
        SitioWeb sitio = new SitioWeb(nombre, Plataforma.UNIX, paquete, plan, new Fecha(2026, 12, 1));
        c.agregarSitioWeb(sitio);
        return sitio;
    }

    private static Dominio dominioActivo() {
        return new Dominio("tienda.com.co", new Fecha(2026, 1, 1), new Fecha(2027, 1, 1));
    }

    private ServicioClienteImpl servicioCon(RestriccionBajaCliente... restricciones) {
        return new ServicioClienteImpl(repositorio, java.util.List.of(restricciones), controlAcceso);
    }

    @Test
    void daDeBajaAlClienteSinImpedimentosYDestruyeSusMediosDePago() throws Exception {
        Cliente c = existente(0);
        RestriccionBajaCliente libre = mock(RestriccionBajaCliente.class);
        when(libre.obtenerImpedimento(7)).thenReturn(Optional.empty());
        servicioCon(libre).darDeBaja(7);
        assertEquals(EstadoContratante.INACTIVO, c.getEstado());
        assertTrue(c.getMediosPago().isEmpty());
        verify(libre).obtenerImpedimento(7);
        verify(controlAcceso).desactivarCuenta(7, TipoTitular.CONTRATANTE);
        verify(repositorio).actualizar(c);
    }

    @Test
    void daDeBajaConLaListaDeRestriccionesVacia() throws Exception {
        Cliente c = existente(0);
        servicio.darDeBaja(7);
        assertEquals(EstadoContratante.INACTIVO, c.getEstado());
    }

    @Test
    void unImpedimentoDeUnaRestriccionDetieneLaBaja() throws Exception {
        Cliente c = existente(0);
        RestriccionBajaCliente cobros = mock(RestriccionBajaCliente.class);
        when(cobros.obtenerImpedimento(7)).thenReturn(Optional.of("Tienes cobros pendientes."));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> servicioCon(cobros).darDeBaja(7));
        assertEquals("Tienes cobros pendientes.", e.getMessage());
        assertEquals(EstadoContratante.ACTIVO, c.getEstado());
        assertEquals(1, c.getMediosPago().size());
        verify(repositorio, never()).actualizar(any());
        verify(controlAcceso, never()).desactivarCuenta(any(), any());
    }

    @Test
    void losDominiosActivosDetienenLaBaja() throws Exception {
        Cliente c = existente(0);
        SitioWeb sitio = sitioDe(c, "tienda");
        sitio.agregarDominio(dominioActivo());
        assertThrows(IllegalStateException.class, () -> servicio.darDeBaja(7));
        sitio.darDeBaja();
        assertThrows(IllegalStateException.class, () -> servicio.darDeBaja(7));
        assertEquals(EstadoContratante.ACTIVO, c.getEstado());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void unDominioNoActivoNoImpideLaBaja() throws Exception {
        Cliente c = existente(0);
        SitioWeb sitio = sitioDe(c, "tienda");
        Dominio dominio = dominioActivo();
        dominio.cambiarEstado(EstadoDominio.CANCELADO);
        sitio.agregarDominio(dominio);
        sitio.darDeBaja();
        servicio.darDeBaja(7);
        assertEquals(EstadoContratante.INACTIVO, c.getEstado());
    }

    @Test
    void losSitiosVigentesDetienenLaBaja() throws Exception {
        Cliente c = existente(0);
        sitioDe(c, "tienda");
        assertThrows(IllegalStateException.class, () -> servicio.darDeBaja(7));
        assertEquals(EstadoContratante.ACTIVO, c.getEstado());
    }

    @Test
    void noDaDeBajaAUnClienteInexistenteNiYaInactivo() throws Exception {
        when(repositorio.buscarPorId(99)).thenReturn(Optional.empty());
        assertThrows(java.util.NoSuchElementException.class, () -> servicio.darDeBaja(99));
        Cliente c = existente(0);
        servicio.darDeBaja(7);
        assertThrows(IllegalStateException.class, () -> servicio.darDeBaja(7));
    }
}
