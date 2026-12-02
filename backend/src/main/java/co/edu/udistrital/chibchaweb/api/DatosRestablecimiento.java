package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DatosRestablecimiento(
        @NotBlank(message = "El enlace es inválido o venció. Solicita uno nuevo.") @Size(max = 200, message = "El enlace es inválido o venció. Solicita uno nuevo.") String token,
        @NotBlank(message = "Escribe la nueva contraseña.") @Size(max = 128, message = "La contraseña es demasiado larga.") String nuevaContrasenia) {
}
