import type { NombreIcono } from "@/components/Icono";
import type { Rol } from "./sesion";

export interface OpcionMenu {
  clave: string;
  etiqueta: string;
  icono: NombreIcono;
  ruta?: string;
}

const INICIO: OpcionMenu = { clave: "inicio", etiqueta: "Inicio", icono: "inicio", ruta: "/inicio" };
const DOMINIOS_SOLICITUD: OpcionMenu = {
  clave: "dominios",
  etiqueta: "Dominios",
  icono: "globo",
  ruta: "/dominios/nueva",
};
const DOMINIOS_BANDEJA: OpcionMenu = { ...DOMINIOS_SOLICITUD, ruta: "/dominios/bandeja" };

const MI_PERFIL: OpcionMenu = { clave: "perfil", etiqueta: "Mi perfil", icono: "usuario" };
const PERFIL_CLIENTE: OpcionMenu = { ...MI_PERFIL, ruta: "/perfil" };
const SITIOS_CLIENTE: OpcionMenu = { clave: "sitios", etiqueta: "Mis sitios web", icono: "capas", ruta: "/sitios" };
const PAGOS: OpcionMenu = { clave: "pagos", etiqueta: "Pagos", icono: "tarjeta", ruta: "/cobros" };
const PAGOS_DISTRIBUIDOR: OpcionMenu = { clave: "pagos", etiqueta: "Pagos", icono: "tarjeta" };
const COBROS: OpcionMenu = { clave: "cobros", etiqueta: "Cobros", icono: "tarjeta", ruta: "/cobros" };
const SOPORTE: OpcionMenu = { clave: "soporte", etiqueta: "Soporte", icono: "soporte" };
const COMISIONES: OpcionMenu = { clave: "comisiones", etiqueta: "Comisiones", icono: "cheque", ruta: "/comisiones" };
const CLIENTES: OpcionMenu = { clave: "clientes", etiqueta: "Clientes", icono: "usuarios" };
const DISTRIBUIDORES: OpcionMenu = {
  clave: "distribuidores",
  etiqueta: "Distribuidores",
  icono: "maletin",
  ruta: "/distribuidores",
};
const EMPLEADOS: OpcionMenu = { clave: "empleados", etiqueta: "Empleados", icono: "gafete", ruta: "/empleados" };
const CONSULTAS: OpcionMenu = { clave: "consultas", etiqueta: "Consultas", icono: "buscar" };

const OPCIONES_EMPLEADO = [INICIO, CLIENTES, DISTRIBUIDORES, CONSULTAS, DOMINIOS_BANDEJA];

const MENU_POR_ROL: Record<Rol, OpcionMenu[]> = {
  CONTRATANTE: [INICIO, MI_PERFIL, PAGOS, SOPORTE],
  CLIENTE: [
    INICIO,
    PERFIL_CLIENTE,
    SITIOS_CLIENTE,
    DOMINIOS_SOLICITUD,
    PAGOS,
    SOPORTE,
  ],
  DISTRIBUIDOR: [
    INICIO,
    { clave: "cartera", etiqueta: "Mi cartera", icono: "usuarios" },
    PAGOS_DISTRIBUIDOR,
    COMISIONES,
    SOPORTE,
  ],
  EMPLEADO: OPCIONES_EMPLEADO,
  RESPONSABLE_FINANCIERO: [
    ...OPCIONES_EMPLEADO,
    COBROS,
    COMISIONES,
  ],
  ADMINISTRADOR: [
    INICIO,
    CLIENTES,
    DISTRIBUIDORES,
    CONSULTAS,
    DOMINIOS_BANDEJA,
    EMPLEADOS,
    { clave: "catalogo", etiqueta: "Catálogo", icono: "caja" },
    { clave: "migracion", etiqueta: "Migración", icono: "baseDatos" },
    { clave: "seguridad", etiqueta: "Seguridad", icono: "escudo" },
    { clave: "registradores", etiqueta: "Registradores", icono: "servidor" },
  ],
  AGENTE_SOPORTE: [
    INICIO,
    { clave: "tickets", etiqueta: "Bandeja de tickets", icono: "bandeja" },
    CONSULTAS,
  ],
};

export function menuDelRol(rol: Rol): OpcionMenu[] {
  return MENU_POR_ROL[rol] ?? [INICIO];
}

const MIGAS: Record<string, string[]> = {
  "/inicio": ["Inicio"],
  "/perfil": ["Mi perfil"],
  "/sitios": ["Mis sitios web"],
  "/dominios/nueva": ["Dominios", "Nueva solicitud"],
  "/dominios/bandeja": ["Dominios", "Bandeja de solicitudes"],
  "/distribuidores": ["Distribuidores"],
  "/empleados": ["Empleados"],
  "/cobros": ["Cobros"],
  "/comisiones": ["Comisiones"],
};

export function migasDeRuta(ruta: string): string[] {
  return MIGAS[ruta] ?? ["Inicio"];
}
