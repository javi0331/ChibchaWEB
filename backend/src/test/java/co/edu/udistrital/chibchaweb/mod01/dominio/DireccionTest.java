package co.edu.udistrital.chibchaweb.mod01.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DireccionTest {

    private static Direccion colombia(String postal) {
        return new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", postal, "CO");
    }

    private static class ContratanteDePrueba extends Contratante {
        ContratanteDePrueba(Direccion direccion) {
            super(TipoDocumento.values()[0], "123", "A@b.co", "300", direccion, null);
        }

        @Override
        public String obtenerNombreCompleto() {
            return "prueba";
        }
    }

    @Test
    void colombiaConSeisDigitosEsValida() {
        assertTrue(colombia("110111").esValida());
    }

    @Test
    void colombiaExigeSeisDigitos() {
        assertFalse(colombia("1101").esValida());
        assertFalse(colombia("11011A").esValida());
        assertFalse(colombia(null).esValida());
    }

    @Test
    void otroPaisAceptaPostalOpcionalAlfanumerico() {
        assertTrue(new Direccion("Rue 12 Lagos", "Lagos", "Lagos", null, "NG").esValida());
        assertTrue(new Direccion("Rue 12 Lagos", "Lagos", "Lagos", "AB12cd3456", "ng").esValida());
        assertFalse(new Direccion("Rue 12 Lagos", "Lagos", "Lagos", "AB12cd34567", "NG").esValida());
        assertFalse(new Direccion("Rue 12 Lagos", "Lagos", "Lagos", "12-34", "NG").esValida());
    }

    @Test
    void paisFueraDeLaListaIsoNoEsValido() {
        assertFalse(new Direccion("Calle 123 abc", "Bogota", "Cundinamarca", null, "ZZ").esValida());
        assertFalse(new Direccion("Calle 123 abc", "Bogota", "Cundinamarca", null, null).esValida());
    }

    @Test
    void camposObligatoriosYLargos() {
        assertFalse(new Direccion("Cll", "Bogota", "Cundinamarca", "110111", "CO").esValida());
        assertFalse(new Direccion("Carrera 7 # 40-62", " ", "Cundinamarca", "110111", "CO").esValida());
        assertFalse(new Direccion("Carrera 7 # 40-62", "B", "Cundinamarca", "110111", "CO").esValida());
        assertFalse(new Direccion("Carrera 7 # 40-62", "Bogota", null, "110111", "CO").esValida());
        assertFalse(new Direccion("x".repeat(151), "Bogota", "Cundinamarca", "110111", "CO").esValida());
    }

    @Test
    void cambiarDireccionReemplazaSiEsValida() {
        ContratanteDePrueba contratante = new ContratanteDePrueba(colombia("110111"));
        Direccion nueva = new Direccion("Avenida 68 # 10-20", "Medellin", "Antioquia", "050001", "CO");
        contratante.cambiarDireccion(nueva);
        assertSame(nueva, contratante.getDireccion());
    }

    @Test
    void cambiarDireccionRechazaInvalidaYConservaLaAnterior() {
        Direccion original = colombia("110111");
        ContratanteDePrueba contratante = new ContratanteDePrueba(original);
        assertThrows(IllegalArgumentException.class, () -> contratante.cambiarDireccion(colombia("12")));
        assertThrows(IllegalArgumentException.class, () -> contratante.cambiarDireccion(null));
        assertEquals(original, contratante.getDireccion());
    }
}
