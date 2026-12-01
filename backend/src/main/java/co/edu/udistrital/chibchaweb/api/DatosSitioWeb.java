package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DatosSitioWeb(
        @NotBlank(message = "El nombre del sitio es obligatorio.")
        @Size(max = 100, message = "El nombre del sitio admite hasta 100 caracteres.") String nombre,
        @NotBlank(message = "Elige la plataforma.") String plataforma,
        @NotNull(message = "Elige el paquete.") Integer idPaquete,
        @NotNull(message = "Elige el plan de pago.") Integer idPlan) {
}
