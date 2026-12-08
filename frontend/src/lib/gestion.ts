import { ErrorApi } from "./api";

export const TIPOS_DOCUMENTO = [
  { valor: "CC", etiqueta: "Cédula de ciudadanía (CC)" },
  { valor: "CE", etiqueta: "Cédula de extranjería (CE)" },
  { valor: "NIT", etiqueta: "NIT" },
  { valor: "PASAPORTE", etiqueta: "Pasaporte" },
];

export const PAISES = [
  { valor: "CO", etiqueta: "Colombia (CO)" },
  { valor: "EC", etiqueta: "Ecuador (EC)" },
  { valor: "PE", etiqueta: "Perú (PE)" },
  { valor: "VE", etiqueta: "Venezuela (VE)" },
  { valor: "PA", etiqueta: "Panamá (PA)" },
  { valor: "MX", etiqueta: "México (MX)" },
  { valor: "US", etiqueta: "Estados Unidos (US)" },
  { valor: "ES", etiqueta: "España (ES)" },
];

export const TAMANIO_PAGINA = 10;

export interface VistaEmpleado {
  id: number;
  tipoDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  cargo: string;
  area: string;
  estado: "ACTIVO" | "INACTIVO";
  fechaIngreso: string;
  especialidad: string | null;
  habilitado: boolean | null;
}

export interface RespuestaCreacionEmpleado {
  id: number;
  nombres: string;
  apellidos: string;
  correo: string;
  cargo: string;
  area: string;
  estado: string;
  fechaIngreso: string;
  especialidad: string | null;
  nombreUsuario: string;
  rol: string;
}

export type CategoriaDistribuidor = "BASICO" | "PREMIUM";

export interface VistaDistribuidor {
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
  categoria: CategoriaDistribuidor;
  fechaVigenciaCategoria: string;
  totalClientes: number | null;
  totalDominiosActivos: number | null;
  cartera?: VistaClienteCartera[] | null;
}

export interface VistaClienteCartera {
  id: number;
  nombre: string;
  numeroDocumento: string;
  correo: string;
  estado: string;
  dominiosActivos: number;
}

export interface RespuestaCreacionDistribuidor {
  id: number;
  razonSocial: string;
  correo: string;
  categoria: string;
  nombreUsuario: string;
  rol: string;
}

export interface RespuestaReclasificacion {
  cambio: boolean;
  totalDominiosActivos: number;
  umbral: number;
  categoriaAnterior: CategoriaDistribuidor;
  categoriaNueva: CategoriaDistribuidor;
  fechaVigenciaCategoria: string;
  distribuidor: VistaDistribuidor;
}

export const ETIQUETA_CATEGORIA: Record<CategoriaDistribuidor, string> = {
  BASICO: "Básico",
  PREMIUM: "Premium",
};

export const ETIQUETA_ROL_EMPLEADO: Record<string, string> = {
  EMPLEADO: "Empleado",
  RESPONSABLE_FINANCIERO: "Responsable financiero",
  AGENTE_SOPORTE: "Agente de soporte",
  ADMINISTRADOR: "Administrador",
};

export function mensajeDeError(e: unknown, respaldo: string): string {
  return e instanceof ErrorApi ? e.message : respaldo;
}

export function limpiarTelefono(texto: string): string {
  return texto.replace(/[\s()-]/g, "");
}

export function hoyIso(): string {
  const ahora = new Date();
  const mes = String(ahora.getMonth() + 1).padStart(2, "0");
  const dia = String(ahora.getDate()).padStart(2, "0");
  return `${ahora.getFullYear()}-${mes}-${dia}`;
}

export function consulta(parametros: Record<string, string | number | undefined>): string {
  const busqueda = new URLSearchParams();
  Object.entries(parametros).forEach(([clave, valor]) => {
    if (valor !== undefined && String(valor).trim() !== "") busqueda.set(clave, String(valor).trim());
  });
  const texto = busqueda.toString();
  return texto ? `?${texto}` : "";
}
