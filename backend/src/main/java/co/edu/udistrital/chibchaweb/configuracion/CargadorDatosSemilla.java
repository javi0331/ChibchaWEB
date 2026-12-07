package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import java.math.BigDecimal;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioRegistrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelBasico;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelEspecializado;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelIntermedio;
import co.edu.udistrital.chibchaweb.mod07.dominio.Prioridad;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioCategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaConsistenciaPlan;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaIntegridadReferencial;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidezMedioPago;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaVigenciaPaquete;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Permiso;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.FuncionHash;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioRol;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("h2")
public class CargadorDatosSemilla implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CargadorDatosSemilla.class);
    private static final String CONTRASENIA_SEMILLA = "Chibcha2026*";

    private final RepositorioRol repositorioRol;
    private final RepositorioCuentaUsuario repositorioCuenta;
    private final RepositorioCliente repositorioCliente;
    private final RepositorioEmpleado repositorioEmpleado;
    private final RepositorioDistribuidor repositorioDistribuidor;
    private final RepositorioPaqueteHosting repositorioPaquete;
    private final RepositorioPlanPago repositorioPlan;
    private final RepositorioSitioWeb repositorioSitioWeb;
    private final RepositorioRegistrador repositorioRegistrador;
    private final RepositorioSolicitudDominio repositorioSolicitud;
    private final RepositorioNivelSoporte repositorioNivel;
    private final RepositorioCategoriaProblema repositorioCategoria;
    private final FuncionHash funcionHash;
    private final EntityManager entityManager;

    public CargadorDatosSemilla(RepositorioRol repositorioRol, RepositorioCuentaUsuario repositorioCuenta,
                                RepositorioCliente repositorioCliente, RepositorioEmpleado repositorioEmpleado,
                                RepositorioDistribuidor repositorioDistribuidor,
                                RepositorioPaqueteHosting repositorioPaquete, RepositorioPlanPago repositorioPlan,
                                RepositorioSitioWeb repositorioSitioWeb, RepositorioRegistrador repositorioRegistrador,
                                RepositorioSolicitudDominio repositorioSolicitud, RepositorioNivelSoporte repositorioNivel,
                                RepositorioCategoriaProblema repositorioCategoria, FuncionHash funcionHash,
                                EntityManager entityManager) {
        this.repositorioRol = repositorioRol;
        this.repositorioCuenta = repositorioCuenta;
        this.repositorioCliente = repositorioCliente;
        this.repositorioEmpleado = repositorioEmpleado;
        this.repositorioDistribuidor = repositorioDistribuidor;
        this.repositorioPaquete = repositorioPaquete;
        this.repositorioPlan = repositorioPlan;
        this.repositorioSitioWeb = repositorioSitioWeb;
        this.repositorioRegistrador = repositorioRegistrador;
        this.repositorioSolicitud = repositorioSolicitud;
        this.repositorioNivel = repositorioNivel;
        this.repositorioCategoria = repositorioCategoria;
        this.funcionHash = funcionHash;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repositorioRol.buscarPorNombre("CONTRATANTE").isPresent()) {
            LOG.info("Datos semilla ya cargados; no se modifican.");
        } else {
            cargarBase();
        }
        cargarDistribuidores();
        cargarDemoCobro();
        cargarSoporte();
        cargarReglasMigracion();
    }

    private void cargarReglasMigracion() {
        Long existentes = entityManager.createQuery("select count(r) from ReglaValidacion r", Long.class).getSingleResult();
        if (existentes > 0) {
            return;
        }
        entityManager.persist(new ReglaIntegridadReferencial());
        entityManager.persist(new ReglaVigenciaPaquete(java.util.List.of()));
        entityManager.persist(new ReglaConsistenciaPlan(ReglaConsistenciaPlan.MESES_POR_DEFECTO));
        entityManager.persist(new ReglaValidezMedioPago());
        LOG.info("Datos semilla de migración cargados: 4 reglas de validación (R-INT-01, R-VIG-01, R-PLA-01, R-MED-01).");
    }

    private void cargarSoporte() {
        if (!repositorioNivel.listarTodos().isEmpty()) {
            return;
        }
        NivelBasico n1 = (NivelBasico) repositorioNivel.guardar(new NivelBasico());
        NivelIntermedio n2 = (NivelIntermedio) repositorioNivel.guardar(new NivelIntermedio());
        NivelEspecializado n3 = (NivelEspecializado) repositorioNivel.guardar(new NivelEspecializado());
        n1.establecerSiguiente(n2);
        repositorioNivel.actualizar(n1);
        n2.establecerSiguiente(n3);
        repositorioNivel.actualizar(n2);
        repositorioCategoria.guardar(new CategoriaProblema("Correo",
                "Cuentas de correo que no envían o no reciben mensajes.", Prioridad.MEDIA, n1));
        repositorioCategoria.guardar(new CategoriaProblema("Facturación y pagos",
                "Dudas sobre cobros, órdenes y comprobantes.", Prioridad.BAJA, n1));
        repositorioCategoria.guardar(new CategoriaProblema("DNS y dominios",
                "El dominio no apunta al sitio o no resuelve.", Prioridad.ALTA, n2));
        repositorioCategoria.guardar(new CategoriaProblema("Base de datos",
                "Errores de conexión o lentitud en la base de datos del sitio.", Prioridad.ALTA, n2));
        repositorioCategoria.guardar(new CategoriaProblema("Sitio caído",
                "El sitio no responde para ningún visitante.", Prioridad.CRITICA, n3));
        repositorioCategoria.guardar(new CategoriaProblema("Seguridad",
                "Sitio comprometido, malware o accesos no autorizados.", Prioridad.CRITICA, n3));
        LOG.info("Datos semilla de soporte cargados: 3 niveles (N1, N2, N3) y 6 categorías de problema.");
    }

    private void cargarDemoCobro() {
        if (repositorioCliente.buscarPorDocumento(TipoDocumento.CC, "1052000001").isPresent()) {
            return;
        }
        Rol rolCliente = repositorioRol.buscarPorNombre("CLIENTE").orElseThrow();
        Rol rolFinanciero = repositorioRol.buscarPorNombre("RESPONSABLE_FINANCIERO").orElseThrow();
        PlanPago mensual = repositorioPlan.listarActivos().stream()
                .filter(plan -> plan.getNombre().equals("Mensual")).findFirst().orElseThrow();
        PaqueteHosting plata = repositorioPaquete.listarActivos().stream()
                .filter(paquete -> paquete.getNombre().equals("Chibcha-Plata")).findFirst().orElseThrow();
        int anioVencimiento = FechaHora.ahora().getFecha().getAnio() + 3;
        Direccion direccion = new Direccion("Carrera 15 # 85-20", "Bogotá", "Cundinamarca", "110221", "CO");
        Cliente aprobado = guardarClienteDemo("1052000001", "Pedro", "Aprobado", "pedro.aprobado@correo.co",
                new TarjetaVisa("4111111111111111", "PEDRO APROBADO", 12, anioVencimiento), direccion, "tiendapedro",
                plata, mensual, rolCliente);
        Cliente rechazado = guardarClienteDemo("1052000002", "Marta", "Rechazada", "marta.rechazada@correo.co",
                new TarjetaVisa("4000000000000002", "MARTA RECHAZADA", 12, anioVencimiento), direccion, "tiendamarta",
                plata, mensual, rolCliente);
        Empleado financiera = repositorioEmpleado.guardar(new Empleado(TipoDocumento.CC, "1057000002", "Sofía",
                "Rincón", "sofia.rincon@chibchaweb.com", "+573105550000", "Analista financiera", "Financiera",
                new Fecha(2025, 6, 2)));
        repositorioCuenta.guardar(crearCuenta(financiera.getCorreo(), financiera.getId(), TipoTitular.EMPLEADO,
                rolFinanciero));
        LOG.info("Datos semilla de cobro cargados: clientes {} (VISA 1111) y {} (VISA 0002) con sitio y cuenta, "
                + "y una cuenta financiera.", aprobado.getCorreo(), rechazado.getCorreo());
    }

    private Cliente guardarClienteDemo(String documento, String nombres, String apellidos, String correo,
                                       TarjetaVisa tarjeta, Direccion direccion, String sitio, PaqueteHosting paquete,
                                       PlanPago plan, Rol rolCliente) {
        Cliente cliente = repositorioCliente.guardar(new Cliente(TipoDocumento.CC, documento, nombres, apellidos,
                correo, "+573002223344", direccion, tarjeta,
                new AutorizacionTratamientoDatos("2026.1", fechaHora(2026, 11, 1, 10, 0))));
        SitioWeb nuevo = new SitioWeb(sitio, Plataforma.UNIX, paquete, plan, new Fecha(2026, 11, 1));
        cliente.agregarSitioWeb(nuevo);
        repositorioSitioWeb.guardar(nuevo);
        repositorioCuenta.guardar(crearCuenta(cliente.getCorreo(), cliente.getId(), TipoTitular.CONTRATANTE,
                rolCliente));
        return cliente;
    }

    private void cargarDistribuidores() {
        if (repositorioDistribuidor.buscarPorNit("900123456-7").isPresent()) {
            return;
        }
        Rol rolDistribuidor = repositorioRol.buscarPorNombre("DISTRIBUIDOR").orElseThrow();
        int anioVencimiento = FechaHora.ahora().getFecha().getAnio() + 3;
        Distribuidor andina = repositorioDistribuidor.guardar(new Distribuidor("900123456-7", "Andina Web S.A.S.",
                "Camila Torres", "camila.torres@andinaweb.co", "+576011234567",
                new Direccion("Calle 100 # 15-20", "Bogotá", "Cundinamarca", "110111", "CO"), "Andina Web S.A.S.",
                new TarjetaMastercard("5555555555554444", "ANDINA WEB SAS", 12, anioVencimiento)));
        Distribuidor caribe = repositorioDistribuidor.guardar(new Distribuidor("901234567-1", "Caribe Hosting Ltda.",
                "Mateo Vargas", "mateo.vargas@caribehosting.co", "+576053001122",
                new Direccion("Carrera 53 # 80-45", "Barranquilla", "Atlántico", "080001", "CO"),
                "Caribe Hosting Ltda.",
                new TarjetaVisa("4111111111111111", "CARIBE HOSTING LTDA", 12, anioVencimiento)));
        repositorioCuenta.guardar(crearCuenta(andina.getCorreo(), andina.getId(), TipoTitular.CONTRATANTE,
                rolDistribuidor));
        repositorioCuenta.guardar(crearCuenta(caribe.getCorreo(), caribe.getId(), TipoTitular.CONTRATANTE,
                rolDistribuidor));
        LOG.info("Datos semilla de distribuidores cargados: 2 distribuidores con cuenta.");
    }

    private void cargarBase() {
        Map<String, Permiso> permisos = new HashMap<>();
        for (Permiso permiso : SemillaPermisos.permisos()) {
            entityManager.persist(permiso);
            permisos.put(permiso.getCodigo(), permiso);
        }
        Rol contratante = guardarRol("CONTRATANTE", "Común a clientes y distribuidores", null, permisos);
        Rol cliente = guardarRol("CLIENTE", "Perfil propio y sitios web", contratante, permisos);
        guardarRol("DISTRIBUIDOR", "Cartera de clientes y comisiones", contratante, permisos);
        Rol empleado = guardarRol("EMPLEADO", "Perfiles, consultas y solicitudes de dominio", null, permisos);
        guardarRol("AGENTE_SOPORTE", "Atención y escalamiento de tickets", empleado, permisos);
        guardarRol("RESPONSABLE_FINANCIERO", "Cobros, liquidaciones y cheques", empleado, permisos);
        Rol administrador = guardarRol("ADMINISTRADOR", "Seguridad, empleados, catálogo y migración", empleado,
                permisos);

        PlanPago[] planes = {
            repositorioPlan.guardar(new PlanPago("Mensual", 1)),
            repositorioPlan.guardar(new PlanPago("Trimestral", 3)),
            repositorioPlan.guardar(new PlanPago("Semestral", 6)),
            repositorioPlan.guardar(new PlanPago("Anual", 12))
        };
        PlanPago anual = planes[3];

        PaqueteHosting plata = new PaqueteHosting("Chibcha-Plata", "Hospedaje de entrada para sitios personales");
        PaqueteHosting oroNuevo = new PaqueteHosting("Chibcha-Oro", "Hospedaje para pequeños negocios");
        PaqueteHosting platino = new PaqueteHosting("Chibcha-Platino", "Hospedaje de alto tráfico para empresas");
        long[][] valores = {{29900, 84900, 161900, 299900}, {49900, 139900, 269900, 499900},
            {79900, 224900, 429900, 799900}};
        PaqueteHosting[] paquetes = {plata, oroNuevo, platino};
        Fecha vigencia = new Fecha(2026, 1, 1);
        for (int i = 0; i < paquetes.length; i++) {
            for (int j = 0; j < planes.length; j++) {
                paquetes[i].fijarTarifa(planes[j], new Dinero(BigDecimal.valueOf(valores[i][j]), "COP"), vigencia);
            }
        }
        repositorioPaquete.guardar(plata);
        PaqueteHosting oro = repositorioPaquete.guardar(oroNuevo);
        repositorioPaquete.guardar(platino);

        Direccion direccionLaura = new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyacá", "152210", "CO");
        Cliente laura = repositorioCliente.guardar(new Cliente(TipoDocumento.CC, "1052345678", "Laura Marcela",
                "Gómez Ruiz", "laura.gomez@correo.co", "+573001234567", direccionLaura,
                new TarjetaVisa("4111111111111111", "LAURA MARCELA GOMEZ", 12, FechaHora.ahora().getFecha().getAnio() + 3),
                new AutorizacionTratamientoDatos("2026.1", fechaHora(2026, 9, 1, 10, 0))));
        SitioWeb tiendaLaura = new SitioWeb("tiendalaura", Plataforma.UNIX, oro, anual, new Fecha(2026, 9, 1));
        laura.agregarSitioWeb(tiendaLaura);
        tiendaLaura = repositorioSitioWeb.guardar(tiendaLaura);

        Empleado andres = new Empleado(TipoDocumento.CC, "1057598321", "Andrés", "Mora",
                "andres.mora@chibchaweb.com", "+573104567890", "Administrador de plataforma", "Tecnología",
                new Fecha(2025, 2, 3));
        andres = repositorioEmpleado.guardar(andres);

        repositorioCuenta.guardar(crearCuenta(laura.getCorreo(), laura.getId(), TipoTitular.CONTRATANTE, cliente));
        repositorioCuenta.guardar(crearCuenta(andres.getCorreo(), andres.getId(), TipoTitular.EMPLEADO, administrador));

        Registrador registroAndino = new Registrador("Registro Andino S.A.S.",
                "https://epp.registroandino.com.co/solicitudes", "boveda:registradores/registro-andino", ".co");
        registroAndino.agregarExtension(".com.co");
        registroAndino = repositorioRegistrador.guardar(registroAndino);
        Registrador domiNet = new Registrador("DomiNet Global",
                "https://api.dominetglobal.net/v1/requests", "boveda:registradores/dominet-global", ".com");
        domiNet.agregarExtension(".net");
        domiNet.agregarExtension(".org");
        domiNet = repositorioRegistrador.guardar(domiNet);

        SolicitudDominio rechazada = new SolicitudDominio("SD-2026-000052", TipoSolicitud.REGISTRO, "mitienda.net", 1,
                laura, tiendaLaura, domiNet, titular(laura));
        rechazada.setFechaSolicitud(fechaHora(2026, 9, 21, 14, 40));
        rechazada.registrarEnvio("RA-55871", fechaHora(2026, 9, 21, 15, 4));
        rechazada.registrarRespuesta(EstadoSolicitud.RECHAZADA, "2302", "El nombre de dominio ya está registrado.",
                fechaHora(2026, 9, 22, 13, 31));
        repositorioSolicitud.guardar(rechazada);

        SolicitudDominio enTramite = new SolicitudDominio("SD-2026-000064", TipoSolicitud.TRANSFERENCIA,
                "lauragomez.com", 1, laura, tiendaLaura, domiNet, titular(laura));
        enTramite.setCodigoAutorizacionTransferencia("Tr4nsf-8KQ2-ZP61");
        enTramite.setFechaSolicitud(fechaHora(2026, 10, 9, 16, 12));
        enTramite.registrarEnvio("DN-20261009-4471", fechaHora(2026, 10, 9, 17, 30));
        enTramite.registrarRespuesta(EstadoSolicitud.EN_TRAMITE, "1001",
                "Transferencia recibida; esperando confirmación del proveedor actual.", fechaHora(2026, 10, 10, 14, 0));
        repositorioSolicitud.guardar(enTramite);

        SolicitudDominio aprobada = new SolicitudDominio("SD-2026-000071", TipoSolicitud.REGISTRO, "sugamuxi.co", 2,
                laura, tiendaLaura, registroAndino, titular(laura));
        aprobada.setFechaSolicitud(fechaHora(2026, 10, 14, 13, 5));
        aprobada.registrarEnvio("RA-56210", fechaHora(2026, 10, 14, 13, 20));
        aprobada.registrarRespuesta(EstadoSolicitud.APROBADA, "1000", "Dominio registrado correctamente.",
                fechaHora(2026, 10, 15, 14, 2));
        repositorioSolicitud.guardar(aprobada);

        LOG.info("Datos semilla cargados: 7 roles, 31 permisos, 2 cuentas, 2 registradores, 3 solicitudes.");
    }

    private Rol guardarRol(String nombre, String descripcion, Rol padre, Map<String, Permiso> permisos) {
        Rol rol = new Rol(nombre, descripcion, padre);
        for (String codigo : SemillaPermisos.POR_ROL.get(nombre)) {
            rol.agregarPermiso(permisos.get(codigo));
        }
        return repositorioRol.guardar(rol);
    }

    private CuentaUsuario crearCuenta(String correo, Integer idTitular, TipoTitular tipoTitular, Rol rol) {
        String sal = funcionHash.generarSal();
        return new CuentaUsuario(correo, funcionHash.calcular(CONTRASENIA_SEMILLA, sal), sal, idTitular, tipoTitular, rol);
    }

    private ContactoDominio titular(Cliente cliente) {
        return new ContactoDominio(TipoContacto.TITULAR, cliente.obtenerNombreCompleto(),
                cliente.getCorreo(), cliente.getTelefono(), cliente.getDireccion());
    }

    private static FechaHora fechaHora(int anio, int mes, int dia, int hora, int minuto) {
        return new FechaHora(new Fecha(anio, mes, dia), hora, minuto, 0);
    }
}
