package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DatosSeguimiento(
        @NotNull(message = "Indica el tipo de seguimiento (ACCION o COMUNICACION).") TipoSeguimiento tipo,
        @NotBlank(message = "Describe el seguimiento.")
        @Size(max = 2000, message = "La descripción admite hasta 2000 caracteres.")
        String descripcion) {
}
