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
const PAGOS_DISTRIBUIDOR: OpcionMenu = { clave: "pagos", etiqueta: "Pagos", icono: "tarjeta", ruta: "/consultas?pestana=pagos" };
const COBROS: OpcionMenu = { clave: "cobros", etiqueta: "Cobros", icono: "tarjeta", ruta: "/cobros" };
const SOPORTE: OpcionMenu = { clave: "soporte", etiqueta: "Soporte", icono: "soporte" };
const SOPORTE_CLIENTE: OpcionMenu = { ...SOPORTE, ruta: "/tickets/nuevo" };
const BANDEJA_TICKETS: OpcionMenu = { clave: "tickets", etiqueta: "Bandeja de tickets", icono: "bandeja", ruta: "/tickets" };
const NIVELES_SOPORTE: OpcionMenu = {
  clave: "niveles",
  etiqueta: "Niveles de soporte",
  icono: "gafete",
  ruta: "/tickets/niveles",
};
const COMISIONES: OpcionMenu = { clave: "comisiones", etiqueta: "Comisiones", icono: "cheque", ruta: "/comisiones" };
const CLIENTES: OpcionMenu = { clave: "clientes", etiqueta: "Clientes", icono: "usuarios" };
const DISTRIBUIDORES: OpcionMenu = {
  clave: "distribuidores",
  etiqueta: "Distribuidores",
  icono: "maletin",
  ruta: "/distribuidores",
};
const EMPLEADOS: OpcionMenu = { clave: "empleados", etiqueta: "Empleados", icono: "gafete", ruta: "/empleados" };
const CONSULTAS: OpcionMenu = { clave: "consultas", etiqueta: "Consultas", icono: "buscar", ruta: "/consultas" };

const MIGRACION: OpcionMenu = { clave: "migracion", etiqueta: "Migración", icono: "baseDatos", ruta: "/migracion" };

const OPCIONES_EMPLEADO = [INICIO, CLIENTES, DISTRIBUIDORES, CONSULTAS, DOMINIOS_BANDEJA, BANDEJA_TICKETS];

const MENU_POR_ROL: Record<Rol, OpcionMenu[]> = {
  CONTRATANTE: [INICIO, MI_PERFIL, PAGOS, SOPORTE_CLIENTE],
  CLIENTE: [
    INICIO,
    PERFIL_CLIENTE,
    SITIOS_CLIENTE,
    DOMINIOS_SOLICITUD,
    PAGOS,
    SOPORTE_CLIENTE,
  ],
  DISTRIBUIDOR: [
    INICIO,
    { clave: "cartera", etiqueta: "Mi cartera", icono: "usuarios", ruta: "/consultas" },
    PAGOS_DISTRIBUIDOR,
    COMISIONES,
    SOPORTE_CLIENTE,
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
    NIVELES_SOPORTE,
    MIGRACION,
  ],
  AGENTE_SOPORTE: [
    INICIO,
    BANDEJA_TICKETS,
    CONSULTAS,
  ],
};

export function menuDelRol(rol: Rol): OpcionMenu[] {
  return MENU_POR_ROL[rol] ?? [INICIO];
}

function separarRuta(ruta: string): { camino: string; consulta: URLSearchParams } {
  const [camino, consulta = ""] = ruta.split("?");
  return { camino, consulta: new URLSearchParams(consulta) };
}

function coincideConsulta(requerida: URLSearchParams, actual: URLSearchParams): boolean {
  return Array.from(requerida.entries()).every(([clave, valor]) => actual.get(clave) === valor);
}

export function opcionActiva(
  opcion: OpcionMenu,
  opciones: OpcionMenu[],
  rutaActual: string,
  parametros: URLSearchParams,
): boolean {
  if (!opcion.ruta) return false;
  const propia = separarRuta(opcion.ruta);
  const raiz = "/" + propia.camino.split("/")[1];
  const enRuta = rutaActual === propia.camino || rutaActual === raiz || rutaActual.startsWith(raiz + "/");
  if (!enRuta) return false;
  const hermanas = opciones.filter((otra) => otra !== opcion && otra.ruta && separarRuta(otra.ruta).camino === propia.camino);
  const hermanaActiva = hermanas.some((otra) => {
    const consulta = separarRuta(otra.ruta as string).consulta;
    return Array.from(consulta.keys()).length > 0 && coincideConsulta(consulta, parametros);
  });
  if (Array.from(propia.consulta.keys()).length > 0) return coincideConsulta(propia.consulta, parametros);
  return !hermanaActiva;
}

const MIGAS: Record<string, string[]> = {
  "/inicio": ["Inicio"],
  "/perfil": ["Mi perfil"],
  "/sitios": ["Mis sitios web"],
  "/dominios/nueva": ["Dominios", "Nueva solicitud"],
  "/dominios/bandeja": ["Dominios", "Bandeja de solicitudes"],
  "/consultas": ["Consultas"],
  "/distribuidores": ["Distribuidores"],
  "/empleados": ["Empleados"],
  "/cobros": ["Cobros"],
  "/comisiones": ["Comisiones"],
  "/migracion": ["Migración de datos legados"],
  "/tickets": ["Soporte", "Bandeja de tickets"],
  "/tickets/nuevo": ["Soporte", "Nuevo ticket"],
  "/tickets/niveles": ["Soporte", "Niveles de soporte"],
};

export function migasDeRuta(ruta: string): string[] {
  if (ruta.startsWith("/tickets/") && /^\d+$/.test(ruta.slice("/tickets/".length))) return ["Soporte", "Detalle del ticket"];
  return MIGAS[ruta] ?? ["Inicio"];
}

export function rutaPermitida(rol: Rol, ruta: string): boolean {
  const camino = ruta.split("?")[0]!.replace(/\/+$/, "") || "/";
  if (camino === "/inicio") return true;
  const opciones = menuDelRol(rol);
  const caminos = opciones.map((opcion) => (opcion.ruta ? separarRuta(opcion.ruta).camino : null));
  if (caminos.includes(camino)) return true;
  if (/^\/tickets\/\d+$/.test(camino)) {
    return caminos.includes("/tickets") || caminos.includes("/tickets/nuevo");
  }
  return false;
}
