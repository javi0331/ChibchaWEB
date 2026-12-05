package co.edu.udistrital.chibchaweb.mod06.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import java.math.BigDecimal;

public class PoliticaComisionPremium implements PoliticaComision {

    private static final BigDecimal TASA_PREMIUM = new BigDecimal("0.15");

    @Override
    public CategoriaDistribuidor obtenerCategoria() {
        return CategoriaDistribuidor.PREMIUM;
    }

    @Override
    public BigDecimal obtenerTasa() {
        return TASA_PREMIUM;
    }

    @Override
    public Dinero calcular(Dinero base) {
        return base.multiplicar(TASA_PREMIUM);
    }
}