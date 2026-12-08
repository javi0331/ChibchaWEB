package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record DatosAgenteSoporte(
        @NotNull(message = "Indica el tipo de documento.") TipoDocumento tipoDocumento,
        @NotBlank(message = "Escribe el número de documento.")
        @Pattern(regexp = "^[A-Za-z0-9]{5,20}$", message = "El número de documento debe tener de 5 a 20 letras o números.")
        String numeroDocumento,
        @NotBlank(message = "Escribe los nombres.") @Size(max = 80, message = "Los nombres admiten hasta 80 caracteres.")
        String nombres,
        @NotBlank(message = "Escribe los apellidos.") @Size(max = 80, message = "Los apellidos admiten hasta 80 caracteres.")
        String apellidos,
        @NotBlank(message = "Escribe el correo electrónico.")
        @Email(message = "El correo no tiene un formato válido.")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+[.][^@\\s]+$", message = "El correo no tiene un formato válido.")
        @Size(max = 254, message = "El correo es demasiado largo.")
        String correo,
        @NotBlank(message = "Escribe el teléfono.")
        @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.")
        String telefono,
        @NotBlank(message = "Escribe el área.") @Size(max = 60, message = "El área admite hasta 60 caracteres.")
        String area,
        @NotBlank(message = "Escribe la especialidad.") @Size(max = 60, message = "La especialidad admite hasta 60 caracteres.")
        String especialidad,
        @NotNull(message = "Indica la fecha de ingreso.") LocalDate fechaIngreso,
        @Positive(message = "El nivel de soporte no es válido.") Integer idNivel,
        @NotBlank(message = "Escribe una contraseña inicial.") @Size(max = 128, message = "La contraseña es demasiado larga.")
        String contrasenia) {
}
