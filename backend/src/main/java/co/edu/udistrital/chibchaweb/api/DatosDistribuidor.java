package co.edu.udistrital.chibchaweb.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosDistribuidor(
        @NotBlank(message = "Escribe el NIT.")
        @Pattern(regexp = "^[0-9]{5,15}(-[0-9])?$", message = "El NIT debe tener de 5 a 15 dígitos, con dígito de verificación opcional.")
        String nit,
        @NotBlank(message = "Escribe la razón social.") @Size(max = 120, message = "La razón social admite hasta 120 caracteres.")
        String razonSocial,
        @NotBlank(message = "Escribe el nombre de contacto.") @Size(max = 80, message = "El nombre de contacto admite hasta 80 caracteres.")
        String nombreContacto,
        @NotBlank(message = "Escribe el correo electrónico.")
        @Email(message = "El correo no tiene un formato válido.")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+[.][^@\\s]+$", message = "El correo no tiene un formato válido.")
        @Size(max = 254, message = "El correo es demasiado largo.")
        String correo,
        @NotBlank(message = "Escribe el teléfono.")
        @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.")
        String telefono,
        @NotNull(message = "Escribe la dirección.") @Valid DatosRegistroCliente.DatosDireccion direccion,
        @NotBlank(message = "Escribe el beneficiario del cheque.")
        @Size(max = 120, message = "El beneficiario del cheque admite hasta 120 caracteres.")
        String beneficiarioCheque,
        @Valid DatosRegistroCliente.DatosTarjeta tarjeta,
        @NotBlank(message = "Escribe una contraseña inicial.") @Size(max = 128, message = "La contraseña es demasiado larga.")
        String contrasenia) {
}
