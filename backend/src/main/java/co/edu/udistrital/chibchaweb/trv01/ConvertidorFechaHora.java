package co.edu.udistrital.chibchaweb.trv01;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Converter(autoApply = true)
public class ConvertidorFechaHora implements AttributeConverter<FechaHora, OffsetDateTime> {

    public OffsetDateTime convertirAColumna(FechaHora fechaHora) {
        if (fechaHora == null) {
            return null;
        }
        Fecha fecha = fechaHora.getFecha();
        return OffsetDateTime.of(fecha.getAnio(), fecha.getMes(), fecha.getDia(),
                fechaHora.getHora(), fechaHora.getMinuto(), fechaHora.getSegundo(), 0, ZoneOffset.UTC);
    }

    public FechaHora convertirAAtributo(OffsetDateTime columna) {
        if (columna == null) {
            return null;
        }
        OffsetDateTime utc = columna.withOffsetSameInstant(ZoneOffset.UTC);
        return new FechaHora(new Fecha(utc.getYear(), utc.getMonthValue(), utc.getDayOfMonth()),
                utc.getHour(), utc.getMinute(), utc.getSecond());
    }

    @Override
    public OffsetDateTime convertToDatabaseColumn(FechaHora fechaHora) {
        return convertirAColumna(fechaHora);
    }

    @Override
    public FechaHora convertToEntityAttribute(OffsetDateTime columna) {
        return convertirAAtributo(columna);
    }
}
