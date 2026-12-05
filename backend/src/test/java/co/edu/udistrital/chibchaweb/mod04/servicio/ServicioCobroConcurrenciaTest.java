package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.integracion.PasarelaPago;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascobroconcurrencia;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ServicioCobroConcurrenciaTest {

    @Autowired
    private ServicioCobro servicioCobro;

    @Autowired
    private RepositorioOrdenCobro repositorioOrden;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @Autowired
    private TransactionTemplate transaccion;

    @MockitoSpyBean
    private PasarelaPago pasarela;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void dosDisparosSimultaneosDeLaMismaOrdenCobranUnaSolaVez() throws Exception {
        int anio = FechaHora.ahora().getFecha().getAnio();
        Fecha hoy = FechaHora.ahora().getFecha();
        LocalDate limite = LocalDate.of(hoy.getAnio(), hoy.getMes(), hoy.getDia()).plusDays(15);
        Integer idOrden = transaccion.execute(estado -> {
            Cliente cliente = repositorioCliente.guardar(new Cliente(TipoDocumento.CC, "9400000001", "Pago",
                    "Concurrente", "concurrente@cobro.co", "+573001112233",
                    new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                    new TarjetaVisa("4111111111111111", "PAGO CONCURRENTE", 12, anio + 3),
                    new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora())));
            SitioWeb sitio = entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                    .setMaxResults(1).getSingleResult();
            LineaCobro linea = new LineaCobro(sitio, new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                    new Dinero(new BigDecimal("139900.50"), "COP"), "Chibcha-Oro trimestral");
            return repositorioOrden.guardar(new OrdenCobro(repositorioOrden.siguienteNumero(), cliente, hoy,
                    new Fecha(limite.getYear(), limite.getMonthValue(), limite.getDayOfMonth()), linea)).getId();
        });

        int hilos = 4;
        ExecutorService ejecutor = Executors.newFixedThreadPool(hilos);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<?>> tareas = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            tareas.add(ejecutor.submit(() -> {
                salida.await();
                return servicioCobro.cobrarOrden(idOrden);
            }));
        }
        salida.countDown();
        for (Future<?> tarea : tareas) {
            tarea.get();
        }
        ejecutor.shutdown();

        OrdenCobro leida = transaccion.execute(estado -> {
            OrdenCobro orden = repositorioOrden.buscarPorId(idOrden).orElseThrow();
            return orden;
        });
        assertEquals(1, leida.getPagos().size());
        assertEquals(EstadoOrdenCobro.PAGADA, leida.getEstado());
        verify(pasarela, times(1)).cargar(any(), any(), any());
    }
}
