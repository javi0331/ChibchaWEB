package co.edu.udistrital.chibchaweb.mod06.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import java.math.BigDecimal;

public interface PoliticaComision {

    CategoriaDistribuidor obtenerCategoria();

    BigDecimal obtenerTasa();

    Dinero calcular(Dinero base);
}