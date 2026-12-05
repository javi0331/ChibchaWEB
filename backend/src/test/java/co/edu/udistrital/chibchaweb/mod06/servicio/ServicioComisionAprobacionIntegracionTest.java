package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasaprobacionservicio;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ServicioComisionAprobacionIntegracionTest extends BaseIntegracionComision {

    @Test
    void dosAprobacionesConcurrentesDeLaMismaLiquidacionSoloTienenUnGanador() throws Exception {
        Integer distribuidor = distribuidor(false);
        Integer idLiquidacion = liquidacionCalculada(distribuidor, "1000000", new Periodo(new Fecha(2026, 5, 1), new Fecha(2026, 5, 31)));
        Integer aprobadorUno = empleado("9100000001", "aprobador.uno@chibcha.co");
        Integer aprobadorDos = empleado("9100000002", "aprobador.dos@chibcha.co");
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Future<Boolean>> resultados = new ArrayList<>();
        for (Integer aprobador : List.of(aprobadorUno, aprobadorDos)) {
            Callable<Boolean> tarea = () -> {
                salida.await();
                try {
                    servicioComision.aprobarLiquidacion(idLiquidacion, aprobador);
                    return true;
                } catch (IllegalStateException e) {
                    return false;
                }
            };
            resultados.add(hilos.submit(tarea));
        }
        salida.countDown();
        int ganadores = 0;
        for (Future<Boolean> resultado : resultados) {
            if (resultado.get()) {
                ganadores++;
            }
        }
        hilos.shutdown();

        assertEquals(1, ganadores);
        LiquidacionComision guardada = transaccion.execute(estado -> {
            LiquidacionComision liquidacion = repositorioLiquidacion.buscarPorId(idLiquidacion).orElseThrow();
            assertTrue(List.of(aprobadorUno, aprobadorDos).contains(liquidacion.getAprobador().getId()));
            return liquidacion;
        });
        assertEquals(EstadoLiquidacion.APROBADA, guardada.getEstado());
    }

    @Test
    void aprobarPersisteElAprobadorLaFechaYSaleDeLasCalculadas() {
        Integer distribuidor = distribuidor(false);
        Integer idLiquidacion = liquidacionCalculada(distribuidor, "2000000", new Periodo(new Fecha(2026, 6, 1), new Fecha(2026, 6, 30)));
        Integer aprobador = empleado("9100000003", "aprobador.tres@chibcha.co");
        assertTrue(servicioComision.listarCalculadas().stream().anyMatch(l -> l.getId().equals(idLiquidacion)));

        servicioComision.aprobarLiquidacion(idLiquidacion, aprobador);

        transaccion.executeWithoutResult(estado -> {
            LiquidacionComision liquidacion = repositorioLiquidacion.buscarPorId(idLiquidacion).orElseThrow();
            assertEquals(aprobador, liquidacion.getAprobador().getId());
            assertEquals(hoy(), liquidacion.getFechaAprobacion());
        });
        assertTrue(servicioComision.listarCalculadas().stream().noneMatch(l -> l.getId().equals(idLiquidacion)));
    }
}
