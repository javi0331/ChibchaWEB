package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record DatosSolicitudDominio(
        @NotNull(message = "Elige si es registro o transferencia.") TipoSolicitud tipo,
        Integer idCliente,
        @NotNull(message = "Elige el sitio web.") Integer idSitioWeb,
        @NotBlank(message = "Escribe el nombre de dominio.") String nombre,
        @NotBlank(message = "Elige la extensión.") String extension,
        @NotNull(message = "Elige el registrador.") Integer idRegistrador,
        @NotNull(message = "Elige el periodo.")
        @Min(value = 1, message = "El periodo debe estar entre 1 y 10 años.")
        @Max(value = 10, message = "El periodo debe estar entre 1 y 10 años.") Integer periodoAnios,
        String codigoAutorizacion,
        @NotNull(message = "Completa los datos del titular.") @Valid DatosContacto titular,
        List<@Valid DatosContacto> contactos) {

    public record DatosContacto(
            TipoContacto tipo,
            @NotBlank(message = "Escribe el nombre de cada contacto.") String nombre,
            String organizacion,
            @NotBlank(message = "Escribe el correo de cada contacto.")
            @Email(message = "Uno de los correos de contacto no tiene un formato válido.") String correo,
            @NotBlank(message = "Escribe el teléfono de cada contacto.") String telefono) {
    }
}
