package co.edu.udistrital.chibchaweb.mod09.servicio;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.EstadoCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.FuncionHash;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.transaction.PlatformTransactionManager;

class ServicioAutenticacionCostoUniformeTest {

    private final RepositorioCuentaUsuario repositorio = mock(RepositorioCuentaUsuario.class);
    private final FuncionHash funcionHash = mock(FuncionHash.class);
    private final ServicioAutenticacionImpl servicio;

    ServicioAutenticacionCostoUniformeTest() {
        when(funcionHash.generarSal()).thenReturn("salsenuelo");
        when(funcionHash.calcular(any(), any())).thenReturn("hash");
        servicio = new ServicioAutenticacionImpl(repositorio, funcionHash, mock(PlatformTransactionManager.class),
                30, 30, 5, 15, 30, "http://localhost/recuperar", false);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCuenta.class, names = {"INACTIVA", "BLOQUEADA"})
    void calculaElHashConLaSalRealAunqueLaCuentaNoEsteActiva(EstadoCuenta estado) {
        CuentaUsuario cuenta = mock(CuentaUsuario.class);
        when(cuenta.getEstado()).thenReturn(estado);
        when(cuenta.getSal()).thenReturn("salreal");
        when(repositorio.buscarPorNombreUsuario("alguien@correo.co")).thenReturn(Optional.of(cuenta));
        assertTrue(servicio.autenticar("alguien@correo.co", "clave").isEmpty());
        verify(funcionHash).calcular("clave", "salreal");
        verify(repositorio, never()).buscarPorNombreUsuarioConBloqueo(any());
    }

    @Test
    void calculaElHashConLaSalSenueloParaUnUsuarioInexistente() {
        when(repositorio.buscarPorNombreUsuario("nadie@correo.co")).thenReturn(Optional.empty());
        assertTrue(servicio.autenticar("nadie@correo.co", "clave").isEmpty());
        verify(funcionHash).calcular("clave", "salsenuelo");
    }
}
