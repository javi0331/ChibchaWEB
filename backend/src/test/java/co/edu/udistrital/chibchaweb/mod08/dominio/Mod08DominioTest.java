package co.edu.udistrital.chibchaweb.mod08.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class Mod08DominioTest {

    private static final FechaHora FECHA = new FechaHora(new Fecha(2026, 10, 20), 22, 0, 0);
    private static final String VISA_VALIDA = "4111111111111111";

    private final ReglaIntegridadReferencial integridad = new ReglaIntegridadReferencial();
    private final ReglaVigenciaPaquete vigencia = new ReglaVigenciaPaquete(List.of("Chibcha-Plata", "Chibcha-Oro"));
    private final ReglaConsistenciaPlan plan = new ReglaConsistenciaPlan(List.of(1, 3, 6, 12));
    private final ReglaValidezMedioPago medio = new ReglaValidezMedioPago();
    private final List<ReglaValidacion> reglas = List.of(integridad, vigencia, plan, medio);

    private static RegistroLegado registro(int linea, TipoRegistroLegado tipo, String clave, String contenido) {
        return new RegistroLegado(linea, tipo, clave, contenido);
    }

    private static LoteMigracion loteBase() {
        LoteMigracion lote = new LoteMigracion("exportacion.csv", FECHA);
        lote.agregarRegistro(registro(1, TipoRegistroLegado.CLIENTE, "CLI-1", "nombres=Martha;apellidos=Cely"));
        lote.agregarRegistro(registro(2, TipoRegistroLegado.SITIO_WEB, "SIT-1", "clienteLegado=CLI-1;nombre=celyartesanias"));
        return lote;
    }

    private void validar(LoteMigracion lote) {
        for (RegistroLegado registro : lote.obtenerRegistrosPendientes()) {
            for (ReglaValidacion regla : reglas) {
                regla.evaluar(registro, lote).ifPresent(d -> registro.agregarInconsistencia(new Inconsistencia(regla, d)));
            }
            registro.clasificar();
            lote.registrarAvance(registro.getNumeroLinea());
        }
    }

    @Test
    void reglasTienenSuClasificacionYCodigo() {
        assertEquals(Clasificacion.NO_CONFIABLE, integridad.getClasificacionSiFalla());
        assertEquals(Clasificacion.DUDOSO, vigencia.getClasificacionSiFalla());
        assertEquals(Clasificacion.DUDOSO, plan.getClasificacionSiFalla());
        assertEquals(Clasificacion.NO_CONFIABLE, medio.getClasificacionSiFalla());
        assertEquals("R-INT-01", integridad.getCodigo());
        assertEquals("R-VIG-01", vigencia.getCodigo());
        assertEquals("R-PLA-01", plan.getCodigo());
        assertEquals("R-MED-01", medio.getCodigo());
    }

    @Test
    void integridadVerificaClienteSitioYDominio() {
        LoteMigracion lote = loteBase();
        RegistroLegado dominioBueno = registro(3, TipoRegistroLegado.DOMINIO, "DOM-1", "sitioLegado=SIT-1;nombre=a.co");
        RegistroLegado dominioHuerfano = registro(4, TipoRegistroLegado.DOMINIO, "DOM-2", "sitioLegado=SIT-9;nombre=b.co");
        RegistroLegado sinReferencia = registro(5, TipoRegistroLegado.SITIO_WEB, "SIT-2", "nombre=c");
        RegistroLegado sitioHuerfano = registro(6, TipoRegistroLegado.SITIO_WEB, "SIT-3", "clienteLegado=CLI-9");
        assertTrue(integridad.evaluar(lote.getRegistros().get(0), lote).isEmpty());
        assertTrue(integridad.evaluar(lote.getRegistros().get(1), lote).isEmpty());
        assertTrue(integridad.evaluar(dominioBueno, lote).isEmpty());
        assertTrue(integridad.evaluar(dominioHuerfano, lote).get().contains("SIT-9, que no está en el lote"));
        assertTrue(integridad.evaluar(sinReferencia, lote).isPresent());
        assertTrue(integridad.evaluar(sitioHuerfano, lote).isPresent());
    }

    @Test
    void integridadVerificaMedioPagoYContrato() {
        LoteMigracion lote = loteBase();
        assertTrue(integridad.evaluar(registro(3, TipoRegistroLegado.MEDIO_PAGO, "MED-1", "clienteLegado=CLI-1"), lote).isEmpty());
        assertTrue(integridad.evaluar(registro(4, TipoRegistroLegado.MEDIO_PAGO, "MED-2", "clienteLegado=CLI-7"), lote).isPresent());
        assertTrue(integridad.evaluar(registro(5, TipoRegistroLegado.CONTRATO_HOSTING, "CON-1", "sitioLegado=SIT-1"), lote).isEmpty());
        assertTrue(integridad.evaluar(registro(6, TipoRegistroLegado.CONTRATO_HOSTING, "CON-2", "sitioLegado=SIT-5"), lote).isPresent());
    }

    @Test
    void vigenciaPaqueteSoloAplicaAContratos() {
        LoteMigracion lote = loteBase();
        assertTrue(vigencia.evaluar(registro(3, TipoRegistroLegado.CONTRATO_HOSTING, "C1", "paquete=Chibcha-Oro"), lote).isEmpty());
        assertTrue(vigencia.evaluar(registro(4, TipoRegistroLegado.CONTRATO_HOSTING, "C2", "paquete=Chibcha-Bronce"), lote)
                .get().contains("Chibcha-Bronce"));
        assertTrue(vigencia.evaluar(registro(5, TipoRegistroLegado.CONTRATO_HOSTING, "C3", "mesesPeriodo=3"), lote).isPresent());
        assertTrue(vigencia.evaluar(lote.getRegistros().get(0), lote).isEmpty());
    }

    @Test
    void vigenciaPaqueteSinCatalogoCargadoMarcaIncumplimiento() {
        ReglaVigenciaPaquete sinCatalogo = new ReglaVigenciaPaquete(List.of());
        assertTrue(sinCatalogo.evaluar(registro(1, TipoRegistroLegado.CONTRATO_HOSTING, "C", "paquete=X"), loteBase()).isPresent());
        sinCatalogo.establecerPaquetesVigentes(List.of("X"));
        assertTrue(sinCatalogo.evaluar(registro(1, TipoRegistroLegado.CONTRATO_HOSTING, "C", "paquete=X"), loteBase()).isEmpty());
    }

    @Test
    void consistenciaPlanValidaPeriodicidadYFechaDeCobro() {
        LoteMigracion lote = loteBase();
        assertTrue(plan.evaluar(registro(3, TipoRegistroLegado.CONTRATO_HOSTING, "C1", "mesesPeriodo=3"), lote).isEmpty());
        assertTrue(plan.evaluar(registro(4, TipoRegistroLegado.CONTRATO_HOSTING, "C2", "mesesPeriodo=2"), lote)
                .get().contains("2 meses"));
        assertTrue(plan.evaluar(registro(5, TipoRegistroLegado.CONTRATO_HOSTING, "C3", "mesesPeriodo=abc"), lote).isPresent());
        assertTrue(plan.evaluar(registro(6, TipoRegistroLegado.CONTRATO_HOSTING, "C4", "paquete=X"), lote).isPresent());
        assertTrue(plan.evaluar(registro(7, TipoRegistroLegado.CONTRATO_HOSTING, "C5",
                "mesesPeriodo=3;fechaInicio=2026-01-15;proximoCobro=2026-04-15"), lote).isEmpty());
        assertTrue(plan.evaluar(registro(8, TipoRegistroLegado.CONTRATO_HOSTING, "C6",
                "mesesPeriodo=3;fechaInicio=2026-01-15;proximoCobro=2026-10-15"), lote).isEmpty());
        assertTrue(plan.evaluar(registro(9, TipoRegistroLegado.CONTRATO_HOSTING, "C7",
                "mesesPeriodo=3;fechaInicio=2026-01-15;proximoCobro=2026-05-15"), lote).isPresent());
        assertTrue(plan.evaluar(registro(10, TipoRegistroLegado.CONTRATO_HOSTING, "C8",
                "mesesPeriodo=1;fechaInicio=2026-01-31;proximoCobro=2026-02-28"), lote).isEmpty());
        assertTrue(plan.evaluar(registro(11, TipoRegistroLegado.CONTRATO_HOSTING, "C9",
                "mesesPeriodo=3;fechaInicio=2026-01-15"), lote).isPresent());
        assertTrue(plan.evaluar(registro(12, TipoRegistroLegado.CONTRATO_HOSTING, "C10",
                "mesesPeriodo=3;fechaInicio=ayer;proximoCobro=hoy"), lote).isPresent());
    }

    @Test
    void validezMedioPagoReutilizaLaValidacionDeLaTarjeta() {
        LoteMigracion lote = loteBase();
        String ok = "clienteLegado=CLI-1;franquicia=VISA;numero=" + VISA_VALIDA + ";mes=12;anio=2099";
        assertTrue(medio.evaluar(registro(3, TipoRegistroLegado.MEDIO_PAGO, "M1", ok), lote).isEmpty());
        assertTrue(medio.evaluar(registro(4, TipoRegistroLegado.MEDIO_PAGO, "M2",
                ok.replace("4111111111111111", "4111111111111112")), lote).isPresent());
        assertTrue(medio.evaluar(registro(5, TipoRegistroLegado.MEDIO_PAGO, "M3",
                ok.replace("anio=2099", "anio=2001")), lote).isPresent());
        assertTrue(medio.evaluar(registro(6, TipoRegistroLegado.MEDIO_PAGO, "M4",
                ok.replace("franquicia=VISA", "franquicia=AMEX")), lote).get().contains("no es reconocida"));
        assertTrue(medio.evaluar(registro(7, TipoRegistroLegado.MEDIO_PAGO, "M5",
                ok.replace("VISA", "MASTERCARD")), lote).isPresent());
        assertTrue(medio.evaluar(registro(8, TipoRegistroLegado.MEDIO_PAGO, "M6", "clienteLegado=CLI-1;franquicia=VISA"), lote)
                .isPresent());
        assertTrue(medio.evaluar(registro(9, TipoRegistroLegado.MEDIO_PAGO, "M7",
                ok.replace("clienteLegado=CLI-1", "clienteLegado=CLI-9")), lote).isPresent());
        assertTrue(medio.evaluar(lote.getRegistros().get(0), lote).isEmpty());
    }

    @Test
    void elDetalleDeLaInconsistenciaNoIncluyeElNumeroCompleto() {
        LoteMigracion lote = loteBase();
        RegistroLegado malo = registro(3, TipoRegistroLegado.MEDIO_PAGO, "M2",
                "clienteLegado=CLI-1;franquicia=VISA;numero=4111111111111112;mes=12;anio=2099");
        String detalle = medio.evaluar(malo, lote).orElseThrow();
        assertFalse(detalle.contains("4111111111111112"));
        assertTrue(detalle.contains("1112"));
        assertFalse(malo.toString().contains("4111111111111112"));
        assertFalse(malo.obtenerContenidoEnmascarado().contains("4111111111111112"));
        assertTrue(malo.obtenerContenidoEnmascarado().contains("numero=****1112"));
        assertFalse(new Inconsistencia(medio, "x").toString().isEmpty());
    }

    @Test
    void clasificacionEsLaPeorReglaIncumplida() {
        RegistroLegado limpio = registro(1, TipoRegistroLegado.CLIENTE, "C1", "nombres=A");
        limpio.clasificar();
        assertEquals(Clasificacion.CONFIABLE, limpio.getClasificacion());

        RegistroLegado dudoso = registro(2, TipoRegistroLegado.CLIENTE, "C2", "nombres=A");
        dudoso.agregarInconsistencia(new Inconsistencia(vigencia, "a"));
        dudoso.agregarInconsistencia(new Inconsistencia(plan, "b"));
        dudoso.clasificar();
        assertEquals(Clasificacion.DUDOSO, dudoso.getClasificacion());

        RegistroLegado malo = registro(3, TipoRegistroLegado.CLIENTE, "C3", "nombres=A");
        malo.agregarInconsistencia(new Inconsistencia(plan, "a"));
        malo.agregarInconsistencia(new Inconsistencia(medio, "b"));
        malo.agregarInconsistencia(new Inconsistencia(vigencia, "c"));
        malo.clasificar();
        assertEquals(Clasificacion.NO_CONFIABLE, malo.getClasificacion());
        assertEquals(Clasificacion.SIN_VALIDAR, registro(4, TipoRegistroLegado.CLIENTE, "C4", "").getClasificacion());
    }

    @Test
    void laMismaReglaNoSeRegistraDosVecesEnUnRegistro() {
        RegistroLegado registro = registro(1, TipoRegistroLegado.CLIENTE, "C1", "");
        registro.agregarInconsistencia(new Inconsistencia(plan, "a"));
        registro.agregarInconsistencia(new Inconsistencia(plan, "a"));
        assertEquals(1, registro.getInconsistencias().size());
    }

    @Test
    void obtenerCampoIgnoraMayusculasYValoresVacios() {
        RegistroLegado registro = registro(1, TipoRegistroLegado.CLIENTE, "C1", "Nombres=Ana;vacio=;clave=a=b");
        assertEquals(Optional.of("Ana"), registro.obtenerCampo("nombres"));
        assertEquals(Optional.of("a=b"), registro.obtenerCampo("clave"));
        assertTrue(registro.obtenerCampo("vacio").isEmpty());
        assertTrue(registro.obtenerCampo("otro").isEmpty());
    }

    @Test
    void registroValidaSusDatos() {
        assertThrows(IllegalArgumentException.class, () -> registro(0, TipoRegistroLegado.CLIENTE, "C", ""));
        assertThrows(IllegalArgumentException.class, () -> registro(1, null, "C", ""));
        assertThrows(IllegalArgumentException.class, () -> registro(1, TipoRegistroLegado.CLIENTE, " ", ""));
        assertThrows(IllegalArgumentException.class, () -> registro(1, TipoRegistroLegado.CLIENTE, "C", null));
        assertThrows(IllegalStateException.class, () -> registro(1, TipoRegistroLegado.CLIENTE, "C", "").marcarConsolidado());
    }

    @Test
    void agregarRegistroAumentaLeidosYRechazaLineaRepetida() {
        LoteMigracion lote = loteBase();
        assertEquals(2, lote.getTotalLeidos());
        assertEquals(EstadoLote.CARGADO, lote.getEstado());
        assertThrows(IllegalArgumentException.class,
                () -> lote.agregarRegistro(registro(2, TipoRegistroLegado.CLIENTE, "X", "")));
        assertEquals(2, lote.getTotalLeidos());
    }

    @Test
    void validacionReanudableDesdeElUltimoRegistroProcesado() {
        LoteMigracion lote = loteBase();
        lote.agregarRegistro(registro(3, TipoRegistroLegado.DOMINIO, "D1", "sitioLegado=SIT-1"));
        lote.agregarRegistro(registro(4, TipoRegistroLegado.DOMINIO, "D2", "sitioLegado=SIT-9"));
        RegistroLegado primero = lote.getRegistros().get(0);
        primero.clasificar();
        lote.registrarAvance(1);
        assertEquals(3, lote.obtenerRegistrosPendientes().size());
        assertEquals(2, lote.obtenerRegistrosPendientes().get(0).getNumeroLinea());
        assertThrows(IllegalStateException.class, lote::marcarValidado);
        assertThrows(IllegalArgumentException.class, () -> lote.registrarAvance(0));

        validar(lote);

        assertTrue(lote.obtenerRegistrosPendientes().isEmpty());
        assertEquals(4, lote.getUltimoRegistroProcesado());
        lote.marcarValidado();
        assertEquals(EstadoLote.VALIDADO, lote.getEstado());
        assertEquals(3, lote.getTotalConfiables());
        assertEquals(1, lote.getTotalNoConfiables());
    }

    @Test
    void cuadraControlSumaConsolidadosDudososYNoConfiables() {
        LoteMigracion lote = loteBase();
        lote.agregarRegistro(registro(3, TipoRegistroLegado.DOMINIO, "D2", "sitioLegado=SIT-9"));
        lote.agregarRegistro(registro(4, TipoRegistroLegado.CONTRATO_HOSTING, "K1", "sitioLegado=SIT-1;paquete=Viejo;mesesPeriodo=3"));
        validar(lote);
        assertFalse(lote.cuadraControl());
        lote.marcarValidado();
        assertEquals(2, lote.getTotalConfiables());
        assertEquals(1, lote.getTotalDudosos());
        assertEquals(1, lote.getTotalNoConfiables());
        lote.registrarConsolidacion(2, FECHA);
        assertTrue(lote.cuadraControl());
        assertEquals(EstadoLote.CONSOLIDADO, lote.getEstado());
        assertEquals(FECHA, lote.getFechaConsolidacion());
    }

    @Test
    void consolidarEsIdempotenteYSoloAceptaLosConfiables() {
        LoteMigracion lote = loteBase();
        assertThrows(IllegalStateException.class, () -> lote.registrarConsolidacion(2, FECHA));
        validar(lote);
        lote.marcarValidado();
        assertThrows(IllegalArgumentException.class, () -> lote.registrarConsolidacion(3, FECHA));
        assertThrows(IllegalArgumentException.class, () -> lote.registrarConsolidacion(-1, FECHA));
        assertEquals(2, lote.obtenerRegistrosPorConsolidar().size());
        lote.obtenerRegistrosPorConsolidar().forEach(RegistroLegado::marcarConsolidado);
        assertTrue(lote.obtenerRegistrosPorConsolidar().isEmpty());
        lote.registrarConsolidacion(2, FECHA);
        FechaHora otra = new FechaHora(new Fecha(2027, 1, 1), 0, 0, 0);
        lote.registrarConsolidacion(2, otra);
        assertEquals(2, lote.getTotalConsolidados());
        assertEquals(FECHA, lote.getFechaConsolidacion());
        assertThrows(IllegalStateException.class, () -> lote.registrarConsolidacion(1, otra));
        assertThrows(IllegalStateException.class,
                () -> lote.agregarRegistro(registro(9, TipoRegistroLegado.CLIENTE, "Z", "")));
    }

    @Test
    void loteValidaSusDatosYObtieneRegistrosPorClasificacion() {
        assertThrows(IllegalArgumentException.class, () -> new LoteMigracion(" ", FECHA));
        assertThrows(IllegalArgumentException.class, () -> new LoteMigracion("a.csv", null));
        LoteMigracion lote = loteBase();
        assertEquals(2, lote.obtenerRegistros(Clasificacion.SIN_VALIDAR).size());
        validar(lote);
        assertEquals(2, lote.obtenerRegistros(Clasificacion.CONFIABLE).size());
        assertTrue(lote.buscarRegistro(TipoRegistroLegado.CLIENTE, "CLI-1").isPresent());
        assertTrue(lote.buscarRegistro(TipoRegistroLegado.SITIO_WEB, "CLI-1").isEmpty());
    }

    @Test
    void reglaYInconsistenciaValidanSusDatos() {
        assertThrows(IllegalArgumentException.class, () -> new Inconsistencia(null, "x"));
        assertThrows(IllegalArgumentException.class, () -> new Inconsistencia(plan, " "));
        assertThrows(IllegalArgumentException.class, () -> new ReglaConsistenciaPlan(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ReglaVigenciaPaquete(null));
        assertEquals(Inconsistencia.LONGITUD_MAXIMA_DETALLE,
                new Inconsistencia(plan, "x".repeat(900)).getDetalle().length());
    }
}
