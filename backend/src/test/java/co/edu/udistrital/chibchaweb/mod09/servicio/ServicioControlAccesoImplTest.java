package co.edu.udistrital.chibchaweb.mod09.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.EstadoCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioRol;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.repositorio.FuncionHash;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioControlAccesoImplTest {

    private static final String CONTRASENIA = "Segura2026ok";

    private RepositorioCuentaUsuario repositorioCuenta;
    private RepositorioRol repositorioRol;
    private FuncionHash funcionHash;
    private ServicioControlAccesoImpl servicio;
    private Rol rolCliente;

    @BeforeEach
    void preparar() {
        repositorioCuenta = mock(RepositorioCuentaUsuario.class);
        repositorioRol = mock(RepositorioRol.class);
        funcionHash = mock(FuncionHash.class);
        servicio = new ServicioControlAccesoImpl(repositorioCuenta, repositorioRol, funcionHash);
        rolCliente = new Rol("CLIENTE", "Cliente", null);
        when(repositorioRol.buscarPorNombre("CLIENTE")).thenReturn(Optional.of(rolCliente));
        when(repositorioCuenta.buscarPorNombreUsuario(any())).thenReturn(Optional.empty());
        when(repositorioCuenta.buscarPorTitular(any(), any())).thenReturn(Optional.empty());
        when(repositorioCuenta.guardar(any())).thenAnswer(i -> i.getArgument(0));
        when(funcionHash.generarSal()).thenReturn("c2FsLWRlLXBydWViYQ==");
        when(funcionHash.calcular(CONTRASENIA, "c2FsLWRlLXBydWViYQ==")).thenReturn("hash-de-prueba");
    }

    @Test
    void creaLaCuentaActivaConHashYSalSinGuardarLaContrasenia() {
        CuentaUsuario cuenta = servicio.crearCuenta(7, TipoTitular.CONTRATANTE, "Laura@Correo.co", CONTRASENIA, "CLIENTE");
        assertEquals("laura@correo.co", cuenta.getNombreUsuario());
        assertEquals(EstadoCuenta.ACTIVA, cuenta.getEstado());
        assertEquals(7, cuenta.getIdTitular());
        assertEquals(TipoTitular.CONTRATANTE, cuenta.getTipoTitular());
        assertEquals("hash-de-prueba", cuenta.getHashContrasenia());
        assertEquals("c2FsLWRlLXBydWViYQ==", cuenta.getSal());
        assertNotEquals(CONTRASENIA, cuenta.getHashContrasenia());
        assertTrue(cuenta.getRoles().contains(rolCliente));
    }

    @Test
    void rechazaContraseniasDebiles() {
        for (String debil : new String[] {null, "Corta1a", "todaminuscula12345", "TODAMAYUSCULA12345", "SinNumerosAquiNo"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.crearCuenta(7, TipoTitular.CONTRATANTE, "a@b.co", debil, "CLIENTE"));
        }
        verify(repositorioCuenta, never()).guardar(any());
    }

    @Test
    void rechazaRolInexistente() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearCuenta(7, TipoTitular.CONTRATANTE, "a@b.co", CONTRASENIA, "NO_EXISTE"));
    }

    @Test
    void rechazaNombreDeUsuarioRepetido() {
        when(repositorioCuenta.buscarPorNombreUsuario("a@b.co"))
                .thenReturn(Optional.of(new CuentaUsuario("a@b.co", "h", "s", 1, TipoTitular.CONTRATANTE, rolCliente)));
        assertThrows(IllegalStateException.class,
                () -> servicio.crearCuenta(7, TipoTitular.CONTRATANTE, "a@b.co", CONTRASENIA, "CLIENTE"));
        verify(repositorioCuenta, never()).guardar(any());
    }

    @Test
    void rechazaTitularQueYaTieneCuenta() {
        when(repositorioCuenta.buscarPorTitular(7, TipoTitular.CONTRATANTE))
                .thenReturn(Optional.of(new CuentaUsuario("x@b.co", "h", "s", 7, TipoTitular.CONTRATANTE, rolCliente)));
        assertThrows(IllegalStateException.class,
                () -> servicio.crearCuenta(7, TipoTitular.CONTRATANTE, "a@b.co", CONTRASENIA, "CLIENTE"));
    }
}
