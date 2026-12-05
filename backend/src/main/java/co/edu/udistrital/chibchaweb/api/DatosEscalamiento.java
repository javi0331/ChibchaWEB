package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DatosEscalamiento(
        @NotBlank(message = "Escribe el motivo del escalamiento.")
        @Size(max = 2000, message = "El motivo admite hasta 2000 caracteres.")
        String motivo) {
}
