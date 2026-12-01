package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosRegistroCliente(
        @NotNull(message = "Indica el tipo de documento.") TipoDocumento tipoDocumento,
        @NotBlank(message = "Escribe el número de documento.")
        @Pattern(regexp = "^[A-Za-z0-9]{5,20}$", message = "El número de documento debe tener de 5 a 20 letras o números.")
        String numeroDocumento,
        @NotBlank(message = "Escribe tus nombres.") @Size(max = 80, message = "Los nombres admiten hasta 80 caracteres.")
        String nombres,
        @Size(max = 80, message = "Los apellidos admiten hasta 80 caracteres.") String apellidos,
        @NotBlank(message = "Escribe tu correo electrónico.")
        @Email(message = "El correo no tiene un formato válido.")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+[.][^@\\s]+$", message = "El correo no tiene un formato válido.")
        @Size(max = 254, message = "El correo es demasiado largo.")
        String correo,
        @NotBlank(message = "Escribe tu teléfono.")
        @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.")
        String telefono,
        @NotNull(message = "Escribe tu dirección.") @Valid DatosDireccion direccion,
        @NotNull(message = "Registra una tarjeta de crédito.") @Valid DatosTarjeta tarjeta,
        @NotNull(message = "Debes aceptar la política de tratamiento de datos.") @Valid DatosAutorizacion autorizacion,
        @NotBlank(message = "Escribe una contraseña.") @Size(max = 128, message = "La contraseña es demasiado larga.")
        String contrasenia) {

    public record DatosDireccion(String lineaDireccion, String ciudad, String region, String codigoPostal,
                                 String codigoPais) {
    }

    public record DatosTarjeta(
            @NotBlank(message = "Indica la franquicia de la tarjeta.") String franquicia,
            String numero, String nombreTitular, Integer mesVencimiento, Integer anioVencimiento) {
    }

    public record DatosAutorizacion(
            @NotBlank(message = "Indica la versión de la política aceptada.")
            @Size(max = 20, message = "La versión de la política admite hasta 20 caracteres.")
            String versionPolitica,
            @NotNull(message = "Debes aceptar la política de tratamiento de datos.")
            @AssertTrue(message = "Debes aceptar la política de tratamiento de datos.")
            Boolean aceptada) {
    }
}
