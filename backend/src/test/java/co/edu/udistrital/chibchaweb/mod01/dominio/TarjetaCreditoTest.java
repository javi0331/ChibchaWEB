package co.edu.udistrital.chibchaweb.mod01.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class TarjetaCreditoTest {

    private static final int ANIO_FUTURO = LocalDate.now(ZoneOffset.UTC).getYear() + 3;

    private static TarjetaVisa visa(String numero) {
        return new TarjetaVisa(numero, "LAURA GOMEZ", 12, ANIO_FUTURO);
    }

    private static TarjetaMastercard mastercard(String numero) {
        return new TarjetaMastercard(numero, "LAURA GOMEZ", 12, ANIO_FUTURO);
    }

    private static TarjetaDiners diners(String numero) {
        return new TarjetaDiners(numero, "LAURA GOMEZ", 12, ANIO_FUTURO);
    }

    private static class ContratanteDePrueba extends Contratante {
        ContratanteDePrueba() {
            super(TipoDocumento.CC, "123456", "A@b.co", "+573001234567",
                    new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"), null);
        }

        @Override
        public String obtenerNombreCompleto() {
            return "prueba";
        }
    }

    @Test
    void visaDe16Y13DigitosEsValida() {
        assertTrue(visa("4111111111111111").esValido());
        assertTrue(visa("4222222222222").esValido());
    }

    @Test
    void visaRechazaPrefijoLongitudYLuhn() {
        assertFalse(visa("5111111111111118").esValido());
        assertFalse(visa("411111111111116").esValido());
        assertFalse(visa("4111111111111112").esValido());
        assertFalse(visa("4111 1111 1111 1111").esValido());
    }

    @Test
    void mastercardAceptaRangoCincuentaYUnoACincuentaYCinco() {
        assertTrue(mastercard("5555555555554444").esValido());
        assertTrue(mastercard("5105105105105100").esValido());
        assertTrue(mastercard("5100000000000008").esValido());
        assertFalse(mastercard("5000000000000009").esValido());
        assertFalse(mastercard("5600000000000003").esValido());
    }

    @Test
    void mastercardAceptaRangoDosMilDosCientosVeintiuno() {
        assertTrue(mastercard("2223003122003222").esValido());
        assertTrue(mastercard("2221000000000009").esValido());
        assertTrue(mastercard("2720999999999996").esValido());
        assertFalse(mastercard("2220000000000000").esValido());
        assertFalse(mastercard("2721000000000004").esValido());
    }

    @Test
    void mastercardExigeDieciseisDigitosYLuhn() {
        assertFalse(mastercard("555555555555444").esValido());
        assertFalse(mastercard("5555555555554445").esValido());
    }

    @Test
    void dinersAceptaTreintaYSeisTreintaYOchoYTrescientosATrescientosCinco() {
        assertTrue(diners("36227206271667").esValido());
        assertTrue(diners("38520000023237").esValido());
        assertTrue(diners("30569309025904").esValido());
        assertTrue(diners("30000000000004").esValido());
        assertTrue(diners("30500000000003").esValido());
        assertTrue(diners("36000000000008").esValido());
        assertFalse(diners("30600000000001").esValido());
        assertFalse(diners("29900000000008").esValido());
        assertFalse(diners("37000000000007").esValido());
    }

    @Test
    void dinersExigeCatorceDigitosYLuhn() {
        assertFalse(diners("3622720627166").esValido());
        assertFalse(diners("362272062716670").esValido());
        assertFalse(diners("36227206271668").esValido());
    }

    @Test
    void franquiciaNoAceptaNumeroDeOtra() {
        assertFalse(visa("5555555555554444").esValido());
        assertFalse(mastercard("4111111111111111").esValido());
        assertFalse(diners("4111111111111111").esValido());
    }

    @Test
    void numeroNuloOVacioNoEsValido() {
        assertFalse(visa(null).esValido());
        assertFalse(visa("").esValido());
    }

    @Test
    void vencimientoDelMesActualEsValidoYElAnteriorNo() {
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
        LocalDate anterior = hoy.minusMonths(1);
        assertTrue(new TarjetaVisa("4111111111111111", "LAURA GOMEZ", hoy.getMonthValue(), hoy.getYear()).esValido());
        assertFalse(new TarjetaVisa("4111111111111111", "LAURA GOMEZ", anterior.getMonthValue(), anterior.getYear()).esValido());
        assertFalse(new TarjetaVisa("4111111111111111", "LAURA GOMEZ", 12, hoy.getYear() - 1).esValido());
    }

    @Test
    void vencimientoConMesFueraDeRangoONuloNoEsValido() {
        assertFalse(new TarjetaVisa("4111111111111111", "LAURA GOMEZ", 13, ANIO_FUTURO).esValido());
        assertFalse(new TarjetaVisa("4111111111111111", "LAURA GOMEZ", 0, ANIO_FUTURO).esValido());
        assertFalse(new TarjetaVisa("4111111111111111", "LAURA GOMEZ", null, null).esValido());
    }

    @Test
    void titularVacioONuloNoEsValido() {
        assertFalse(new TarjetaVisa("4111111111111111", "  ", 12, ANIO_FUTURO).esValido());
        assertFalse(new TarjetaVisa("4111111111111111", null, 12, ANIO_FUTURO).esValido());
    }

    @Test
    void enmascaraTodoMenosLosUltimosCuatroDigitos() {
        assertEquals("**** 1111", visa("4111111111111111").obtenerNumeroEnmascarado());
        assertEquals("**** 1667", diners("36227206271667").obtenerNumeroEnmascarado());
        assertEquals("****", visa(null).obtenerNumeroEnmascarado());
    }

    @Test
    void laFechaDeRegistroSeInicializaAlCrear() {
        assertTrue(visa("4111111111111111").getFechaRegistro() != null);
    }

    @Test
    void agregarMedioPagoAgregaSoloSiEsValido() {
        ContratanteDePrueba contratante = new ContratanteDePrueba();
        TarjetaVisa valida = visa("4111111111111111");
        contratante.agregarMedioPago(valida);
        assertEquals(1, contratante.getMediosPago().size());
        assertTrue(valida.getTitular() == contratante);
        contratante.agregarMedioPago(visa("4111111111111112"));
        contratante.agregarMedioPago(null);
        assertEquals(1, contratante.getMediosPago().size());
    }
}
