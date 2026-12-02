package co.edu.udistrital.chibchaweb.mod02.servicio;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioEmpleadoImplTest {

    private RepositorioEmpleado repositorio;
    private ServicioEmpleadoImpl servicio;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioEmpleado.class);
        servicio = new ServicioEmpleadoImpl(repositorio);
        when(repositorio.buscarPorDocumento(any(), any())).thenReturn(Optional.empty());
        when(repositorio.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static Empleado empleado(String documento, String correo, String cargo, Fecha ingreso) {
        return new Empleado(TipoDocumento.CC, documento, "Sara", "Rojas", correo, "+573001234567", cargo,
                "Operaciones", ingreso);
    }

    private static Fecha hoy() {
        return FechaHora.ahora().getFecha();
    }

    @Test
    void creaElEmpleadoValido() {
        Empleado nuevo = empleado("1020304050", "Sara@Chibcha.co", "Analista", new Fecha(2026, 3, 1));
        assertSame(nuevo, servicio.crear(nuevo));
        verify(repositorio).guardar(nuevo);
    }

    @Test
    void creaUnAgenteDeSoporteComoEmpleado() {
        AgenteSoporte agente = new AgenteSoporte(TipoDocumento.CC, "1020304051", "Luis", "Perez", "luis@chibcha.co",
                "+573001234568", "Soporte", new Fecha(2026, 3, 1), "DNS");
        assertSame(agente, servicio.crear(agente));
        verify(repositorio).guardar(agente);
    }

    @Test
    void rechazaAgenteSinEspecialidad() {
        AgenteSoporte agente = new AgenteSoporte(TipoDocumento.CC, "1020304051", "Luis", "Perez", "luis@chibcha.co",
                "+573001234568", "Soporte", new Fecha(2026, 3, 1), " ");
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(agente));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaDatosInvalidos() {
        Fecha ingreso = new Fecha(2026, 3, 1);
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(empleado("12", "a@chibcha.co", "Analista", ingreso)));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(empleado("1020304050", "sin-arroba", "Analista", ingreso)));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(empleado("1020304050", "a@chibcha.co", " ", ingreso)));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(empleado("1020304050", "a@chibcha.co", "x".repeat(61), ingreso)));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(empleado("1020304050", "a@chibcha.co", "Analista", null)));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaTelefonoSinIndicativo() {
        Empleado e = new Empleado(TipoDocumento.CC, "1020304050", "Sara", "Rojas", "a@chibcha.co", "3001234567",
                "Analista", "Operaciones", new Fecha(2026, 3, 1));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(e));
    }

    @Test
    void aceptaIngresoDeHoyYRechazaUnaFechaFutura() {
        Fecha hoy = hoy();
        assertSame(hoy, servicio.crear(empleado("1020304050", "a@chibcha.co", "Analista", hoy)).getFechaIngreso());
        Fecha manana = hoy.sumarMeses(1);
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(empleado("1020304052", "b@chibcha.co", "Analista", manana)));
    }

    @Test
    void rechazaDocumentoYaRegistrado() {
        Empleado nuevo = empleado("1020304050", "a@chibcha.co", "Analista", new Fecha(2026, 3, 1));
        when(repositorio.buscarPorDocumento(TipoDocumento.CC, "1020304050")).thenReturn(Optional.of(nuevo));
        assertThrows(IllegalStateException.class, () -> servicio.crear(nuevo));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void buscaYConsultaPorElRepositorio() {
        CriterioBusquedaEmpleado criterio = new CriterioBusquedaEmpleado(1);
        Empleado e = empleado("1020304050", "a@chibcha.co", "Analista", new Fecha(2026, 3, 1));
        when(repositorio.buscarPorCriterio(criterio)).thenReturn(List.of(e));
        when(repositorio.buscarPorId(3)).thenReturn(Optional.of(e));
        assertSame(e, servicio.buscar(criterio).get(0));
        assertSame(e, servicio.buscarPorId(3).orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> servicio.buscar(null));
    }
}
