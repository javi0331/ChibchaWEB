package co.edu.udistrital.chibchaweb.mod01.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioSitioWebImplTest {

    private RepositorioSitioWeb repositorioSitio;
    private RepositorioCliente repositorioCliente;
    private ServicioSitioWebImpl servicio;
    private Cliente cliente;
    private PaqueteHosting paquete;
    private PlanPago plan;
    private RepositorioPaqueteHosting repositorioPaquete;
    private RepositorioPlanPago repositorioPlan;

    @BeforeEach
    void preparar() {
        repositorioSitio = mock(RepositorioSitioWeb.class);
        repositorioCliente = mock(RepositorioCliente.class);
        repositorioPaquete = mock(RepositorioPaqueteHosting.class);
        repositorioPlan = mock(RepositorioPlanPago.class);
        servicio = new ServicioSitioWebImpl(repositorioSitio, repositorioCliente, repositorioPaquete, repositorioPlan);
        cliente = new Cliente(TipoDocumento.CC, "123456", "Ana", "Perez", "ana@correo.co", "+573001112233",
                new Direccion("Calle 1 # 2-3", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa("4111111111111111", "ANA PEREZ", 12, 2035),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        paquete = new PaqueteHosting("Chibcha-Oro", "Pymes");
        plan = new PlanPago("Mensual", 1);
        paquete.fijarTarifa(plan, new Dinero(new BigDecimal("49900"), "COP"), new Fecha(2026, 1, 1));
        when(repositorioCliente.buscarPorId(1)).thenReturn(Optional.of(cliente));
        when(repositorioSitio.buscarPorCliente(1)).thenReturn(List.of());
        when(repositorioSitio.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private SitioWeb sitio(String nombre) {
        return new SitioWeb(nombre, Plataforma.UNIX, paquete, plan, new Fecha(2026, 12, 1));
    }

    @Test
    void registraAsociaAlClienteYGuarda() {
        SitioWeb guardado = servicio.registrar(1, sitio("tienda"));
        assertEquals(cliente, guardado.getTitular());
        assertEquals(1, cliente.getSitiosWeb().size());
        verify(repositorioSitio).guardar(guardado);
    }

    @Test
    void rechazaNombreRepetidoDelMismoCliente() {
        when(repositorioSitio.buscarPorCliente(1)).thenReturn(List.of(sitio("tienda")));
        assertThrows(IllegalStateException.class, () -> servicio.registrar(1, sitio("Tienda")));
        verify(repositorioSitio, never()).guardar(any());
    }

    @Test
    void rechazaClienteInexistenteYPaqueteInactivo() {
        assertThrows(NoSuchElementException.class, () -> servicio.registrar(9, sitio("tienda")));
        paquete.desactivar();
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(1, sitio("tienda")));
    }

    @Test
    void rechazaCombinacionSinTarifa() {
        PlanPago otro = new PlanPago("Anual", 12);
        SitioWeb sinTarifa = new SitioWeb("tienda", Plataforma.UNIX, paquete, otro, new Fecha(2026, 12, 1));
        assertThrows(IllegalStateException.class, () -> servicio.registrar(1, sinTarifa));
    }

    @Test
    void actualizaUnSitioExistente() {
        SitioWeb sitio = sitio("tienda");
        when(repositorioSitio.buscarPorId(any())).thenReturn(Optional.of(sitio));
        when(repositorioSitio.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        org.springframework.test.util.ReflectionTestUtils.setField(sitio, "id", 5);
        sitio.cambiarPlataforma(Plataforma.WINDOWS);
        assertEquals(Plataforma.WINDOWS, servicio.actualizar(sitio).getPlataforma());
        verify(repositorioSitio).actualizar(sitio);
    }

    @Test
    void noActualizaUnSitioDadoDeBajaNiInexistente() {
        SitioWeb sitio = sitio("tienda");
        org.springframework.test.util.ReflectionTestUtils.setField(sitio, "id", 5);
        when(repositorioSitio.buscarPorId(5)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.actualizar(sitio));
        sitio.darDeBaja();
        when(repositorioSitio.buscarPorId(5)).thenReturn(Optional.of(sitio));
        assertThrows(IllegalStateException.class, () -> servicio.actualizar(sitio));
        verify(repositorioSitio, never()).actualizar(any());
    }

    @Test
    void daDeBajaUnSitioYConservaSuHistorico() {
        SitioWeb sitio = sitio("tienda");
        Dominio dominio = new Dominio("tienda.com.co", new Fecha(2026, 1, 1), new Fecha(2027, 1, 1));
        sitio.agregarDominio(dominio);
        when(repositorioSitio.buscarPorId(5)).thenReturn(Optional.of(sitio));
        when(repositorioSitio.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        servicio.darDeBaja(5);
        assertEquals(EstadoSitioWeb.DADO_DE_BAJA, sitio.getEstado());
        assertEquals(1, sitio.getDominios().size());
        assertEquals("tienda", sitio.getNombre());
        verify(repositorioSitio).actualizar(sitio);
    }

    @Test
    void noDaDeBajaUnSitioInexistenteNiYaDadoDeBaja() {
        when(repositorioSitio.buscarPorId(9)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.darDeBaja(9));
        SitioWeb sitio = sitio("tienda");
        sitio.darDeBaja();
        when(repositorioSitio.buscarPorId(5)).thenReturn(Optional.of(sitio));
        assertThrows(IllegalStateException.class, () -> servicio.darDeBaja(5));
        verify(repositorioSitio, never()).actualizar(any());
    }

    private SitioWeb sitioGuardado(int id, String nombre) {
        SitioWeb sitio = sitio(nombre);
        org.springframework.test.util.ReflectionTestUtils.setField(sitio, "id", id);
        return sitio;
    }

    @Test
    void rechazaModificarUnSitioAjeno() {
        when(repositorioSitio.buscarPorCliente(2)).thenReturn(List.of());
        assertThrows(NoSuchElementException.class,
                () -> servicio.actualizar(2, 5, null, null, Plataforma.WINDOWS));
        verify(repositorioSitio, never()).actualizar(any());
    }

    @Test
    void rechazaPaqueteOPlanInactivoAlModificar() {
        SitioWeb sitio = sitioGuardado(5, "tienda");
        when(repositorioSitio.buscarPorCliente(1)).thenReturn(List.of(sitio));
        PaqueteHosting inactivo = new PaqueteHosting("Chibcha-Viejo", "Antiguo");
        inactivo.desactivar();
        PlanPago planInactivo = new PlanPago("Semestral", 6);
        planInactivo.desactivar();
        when(repositorioPaquete.buscarPorId(7)).thenReturn(Optional.of(inactivo));
        when(repositorioPlan.buscarPorId(8)).thenReturn(Optional.of(planInactivo));
        when(repositorioPaquete.buscarPorId(9)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> servicio.actualizar(1, 5, 7, null, null));
        assertThrows(IllegalArgumentException.class, () -> servicio.actualizar(1, 5, null, 8, null));
        assertThrows(IllegalArgumentException.class, () -> servicio.actualizar(1, 5, 9, null, null));
        verify(repositorioSitio, never()).actualizar(any());
    }

    @Test
    void modificaPlataformaDeUnSitioPropio() {
        SitioWeb sitio = sitioGuardado(5, "tienda");
        when(repositorioSitio.buscarPorCliente(1)).thenReturn(List.of(sitio));
        when(repositorioSitio.buscarPorId(5)).thenReturn(Optional.of(sitio));
        when(repositorioSitio.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals(Plataforma.WINDOWS, servicio.actualizar(1, 5, null, null, Plataforma.WINDOWS).getPlataforma());
    }

    @Test
    void rechazaRegistrarConPaqueteOPlanInactivo() {
        PaqueteHosting inactivo = new PaqueteHosting("Chibcha-Viejo", "Antiguo");
        inactivo.desactivar();
        when(repositorioPaquete.buscarPorId(7)).thenReturn(Optional.of(inactivo));
        when(repositorioPaquete.buscarPorId(1)).thenReturn(Optional.of(paquete));
        when(repositorioPlan.buscarPorId(8)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(1, "tienda", Plataforma.UNIX, 7, 1));
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(1, "tienda", Plataforma.UNIX, 1, 8));
        verify(repositorioSitio, never()).guardar(any());
    }

    @Test
    void rechazaDarDeBajaUnSitioAjeno() {
        when(repositorioSitio.buscarPorCliente(2)).thenReturn(List.of());
        assertThrows(NoSuchElementException.class, () -> servicio.darDeBaja(2, 5));
        verify(repositorioSitio, never()).actualizar(any());
    }

    @Test
    void daDeBajaUnSitioPropio() {
        SitioWeb sitio = sitioGuardado(5, "tienda");
        when(repositorioSitio.buscarPorCliente(1)).thenReturn(List.of(sitio));
        when(repositorioSitio.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals(EstadoSitioWeb.DADO_DE_BAJA, servicio.darDeBaja(1, 5).getEstado());
    }
}
