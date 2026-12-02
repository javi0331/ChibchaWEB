package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DatosSolicitudRecuperacion(
        @NotBlank(message = "Escribe tu correo electrónico.") @Size(max = 254, message = "El correo es demasiado largo.") String nombreUsuario) {
}
