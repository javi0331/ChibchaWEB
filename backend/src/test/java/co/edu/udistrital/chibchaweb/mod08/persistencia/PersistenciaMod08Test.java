package co.edu.udistrital.chibchaweb.mod08.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod08.dominio.Clasificacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.EstadoLote;
import co.edu.udistrital.chibchaweb.mod08.dominio.Inconsistencia;
import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaConsistenciaPlan;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaIntegridadReferencial;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidezMedioPago;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaVigenciaPaquete;
import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.dominio.RepositorioLoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.TipoRegistroLegado;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasmod08;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaMod08Test {

    private static final FechaHora FECHA = new FechaHora(new Fecha(2026, 10, 20), 22, 0, 0);
    private static final String PAN = "4111111111111111";

    @Autowired
    private RepositorioLoteMigracion repositorio;

    @PersistenceContext
    private EntityManager entityManager;

    private LoteMigracion loteConTarjeta() {
        LoteMigracion lote = new LoteMigracion("exportacion_prueba.csv", FECHA);
        lote.agregarRegistro(new RegistroLegado(1, TipoRegistroLegado.CLIENTE, "CLI-1",
                "nombres=Martha Lucía;apellidos=Cely Rojas"));
        lote.agregarRegistro(new RegistroLegado(2, TipoRegistroLegado.MEDIO_PAGO, "MED-1",
                "clienteLegado=CLI-1;franquicia=VISA;numero=" + PAN + ";mes=8;anio=2099"));
        lote.agregarRegistro(new RegistroLegado(3, TipoRegistroLegado.DOMINIO, "DOM-1",
                "sitioLegado=SIT-9;nombre=celyartesanias.co"));
        return lote;
    }

    private void refrescar() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void lasCuatroReglasEstanSembradasConSuTipo() {
        List<ReglaValidacion> reglas = repositorio.listarReglas();
        assertEquals(List.of("R-INT-01", "R-VIG-01", "R-PLA-01", "R-MED-01"),
                reglas.stream().map(ReglaValidacion::getCodigo).toList());
        assertInstanceOf(ReglaIntegridadReferencial.class, reglas.get(0));
        assertInstanceOf(ReglaVigenciaPaquete.class, reglas.get(1));
        assertInstanceOf(ReglaConsistenciaPlan.class, reglas.get(2));
        assertInstanceOf(ReglaValidezMedioPago.class, reglas.get(3));
        assertEquals(Clasificacion.NO_CONFIABLE, reglas.get(0).getClasificacionSiFalla());
        assertEquals(Clasificacion.DUDOSO, reglas.get(1).getClasificacionSiFalla());
        assertEquals(Clasificacion.DUDOSO, reglas.get(2).getClasificacionSiFalla());
        assertEquals(Clasificacion.NO_CONFIABLE, reglas.get(3).getClasificacionSiFalla());
        assertTrue(reglas.get(2).evaluar(new RegistroLegado(1, TipoRegistroLegado.CONTRATO_HOSTING, "C", "mesesPeriodo=6"),
                new LoteMigracion("a.csv", FECHA)).isEmpty());
    }

    @Test
    void guardaYLeeUnLoteConSusRegistrosEInconsistencias() {
        LoteMigracion lote = loteConTarjeta();
        List<ReglaValidacion> reglas = repositorio.listarReglas();
        RegistroLegado dominio = lote.getRegistros().get(2);
        dominio.agregarInconsistencia(new Inconsistencia(reglas.get(0),
                "El dominio DOM-1 apunta al sitio SIT-9, que no está en el lote."));
        dominio.clasificar();
        lote.getRegistros().get(0).clasificar();
        lote.getRegistros().get(1).clasificar();
        lote.registrarAvance(3);
        Integer id = repositorio.guardar(lote).getId();
        assertNotNull(id);
        refrescar();

        LoteMigracion leido = repositorio.buscarPorId(id).orElseThrow();
        assertEquals("exportacion_prueba.csv", leido.getNombreArchivoOrigen());
        assertEquals(FECHA, leido.getFechaCarga());
        assertEquals(EstadoLote.CARGADO, leido.getEstado());
        assertEquals(3, leido.getTotalLeidos());
        assertEquals(3, leido.getUltimoRegistroProcesado());
        assertEquals(3, leido.getRegistros().size());
        assertEquals(List.of(1, 2, 3), leido.getRegistros().stream().map(RegistroLegado::getNumeroLinea).toList());
        assertEquals(2, leido.getTotalConfiables());
        assertEquals(1, leido.getTotalNoConfiables());
        RegistroLegado leidoDominio = leido.getRegistros().get(2);
        assertEquals(Clasificacion.NO_CONFIABLE, leidoDominio.getClasificacion());
        assertFalse(leidoDominio.getConsolidado());
        assertEquals(1, leidoDominio.getInconsistencias().size());
        assertEquals("R-INT-01", leidoDominio.getInconsistencias().get(0).getRegla().getCodigo());
        assertInstanceOf(ReglaIntegridadReferencial.class, leidoDominio.getInconsistencias().get(0).getRegla());
        assertEquals("Martha Lucía", leido.getRegistros().get(0).obtenerCampo("nombres").orElseThrow());
    }

    @Test
    void laTarjetaSeGuardaCifradaYSeLeeEnClaro() {
        Integer id = repositorio.guardar(loteConTarjeta()).getId();
        refrescar();

        Object almacenado = entityManager.createNativeQuery(
                "select contenido from registro_legado where id_lote = :id and numero_linea = 2")
                .setParameter("id", id).getSingleResult();
        String contenidoBd = almacenado.toString();
        assertFalse(contenidoBd.contains(PAN));
        assertTrue(contenidoBd.contains("numero=AES-256-GCM:clave-2026-01:"));
        assertTrue(contenidoBd.contains("clienteLegado=CLI-1;franquicia=VISA;"));
        assertTrue(contenidoBd.endsWith(";mes=8;anio=2099"));

        RegistroLegado leido = repositorio.buscarPorId(id).orElseThrow().getRegistros().get(1);
        assertEquals(PAN, leido.obtenerCampo("numero").orElseThrow());
        assertFalse(leido.toString().contains(PAN));
        assertFalse(leido.obtenerContenidoEnmascarado().contains(PAN));
    }

    @Test
    void actualizaClasificacionesAvanceYCifrasDeControl() {
        LoteMigracion lote = loteConTarjeta();
        Integer id = repositorio.guardar(lote).getId();
        refrescar();

        LoteMigracion cargado = repositorio.buscarPorId(id).orElseThrow();
        for (RegistroLegado registro : cargado.getRegistros()) {
            registro.clasificar();
        }
        cargado.registrarAvance(3);
        cargado.marcarValidado();
        repositorio.actualizar(cargado);
        refrescar();

        LoteMigracion validado = repositorio.buscarPorId(id).orElseThrow();
        assertEquals(EstadoLote.VALIDADO, validado.getEstado());
        assertEquals(1, repositorio.listarPorEstado(EstadoLote.VALIDADO).stream().filter(l -> l.getId().equals(id)).count());
        validado.getRegistros().forEach(RegistroLegado::marcarConsolidado);
        validado.registrarConsolidacion(3, FECHA);
        repositorio.actualizar(validado);
        refrescar();

        LoteMigracion consolidado = repositorio.buscarPorId(id).orElseThrow();
        assertEquals(EstadoLote.CONSOLIDADO, consolidado.getEstado());
        assertEquals(3, consolidado.getTotalConsolidados());
        assertEquals(FECHA, consolidado.getFechaConsolidacion());
        assertTrue(consolidado.cuadraControl());
        assertTrue(consolidado.getRegistros().stream().allMatch(RegistroLegado::getConsolidado));
        assertEquals(PAN, consolidado.getRegistros().get(1).obtenerCampo("numero").orElseThrow());
        Object almacenado = entityManager.createNativeQuery(
                "select contenido from registro_legado where id_lote = :id and numero_linea = 2")
                .setParameter("id", id).getSingleResult();
        assertFalse(almacenado.toString().contains(PAN));
    }

    @Test
    void listaLotesPorEstadoYNoEncuentraIdsAjenos() {
        Integer id = repositorio.guardar(loteConTarjeta()).getId();
        refrescar();
        assertTrue(repositorio.listarPorEstado(EstadoLote.CARGADO).stream().anyMatch(l -> l.getId().equals(id)));
        assertTrue(repositorio.listarPorEstado(EstadoLote.CANCELADO).isEmpty());
        assertTrue(repositorio.buscarPorId(-1).isEmpty());
    }

    @Test
    void elContenidoLeidoConClaveInvalidaNoExponeNada() {
        Integer id = repositorio.guardar(loteConTarjeta()).getId();
        refrescar();
        entityManager.createNativeQuery("update registro_legado set contenido = :c where id_lote = :id and numero_linea = 2")
                .setParameter("c", "franquicia=VISA;numero=AES-256-GCM:clave-2026-01:Lx7cV0bN3mQ6wE9rT2yU5iO8pA1sD4fG7hJ0kL3zX6c=;mes=8")
                .setParameter("id", id).executeUpdate();
        entityManager.clear();
        RegistroLegado leido = repositorio.buscarPorId(id).orElseThrow().getRegistros().get(1);
        assertTrue(leido.obtenerCampo("numero").orElseThrow().startsWith("ILEGIBLE:AES-256-GCM:"));
        assertTrue(leido.obtenerContenidoEnmascarado().contains("numero=****;"));
        assertEquals("VISA", leido.obtenerCampo("franquicia").orElseThrow());
    }
}
