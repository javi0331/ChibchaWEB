package co.edu.udistrital.chibchaweb.mod06.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.Cheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class ServicioComisionImpl implements ServicioComision {

    private static final int INTENTOS_CONSECUTIVO = 5;

    private static final Logger REGISTRO = LoggerFactory.getLogger(ServicioComisionImpl.class);

    private final RepositorioLiquidacionComision repositorioLiquidacion;
    private final ServicioDistribuidor servicioDistribuidor;
    private final ServicioCobro servicioCobro;
    private final ServicioEmpleado servicioEmpleado;
    private final Map<CategoriaDistribuidor, PoliticaComision> politicas = new EnumMap<>(CategoriaDistribuidor.class);
    private final TransactionTemplate transaccion;
    private final Boolean programacionActiva;

    public ServicioComisionImpl(RepositorioLiquidacionComision repositorioLiquidacion,
                                ServicioDistribuidor servicioDistribuidor, ServicioCobro servicioCobro,
                                ServicioEmpleado servicioEmpleado, List<PoliticaComision> politicas, TransactionTemplate transaccion,
                                @Value("${chibchaweb.comision.programacion-activa:true}") Boolean programacionActiva) {
        if (politicas == null || politicas.isEmpty()) {
            throw new IllegalArgumentException("Se requiere al menos una política de comisión.");
        }
        for (PoliticaComision politica : politicas) {
            if (this.politicas.put(politica.obtenerCategoria(), politica) != null) {
                throw new IllegalArgumentException("Hay dos políticas de comisión para la categoría "
                        + politica.obtenerCategoria() + ".");
            }
        }
        this.repositorioLiquidacion = repositorioLiquidacion;
        this.servicioDistribuidor = servicioDistribuidor;
        this.servicioCobro = servicioCobro;
        this.servicioEmpleado = servicioEmpleado;
        this.transaccion = transaccion;
        this.programacionActiva = programacionActiva;
    }

    @Scheduled(cron = "${chibchaweb.comision.cron-calculo:0 0 3 1 * *}", zone = "America/Bogota")
    public void ejecutarCalculoProgramado() {
        if (!programacionActiva) {
            return;
        }
        Integer calculadas = calcularComisiones(mesAnterior(FechaHora.ahora().getFecha()));
        REGISTRO.info("Cálculo de comisiones programado: {} liquidaciones calculadas.", calculadas);
    }

    static Periodo mesAnterior(Fecha hoy) {
        LocalDate primero = LocalDate.of(hoy.getAnio(), hoy.getMes(), 1).minusMonths(1);
        LocalDate ultimo = primero.withDayOfMonth(primero.lengthOfMonth());
        return new Periodo(new Fecha(primero.getYear(), primero.getMonthValue(), primero.getDayOfMonth()),
                new Fecha(ultimo.getYear(), ultimo.getMonthValue(), ultimo.getDayOfMonth()));
    }

    @Override
    public Integer calcularComisiones(Periodo periodo) {
        if (periodo == null) {
            throw new IllegalArgumentException("Indica el periodo a liquidar.");
        }
        List<Integer> idsActivos = servicioDistribuidor.listarActivos().stream().map(Distribuidor::getId).toList();
        int calculadas = 0;
        for (Integer id : idsActivos) {
            try {
                if (Boolean.TRUE.equals(transaccion.execute(estado -> calcularDe(id, periodo)))) {
                    calculadas++;
                }
            } catch (RuntimeException e) {
                REGISTRO.warn("No se pudo calcular la comisión del distribuidor con id {}: {}.", id,
                        e.getClass().getSimpleName());
            }
        }
        return calculadas;
    }

    private Boolean calcularDe(Integer idDistribuidor, Periodo periodo) {
        if (repositorioLiquidacion.existeParaPeriodo(idDistribuidor, periodo)) {
            return false;
        }
        Dinero base = servicioCobro.calcularTotalFacturado(idDistribuidor, periodo);
        if (base.getMonto().signum() == 0) {
            return false;
        }
        LiquidacionComision liquidacion = nuevaLiquidacion(distribuidorDe(idDistribuidor), periodo, base);
        CategoriaDistribuidor categoria = liquidacion.getDistribuidor().getCategoria();
        PoliticaComision politica = politicas.get(categoria);
        if (politica == null) {
            throw new IllegalStateException("No hay una política de comisión para la categoría " + categoria + ".");
        }
        liquidacion.calcular(politica);
        repositorioLiquidacion.actualizar(liquidacion);
        return true;
    }

    @Override
    @Transactional
    public LiquidacionComision contabilizarBase(Integer idDistribuidor, Periodo periodo) {
        if (idDistribuidor == null) {
            throw new IllegalArgumentException("Indica el distribuidor.");
        }
        if (periodo == null) {
            throw new IllegalArgumentException("Indica el periodo a liquidar.");
        }
        Distribuidor distribuidor = distribuidorDe(idDistribuidor);
        if (repositorioLiquidacion.existeParaPeriodo(idDistribuidor, periodo)) {
            throw new IllegalStateException("El distribuidor ya tiene una liquidación para ese periodo.");
        }
        Dinero base = servicioCobro.calcularTotalFacturado(idDistribuidor, periodo);
        return nuevaLiquidacion(distribuidor, periodo, base);
    }

    private Distribuidor distribuidorDe(Integer idDistribuidor) {
        return servicioDistribuidor.buscarPorId(idDistribuidor)
                .orElseThrow(() -> new NoSuchElementException("El distribuidor no existe."));
    }

    private LiquidacionComision nuevaLiquidacion(Distribuidor distribuidor, Periodo periodo, Dinero base) {
        LiquidacionComision liquidacion = new LiquidacionComision(repositorioLiquidacion.siguienteNumero(),
                distribuidor, periodo, distribuidor.getTotalDominiosActivos(), base, FechaHora.ahora().getFecha());
        return repositorioLiquidacion.guardar(liquidacion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiquidacionComision> consultarLiquidaciones(Integer idDistribuidor, EstadoLiquidacion estado) {
        List<LiquidacionComision> encontradas = new ArrayList<>();
        if (idDistribuidor != null) {
            repositorioLiquidacion.buscarPorDistribuidor(idDistribuidor).stream()
                    .filter(liquidacion -> estado == null || liquidacion.getEstado() == estado)
                    .forEach(encontradas::add);
        } else if (estado != null) {
            encontradas.addAll(repositorioLiquidacion.buscarPorEstado(estado));
        } else {
            for (EstadoLiquidacion cada : EstadoLiquidacion.values()) {
                encontradas.addAll(repositorioLiquidacion.buscarPorEstado(cada));
            }
        }
        encontradas.sort(Comparator.comparing(LiquidacionComision::getId).reversed());
        return encontradas;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiquidacionComision> listarCalculadas() {
        return repositorioLiquidacion.buscarPorEstado(EstadoLiquidacion.CALCULADA);
    }

    @Override
    @Transactional
    public LiquidacionComision aprobarLiquidacion(Integer idLiquidacion, Integer idEmpleado) {
        if (idLiquidacion == null || idEmpleado == null) {
            throw new IllegalArgumentException("Indica la liquidación y el empleado que aprueba.");
        }
        LiquidacionComision liquidacion = repositorioLiquidacion.buscarPorIdParaActualizar(idLiquidacion)
                .orElseThrow(() -> new NoSuchElementException("No encontramos esa liquidación."));
        Empleado aprobador = servicioEmpleado.buscarPorId(idEmpleado)
                .orElseThrow(() -> new NoSuchElementException("El empleado aprobador no existe."));
        if (!aprobador.estaActivo()) {
            throw new IllegalStateException("El empleado aprobador no está activo.");
        }
        liquidacion.aprobar(aprobador, FechaHora.ahora().getFecha());
        return repositorioLiquidacion.actualizar(liquidacion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiquidacionComision> listarAprobadasSinCheque() {
        return repositorioLiquidacion.buscarPorEstado(EstadoLiquidacion.APROBADA).stream()
                .filter(LiquidacionComision::puedeGirarse)
                .toList();
    }

    @Override
    public Cheque generarCheque(Integer idLiquidacion) {
        if (idLiquidacion == null) {
            throw new IllegalArgumentException("Indica la liquidación a girar.");
        }
        for (int intento = 1; ; intento++) {
            try {
                return transaccion.execute(estado -> girar(idLiquidacion));
            } catch (DataIntegrityViolationException e) {
                if (intento >= INTENTOS_CONSECUTIVO) {
                    throw e;
                }
            }
        }
    }

    private Cheque girar(Integer idLiquidacion) {
        LiquidacionComision liquidacion = repositorioLiquidacion.buscarPorIdParaActualizar(idLiquidacion)
                .orElseThrow(() -> new NoSuchElementException("No encontramos esa liquidación."));
        if (!liquidacion.puedeGirarse()) {
            throw new IllegalStateException("La liquidación debe estar APROBADA y sin cheque para girarlo; estado actual: "
                    + liquidacion.getEstado() + ".");
        }
        Cheque cheque = new Cheque(repositorioLiquidacion.siguienteConsecutivoCheque(),
                liquidacion.getDistribuidor().getBeneficiarioCheque(), liquidacion.getValorComision(),
                FechaHora.ahora().getFecha());
        liquidacion.asignarCheque(cheque);
        repositorioLiquidacion.actualizar(liquidacion);
        return cheque;
    }
}
