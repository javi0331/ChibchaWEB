package co.edu.udistrital.chibchaweb.mod06.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import java.math.BigDecimal;

public class PoliticaComisionBasica implements PoliticaComision {

    private static final BigDecimal TASA_BASICA = new BigDecimal("0.10");

    @Override
    public CategoriaDistribuidor obtenerCategoria() {
        return CategoriaDistribuidor.BASICO;
    }

    @Override
    public BigDecimal obtenerTasa() {
        return TASA_BASICA;
    }

    @Override
    public Dinero calcular(Dinero base) {
        return base.multiplicar(TASA_BASICA);
    }
}