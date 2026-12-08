export type EstadoLote = "CARGADO" | "VALIDADO" | "CONSOLIDADO" | "CANCELADO";
export type ClasificacionRegistro = "SIN_VALIDAR" | "CONFIABLE" | "DUDOSO" | "NO_CONFIABLE";

export interface VistaLote {
  id: number;
  nombreArchivo: string;
  fechaCarga: string | null;
  estado: EstadoLote;
  totalLeidos: number;
  totalConfiables: number;
  totalDudosos: number;
  totalNoConfiables: number;
  totalConsolidados: number;
  ultimoRegistroProcesado: number | null;
  fechaConsolidacion: string | null;
  cuadraControl: boolean | null;
}

export interface LineaRechazada {
  numeroLinea: number;
  motivo: string;
}

export interface RespuestaCarga {
  lote: VistaLote;
  totalRechazadas: number;
  lineasRechazadas: LineaRechazada[];
}

export interface VistaInconsistencia {
  regla: string;
  clasificacionSiFalla: ClasificacionRegistro;
  detalle: string;
}

export interface VistaRegistroLegado {
  numeroLinea: number;
  tipo: string;
  claveLegada: string;
  contenido: string;
  clasificacion: ClasificacionRegistro;
  consolidado: boolean;
  inconsistencias: VistaInconsistencia[];
}

export const ETIQUETA_CLASIFICACION: Record<ClasificacionRegistro, string> = {
  SIN_VALIDAR: "Sin validar",
  CONFIABLE: "Confiable",
  DUDOSO: "Dudoso",
  NO_CONFIABLE: "No confiable",
};

export const ETIQUETA_ESTADO_LOTE: Record<EstadoLote, string> = {
  CARGADO: "Cargado",
  VALIDADO: "Validado",
  CONSOLIDADO: "Consolidado",
  CANCELADO: "Cancelado",
};

const PATRON_NOMBRE = /^[A-Za-z0-9._-]+$/;
const PATRON_EXTENSION = /\.(csv|txt)$/i;

export function validarNombreArchivo(nombre: string): string | null {
  const limpio = nombre.trim();
  if (limpio === "") return "Escribe el nombre del archivo legado.";
  if (!PATRON_NOMBRE.test(limpio)) return "Solo se permiten letras, números, punto, guion y guion bajo.";
  if (!PATRON_EXTENSION.test(limpio)) return "El archivo debe terminar en .csv o .txt.";
  return null;
}

export function pasoDelLote(estado: EstadoLote | null): number {
  if (estado === null) return 0;
  if (estado === "CARGADO") return 1;
  return 2;
}

export interface ArchivoDisponible {
  nombre: string;
  tamanoBytes: number;
}

export interface RespuestaArchivos {
  carpeta: string;
  tamanoMaximoBytes: number;
  archivos: ArchivoDisponible[];
}

export function formatearTamano(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}
