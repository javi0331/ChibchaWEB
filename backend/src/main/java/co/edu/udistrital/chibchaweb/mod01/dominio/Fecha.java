package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.time.LocalDate;
import java.util.Objects;

public final class Fecha {

    private final Integer anio;
    private final Integer mes;
    private final Integer dia;

    public Fecha(Integer anio, Integer mes, Integer dia) {
        LocalDate.of(anio, mes, dia);
        this.anio = anio;
        this.mes = mes;
        this.dia = dia;
    }

    public Fecha sumarMeses(Integer meses) {
        LocalDate resultado = LocalDate.of(anio, mes, dia).plusMonths(meses);
        return new Fecha(resultado.getYear(), resultado.getMonthValue(), resultado.getDayOfMonth());
    }

    public Boolean esAnterior(Fecha otra) {
        return LocalDate.of(anio, mes, dia).isBefore(LocalDate.of(otra.anio, otra.mes, otra.dia));
    }

    public Integer getAnio() {
        return anio;
    }

    public Integer getMes() {
        return mes;
    }

    public Integer getDia() {
        return dia;
    }

    @Override
    public boolean equals(Object otro) {
        return otro instanceof Fecha f && anio.equals(f.anio) && mes.equals(f.mes) && dia.equals(f.dia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(anio, mes, dia);
    }

    @Override
    public String toString() {
        return LocalDate.of(anio, mes, dia).toString();
    }
}
