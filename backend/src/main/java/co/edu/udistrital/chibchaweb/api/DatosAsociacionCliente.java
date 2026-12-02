package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DatosAsociacionCliente(
        @NotNull(message = "Indica el cliente.") @Positive(message = "El cliente no es válido.") Integer idCliente) {
}
