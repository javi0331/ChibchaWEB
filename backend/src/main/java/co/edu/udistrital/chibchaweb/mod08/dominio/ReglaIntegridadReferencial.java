package co.edu.udistrital.chibchaweb.mod08.dominio;

import java.util.Optional;

public class ReglaIntegridadReferencial extends ReglaValidacion {

    public static final String CODIGO = "R-INT-01";

    public ReglaIntegridadReferencial() {
        super(CODIGO, "Cada sitio, dominio y medio de pago del lote pertenece a un cliente del mismo lote o ya registrado.",
                Clasificacion.NO_CONFIABLE);
    }

    @Override
    public Optional<String> evaluar(RegistroLegado registro, LoteMigracion lote) {
        return switch (registro.getTipo()) {
            case CLIENTE -> Optional.empty();
            case SITIO_WEB -> verificar(registro, lote, "clienteLegado", TipoRegistroLegado.CLIENTE, "El sitio", "cliente");
            case DOMINIO -> verificar(registro, lote, "sitioLegado", TipoRegistroLegado.SITIO_WEB, "El dominio", "sitio");
            case MEDIO_PAGO -> verificar(registro, lote, "clienteLegado", TipoRegistroLegado.CLIENTE,
                    "El medio de pago", "cliente");
            case CONTRATO_HOSTING -> verificar(registro, lote, "sitioLegado", TipoRegistroLegado.SITIO_WEB,
                    "El contrato", "sitio");
        };
    }

    private Optional<String> verificar(RegistroLegado registro, LoteMigracion lote, String campo,
                                       TipoRegistroLegado tipoPadre, String sujeto, String padre) {
        Optional<String> referencia = registro.obtenerCampo(campo);
        if (referencia.isEmpty()) {
            return Optional.of(sujeto + " " + registro.getClaveLegada() + " no indica su " + padre + " (campo " + campo + ").");
        }
        if (lote.buscarRegistro(tipoPadre, referencia.get()).isEmpty()) {
            return Optional.of(sujeto + " " + registro.getClaveLegada() + " apunta al " + padre + " "
                    + referencia.get() + ", que no está en el lote.");
        }
        return Optional.empty();
    }
}
