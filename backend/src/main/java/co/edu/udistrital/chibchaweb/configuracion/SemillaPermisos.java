package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod09.dominio.Permiso;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class SemillaPermisos {

    static List<Permiso> permisos() {
        return List.of(
            new Permiso("MOD01.GESTIONAR_PERFIL_PROPIO", "Ver y modificar el perfil propio y sus medios de pago", "MOD-01"),
            new Permiso("MOD01.GESTIONAR_CLIENTES", "Crear, modificar y dar de baja perfiles de cliente", "MOD-01"),
            new Permiso("MOD01.GESTIONAR_SITIOS", "Registrar, modificar y dar de baja sitios web", "MOD-01"),
            new Permiso("MOD01.GESTIONAR_CATALOGO", "Administrar paquetes, planes y tarifas", "MOD-01"),
            new Permiso("MOD02.GESTIONAR_EMPLEADOS", "Crear y modificar perfiles de empleado", "MOD-02"),
            new Permiso("MOD02.GESTIONAR_DISTRIBUIDORES", "Crear y modificar perfiles de distribuidor", "MOD-02"),
            new Permiso("MOD02.ASOCIAR_CLIENTES", "Asociar clientes a la cartera de un distribuidor", "MOD-02"),
            new Permiso("MOD03.CONSULTAR_CLIENTES", "Consultar clientes en vista básica y detallada", "MOD-03"),
            new Permiso("MOD03.CONSULTAR_EMPLEADOS", "Consultar empleados en vista básica y detallada", "MOD-03"),
            new Permiso("MOD03.CONSULTAR_DISTRIBUIDORES", "Consultar distribuidores en vista básica y detallada", "MOD-03"),
            new Permiso("MOD03.CONSULTAR_CARTERA", "Consultar los clientes de la cartera propia", "MOD-03"),
            new Permiso("MOD04.COBRAR", "Ejecutar el ciclo de cobro y cargar órdenes a la tarjeta", "MOD-04"),
            new Permiso("MOD04.CONSULTAR_PAGOS", "Consultar el histórico de pagos", "MOD-04"),
            new Permiso("MOD05.SOLICITAR_DOMINIO", "Registrar solicitudes de registro o transferencia de dominio", "MOD-05"),
            new Permiso("MOD05.ENVIAR_SOLICITUD", "Generar y enviar el XML de la solicitud al registrador", "MOD-05"),
            new Permiso("MOD05.GESTIONAR_REGISTRADORES", "Administrar el catálogo de registradores", "MOD-05"),
            new Permiso("MOD06.CALCULAR_COMISIONES", "Contabilizar la base y calcular comisiones", "MOD-06"),
            new Permiso("MOD06.APROBAR_LIQUIDACION", "Aprobar liquidaciones de comisión", "MOD-06"),
            new Permiso("MOD06.GIRAR_CHEQUE", "Generar cheques y registrar su estado", "MOD-06"),
            new Permiso("MOD06.CONSULTAR_COMISIONES", "Consultar las comisiones propias", "MOD-06"),
            new Permiso("MOD07.RADICAR_TICKET", "Registrar tickets de soporte", "MOD-07"),
            new Permiso("MOD07.CONSULTAR_TICKETS", "Consultar tickets", "MOD-07"),
            new Permiso("MOD07.ATENDER", "Atender tickets asignados", "MOD-07"),
            new Permiso("MOD07.ESCALAR", "Escalar tickets al siguiente nivel", "MOD-07"),
            new Permiso("MOD07.CERRAR", "Registrar la solución y cerrar tickets", "MOD-07"),
            new Permiso("MOD07.ASIGNAR_NIVEL", "Asignar el nivel de soporte de un agente", "MOD-07"),
            new Permiso("MOD08.CARGAR", "Cargar datos del sistema legado", "MOD-08"),
            new Permiso("MOD08.VALIDAR", "Validar la confiabilidad de un lote", "MOD-08"),
            new Permiso("MOD08.CONSOLIDAR", "Consolidar los registros confiables", "MOD-08"),
            new Permiso("MOD09.GESTIONAR_ROLES", "Administrar roles, permisos y cuentas", "MOD-09"),
            new Permiso("MOD09.CONSULTAR_AUDITORIA", "Consultar la bitácora de auditoría", "MOD-09"));
    }

    static final Map<String, List<String>> POR_ROL = porRol();

    private SemillaPermisos() {
    }

    private static Map<String, List<String>> porRol() {
        Map<String, List<String>> mapa = new LinkedHashMap<>();
        mapa.put("CONTRATANTE", List.of("MOD04.CONSULTAR_PAGOS", "MOD05.SOLICITAR_DOMINIO", "MOD07.RADICAR_TICKET",
                "MOD07.CONSULTAR_TICKETS"));
        mapa.put("CLIENTE", List.of("MOD01.GESTIONAR_PERFIL_PROPIO", "MOD01.GESTIONAR_SITIOS"));
        mapa.put("DISTRIBUIDOR", List.of("MOD03.CONSULTAR_CARTERA", "MOD06.CONSULTAR_COMISIONES"));
        mapa.put("EMPLEADO", List.of("MOD01.GESTIONAR_CLIENTES", "MOD01.GESTIONAR_SITIOS",
                "MOD02.GESTIONAR_DISTRIBUIDORES", "MOD02.ASOCIAR_CLIENTES", "MOD03.CONSULTAR_CLIENTES",
                "MOD03.CONSULTAR_EMPLEADOS", "MOD03.CONSULTAR_DISTRIBUIDORES", "MOD05.SOLICITAR_DOMINIO",
                "MOD05.ENVIAR_SOLICITUD", "MOD07.CONSULTAR_TICKETS"));
        mapa.put("AGENTE_SOPORTE", List.of("MOD07.ATENDER", "MOD07.ESCALAR", "MOD07.CERRAR"));
        mapa.put("RESPONSABLE_FINANCIERO", List.of("MOD04.COBRAR", "MOD04.CONSULTAR_PAGOS",
                "MOD06.CALCULAR_COMISIONES", "MOD06.APROBAR_LIQUIDACION", "MOD06.GIRAR_CHEQUE"));
        mapa.put("ADMINISTRADOR", List.of("MOD01.GESTIONAR_CATALOGO", "MOD02.GESTIONAR_EMPLEADOS",
                "MOD05.GESTIONAR_REGISTRADORES", "MOD07.ASIGNAR_NIVEL", "MOD08.CARGAR", "MOD08.VALIDAR",
                "MOD08.CONSOLIDAR", "MOD09.GESTIONAR_ROLES", "MOD09.CONSULTAR_AUDITORIA"));
        return mapa;
    }
}
