import type { Rol } from "./sesion";
import { tieneAlgunRol } from "./sesion";

export const PAGINA_CONSULTA = 20;

export type EstadoActivo = "ACTIVO" | "INACTIVO";

export interface VistaClienteConsulta {
  id: number;
  tipoDocumento: string;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  estado: EstadoActivo;
  ciudad: string;
  codigoPais: string;
  idDistribuidor: number | null;
}

export interface VistaDireccionConsulta {
  lineaDireccion: string;
  ciudad: string;
  region: string | null;
  codigoPostal: string | null;
  codigoPais: string;
}

export interface VistaTarjetaConsulta {
  id: number;
  franquicia: string;
  numero: string;
  nombreTitular: string;
  mesVencimiento: number;
  anioVencimiento: number;
}

export interface VistaPerfilConsulta {
  id: number;
  tipoDocumento: string;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  estado: EstadoActivo;
  direccion: VistaDireccionConsulta;
  tarjetas: VistaTarjetaConsulta[];
}

export interface VistaDominioConsulta {
  id: number;
  nombre: string;
  estado: string;
  fechaRegistro: string;
  fechaVencimiento: string;
}

export interface VistaSitioConsulta {
  id: number;
  nombre: string;
  plataforma: string;
  paquete: string;
  plan: string;
  estado: string;
  fechaContratacion: string;
  fechaProximoCobro: string;
  valorPeriodo: { monto: number; moneda: string };
}

export interface VistaSitioDetallado {
  sitio: VistaSitioConsulta;
  dominios: VistaDominioConsulta[];
}

export interface VistaDetalleClienteConsulta {
  perfil: VistaPerfilConsulta;
  fechaRegistro: string;
  idDistribuidor: number | null;
  sitiosWeb: VistaSitioDetallado[];
}

export interface VistaEmpleadoConsulta {
  id: number;
  tipoDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  cargo: string;
  area: string;
  estado: EstadoActivo;
  fechaIngreso: string;
  especialidad: string | null;
  habilitado: boolean | null;
}

export interface VistaNivelConsulta {
  id: number;
  codigo: string;
  nombre: string;
}

export interface VistaDistribuidorConsulta {
  id: number;
  nit: string;
  razonSocial: string;
  nombreContacto: string;
  correo: string;
  telefono: string;
  ciudad: string;
  codigoPais: string;
  beneficiarioCheque: string;
  estado: string;
  categoria: string;
  fechaVigenciaCategoria: string;
  totalClientes: number | null;
  totalDominiosActivos: number | null;
}

export interface VistaClienteCartera {
  cliente: VistaClienteConsulta;
  sitiosWeb: VistaSitioDetallado[];
}

export interface VistaDetalleDistribuidorConsulta {
  distribuidor: VistaDistribuidorConsulta;
  cartera: VistaClienteCartera[];
}

export interface VistaLiquidacionConsulta {
  id: number;
  numero: string;
  periodoInicio: string;
  periodoFin: string;
  numeroDominios: number;
  baseComision: number;
  categoriaAplicada: string | null;
  tasaAplicada: number | null;
  valorComision: number | null;
  moneda: string;
  estado: string;
  fechaGeneracion: string;
}

export interface VistaPagoConsulta {
  referencia: string;
  estado: string;
  codigoRespuesta: string | null;
  numeroComprobante: string | null;
  fechaHora: string;
  medioPago: string;
  monto: number;
  moneda: string;
}

export type PestanaConsulta = "clientes" | "empleados" | "distribuidores" | "misPagos" | "misTickets" | "misLiquidaciones";

export interface AlcanceConsulta {
  pestanas: PestanaConsulta[];
  esPersonal: boolean;
}

const ROLES_PERSONAL: Rol[] = ["EMPLEADO", "AGENTE_SOPORTE", "RESPONSABLE_FINANCIERO", "ADMINISTRADOR"];

export function alcanceDeConsulta(sesion: Pick<{ rol: Rol; roles: Rol[] }, "rol" | "roles">): AlcanceConsulta {
  if (tieneAlgunRol(sesion, ...ROLES_PERSONAL)) {
    return { pestanas: ["clientes", "empleados", "distribuidores"], esPersonal: true };
  }
  if (tieneAlgunRol(sesion, "DISTRIBUIDOR")) {
    return { pestanas: ["clientes", "misPagos", "misTickets", "misLiquidaciones"], esPersonal: false };
  }
  return { pestanas: [], esPersonal: false };
}

export const ETIQUETA_PESTANA: Record<PestanaConsulta, string> = {
  clientes: "Clientes",
  empleados: "Empleados",
  distribuidores: "Distribuidores",
  misPagos: "Mis pagos",
  misTickets: "Mis tickets",
  misLiquidaciones: "Mis liquidaciones",
};

export function nombreCompleto(nombres: string, apellidos: string): string {
  return `${nombres} ${apellidos}`.trim();
}

export function validarTexto(valor: string, maximo: number, etiqueta: string): string | null {
  return valor.trim().length > maximo ? `${etiqueta} admite hasta ${maximo} caracteres.` : null;
}

export function validarPais(valor: string): string | null {
  const limpio = valor.trim();
  return limpio !== "" && !/^[A-Za-z]{2}$/.test(limpio) ? "El país debe ser un código de 2 letras, por ejemplo CO." : null;
}

export function validarEntero(valor: string, etiqueta: string): string | null {
  const limpio = valor.trim();
  return limpio !== "" && !/^[1-9]\d{0,8}$/.test(limpio) ? `${etiqueta} debe ser un número entero positivo.` : null;
}
