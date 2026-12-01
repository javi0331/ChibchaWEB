package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DatosInicioSesion(
        @NotBlank(message = "Escribe tu correo electrónico.") @Email(message = "El correo no tiene un formato válido.") String correo,
        @NotBlank(message = "Escribe tu contraseña.") @Size(max = 128, message = "La contraseña es demasiado larga.") String contrasenia) {
}
