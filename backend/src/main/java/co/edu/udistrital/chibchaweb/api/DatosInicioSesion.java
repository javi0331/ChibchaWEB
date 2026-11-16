package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record DatosInicioSesion(
        @NotBlank(message = "Escribe tu correo electrónico.") @Email(message = "El correo no tiene un formato válido.") String correo,
        @NotBlank(message = "Escribe tu contraseña.") String contrasenia) {
}
