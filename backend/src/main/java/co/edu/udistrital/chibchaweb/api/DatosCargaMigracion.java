package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosCargaMigracion(
        @NotBlank(message = "Indica el nombre del archivo exportado del sistema legado.")
        @Size(max = 100, message = "El nombre del archivo admite hasta 100 caracteres.")
        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9._-]*\\.(?i:csv|txt)$",
                message = "El nombre del archivo solo admite letras, números, punto, guion y guion bajo, y debe terminar en .csv o .txt.")
        String nombreArchivo) {
}
