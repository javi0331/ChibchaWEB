package co.edu.udistrital.chibchaweb.mod02.servicio;

import java.util.regex.Pattern;

final class ValidacionesPerfil {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+[.][^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+[1-9][0-9]{6,14}$");

    private ValidacionesPerfil() {
    }

    static void exigirTexto(String valor, int maximo, String mensaje) {
        if (valor == null || valor.isBlank() || valor.length() > maximo) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    static void exigirPatron(String valor, Pattern patron, String mensaje) {
        if (valor == null || !patron.matcher(valor).matches()) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    static void exigirCorreo(String correo) {
        exigirPatron(correo, CORREO, "El correo no tiene un formato válido.");
        if (correo.length() > 254) {
            throw new IllegalArgumentException("El correo es demasiado largo.");
        }
    }

    static void exigirTelefono(String telefono) {
        exigirPatron(telefono, TELEFONO, "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.");
    }
}
