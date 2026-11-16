package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import java.util.List;

public record VistaRegistrador(Integer id, String nombre, List<String> extensiones) {

    public static VistaRegistrador de(Registrador registrador) {
        return new VistaRegistrador(registrador.getId(), registrador.getNombre(),
                registrador.getExtensionesSoportadas().stream().sorted().toList());
    }
}
