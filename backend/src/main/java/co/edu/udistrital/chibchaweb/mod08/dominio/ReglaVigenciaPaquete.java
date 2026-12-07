package co.edu.udistrital.chibchaweb.mod08.dominio;

import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class ReglaVigenciaPaquete extends ReglaValidacion {

    public static final String CODIGO = "R-VIG-01";

    private transient Set<String> paquetesVigentes = new HashSet<>();

    protected ReglaVigenciaPaquete() {
    }

    public ReglaVigenciaPaquete(Collection<String> paquetesVigentes) {
        super(CODIGO, "El paquete del contrato de hosting existe y está activo en el catálogo.", Clasificacion.DUDOSO);
        establecerPaquetesVigentes(paquetesVigentes);
    }

    public void establecerPaquetesVigentes(Collection<String> paquetesVigentes) {
        if (paquetesVigentes == null) {
            throw new IllegalArgumentException("Indica los paquetes vigentes del catálogo.");
        }
        this.paquetesVigentes = new HashSet<>(paquetesVigentes);
    }

    @Override
    public Optional<String> evaluar(RegistroLegado registro, LoteMigracion lote) {
        if (registro.getTipo() != TipoRegistroLegado.CONTRATO_HOSTING) {
            return Optional.empty();
        }
        Optional<String> paquete = registro.obtenerCampo("paquete");
        if (paquete.isEmpty()) {
            return Optional.of("El contrato " + registro.getClaveLegada() + " no indica su paquete.");
        }
        if (!paquetesVigentes.contains(paquete.get().trim())) {
            return Optional.of("El paquete " + paquete.get() + " no existe o no está activo en el catálogo actual.");
        }
        return Optional.empty();
    }
}
