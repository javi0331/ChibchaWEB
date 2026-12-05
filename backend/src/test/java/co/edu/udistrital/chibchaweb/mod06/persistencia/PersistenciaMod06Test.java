package co.edu.udistrital.chibchaweb.mod06.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod06.dominio.Cheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoCheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionPremium;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasmod06;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaMod06Test {

    @Autowired
    private RepositorioLiquidacionComision repositorio;

    @PersistenceContext
    private EntityManager entityManager;

    private Distribuidor distribuidorSemilla() {
        return entityManager.createQuery("select d from Distribuidor d order by d.id", Distribuidor.class)
                .setMaxResults(1).getSingleResult();
    }

    private Empleado empleadoSemilla() {
        return entityManager.createQuery("select e from Empleado e order by e.id", Empleado.class)
                .setMaxResults(1).getSingleResult();
    }

    private LiquidacionComision nueva(Distribuidor distribuidor, Periodo periodo, String base) {
        return new LiquidacionComision(repositorio.siguienteNumero(), distribuidor, periodo, 134,
                new Dinero(new BigDecimal(base), "COP"), new Fecha(2026, 10, 1));
    }

    @Test
    void laLiquidacionConChequeSeGuardaYSeRecuperaPorLasConsultas() {
        Distribuidor distribuidor = distribuidorSemilla();
        Empleado aprobador = empleadoSemilla();
        Periodo periodo = new Periodo(new Fecha(2030, 1, 1), new Fecha(2030, 1, 31));
        assertFalse(repositorio.existeParaPeriodo(distribuidor.getId(), periodo));

        LiquidacionComision liquidacion = nueva(distribuidor, periodo, "9480000.10");
        LiquidacionComision guardada = repositorio.guardar(liquidacion);
        entityManager.flush();
        entityManager.clear();

        LiquidacionComision contabilizada = repositorio.buscarPorId(guardada.getId()).orElseThrow();
        assertEquals(EstadoLiquidacion.CONTABILIZADA, contabilizada.getEstado());
        assertEquals(new BigDecimal("9480000.10"), contabilizada.getBaseComision().getMonto());
        assertEquals("COP", contabilizada.getBaseComision().getCodigoMoneda());
        assertEquals(new Fecha(2030, 1, 31), contabilizada.getPeriodo().getFin());
        assertTrue(repositorio.existeParaPeriodo(distribuidor.getId(), periodo));
        assertTrue(repositorio.buscarPorEstado(EstadoLiquidacion.CONTABILIZADA).stream()
                .anyMatch(l -> l.getId().equals(guardada.getId())));

        contabilizada.calcular(new PoliticaComisionPremium());
        contabilizada.aprobar(entityManager.getReference(Empleado.class, aprobador.getId()), new Fecha(2030, 2, 5));
        String consecutivo = repositorio.siguienteConsecutivoCheque();
        contabilizada.asignarCheque(new Cheque(consecutivo, "TecnoRed S.A.S.",
                contabilizada.getValorComision(), new Fecha(2030, 2, 6)));
        repositorio.actualizar(contabilizada);
        entityManager.flush();
        entityManager.clear();

        LiquidacionComision girada = repositorio.buscarPorConsecutivoCheque(consecutivo).orElseThrow();
        assertEquals(guardada.getId(), girada.getId());
        assertEquals(EstadoLiquidacion.GIRADA, girada.getEstado());
        assertEquals(CategoriaDistribuidor.PREMIUM, girada.getCategoriaAplicada());
        assertEquals(0, new BigDecimal("0.15").compareTo(girada.getTasaAplicada()));
        assertEquals(new BigDecimal("1422000.02"), girada.getValorComision().getMonto());
        assertEquals(aprobador.getId(), girada.getAprobador().getId());
        assertEquals(new Fecha(2030, 2, 5), girada.getFechaAprobacion());
        assertEquals(EstadoCheque.GIRADO, girada.getCheque().getEstado());
        assertEquals(new BigDecimal("1422000.02"), girada.getCheque().getValor().getMonto());
        assertTrue(girada.getCheque().valoresCoinciden());
        assertEquals(girada.getId(), girada.getCheque().getLiquidacion().getId());
        assertEquals(1, repositorio.buscarPorDistribuidor(distribuidor.getId()).stream()
                .filter(l -> l.getId().equals(guardada.getId())).count());
        assertTrue(repositorio.buscarPorConsecutivoCheque("CH-NO-EXISTE").isEmpty());
    }

    @Test
    void existeParaPeriodoRechazaPeriodosSolapadosDeLiquidacionesNoAnuladas() {
        Distribuidor distribuidor = distribuidorSemilla();
        LiquidacionComision noviembre = repositorio.guardar(nueva(distribuidor,
                new Periodo(new Fecha(2032, 11, 1), new Fecha(2032, 11, 30)), "1000"));
        entityManager.flush();

        assertTrue(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 11, 2), new Fecha(2032, 12, 31))));
        assertTrue(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 10, 15), new Fecha(2032, 11, 1))));
        assertTrue(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 11, 30), new Fecha(2032, 11, 30))));
        assertTrue(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 10, 1), new Fecha(2032, 12, 31))));
        assertFalse(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 12, 1), new Fecha(2032, 12, 31))));
        assertFalse(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 10, 1), new Fecha(2032, 10, 31))));
        assertFalse(repositorio.existeParaPeriodo(distribuidor.getId() + 1000,
                new Periodo(new Fecha(2032, 11, 2), new Fecha(2032, 12, 31))));

        noviembre.anular();
        repositorio.actualizar(noviembre);
        entityManager.flush();

        assertFalse(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 11, 2), new Fecha(2032, 12, 31))));
        assertTrue(repositorio.existeParaPeriodo(distribuidor.getId(),
                new Periodo(new Fecha(2032, 11, 1), new Fecha(2032, 11, 15))));
    }

    @Test
    void losConsecutivosAvanzanSinSaltos() {
        int anio = LocalDate.now(ZoneId.of("America/Bogota")).getYear();
        String numero = repositorio.siguienteNumero();
        assertTrue(numero.matches("LQ-" + anio + "-[0-9]{4}"));
        repositorio.guardar(nueva(distribuidorSemilla(), new Periodo(new Fecha(2031, 1, 1), new Fecha(2031, 1, 31)), "1"));
        entityManager.flush();
        int antes = Integer.parseInt(numero.substring(numero.length() - 4));
        String despues = repositorio.siguienteNumero();
        assertEquals(antes + 1, Integer.parseInt(despues.substring(despues.length() - 4)));
        assertTrue(repositorio.siguienteConsecutivoCheque().matches("CH-[0-9]{6}"));
    }
}
