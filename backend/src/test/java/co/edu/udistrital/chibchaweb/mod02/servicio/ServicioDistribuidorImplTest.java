package co.edu.udistrital.chibchaweb.mod02.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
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
}
