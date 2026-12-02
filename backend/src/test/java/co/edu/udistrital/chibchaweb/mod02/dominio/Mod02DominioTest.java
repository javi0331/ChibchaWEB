package co.edu.udistrital.chibchaweb.mod02.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import org.junit.jupiter.api.Test;

class Mod02DominioTest {

    @Test
    void elAgenteNaceHabilitadoConCargoFijoYDejaDeEstarloAlInactivarse() {
        AgenteSoporte agente = new AgenteSoporte(TipoDocumento.CC, "7000000002", "Sara", "Rojas", "Sara@Mail.co",
                "+573001112233", "Soporte técnico", new Fecha(2026, 3, 1), "DNS");
        assertTrue(agente.estaHabilitado());
        assertEquals("sara@mail.co", agente.getCorreo());
        agente.deshabilitar();
        assertFalse(agente.estaHabilitado());
        agente.habilitar();
        agente.inactivar();
        assertFalse(agente.estaHabilitado());
    }

    @Test
    void elDistribuidorNaceActivoConNitYCategoriaBasica() {
        Distribuidor distribuidor = new Distribuidor("900123456", "Andina Web", "Camila", "a@b.co", "+576011234567",
                new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO"), "Andina Web", null);
        assertEquals(TipoDocumento.NIT, distribuidor.getTipoDocumento());
        assertEquals(CategoriaDistribuidor.BASICO, distribuidor.getCategoria());
        assertFalse(distribuidor.esPremium());
        assertTrue(distribuidor.estaActivo());
        assertEquals(0, distribuidor.getTotalDominiosActivos());
        assertFalse(distribuidor.recalcularCategoria(100, new Fecha(2026, 12, 1)));
        assertThrows(java.util.NoSuchElementException.class, () -> distribuidor.retirarClienteCartera(1));
    }

    @Test
    void elCriterioNuevoEstaVacioHastaFijarUnFiltro() {
        CriterioBusquedaEmpleado criterio = new CriterioBusquedaEmpleado(1);
        assertTrue(criterio.estaVacio());
        criterio.setCargo("Analista");
        assertFalse(criterio.estaVacio());
        assertThrows(IllegalArgumentException.class, () -> new CriterioBusquedaDistribuidor(0));
    }

    @Test
    void elDistribuidorValidaLargosYObligatoriedadEnConstructorYActualizaciones() {
        Direccion direccion = new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO");
        assertThrows(IllegalArgumentException.class, () -> new Distribuidor("900123456", " ", "Camila", "a@b.co",
                "+576011234567", direccion, "Andina", null));
        assertThrows(IllegalArgumentException.class, () -> new Distribuidor("900123456", "x".repeat(121), "Camila",
                "a@b.co", "+576011234567", direccion, "Andina", null));
        assertThrows(IllegalArgumentException.class, () -> new Distribuidor("900123456", "Andina", "c".repeat(81),
                "a@b.co", "+576011234567", direccion, "Andina", null));
        assertThrows(IllegalArgumentException.class, () -> new Distribuidor("900123456", "Andina", null,
                "a@b.co", "+576011234567", direccion, "Andina", null));
        assertThrows(IllegalArgumentException.class, () -> new Distribuidor("900123456", "Andina", "Camila",
                "a@b.co", "+576011234567", direccion, "", null));
        assertThrows(IllegalArgumentException.class, () -> new Distribuidor("900123456", "Andina", "Camila",
                "a@b.co", "+576011234567", direccion, "b".repeat(121), null));
        Distribuidor distribuidor = new Distribuidor("900123456", "x".repeat(120), "c".repeat(80), "a@b.co",
                "+576011234567", direccion, "b".repeat(120), null);
        assertThrows(IllegalArgumentException.class, () -> distribuidor.actualizarDatos(" ", "Camila"));
        assertThrows(IllegalArgumentException.class, () -> distribuidor.actualizarDatos("Andina", "c".repeat(81)));
        assertEquals("x".repeat(120), distribuidor.getRazonSocial());
        assertEquals("c".repeat(80), distribuidor.getNombreContacto());
        assertThrows(IllegalArgumentException.class, () -> distribuidor.cambiarBeneficiarioCheque(null));
        assertThrows(IllegalArgumentException.class, () -> distribuidor.cambiarBeneficiarioCheque("b".repeat(121)));
        assertEquals("b".repeat(120), distribuidor.getBeneficiarioCheque());
        distribuidor.actualizarDatos("Nueva", "Otro");
        distribuidor.cambiarBeneficiarioCheque("Nueva SAS");
        assertEquals("Nueva", distribuidor.getRazonSocial());
        assertEquals("Nueva SAS", distribuidor.getBeneficiarioCheque());
    }
}
