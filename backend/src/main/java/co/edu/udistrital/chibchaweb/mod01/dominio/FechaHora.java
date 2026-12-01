package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class FechaHora {

    private static final DateTimeFormatter FORMATO_ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final Fecha fecha;
    private final Integer hora;
    private final Integer minuto;
    private final Integer segundo;

    public FechaHora(Fecha fecha, Integer hora, Integer minuto, Integer segundo) {
        LocalDateTime.of(fecha.getAnio(), fecha.getMes(), fecha.getDia(), hora, minuto, segundo);
        this.fecha = fecha;
        this.hora = hora;
        this.minuto = minuto;
        this.segundo = segundo;
    }

    public static FechaHora ahora() {
        LocalDateTime t = LocalDateTime.now(ZoneOffset.UTC);
        return new FechaHora(new Fecha(t.getYear(), t.getMonthValue(), t.getDayOfMonth()), t.getHour(), t.getMinute(), t.getSecond());
    }

    public FechaHora sumarMinutos(Integer minutos) {
        LocalDateTime resultado = aLocal().plusMinutes(minutos);
        return new FechaHora(new Fecha(resultado.getYear(), resultado.getMonthValue(), resultado.getDayOfMonth()),
                resultado.getHour(), resultado.getMinute(), resultado.getSecond());
    }

    public Boolean esAnterior(FechaHora otra) {
        return aLocal().isBefore(otra.aLocal());
    }

    private LocalDateTime aLocal() {
        return LocalDateTime.of(fecha.getAnio(), fecha.getMes(), fecha.getDia(), hora, minuto, segundo);
    }

    public Fecha getFecha() {
        return fecha;
    }

    public Integer getHora() {
        return hora;
    }

    public Integer getMinuto() {
        return minuto;
    }

    public Integer getSegundo() {
        return segundo;
    }

    @Override
    public boolean equals(Object otro) {
        return otro instanceof FechaHora f && fecha.equals(f.fecha) && hora.equals(f.hora)
                && minuto.equals(f.minuto) && segundo.equals(f.segundo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fecha, hora, minuto, segundo);
    }

    @Override
    public String toString() {
        return aLocal().atOffset(ZoneOffset.UTC).format(FORMATO_ISO);
    }
}
