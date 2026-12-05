package co.edu.udistrital.chibchaweb.mod07.dominio;

import java.util.List;
import java.util.Objects;

public class ConstructorCadenaSoporte {

    public ConstructorCadenaSoporte() {
    }

    public NivelSoporte armar(List<NivelSoporte> niveles) {
        if (niveles == null || niveles.isEmpty()) {
            throw new IllegalArgumentException("La cadena de soporte requiere al menos un nivel.");
        }
        for (NivelSoporte nivel : niveles) {
            nivel.establecerSiguiente(nivel.getSiguiente());
        }
        List<NivelSoporte> iniciales = niveles.stream()
                .filter(candidato -> niveles.stream().noneMatch(otro -> esMismo(otro.getSiguiente(), candidato)))
                .toList();
        if (iniciales.size() != 1) {
            throw new IllegalStateException("La cadena de soporte debe tener un único nivel inicial.");
        }
        return iniciales.get(0);
    }

    private boolean esMismo(NivelSoporte a, NivelSoporte b) {
        if (a == null || b == null) {
            return false;
        }
        return a == b || (a.getId() != null && Objects.equals(a.getId(), b.getId()));
    }
}
