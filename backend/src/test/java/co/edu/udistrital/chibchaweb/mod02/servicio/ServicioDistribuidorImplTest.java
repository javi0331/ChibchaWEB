package co.edu.udistrital.chibchaweb.mod02.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Contratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioDistribuidorImplTest {

    private RepositorioDistribuidor repositorio;
    private ServicioCliente servicioCliente;
    private ServicioDistribuidorImpl servicio;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioDistribuidor.class);
        servicioCliente = mock(ServicioCliente.class);
        servicio = new ServicioDistribuidorImpl(repositorio, servicioCliente, 100);
        when(repositorio.buscarPorNit(any())).thenReturn(Optional.empty());
        when(repositorio.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static Direccion direccionValida() {
        return new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO");
    }

    private static Distribuidor distribuidor(String nit, Direccion direccion) {
        return new Distribuidor(nit, "Andina Web", "Camila", "Camila@Andina.co", "+576011234567", direccion,
                "Andina Web SAS", null);
    }

    @Test
    void creaElDistribuidorActivoConCategoriaBasica() {
        Distribuidor nuevo = distribuidor("900123456-7", direccionValida());
        assertSame(nuevo, servicio.crear(nuevo));
        verify(repositorio).guardar(nuevo);
        assertEquals(CategoriaDistribuidor.BASICO, nuevo.getCategoria());
        assertTrue(nuevo.estaActivo());
        assertEquals("camila@andina.co", nuevo.getCorreo());
    }

    @Test
    void aceptaUnMedioDePagoValidoYRechazaUnoInvalido() {
        int anio = FechaHora.ahora().getFecha().getAnio() + 2;
        Distribuidor conTarjeta = new Distribuidor("900123456", "Andina Web", "Camila", "a@b.co", "+576011234567",
                direccionValida(), "Andina Web SAS", new TarjetaVisa("4111111111111111", "ANDINA WEB", 12, anio));
        assertSame(conTarjeta, servicio.crear(conTarjeta));
        Distribuidor invalido = new Distribuidor("900123457", "Andina Web", "Camila", "a@b.co", "+576011234567",
                direccionValida(), "Andina Web SAS", new TarjetaVisa("4111111111111112", "ANDINA WEB", 12, anio));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(invalido));
    }

    @Test
    void rechazaDatosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(null));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(distribuidor("abc", direccionValida())));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(distribuidor("900123456", new Direccion("Calle", "B", "C", "12", "CO"))));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(new Distribuidor("900123456", " ",
                "Camila", "a@b.co", "+576011234567", direccionValida(), "Andina", null)));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(new Distribuidor("900123456", "Andina",
                "Camila", "sin-arroba", "+576011234567", direccionValida(), "Andina", null)));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(new Distribuidor("900123456", "Andina",
                "Camila", "a@b.co", "6011234567", direccionValida(), "Andina", null)));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(new Distribuidor("900123456", "Andina",
                "Camila", "a@b.co", "+576011234567", direccionValida(), "", null)));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaNitYaRegistrado() {
        Distribuidor nuevo = distribuidor("900123456", direccionValida());
        when(repositorio.buscarPorNit("900123456")).thenReturn(Optional.of(nuevo));
        assertThrows(IllegalStateException.class, () -> servicio.crear(nuevo));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void elUmbralNoPuedeSerNegativo() {
        assertThrows(IllegalArgumentException.class, () -> new ServicioDistribuidorImpl(repositorio, servicioCliente, -1));
        assertThrows(IllegalArgumentException.class, () -> new ServicioDistribuidorImpl(repositorio, servicioCliente, null));
    }

    private static void asignarId(Object contratante, int id) throws Exception {
        java.lang.reflect.Field campo = Contratante.class.getDeclaredField("id");
        campo.setAccessible(true);
        campo.set(contratante, id);
    }

    private Distribuidor distribuidorConId(int id) throws Exception {
        Distribuidor d = distribuidor("900123456", direccionValida());
        asignarId(d, id);
        when(repositorio.buscarPorId(id)).thenReturn(Optional.of(d));
        when(repositorio.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        return d;
    }

    private Cliente clienteConId(int id) throws Exception {
        Cliente c = new Cliente(TipoDocumento.CC, "1020304050", "Laura", "Gomez", "laura@correo.co", "+573001234567",
                direccionValida(), new TarjetaVisa("4111111111111111", "LAURA GOMEZ", 12,
                FechaHora.ahora().getFecha().getAnio() + 2),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        asignarId(c, id);
        when(servicioCliente.buscarPorIdParaActualizar(id)).thenReturn(Optional.of(c));
        when(repositorio.buscarPorCliente(id)).thenReturn(Optional.empty());
        return c;
    }

    @Test
    void asociaUnClienteDirectoALaCartera() throws Exception {
        Distribuidor d = distribuidorConId(1);
        Cliente c = clienteConId(7);
        servicio.asociarCliente(1, 7);
        assertEquals(1, d.getCartera().size());
        assertSame(c, d.getCartera().get(0));
        verify(repositorio).actualizar(d);
    }

    @Test
    void asociarDosVecesAlMismoDistribuidorNoDuplica() throws Exception {
        Distribuidor d = distribuidorConId(1);
        clienteConId(7);
        when(repositorio.buscarPorCliente(7)).thenReturn(Optional.of(d));
        servicio.asociarCliente(1, 7);
        servicio.asociarCliente(1, 7);
        assertEquals(1, d.getCartera().size());
    }

    @Test
    void rechazaClienteQueYaPerteneceAOtroDistribuidor() throws Exception {
        Distribuidor d = distribuidorConId(1);
        clienteConId(7);
        Distribuidor otro = distribuidorConId(2);
        when(repositorio.buscarPorCliente(7)).thenReturn(Optional.of(otro));
        assertThrows(IllegalStateException.class, () -> servicio.asociarCliente(1, 7));
        assertTrue(d.getCartera().isEmpty());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void rechazaDistribuidorInactivoOInexistente() throws Exception {
        Distribuidor d = distribuidorConId(1);
        clienteConId(7);
        d.darDeBaja();
        assertThrows(IllegalStateException.class, () -> servicio.asociarCliente(1, 7));
        assertThrows(NoSuchElementException.class, () -> servicio.asociarCliente(99, 7));
        assertThrows(IllegalArgumentException.class, () -> servicio.asociarCliente(null, 7));
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void rechazaClienteInexistenteInactivoONulo() throws Exception {
        Distribuidor d = distribuidorConId(1);
        Cliente c = clienteConId(7);
        when(servicioCliente.buscarPorIdParaActualizar(8)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.asociarCliente(1, 8));
        assertThrows(IllegalArgumentException.class, () -> servicio.asociarCliente(1, null));
        c.darDeBaja();
        assertThrows(IllegalStateException.class, () -> servicio.asociarCliente(1, 7));
        assertTrue(d.getCartera().isEmpty());
        verify(repositorio, never()).actualizar(any());
    }

    private Distribuidor distribuidorConDominiosActivos(int id, int total) throws Exception {
        Distribuidor d = distribuidorConId(id);
        Fecha registro = new Fecha(2026, 1, 1);
        Fecha vencimiento = new Fecha(2027, 1, 1);
        List<Dominio> dominios = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            dominios.add(new Dominio("sitio" + i + ".com", registro, vencimiento));
        }
        SitioWeb sitio = mock(SitioWeb.class);
        when(sitio.getDominios()).thenReturn(dominios);
        Cliente existente = mock(Cliente.class);
        when(existente.getId()).thenReturn(500 + id);
        when(existente.getSitiosWeb()).thenReturn(List.of(sitio));
        d.agregarClienteCartera(existente);
        assertEquals(total, d.getTotalDominiosActivos());
        return d;
    }

    private static void fijarCategoria(Distribuidor d, CategoriaDistribuidor categoria) throws Exception {
        java.lang.reflect.Field campo = Distribuidor.class.getDeclaredField("categoria");
        campo.setAccessible(true);
        campo.set(d, categoria);
    }

    @Test
    void elUmbralPorDefectoEsExcluyente() throws Exception {
        Fecha hoy = new Fecha(2026, 12, 2);
        Distribuidor con99 = distribuidorConDominiosActivos(1, 99);
        assertFalse(servicio.reclasificar(1, hoy));
        assertEquals(CategoriaDistribuidor.BASICO, con99.getCategoria());
        Distribuidor con100 = distribuidorConDominiosActivos(2, 100);
        assertFalse(servicio.reclasificar(2, hoy));
        assertEquals(CategoriaDistribuidor.BASICO, con100.getCategoria());
        Distribuidor con101 = distribuidorConDominiosActivos(3, 101);
        assertTrue(servicio.reclasificar(3, hoy));
        assertEquals(CategoriaDistribuidor.PREMIUM, con101.getCategoria());
        assertEquals(hoy, con101.getFechaVigenciaCategoria());
        verify(repositorio).actualizar(con101);
        verify(repositorio, never()).actualizar(con99);
        verify(repositorio, never()).actualizar(con100);
    }

    @Test
    void bajaDePremiumABasicoCuandoLaCarteraSeReduce() throws Exception {
        Fecha hoy = new Fecha(2026, 12, 2);
        Distribuidor d = distribuidorConDominiosActivos(1, 100);
        fijarCategoria(d, CategoriaDistribuidor.PREMIUM);
        assertTrue(servicio.reclasificar(1, hoy));
        assertEquals(CategoriaDistribuidor.BASICO, d.getCategoria());
        assertFalse(servicio.reclasificar(1, hoy));
    }

    @Test
    void elUmbralConfiguradoSeRespeta() throws Exception {
        servicio = new ServicioDistribuidorImpl(repositorio, servicioCliente, 10);
        Distribuidor d = distribuidorConDominiosActivos(1, 11);
        assertTrue(servicio.reclasificar(1, new Fecha(2026, 12, 2)));
        assertTrue(d.esPremium());
        Distribuidor e = distribuidorConDominiosActivos(2, 10);
        assertFalse(servicio.reclasificar(2, new Fecha(2026, 12, 2)));
        assertFalse(e.esPremium());
    }

    @Test
    void reclasificarExigeFechaYDistribuidorExistente() throws Exception {
        distribuidorConId(1);
        assertThrows(IllegalArgumentException.class, () -> servicio.reclasificar(1, null));
        assertThrows(NoSuchElementException.class, () -> servicio.reclasificar(99, new Fecha(2026, 12, 2)));
        assertThrows(IllegalArgumentException.class, () -> servicio.reclasificar(null, new Fecha(2026, 12, 2)));
    }

    @Test
    void asociarUnClienteDisparaLaReclasificacion() throws Exception {
        servicio = new ServicioDistribuidorImpl(repositorio, servicioCliente, 1);
        Distribuidor d = distribuidorConDominiosActivos(1, 2);
        Cliente nuevo = clienteConId(7);
        servicio.asociarCliente(1, 7);
        assertEquals(2, d.getCartera().size());
        assertTrue(d.esPremium());
        Distribuidor sinDominios = distribuidorConId(2);
        clienteConId(8);
        servicio.asociarCliente(2, 8);
        assertFalse(sinDominios.esPremium());
        assertSame(nuevo, d.getCartera().get(1));
    }

    @Test
    void buscaPorCriterioEnElRepositorio() {
        CriterioBusquedaDistribuidor criterio = new CriterioBusquedaDistribuidor(1);
        Distribuidor d = distribuidor("900123456", direccionValida());
        when(repositorio.buscarPorCriterio(criterio)).thenReturn(List.of(d));
        assertSame(d, servicio.buscar(criterio).get(0));
        assertThrows(IllegalArgumentException.class, () -> servicio.buscar(null));
    }
}
