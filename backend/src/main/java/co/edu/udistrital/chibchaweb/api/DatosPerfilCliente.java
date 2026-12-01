package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosPerfilCliente(
        @NotBlank(message = "Escribe tus nombres.") @Size(max = 80, message = "Los nombres admiten hasta 80 caracteres.")
        String nombres,
        @Size(max = 80, message = "Los apellidos admiten hasta 80 caracteres.") String apellidos,
        @NotBlank(message = "Escribe tu teléfono.")
        @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.")
        String telefono) {
}
