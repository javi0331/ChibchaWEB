package co.edu.udistrital.chibchaweb.mod08.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCatalogo;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod08.dominio.Clasificacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.EstadoLote;
import co.edu.udistrital.chibchaweb.mod08.dominio.Inconsistencia;
import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaIntegridadReferencial;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaVigenciaPaquete;
import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.dominio.RepositorioLoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.TipoRegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.integracion.FuenteDatosLegados;
import co.edu.udistrital.chibchaweb.mod08.integracion.FuenteDatosLegados.ResultadoLectura;
import java.time.DateTimeException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicioMigracionImpl implements ServicioMigracion {

    private static final int INTERVALO_GUARDADO = 100;
    private static final String CAMPO_CLIENTE = "clienteLegado";
    private static final String CAMPO_SITIO = "sitioLegado";

    private record Catalogo(Map<String, Integer> paquetes, Map<Integer, Integer> planes) {
    }

    private record DatosSitio(String nombre, Plataforma plataforma, Integer idPaquete, Integer idPlan) {
    }

    private final RepositorioLoteMigracion repositorioLote;
    private final FuenteDatosLegados fuenteDatos;
    private final ServicioCliente servicioCliente;
    private final ServicioSitioWeb servicioSitioWeb;
    private final ServicioCatalogo servicioCatalogo;

    public ServicioMigracionImpl(RepositorioLoteMigracion repositorioLote, FuenteDatosLegados fuenteDatos,
                                 ServicioCliente servicioCliente, ServicioSitioWeb servicioSitioWeb,
                                 ServicioCatalogo servicioCatalogo) {
        this.repositorioLote = repositorioLote;
        this.fuenteDatos = fuenteDatos;
        this.servicioCliente = servicioCliente;
        this.servicioSitioWeb = servicioSitioWeb;
        this.servicioCatalogo = servicioCatalogo;
    }

    @Override
    @Transactional
    public LoteMigracion cargar(String nombreArchivo) {
        return cargarConRechazos(nombreArchivo).lote();
    }

    @Override
    @Transactional
    public ResultadoCarga cargarConRechazos(String nombreArchivo) {
        boolean pendiente = repositorioLote.listarPorEstado(EstadoLote.CARGADO).stream()
                .anyMatch(existente -> existente.getNombreArchivoOrigen().equals(nombreArchivo));
        if (pendiente) {
            throw new IllegalStateException("Ya hay un lote CARGADO sin validar con ese nombre de archivo.");
        }
        ResultadoLectura lectura = fuenteDatos.leerConRechazos(nombreArchivo);
        if (lectura.registros().isEmpty()) {
            throw new IllegalArgumentException("El archivo no contiene ningún registro legible.");
        }
        LoteMigracion lote = new LoteMigracion(nombreArchivo, FechaHora.ahora());
        for (RegistroLegado registro : lectura.registros()) {
            lote.agregarRegistro(registro);
        }
        return new ResultadoCarga(repositorioLote.guardar(lote), lectura.rechazadas());
    }

    @Override
    @Transactional(readOnly = true)
    public LoteMigracion consultarLote(Integer idLote) {
        return obtener(idLote);
    }

    @Override
    @Transactional(noRollbackFor = RuntimeException.class)
    public LoteMigracion validar(Integer idLote) {
        LoteMigracion lote = obtenerParaActualizar(idLote);
        if (lote.getEstado() == EstadoLote.VALIDADO) {
            return lote;
        }
        if (lote.getEstado() != EstadoLote.CARGADO) {
            throw new IllegalStateException("Solo se valida un lote CARGADO.");
        }
        Catalogo catalogo = catalogo();
        List<ReglaValidacion> reglas = reglasConPaquetesVigentes(catalogo);
        int procesados = 0;
        for (RegistroLegado registro : lote.obtenerRegistrosPendientes()) {
            List<Inconsistencia> halladas;
            try {
                halladas = evaluar(registro, lote, reglas);
            } catch (RuntimeException e) {
                repositorioLote.actualizar(lote);
                throw new ValidacionInterrumpida(registro.getNumeroLinea(), e);
            }
            if (registro.getClasificacion() == Clasificacion.SIN_VALIDAR) {
                halladas.forEach(registro::agregarInconsistencia);
                registro.clasificar();
            }
            lote.registrarAvance(registro.getNumeroLinea());
            procesados++;
            if (procesados % INTERVALO_GUARDADO == 0) {
                repositorioLote.actualizar(lote);
            }
        }
        reglas.stream().filter(ReglaIntegridadReferencial.class::isInstance).findFirst()
                .ifPresent(integridad -> propagarDependencias(lote, integridad, catalogo));
        lote.marcarValidado();
        return repositorioLote.actualizar(lote);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroLegado> obtenerInconsistencias(Integer idLote) {
        return obtener(idLote).getRegistros().stream()
                .filter(registro -> registro.getClasificacion() == Clasificacion.DUDOSO
                        || registro.getClasificacion() == Clasificacion.NO_CONFIABLE)
                .sorted(Comparator.comparing(RegistroLegado::getNumeroLinea))
                .toList();
    }

    @Override
    @Transactional
    public LoteMigracion consolidar(Integer idLote) {
        LoteMigracion lote = obtenerParaActualizar(idLote);
        if (lote.getEstado() == EstadoLote.CONSOLIDADO) {
            return lote;
        }
        if (lote.getEstado() != EstadoLote.VALIDADO) {
            throw new IllegalStateException("Solo se consolida un lote VALIDADO.");
        }
        List<RegistroLegado> porConsolidar = lote.obtenerRegistrosPorConsolidar();
        Map<String, List<RegistroLegado>> medios = confiablesPorReferencia(lote, TipoRegistroLegado.MEDIO_PAGO,
                CAMPO_CLIENTE);
        Map<String, List<RegistroLegado>> contratos = confiablesPorReferencia(lote,
                TipoRegistroLegado.CONTRATO_HOSTING, CAMPO_SITIO);
        Catalogo catalogo = catalogo();
        Map<String, Integer> idsClientes = new HashMap<>();
        for (RegistroLegado registro : porConsolidar) {
            if (registro.getTipo() == TipoRegistroLegado.CLIENTE) {
                idsClientes.put(registro.getClaveLegada(),
                        consolidarCliente(registro, medios.getOrDefault(registro.getClaveLegada(), List.of())));
            }
        }
        for (RegistroLegado registro : porConsolidar) {
            if (registro.getTipo() == TipoRegistroLegado.SITIO_WEB) {
                consolidarSitio(registro, lote, contratos, catalogo, idsClientes);
            }
        }
        porConsolidar.forEach(RegistroLegado::marcarConsolidado);
        if (!lote.obtenerRegistrosPorConsolidar().isEmpty()) {
            throw new IllegalStateException("Quedaron registros CONFIABLE sin consolidar.");
        }
        int consolidados = (int) lote.getRegistros().stream()
                .filter(registro -> registro.getClasificacion() == Clasificacion.CONFIABLE && registro.getConsolidado())
                .count();
        lote.registrarConsolidacion(consolidados, FechaHora.ahora());
        return repositorioLote.actualizar(lote);
    }

    private LoteMigracion obtener(Integer idLote) {
        return repositorioLote.buscarPorId(idLote)
                .orElseThrow(() -> new NoSuchElementException("El lote de migración no existe."));
    }

    private LoteMigracion obtenerParaActualizar(Integer idLote) {
        return repositorioLote.buscarPorIdParaActualizar(idLote)
                .orElseThrow(() -> new NoSuchElementException("El lote de migración no existe."));
    }

    private List<ReglaValidacion> reglasConPaquetesVigentes(Catalogo catalogo) {
        List<ReglaValidacion> reglas = repositorioLote.listarReglas();
        if (reglas.isEmpty()) {
            throw new IllegalStateException("No hay reglas de validación configuradas.");
        }
        for (ReglaValidacion regla : reglas) {
            if (regla instanceof ReglaVigenciaPaquete vigencia) {
                vigencia.establecerPaquetesVigentes(catalogo.paquetes().keySet());
            }
        }
        return reglas;
    }

    private List<Inconsistencia> evaluar(RegistroLegado registro, LoteMigracion lote, List<ReglaValidacion> reglas) {
        List<Inconsistencia> halladas = new ArrayList<>();
        for (ReglaValidacion regla : reglas) {
            regla.evaluar(registro, lote).ifPresent(detalle -> halladas.add(new Inconsistencia(regla, detalle)));
        }
        return halladas;
    }

    private void propagarDependencias(LoteMigracion lote, ReglaValidacion integridad, Catalogo catalogo) {
        List<RegistroLegado> registros = ordenados(lote);
        Map<String, List<RegistroLegado>> medios = confiablesPorReferencia(lote, TipoRegistroLegado.MEDIO_PAGO,
                CAMPO_CLIENTE);
        Map<String, List<RegistroLegado>> contratos = confiablesPorReferencia(lote,
                TipoRegistroLegado.CONTRATO_HOSTING, CAMPO_SITIO);
        for (RegistroLegado cliente : registros) {
            if (cliente.getTipo() == TipoRegistroLegado.CLIENTE && cliente.getClasificacion() == Clasificacion.CONFIABLE) {
                try {
                    if (clienteEnProduccion(cliente).isEmpty()) {
                        construirCliente(cliente, medios.getOrDefault(cliente.getClaveLegada(), List.of()));
                    }
                } catch (IllegalArgumentException e) {
                    degradar(cliente, integridad, "El cliente " + cliente.getClaveLegada()
                            + " no se puede crear en producción: " + e.getMessage());
                }
            }
        }
        for (RegistroLegado sitio : registros) {
            if (sitio.getTipo() != TipoRegistroLegado.SITIO_WEB || sitio.getClasificacion() != Clasificacion.CONFIABLE) {
                continue;
            }
            Optional<RegistroLegado> cliente = padre(sitio, lote, CAMPO_CLIENTE, TipoRegistroLegado.CLIENTE);
            if (cliente.isEmpty() || cliente.get().getClasificacion() != Clasificacion.CONFIABLE) {
                degradar(sitio, integridad, "El sitio " + sitio.getClaveLegada() + " depende de un cliente que no es confiable.");
                continue;
            }
            List<RegistroLegado> delSitio = contratos.getOrDefault(sitio.getClaveLegada(), List.of());
            if (delSitio.isEmpty()) {
                degradar(sitio, integridad, "El sitio " + sitio.getClaveLegada()
                        + " no tiene un contrato de hosting confiable del que tomar su paquete y su plan.");
                continue;
            }
            try {
                resolverSitio(sitio, delSitio.get(0), catalogo);
            } catch (IllegalArgumentException e) {
                degradar(sitio, integridad, "El sitio " + sitio.getClaveLegada()
                        + " no se puede crear en producción: " + e.getMessage());
            }
        }
        for (RegistroLegado registro : registros) {
            if (registro.getClasificacion() != Clasificacion.CONFIABLE) {
                continue;
            }
            switch (registro.getTipo()) {
                case MEDIO_PAGO -> verificarPadre(registro, lote, integridad, CAMPO_CLIENTE,
                        TipoRegistroLegado.CLIENTE, "El medio de pago", "cliente");
                case CONTRATO_HOSTING -> verificarPadre(registro, lote, integridad, CAMPO_SITIO,
                        TipoRegistroLegado.SITIO_WEB, "El contrato", "sitio");
                case DOMINIO -> verificarPadre(registro, lote, integridad, CAMPO_SITIO,
                        TipoRegistroLegado.SITIO_WEB, "El dominio", "sitio");
                default -> {
                }
            }
        }
    }

    private void verificarPadre(RegistroLegado registro, LoteMigracion lote, ReglaValidacion integridad,
                                String campo, TipoRegistroLegado tipoPadre, String sujeto, String padre) {
        Optional<RegistroLegado> encontrado = padre(registro, lote, campo, tipoPadre);
        if (encontrado.isEmpty() || encontrado.get().getClasificacion() != Clasificacion.CONFIABLE) {
            degradar(registro, integridad, sujeto + " " + registro.getClaveLegada() + " depende de un " + padre
                    + " que no es confiable.");
        }
    }

    private Optional<RegistroLegado> padre(RegistroLegado registro, LoteMigracion lote, String campo,
                                           TipoRegistroLegado tipoPadre) {
        return registro.obtenerCampo(campo).flatMap(clave -> lote.buscarRegistro(tipoPadre, clave));
    }

    private void degradar(RegistroLegado registro, ReglaValidacion integridad, String detalle) {
        registro.agregarInconsistencia(new Inconsistencia(integridad, detalle));
        registro.clasificar();
    }

    private List<RegistroLegado> ordenados(LoteMigracion lote) {
        return lote.getRegistros().stream().sorted(Comparator.comparing(RegistroLegado::getNumeroLinea)).toList();
    }

    private Map<String, List<RegistroLegado>> confiablesPorReferencia(LoteMigracion lote, TipoRegistroLegado tipo,
                                                                      String campo) {
        Map<String, List<RegistroLegado>> indice = new LinkedHashMap<>();
        for (RegistroLegado registro : ordenados(lote)) {
            if (registro.getTipo() == tipo && registro.getClasificacion() == Clasificacion.CONFIABLE) {
                registro.obtenerCampo(campo).ifPresent(clave -> indice
                        .computeIfAbsent(clave, k -> new ArrayList<>()).add(registro));
            }
        }
        return indice;
    }

    private Integer consolidarCliente(RegistroLegado registro, List<RegistroLegado> medios) {
        Optional<Cliente> existente = clienteExistenteAlConsolidar(registro);
        if (existente.isPresent()) {
            return existente.get().getId();
        }
        Cliente nuevo = construirCliente(registro, medios);
        Cliente creado = servicioCliente.crear(nuevo);
        String titular = nombreCompleto(registro);
        for (RegistroLegado medio : medios.subList(1, medios.size())) {
            servicioCliente.agregarMedioPago(creado.getId(), tarjeta(medio, titular));
        }
        return creado.getId();
    }

    private void consolidarSitio(RegistroLegado registro, LoteMigracion lote,
                                 Map<String, List<RegistroLegado>> contratos, Catalogo catalogo,
                                 Map<String, Integer> idsClientes) {
        RegistroLegado cliente = padre(registro, lote, CAMPO_CLIENTE, TipoRegistroLegado.CLIENTE)
                .orElseThrow(() -> new IllegalStateException("El sitio " + registro.getClaveLegada()
                        + " no tiene cliente en el lote."));
        Integer idCliente = idsClientes.computeIfAbsent(cliente.getClaveLegada(), clave -> clienteExistenteAlConsolidar(cliente)
                .map(Cliente::getId)
                .orElseThrow(() -> new IllegalStateException("El cliente " + clave + " no existe en producción.")));
        List<RegistroLegado> delSitio = contratos.getOrDefault(registro.getClaveLegada(), List.of());
        if (delSitio.isEmpty()) {
            throw new IllegalStateException("El sitio " + registro.getClaveLegada() + " no tiene contrato confiable.");
        }
        DatosSitio datos = resolverSitio(registro, delSitio.get(0), catalogo);
        boolean existe = servicioSitioWeb.buscarPorCliente(idCliente).stream()
                .anyMatch(sitio -> sitio.getNombre().equalsIgnoreCase(datos.nombre()));
        if (!existe) {
            servicioSitioWeb.registrar(idCliente, datos.nombre(), datos.plataforma(), datos.idPaquete(), datos.idPlan());
        }
    }

    private Optional<Cliente> clienteExistenteAlConsolidar(RegistroLegado registro) {
        try {
            return clienteEnProduccion(registro);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("El cliente " + registro.getClaveLegada() + ": " + e.getMessage());
        }
    }

    private Optional<Cliente> clienteEnProduccion(RegistroLegado registro) {
        TipoDocumento tipo = tipoDocumento(registro);
        CriterioBusquedaCliente criterio = new CriterioBusquedaCliente(1);
        criterio.setNumeroDocumento(requerido(registro, "numeroDocumento"));
        Optional<Cliente> existente = servicioCliente.buscar(criterio).stream()
                .filter(cliente -> cliente.getTipoDocumento() == tipo).findFirst();
        existente.ifPresent(cliente -> verificarIdentidad(registro, cliente));
        return existente;
    }

    private void verificarIdentidad(RegistroLegado registro, Cliente existente) {
        boolean mismoCorreo = requerido(registro, "correo").equalsIgnoreCase(existente.getCorreo());
        boolean mismosNombres = normalizar(nombreCompleto(registro))
                .equals(normalizar(existente.getNombres() + " " + existente.getApellidos()));
        if (!mismoCorreo && !mismosNombres) {
            throw new IllegalArgumentException("el documento del cliente " + registro.getClaveLegada()
                    + " ya pertenece en producción a otra persona (no coinciden ni el correo ni los nombres).");
        }
    }

    private static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private Cliente construirCliente(RegistroLegado registro, List<RegistroLegado> medios) {
        String clave = registro.getClaveLegada();
        String correo = requerido(registro, "correo");
        if (!correo.contains("@")) {
            throw new IllegalArgumentException("El correo del cliente " + clave + " no es válido.");
        }
        Direccion direccion = new Direccion(requerido(registro, "direccion"), requerido(registro, "ciudad"),
                requerido(registro, "region"), registro.obtenerCampo("codigoPostal").orElse(null),
                requerido(registro, "pais"));
        if (!direccion.esValida()) {
            throw new IllegalArgumentException("La dirección del cliente " + clave + " no es válida.");
        }
        if (medios.isEmpty()) {
            throw new IllegalArgumentException("El cliente " + clave + " no tiene ningún medio de pago confiable.");
        }
        AutorizacionTratamientoDatos autorizacion = new AutorizacionTratamientoDatos(
                requerido(registro, "versionPolitica"), new FechaHora(fecha(requerido(registro, "fechaAutorizacion")), 0, 0, 0));
        return new Cliente(tipoDocumento(registro), requerido(registro, "numeroDocumento"),
                requerido(registro, "nombres"), requerido(registro, "apellidos"), correo,
                requerido(registro, "telefono"), direccion, tarjeta(medios.get(0), nombreCompleto(registro)), autorizacion);
    }

    private DatosSitio resolverSitio(RegistroLegado sitio, RegistroLegado contrato, Catalogo catalogo) {
        String nombre = requerido(sitio, "nombre");
        if (nombre.length() > 100) {
            throw new IllegalArgumentException("El nombre del sitio " + sitio.getClaveLegada() + " es demasiado largo.");
        }
        Plataforma plataforma;
        try {
            plataforma = Plataforma.valueOf(requerido(sitio, "plataforma").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La plataforma del sitio " + sitio.getClaveLegada() + " no es reconocida.");
        }
        Integer idPaquete = catalogo.paquetes().get(requerido(contrato, "paquete"));
        if (idPaquete == null) {
            throw new IllegalArgumentException("El paquete del contrato " + contrato.getClaveLegada()
                    + " no está activo en el catálogo.");
        }
        Integer idPlan = catalogo.planes().get(entero(contrato, "mesesPeriodo"));
        if (idPlan == null) {
            throw new IllegalArgumentException("No hay un plan activo para la periodicidad del contrato "
                    + contrato.getClaveLegada() + ".");
        }
        return new DatosSitio(nombre, plataforma, idPaquete, idPlan);
    }

    private TarjetaCredito tarjeta(RegistroLegado medio, String titularPorDefecto) {
        String franquicia = requerido(medio, "franquicia").toUpperCase(Locale.ROOT);
        String numero = requerido(medio, RegistroLegado.CAMPO_NUMERO);
        Integer mes = entero(medio, "mes");
        Integer anio = entero(medio, "anio");
        String titular = medio.obtenerCampo("titular").orElse(titularPorDefecto);
        TarjetaCredito tarjeta = switch (franquicia) {
            case "VISA" -> new TarjetaVisa(numero, titular, mes, anio);
            case "MASTERCARD" -> new TarjetaMastercard(numero, titular, mes, anio);
            case "DINERS" -> new TarjetaDiners(numero, titular, mes, anio);
            default -> throw new IllegalArgumentException("La franquicia del medio de pago "
                    + medio.getClaveLegada() + " no es reconocida.");
        };
        if (!tarjeta.esValido()) {
            throw new IllegalArgumentException("El medio de pago " + medio.getClaveLegada() + " no es válido.");
        }
        return tarjeta;
    }

    private Catalogo catalogo() {
        Map<String, Integer> paquetes = new LinkedHashMap<>();
        for (PaqueteHosting paquete : servicioCatalogo.listarPaquetesActivos()) {
            paquetes.putIfAbsent(paquete.getNombre().trim(), paquete.getId());
        }
        Map<Integer, Integer> planes = new LinkedHashMap<>();
        for (PlanPago plan : servicioCatalogo.listarPlanesActivos()) {
            planes.putIfAbsent(plan.getMesesPeriodo(), plan.getId());
        }
        return new Catalogo(paquetes, planes);
    }

    private static String nombreCompleto(RegistroLegado cliente) {
        return (cliente.obtenerCampo("nombres").orElse("") + " " + cliente.obtenerCampo("apellidos").orElse("")).trim();
    }

    private static String requerido(RegistroLegado registro, String campo) {
        return registro.obtenerCampo(campo).map(String::trim).filter(valor -> !valor.isEmpty())
                .orElseThrow(() -> new IllegalArgumentException("El registro " + registro.getClaveLegada()
                        + " no trae el campo " + campo + "."));
    }

    private static Integer entero(RegistroLegado registro, String campo) {
        try {
            return Integer.valueOf(requerido(registro, campo));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El campo " + campo + " del registro " + registro.getClaveLegada()
                    + " no es un número.");
        }
    }

    private static TipoDocumento tipoDocumento(RegistroLegado registro) {
        try {
            return TipoDocumento.valueOf(requerido(registro, "tipoDocumento").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El tipo de documento del cliente " + registro.getClaveLegada()
                    + " no es reconocido.");
        }
    }

    private static Fecha fecha(String texto) {
        try {
            LocalDate fecha = LocalDate.parse(texto);
            return new Fecha(fecha.getYear(), fecha.getMonthValue(), fecha.getDayOfMonth());
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("La fecha " + texto + " no tiene el formato AAAA-MM-DD.");
        }
    }
}
