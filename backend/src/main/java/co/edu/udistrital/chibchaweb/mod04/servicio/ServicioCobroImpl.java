package co.edu.udistrital.chibchaweb.mod04.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.integracion.PasarelaPago;
import co.edu.udistrital.chibchaweb.mod04.integracion.RespuestaPasarela;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class ServicioCobroImpl implements ServicioCobro {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ServicioCobroImpl.class);
    private static final String MONEDA_BASE = "COP";
    private static final String PREFIJO_ORDEN = "OC-";
    private static final String PREFIJO_COMPROBANTE = "CP-";
    private static final String PREFIJO_REFERENCIA = "PG-";
    private static final Periodo TODO_EL_TIEMPO = new Periodo(new Fecha(2000, 1, 1), new Fecha(9999, 12, 31));

    private final RepositorioOrdenCobro repositorioOrdenCobro;
    private final ServicioSitioWeb servicioSitioWeb;
    private final ServicioDistribuidor servicioDistribuidor;
    private final PasarelaPago pasarelaPago;
    private final TransactionTemplate transaccion;
    private final Integer diasPlazoPago;
    private final Boolean programacionActiva;
    private final ReentrantLock cerrojoCiclo = new ReentrantLock();

    private record IntentoCobro(Pago pago, TarjetaCredito tarjeta, Dinero monto, boolean nuevo) {
    }

    private record OrdenPorCobrar(Integer id, String referenciaEnVerificacion) {
    }

    public ServicioCobroImpl(RepositorioOrdenCobro repositorioOrdenCobro, ServicioSitioWeb servicioSitioWeb,
                             ServicioDistribuidor servicioDistribuidor, PasarelaPago pasarelaPago,
                             TransactionTemplate transaccion,
                             @Value("${chibchaweb.cobro.dias-plazo-pago:15}") Integer diasPlazoPago,
                             @Value("${chibchaweb.cobro.programacion-activa:true}") Boolean programacionActiva) {
        if (diasPlazoPago == null || diasPlazoPago < 1) {
            throw new IllegalArgumentException("El plazo de pago debe ser un entero mayor o igual a 1 día.");
        }
        this.repositorioOrdenCobro = repositorioOrdenCobro;
        this.servicioSitioWeb = servicioSitioWeb;
        this.servicioDistribuidor = servicioDistribuidor;
        this.pasarelaPago = pasarelaPago;
        this.transaccion = transaccion;
        this.diasPlazoPago = diasPlazoPago;
        this.programacionActiva = programacionActiva;
    }

    @Scheduled(cron = "${chibchaweb.cobro.cron-ciclo:0 0 2 * * *}", zone = "America/Bogota")
    public void ejecutarCicloProgramado() {
        if (!programacionActiva) {
            return;
        }
        Optional<Integer> generadas = intentarCiclo(FechaHora.ahora().getFecha());
        if (generadas.isPresent()) {
            REGISTRO.info("Ciclo de cobro programado: {} órdenes generadas.", generadas.get());
        } else {
            REGISTRO.warn("Ciclo de cobro programado omitido: ya hay otro ciclo en curso.");
        }
    }

    @Override
    public Integer generarOrdenesDelCiclo(Fecha fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("Indica la fecha del ciclo de cobro.");
        }
        return intentarCiclo(fecha).orElseThrow(() -> new IllegalStateException("Ya hay un ciclo de cobro en curso."));
    }

    private Optional<Integer> intentarCiclo(Fecha fecha) {
        if (!cerrojoCiclo.tryLock()) {
            return Optional.empty();
        }
        try {
            return Optional.of(transaccion.execute(estado -> generarOrdenes(fecha)));
        } finally {
            cerrojoCiclo.unlock();
        }
    }

    private Integer generarOrdenes(Fecha fecha) {
        Fecha fechaLimite = sumarDias(fecha, diasPlazoPago);
        Map<Integer, List<OrdenCobro>> pendientesPorPagador = new LinkedHashMap<>();
        Map<Integer, Distribuidor> distribuidores = new LinkedHashMap<>();
        Map<Integer, List<SitioWeb>> carteras = new LinkedHashMap<>();
        List<SitioWeb> directos = new ArrayList<>();
        for (SitioWeb sitio : servicioSitioWeb.listarPorCobrar(fecha)) {
            Optional<Distribuidor> distribuidor = servicioDistribuidor.buscarPorCliente(sitio.getTitular().getId());
            if (distribuidor.isEmpty()) {
                directos.add(sitio);
            } else if (distribuidor.get().estaActivo()) {
                Integer idDistribuidor = distribuidor.get().getId();
                distribuidores.putIfAbsent(idDistribuidor, distribuidor.get());
                carteras.computeIfAbsent(idDistribuidor, id -> new ArrayList<>()).add(sitio);
            }
        }
        int generadas = 0;
        for (SitioWeb sitio : directos) {
            Periodo periodo = periodoDe(sitio);
            Integer idPagador = sitio.getTitular().getId();
            if (yaFacturado(pendientes(pendientesPorPagador, idPagador), sitio, periodo)) {
                continue;
            }
            OrdenCobro orden = new OrdenCobro(repositorioOrdenCobro.siguienteNumero(), sitio.getTitular(), fecha,
                    fechaLimite, lineaDe(sitio, periodo));
            repositorioOrdenCobro.guardar(orden);
            servicioSitioWeb.registrarCobroGenerado(sitio.getId());
            generadas++;
        }
        for (Map.Entry<Integer, List<SitioWeb>> cartera : carteras.entrySet()) {
            Distribuidor distribuidor = distribuidores.get(cartera.getKey());
            OrdenCobro orden = null;
            List<SitioWeb> facturados = new ArrayList<>();
            for (SitioWeb sitio : cartera.getValue()) {
                Periodo periodo = periodoDe(sitio);
                if (yaFacturado(pendientes(pendientesPorPagador, distribuidor.getId()), sitio, periodo)) {
                    continue;
                }
                LineaCobro linea = lineaDe(sitio, periodo);
                if (orden == null) {
                    orden = new OrdenCobro(repositorioOrdenCobro.siguienteNumero(), distribuidor, fecha, fechaLimite,
                            linea);
                } else {
                    orden.agregarLinea(linea);
                }
                facturados.add(sitio);
            }
            if (orden != null) {
                repositorioOrdenCobro.guardar(orden);
                facturados.forEach(sitio -> servicioSitioWeb.registrarCobroGenerado(sitio.getId()));
                generadas++;
            }
        }
        return generadas;
    }

    @Scheduled(cron = "${chibchaweb.cobro.cron-cobro:0 0 4 * * *}", zone = "America/Bogota")
    public void ejecutarCobroProgramado() {
        if (!programacionActiva) {
            return;
        }
        Integer pagadas = cobrarPendientes(FechaHora.ahora().getFecha());
        REGISTRO.info("Cobro programado: {} órdenes pagadas.", pagadas);
    }

    @Override
    public Integer cobrarPendientes(Fecha fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("Indica la fecha del cobro.");
        }
        List<OrdenPorCobrar> porCobrar = transaccion.execute(estado -> repositorioOrdenCobro.buscarPendientes().stream()
                .filter(orden -> !fecha.esAnterior(orden.getFechaGeneracion()))
                .map(orden -> new OrdenPorCobrar(orden.getId(), referenciaEnVerificacion(orden)))
                .toList());
        int pagadas = 0;
        for (OrdenPorCobrar orden : porCobrar) {
            try {
                Optional<Pago> pago = orden.referenciaEnVerificacion() == null
                        ? cobrarOrden(orden.id())
                        : Optional.of(actualizarPagoEnVerificacion(orden.referenciaEnVerificacion()));
                if (pago.isPresent() && pago.get().estaAprobado()) {
                    pagadas++;
                }
            } catch (RuntimeException e) {
                REGISTRO.warn("No se pudo cobrar la orden con id {}: {}.", orden.id(), e.getClass().getSimpleName());
            }
        }
        return pagadas;
    }

    @Override
    public Optional<Pago> cobrarOrden(Integer idOrden) {
        if (idOrden == null) {
            throw new IllegalArgumentException("Indica la orden de cobro.");
        }
        Optional<IntentoCobro> intento = transaccion.execute(estado -> prepararIntento(idOrden));
        if (intento.isEmpty()) {
            return Optional.empty();
        }
        IntentoCobro preparado = intento.get();
        if (!preparado.nuevo()) {
            return Optional.of(preparado.pago());
        }
        String referencia = preparado.pago().getReferenciaTransaccion();
        RespuestaPasarela respuesta;
        try {
            respuesta = pasarelaPago.cargar(preparado.tarjeta(), preparado.monto(), referencia);
        } catch (RuntimeException e) {
            REGISTRO.warn("La pasarela no respondió al cobro {}; queda EN_VERIFICACION ({}).", referencia,
                    e.getClass().getSimpleName());
            return Optional.of(preparado.pago());
        }
        Pago resultado = transaccion.execute(estado -> {
            registrarResultado(referencia, respuesta);
            return ordenDelPago(referencia).buscarPago(referencia);
        });
        REGISTRO.info("Cobro {} resultó {}.", referencia, resultado.getEstado());
        return Optional.of(resultado);
    }

    private Optional<IntentoCobro> prepararIntento(Integer idOrden) {
        OrdenCobro orden = repositorioOrdenCobro.buscarPorIdParaActualizar(idOrden)
                .orElseThrow(() -> new NoSuchElementException("No encontramos esa orden de cobro."));
        if (!orden.estaPendiente()) {
            return Optional.empty();
        }
        Optional<Pago> enVerificacion = pagoEnVerificacion(orden);
        if (enVerificacion.isPresent()) {
            return Optional.of(new IntentoCobro(enVerificacion.get(), null, null, false));
        }
        Optional<TarjetaCredito> tarjeta = orden.getPagador().obtenerMedioPagoVigente()
                .filter(TarjetaCredito.class::isInstance)
                .map(TarjetaCredito.class::cast);
        if (tarjeta.isEmpty()) {
            return Optional.empty();
        }
        Dinero monto = orden.calcularTotal();
        String referencia = PREFIJO_REFERENCIA + UUID.randomUUID().toString().replace("-", "");
        Pago pago = new Pago(monto, descripcionDe(tarjeta.get()), referencia, FechaHora.ahora());
        orden.registrarIntento(pago);
        repositorioOrdenCobro.actualizar(orden);
        return Optional.of(new IntentoCobro(pago, tarjeta.get(), monto, true));
    }

    private static Optional<Pago> pagoEnVerificacion(OrdenCobro orden) {
        return orden.getPagos().stream()
                .filter(pago -> pago.getEstado() == EstadoPago.EN_VERIFICACION)
                .findFirst();
    }

    private static String referenciaEnVerificacion(OrdenCobro orden) {
        return pagoEnVerificacion(orden).map(Pago::getReferenciaTransaccion).orElse(null);
    }

    private static String descripcionDe(TarjetaCredito tarjeta) {
        String franquicia = tarjeta instanceof TarjetaVisa ? "VISA"
                : tarjeta instanceof TarjetaMastercard ? "MASTERCARD"
                : tarjeta instanceof TarjetaDiners ? "DINERS" : "TARJETA";
        return franquicia + " " + tarjeta.obtenerNumeroEnmascarado();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrdenCobro> buscarOrdenPorId(Integer idOrden) {
        if (idOrden == null) {
            throw new IllegalArgumentException("Indica la orden de cobro.");
        }
        return repositorioOrdenCobro.buscarPorId(idOrden);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrdenCobro> consultarOrdenes(Integer idPagador, Periodo periodo) {
        if (idPagador != null) {
            return repositorioOrdenCobro.buscarPorPagador(idPagador, periodo == null ? TODO_EL_TIEMPO : periodo);
        }
        return repositorioOrdenCobro.buscarPendientes().stream()
                .filter(orden -> periodo == null || periodo.contiene(orden.getFechaGeneracion()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pago> consultarPagos(EstadoPago estado, Periodo periodo) {
        Periodo consulta = periodo == null ? TODO_EL_TIEMPO : periodo;
        return repositorioOrdenCobro.buscarTodas().stream()
                .flatMap(orden -> orden.getPagos().stream())
                .filter(pago -> estado == null || pago.getEstado() == estado)
                .filter(pago -> consulta.contiene(pago.getFechaHora().getFecha()))
                .sorted(Comparator.comparing(Pago::getFechaHora, ServicioCobroImpl::compararFechaHora).reversed())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pago> consultarHistorico(Integer idContratante, Periodo periodo) {
        if (idContratante == null) {
            throw new IllegalArgumentException("Indica el cliente o distribuidor.");
        }
        Periodo consulta = periodo == null ? TODO_EL_TIEMPO : periodo;
        return repositorioOrdenCobro.buscarPorPagador(idContratante, TODO_EL_TIEMPO).stream()
                .flatMap(orden -> orden.getPagos().stream())
                .filter(pago -> consulta.contiene(pago.getFechaHora().getFecha()))
                .sorted(Comparator.comparing(Pago::getFechaHora, ServicioCobroImpl::compararFechaHora).reversed())
                .toList();
    }

    private static int compararFechaHora(FechaHora a, FechaHora b) {
        return a.esAnterior(b) ? -1 : b.esAnterior(a) ? 1 : 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Dinero calcularTotalFacturado(Integer idContratante, Periodo periodo) {
        if (periodo == null) {
            throw new IllegalArgumentException("Indica el periodo a totalizar.");
        }
        return consultarHistorico(idContratante, periodo).stream()
                .filter(Pago::estaAprobado)
                .map(Pago::getMonto)
                .reduce(new Dinero(BigDecimal.ZERO, MONEDA_BASE), Dinero::sumar);
    }

    @Override
    @Transactional
    public void registrarResultado(String referenciaTransaccion, RespuestaPasarela respuesta) {
        if (respuesta == null) {
            throw new IllegalArgumentException("Indica la respuesta de la pasarela.");
        }
        OrdenCobro orden = ordenDelPago(referenciaTransaccion);
        Pago pago = orden.buscarPago(referenciaTransaccion);
        if (pago.getEstado() != EstadoPago.EN_VERIFICACION || !respuesta.esDefinitiva()) {
            return;
        }
        orden.registrarResultado(referenciaTransaccion, respuesta.getEstado(), respuesta.getCodigoAutorizacion(),
                respuesta.getCodigoRespuesta());
        if (pago.estaAprobado()) {
            pago.asignarComprobante(comprobanteDe(orden, pago));
        }
        repositorioOrdenCobro.actualizar(orden);
    }

    @Override
    public Pago actualizarPagoEnVerificacion(String referenciaTransaccion) {
        Integer idOrden = transaccion.execute(estado -> ordenDelPago(referenciaTransaccion).getId());
        return transaccion.execute(estado -> {
            OrdenCobro orden = repositorioOrdenCobro.buscarPorIdParaActualizar(idOrden)
                    .orElseThrow(() -> new NoSuchElementException("No encontramos un pago con esa referencia."));
            Pago pago = orden.buscarPago(referenciaTransaccion);
            if (pago.getEstado() == EstadoPago.EN_VERIFICACION) {
                registrarResultado(referenciaTransaccion, pasarelaPago.consultarEstado(referenciaTransaccion));
            }
            return pago;
        });
    }

    private OrdenCobro ordenDelPago(String referenciaTransaccion) {
        if (referenciaTransaccion == null || referenciaTransaccion.isBlank()) {
            throw new IllegalArgumentException("Indica la referencia de la transacción.");
        }
        return repositorioOrdenCobro.buscarPorReferenciaPago(referenciaTransaccion)
                .orElseThrow(() -> new NoSuchElementException("No encontramos un pago con esa referencia."));
    }

    private static String comprobanteDe(OrdenCobro orden, Pago pago) {
        return PREFIJO_COMPROBANTE + orden.getNumero().substring(PREFIJO_ORDEN.length()) + "-"
                + (orden.getPagos().indexOf(pago) + 1);
    }

    private List<OrdenCobro> pendientes(Map<Integer, List<OrdenCobro>> cache, Integer idPagador) {
        return cache.computeIfAbsent(idPagador, repositorioOrdenCobro::buscarPendientesPorPagador);
    }

    private static boolean yaFacturado(List<OrdenCobro> pendientes, SitioWeb sitio, Periodo periodo) {
        return pendientes.stream()
                .flatMap(orden -> orden.getLineas().stream())
                .anyMatch(linea -> linea.getSitioWeb().getId().equals(sitio.getId())
                        && linea.getPeriodo().getInicio().equals(periodo.getInicio()));
    }

    private static Periodo periodoDe(SitioWeb sitio) {
        Fecha inicio = sitio.getFechaProximoCobro();
        LocalDate fin = aLocal(inicio.sumarMeses(sitio.getPlan().getMesesPeriodo())).minusDays(1);
        return new Periodo(inicio, deLocal(fin));
    }

    private static LineaCobro lineaDe(SitioWeb sitio, Periodo periodo) {
        Dinero valor = sitio.calcularValorPeriodo();
        String concepto = "Hosting " + sitio.getPaquete().getNombre() + " plan " + sitio.getPlan().getNombre()
                + " - " + sitio.getNombre();
        if (concepto.length() > LineaCobro.CONCEPTO_MAXIMO) {
            concepto = concepto.substring(0, LineaCobro.CONCEPTO_MAXIMO);
        }
        return new LineaCobro(sitio, periodo, valor, concepto);
    }

    private static Fecha sumarDias(Fecha fecha, int dias) {
        return deLocal(aLocal(fecha).plusDays(dias));
    }

    private static LocalDate aLocal(Fecha fecha) {
        return LocalDate.of(fecha.getAnio(), fecha.getMes(), fecha.getDia());
    }

    private static Fecha deLocal(LocalDate fecha) {
        return new Fecha(fecha.getYear(), fecha.getMonthValue(), fecha.getDayOfMonth());
    }
}
