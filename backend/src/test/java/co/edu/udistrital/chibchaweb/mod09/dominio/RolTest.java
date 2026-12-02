package co.edu.udistrital.chibchaweb.mod09.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RolTest {

    private Permiso pagos;
    private Permiso sitios;
    private Permiso cobrar;
    private Rol contratante;
    private Rol cliente;
    private Rol empleado;
    private Rol financiero;

    @BeforeEach
    void preparar() {
        pagos = new Permiso("MOD04.CONSULTAR_PAGOS", "Consultar pagos", "MOD-04");
        sitios = new Permiso("MOD01.GESTIONAR_SITIOS", "Gestionar sitios", "MOD-01");
        cobrar = new Permiso("MOD04.COBRAR", "Cobrar", "MOD-04");
        contratante = new Rol("CONTRATANTE", "Comun", null);
        contratante.agregarPermiso(pagos);
        cliente = new Rol("CLIENTE", "Cliente", contratante);
        cliente.agregarPermiso(sitios);
        empleado = new Rol("EMPLEADO", "Empleado", null);
        financiero = new Rol("RESPONSABLE_FINANCIERO", "Financiero", empleado);
        financiero.agregarPermiso(cobrar);
    }

    @Test
    void encuentraElPermisoPropio() {
        assertTrue(cliente.tienePermiso("MOD01.GESTIONAR_SITIOS"));
    }

    @Test
    void heredaLosPermisosDelRolPadre() {
        assertTrue(cliente.tienePermiso("MOD04.CONSULTAR_PAGOS"));
        assertFalse(contratante.tienePermiso("MOD01.GESTIONAR_SITIOS"));
    }

    @Test
    void unRolHijoNoDaPermisosAlPadre() {
        assertFalse(empleado.tienePermiso("MOD04.COBRAR"));
        assertTrue(financiero.tienePermiso("MOD04.COBRAR"));
    }

    @Test
    void elNombreDelRolNoCuentaComoPermiso() {
        assertFalse(cliente.tienePermiso("CLIENTE"));
        assertFalse(cliente.tienePermiso("CONTRATANTE"));
        assertFalse(cliente.tienePermiso(null));
        assertFalse(cliente.tienePermiso("MOD04.COBRAR"));
    }

    @Test
    void noRepiteUnPermisoNiAceptaNulos() {
        cliente.agregarPermiso(new Permiso("MOD01.GESTIONAR_SITIOS", "Otra vez", "MOD-01"));
        assertEquals(1, cliente.getPermisos().size());
        assertThrows(IllegalArgumentException.class, () -> cliente.agregarPermiso(null));
    }

    @Test
    void laCuentaTieneElPermisoSiAlgunoDeSusRolesLoTiene() {
        CuentaUsuario cuenta = new CuentaUsuario("a@b.co", "h", "s", 1, TipoTitular.CONTRATANTE, cliente);
        assertTrue(cuenta.tienePermiso("MOD04.CONSULTAR_PAGOS"));
        assertTrue(cuenta.tienePermiso("MOD01.GESTIONAR_SITIOS"));
        assertFalse(cuenta.tienePermiso("MOD04.COBRAR"));
        cuenta.agregarRol(financiero);
        assertTrue(cuenta.tienePermiso("MOD04.COBRAR"));
    }

    @Test
    void elPermisoValidaSuFormato() {
        assertThrows(IllegalArgumentException.class, () -> new Permiso("cobrar", "x", "MOD-04"));
        assertThrows(IllegalArgumentException.class, () -> new Permiso("MOD04.COBRAR", "x", "MOD-05"));
        assertThrows(IllegalArgumentException.class, () -> new Permiso("MOD04.COBRAR", "x", "MOD4"));
        assertThrows(IllegalArgumentException.class, () -> new Permiso("MOD04.COBRAR", " ", "MOD-04"));
    }
}
