package co.edu.udistrital.chibchaweb.mod08.dominio;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public class ReglaConsistenciaPlan extends ReglaValidacion {

    public static final String CODIGO = "R-PLA-01";
    public static final List<Integer> MESES_POR_DEFECTO = List.of(1, 3, 6, 12);
    private static final int MAXIMO_PERIODOS = 1200;

    private transient List<Integer> mesesValidos = MESES_POR_DEFECTO;

    protected ReglaConsistenciaPlan() {
    }

    public ReglaConsistenciaPlan(Collection<Integer> mesesValidos) {
        super(CODIGO, "La periodicidad del contrato corresponde a un plan válido (1, 3, 6 o 12 meses).", Clasificacion.DUDOSO);
        if (mesesValidos == null || mesesValidos.isEmpty() || mesesValidos.stream().anyMatch(m -> m == null || m < 1)) {
            throw new IllegalArgumentException("Indica al menos una periodicidad válida en meses.");
        }
        this.mesesValidos = List.copyOf(mesesValidos);
    }

    @Override
    public Optional<String> evaluar(RegistroLegado registro, LoteMigracion lote) {
        if (registro.getTipo() != TipoRegistroLegado.CONTRATO_HOSTING) {
            return Optional.empty();
        }
        Optional<String> texto = registro.obtenerCampo("mesesPeriodo");
        if (texto.isEmpty()) {
            return Optional.of("El contrato " + registro.getClaveLegada() + " no indica su periodicidad (campo mesesPeriodo).");
        }
        Integer meses = entero(texto.get().trim());
        if (meses == null || !mesesValidos.contains(meses)) {
            return Optional.of("La periodicidad de " + texto.get() + " meses no corresponde a ningún plan.");
        }
        Optional<String> inicio = registro.obtenerCampo("fechaInicio");
        Optional<String> proximo = registro.obtenerCampo("proximoCobro");
        if (inicio.isEmpty() && proximo.isEmpty()) {
            return Optional.empty();
        }
        if (inicio.isEmpty() || proximo.isEmpty()) {
            return Optional.of("El contrato " + registro.getClaveLegada()
                    + " debe traer fechaInicio y proximoCobro juntos para verificar su plan.");
        }
        LocalDate desde = fecha(inicio.get().trim());
        LocalDate hasta = fecha(proximo.get().trim());
        if (desde == null || hasta == null) {
            return Optional.of("Las fechas del contrato " + registro.getClaveLegada() + " no tienen el formato AAAA-MM-DD.");
        }
        if (!corresponde(desde, hasta, meses)) {
            return Optional.of("La próxima fecha de cobro " + hasta + " no corresponde a una periodicidad de "
                    + meses + " meses desde " + desde + ".");
        }
        return Optional.empty();
    }

    private boolean corresponde(LocalDate desde, LocalDate hasta, int meses) {
        for (int periodo = 1; periodo <= MAXIMO_PERIODOS; periodo++) {
            LocalDate esperada = desde.plusMonths((long) periodo * meses);
            if (esperada.equals(hasta)) {
                return true;
            }
            if (esperada.isAfter(hasta)) {
                return false;
            }
        }
        return false;
    }

    private static Integer entero(String texto) {
        try {
            return Integer.valueOf(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
