import type { Tono } from "@/components/InsigniaTono";

export type EstadoTicket = "ABIERTO" | "ASIGNADO" | "ESCALADO" | "RESUELTO" | "CERRADO";
export type PrioridadTicket = "BAJA" | "MEDIA" | "ALTA" | "CRITICA";
export type TipoSeguimiento = "ACCION" | "COMUNICACION" | "ESCALAMIENTO" | "CIERRE";

export interface VistaCategoria {
  id: number;
  nombre: string;
  descripcion: string;
  prioridadSugerida: PrioridadTicket;
}

export interface VistaTicketResumen {
  id: number;
  consecutivo: string;
  descripcion: string;
  estado: EstadoTicket;
  prioridad: PrioridadTicket;
  fechaApertura: string;
  fechaCierre: string | null;
  idReportadoPor: number;
  reportadoPor: string;
  sitioWeb: string;
  categoria: string;
  nivel: string | null;
  agenteAsignado: string | null;
}

export interface VistaSeguimiento {
  tipo: TipoSeguimiento;
  descripcion: string;
  fechaHora: string;
}

export interface VistaTicket {
  id: number;
  consecutivo: string;
  descripcion: string;
  estado: EstadoTicket;
  prioridad: PrioridadTicket;
  fechaApertura: string;
  fechaCierre: string | null;
  solucion: string | null;
  idReportadoPor: number;
  reportadoPor: string;
  idSitioWeb: number;
  sitioWeb: string;
  idCategoria: number;
  categoria: string;
  nivel: string | null;
  agenteAsignado: string | null;
  seguimientos: VistaSeguimiento[];
}

export const ESTADOS_TICKET: EstadoTicket[] = ["ABIERTO", "ASIGNADO", "ESCALADO", "RESUELTO", "CERRADO"];

export const ETIQUETA_ESTADO_TICKET: Record<EstadoTicket, string> = {
  ABIERTO: "Abierto",
  ASIGNADO: "Asignado",
  ESCALADO: "Escalado",
  RESUELTO: "Resuelto",
  CERRADO: "Cerrado",
};

export const TONO_ESTADO_TICKET: Record<EstadoTicket, Tono> = {
  ABIERTO: "alerta",
  ASIGNADO: "info",
  ESCALADO: "alerta",
  RESUELTO: "exito",
  CERRADO: "neutro",
};

export const ETIQUETA_PRIORIDAD: Record<PrioridadTicket, string> = {
  BAJA: "Baja",
  MEDIA: "Media",
  ALTA: "Alta",
  CRITICA: "Crítica",
};

export const TONO_PRIORIDAD: Record<PrioridadTicket, Tono> = {
  BAJA: "neutro",
  MEDIA: "info",
  ALTA: "alerta",
  CRITICA: "error",
};

export const ETIQUETA_SEGUIMIENTO: Record<TipoSeguimiento, string> = {
  ACCION: "Acción interna",
  COMUNICACION: "Comunicación con el cliente",
  ESCALAMIENTO: "Escalamiento",
  CIERRE: "Cierre",
};

export const NIVELES_SOPORTE = [
  { id: 1, codigo: "N1", nombre: "Básico" },
  { id: 2, codigo: "N2", nombre: "Intermedio" },
  { id: 3, codigo: "N3", nombre: "Especializado" },
];

export const MAXIMO_TEXTO_TICKET = 2000;
