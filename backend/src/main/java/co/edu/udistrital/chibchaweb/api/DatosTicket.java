package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DatosTicket(
        @NotNull(message = "Elige el sitio web afectado.") Integer idSitioWeb,
        @NotNull(message = "Elige la categoría del problema.") Integer idCategoria,
        @NotBlank(message = "Describe el problema.")
        @Size(min = 10, max = 2000, message = "La descripción debe tener entre 10 y 2000 caracteres.")
        String descripcion) {
}
