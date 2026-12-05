package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import org.springframework.test.util.ReflectionTestUtils;

final class ReflectionNivel {

    private ReflectionNivel() {
    }

    static void cambiarCodigo(NivelSoporte nivel, String codigo, String nombre) {
        ReflectionTestUtils.setField(nivel, "codigo", codigo);
        ReflectionTestUtils.setField(nivel, "nombre", nombre);
    }
}
