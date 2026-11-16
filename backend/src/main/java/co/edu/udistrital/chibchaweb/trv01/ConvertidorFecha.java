package co.edu.udistrital.chibchaweb.trv01;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDate;

@Converter(autoApply = true)
public class ConvertidorFecha implements AttributeConverter<Fecha, LocalDate> {

    public LocalDate convertirAColumna(Fecha fecha) {
        return fecha == null ? null : LocalDate.of(fecha.getAnio(), fecha.getMes(), fecha.getDia());
    }

    public Fecha convertirAAtributo(LocalDate columna) {
        return columna == null ? null : new Fecha(columna.getYear(), columna.getMonthValue(), columna.getDayOfMonth());
    }

    @Override
    public LocalDate convertToDatabaseColumn(Fecha fecha) {
        return convertirAColumna(fecha);
    }

    @Override
    public Fecha convertToEntityAttribute(LocalDate columna) {
        return convertirAAtributo(columna);
    }
}
