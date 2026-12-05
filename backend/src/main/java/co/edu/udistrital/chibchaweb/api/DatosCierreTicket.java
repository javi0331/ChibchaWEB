package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DatosCierreTicket(
        @NotBlank(message = "Escribe la solución del ticket.")
        @Size(max = 2000, message = "La solución admite hasta 2000 caracteres.")
        String solucion) {
}
