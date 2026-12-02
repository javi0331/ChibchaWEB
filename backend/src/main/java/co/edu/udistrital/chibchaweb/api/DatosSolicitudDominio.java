package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record DatosSolicitudDominio(
        @NotNull(message = "Elige si es registro o transferencia.") TipoSolicitud tipo,
        Integer idCliente,
        @NotNull(message = "Elige el sitio web.") Integer idSitioWeb,
        @NotBlank(message = "Escribe el nombre de dominio.")
        @Size(max = 253, message = "El nombre de dominio es demasiado largo.") String nombre,
        @NotBlank(message = "Elige la extensión.")
        @Size(max = 63, message = "La extensión es demasiado larga.")
        @Pattern(regexp = "(?i)^[.]?[a-z0-9][a-z0-9.-]*$", message = "La extensión solo admite letras, números, puntos y guiones.")
        String extension,
        @NotNull(message = "Elige el registrador.") Integer idRegistrador,
        @NotNull(message = "Elige el periodo.")
        @Min(value = 1, message = "El periodo debe estar entre 1 y 10 años.")
        @Max(value = 10, message = "El periodo debe estar entre 1 y 10 años.") Integer periodoAnios,
        @Size(max = 50, message = "El código de autorización admite hasta 50 caracteres.") String codigoAutorizacion,
        @NotNull(message = "Completa los datos del titular.") @Valid DatosContacto titular,
        @Size(max = 3, message = "Solo se admiten los contactos administrativo, técnico y de facturación además del titular.")
        List<@Valid DatosContacto> contactos) {

    public record DatosContacto(
            TipoContacto tipo,
            @NotBlank(message = "Escribe el nombre de cada contacto.")
            @Size(max = 80, message = "El nombre de cada contacto admite hasta 80 caracteres.") String nombre,
            @Size(max = 120, message = "La organización de cada contacto admite hasta 120 caracteres.") String organizacion,
            @NotBlank(message = "Escribe el correo de cada contacto.")
            @Size(max = 254, message = "Uno de los correos de contacto es demasiado largo.")
            @Email(message = "Uno de los correos de contacto no tiene un formato válido.") String correo,
            @NotBlank(message = "Escribe el teléfono de cada contacto.")
            @Size(max = 30, message = "Uno de los teléfonos de contacto es demasiado largo.") String telefono) {
    }
}
