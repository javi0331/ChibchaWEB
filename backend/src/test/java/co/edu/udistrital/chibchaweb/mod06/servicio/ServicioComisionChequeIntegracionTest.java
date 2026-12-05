package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod06.dominio.Cheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoCheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebaschequeservicio;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ServicioComisionChequeIntegracionTest extends BaseIntegracionComision {

    private List<Future<String>> lanzar(ExecutorService hilos, CountDownLatch salida, List<Integer> liquidaciones) {
        List<Future<String>> resultados = new ArrayList<>();
        for (Integer id : liquidaciones) {
            Callable<String> tarea = () -> {
                salida.await();
                try {
                    return servicioComision.generarCheque(id).getConsecutivo();
                } catch (IllegalStateException e) {
                    return null;
                }
            };
            resultados.add(hilos.submit(tarea));
        }
        return resultados;
    }

    @Test
    void elFlujoCompletoDeBaseACalculoAprobacionYChequeDaLosValoresExactosDeCadaCategoria() {
        Integer basico = distribuidor(false);
        Integer premium = distribuidor(true);
        pagar(basico, "3000000.50");
        pagar(basico, "2235999.50");
        pagar(premium, "9480000.00");
        Periodo periodo = new Periodo(hoy(), hoy());
        Integer aprobador = empleado("9200000001", "financiero.cheque@chibcha.co");
        servicioComision.calcularComisiones(periodo);
        Integer idBasico = liquidacionDe(basico, periodo).getId();
        Integer idPremium = liquidacionDe(premium, periodo).getId();
        servicioComision.aprobarLiquidacion(idBasico, aprobador);
        servicioComision.aprobarLiquidacion(idPremium, aprobador);
        assertTrue(servicioComision.listarAprobadasSinCheque().stream().map(LiquidacionComision::getId)
                .toList().containsAll(List.of(idBasico, idPremium)));

        Cheque deBasico = servicioComision.generarCheque(idBasico);
        Cheque dePremium = servicioComision.generarCheque(idPremium);

        assertEquals(new BigDecimal("523600.00"), deBasico.getValor().getMonto());
        assertEquals("QUINIENTOS VEINTITRÉS MIL SEISCIENTOS PESOS M/CTE", deBasico.getValorEnLetras());
        assertEquals("Beneficiario Cheque " + beneficiarioNumero(basico) + " SAS", deBasico.getBeneficiario());
        assertEquals(new BigDecimal("1422000.00"), dePremium.getValor().getMonto());
        assertEquals("UN MILLÓN CUATROCIENTOS VEINTIDÓS MIL PESOS M/CTE", dePremium.getValorEnLetras());
        assertEquals(EstadoCheque.GIRADO, dePremium.getEstado());
        assertEquals(hoy(), dePremium.getFechaGiro());
        assertTrue(deBasico.getConsecutivo().matches("CH-[0-9]{6}"));
        transaccion.executeWithoutResult(estado -> {
            LiquidacionComision liquidacion = repositorioLiquidacion.buscarPorId(idPremium).orElseThrow();
            assertEquals(EstadoLiquidacion.GIRADA, liquidacion.getEstado());
            assertEquals(CategoriaDistribuidor.PREMIUM, liquidacion.getCategoriaAplicada());
            assertEquals(dePremium.getConsecutivo(), liquidacion.getCheque().getConsecutivo());
            assertEquals(aprobador, liquidacion.getAprobador().getId());
            assertTrue(liquidacion.getCheque().valoresCoinciden());
        });
        assertTrue(servicioComision.listarAprobadasSinCheque().stream().map(LiquidacionComision::getId)
                .noneMatch(id -> id.equals(idBasico) || id.equals(idPremium)));
    }

    private String beneficiarioNumero(Integer idDistribuidor) {
        return transaccion.execute(estado -> repositorioDistribuidor.buscarPorId(idDistribuidor).orElseThrow()
                .getBeneficiarioCheque().replace("Beneficiario Cheque ", "").replace(" SAS", ""));
    }

    @Test
    void dosGirosConcurrentesDeLaMismaLiquidacionDejanUnSoloCheque() throws Exception {
        Integer idLiquidacion = aprobada("9200000002", "financiero.uno@chibcha.co", new Fecha(2026, 7, 1), new Fecha(2026, 7, 31));
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(3);
        List<Future<String>> resultados = lanzar(hilos, salida, List.of(idLiquidacion, idLiquidacion, idLiquidacion));
        salida.countDown();
        int giros = 0;
        for (Future<String> resultado : resultados) {
            if (resultado.get() != null) {
                giros++;
            }
        }
        hilos.shutdown();

        assertEquals(1, giros);
        Long cheques = transaccion.execute(estado -> entityManager
                .createQuery("select count(c) from Cheque c where c.liquidacion.id = :id", Long.class)
                .setParameter("id", idLiquidacion).getSingleResult());
        assertEquals(1L, cheques);
    }

    @Test
    void girosConcurrentesDeLiquidacionesDistintasNuncaRepitenNiSaltanElConsecutivo() throws Exception {
        List<Integer> liquidaciones = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            liquidaciones.add(aprobada("93000000" + i, "financiero.cons" + i + "@chibcha.co",
                    new Fecha(2026, 8, 1), new Fecha(2026, 8, 31)));
        }
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(4);
        List<Future<String>> resultados = lanzar(hilos, salida, liquidaciones);
        salida.countDown();
        List<String> consecutivos = new ArrayList<>();
        for (Future<String> resultado : resultados) {
            consecutivos.add(resultado.get());
        }
        hilos.shutdown();

        assertEquals(4, consecutivos.stream().distinct().count());
        assertTrue(consecutivos.stream().noneMatch(c -> c == null));
        List<String> todos = transaccion.execute(estado -> entityManager
                .createQuery("select c.consecutivo from Cheque c order by c.consecutivo", String.class).getResultList());
        for (int i = 0; i < todos.size(); i++) {
            assertEquals(String.format("CH-%06d", i + 1), todos.get(i));
        }
    }

    private Integer aprobada(String documento, String correo, Fecha inicio, Fecha fin) {
        Integer distribuidor = distribuidor(false);
        Integer idLiquidacion = liquidacionCalculada(distribuidor, "1000000", new Periodo(inicio, fin));
        servicioComision.aprobarLiquidacion(idLiquidacion, empleado(documento, correo));
        return idLiquidacion;
    }
}
