import { llamarApi } from "./api";
import { consulta } from "./gestion";

export type EstadoLiquidacion = "CONTABILIZADA" | "CALCULADA" | "APROBADA" | "GIRADA" | "ANULADA";

export const ESTADOS_LIQUIDACION: EstadoLiquidacion[] = ["CONTABILIZADA", "CALCULADA", "APROBADA", "GIRADA", "ANULADA"];

export const ETIQUETA_LIQUIDACION: Record<EstadoLiquidacion, string> = {
  CONTABILIZADA: "Contabilizada",
  CALCULADA: "Calculada",
  APROBADA: "Aprobada",
  GIRADA: "Girada",
  ANULADA: "Anulada",
};

export interface VistaLiquidacion {
  id: number;
  numero: string;
  idDistribuidor: number;
  distribuidor: string;
  periodoInicio: string;
  periodoFin: string;
  numeroDominios: number;
  baseComision: number;
  categoriaAplicada: string | null;
  tasaAplicada: number | null;
  valorComision: number | null;
  moneda: string;
  estado: EstadoLiquidacion;
  fechaGeneracion: string;
}

export interface VistaCheque {
  consecutivo: string;
  beneficiario: string;
  valor: number;
  moneda: string;
  valorEnLetras: string;
  fecha: string;
  estado: string;
  idLiquidacion: number;
  numeroLiquidacion: string;
}

export interface RespuestaCalculoComisiones {
  desde: string;
  hasta: string;
  liquidacionesCalculadas: number;
}

export function listarLiquidaciones(estado: string): Promise<VistaLiquidacion[]> {
  return llamarApi<VistaLiquidacion[]>(`/comisiones/liquidaciones${consulta({ estado })}`);
}

export function listarCalculadas(): Promise<VistaLiquidacion[]> {
  return llamarApi<VistaLiquidacion[]>("/comisiones/calculadas");
}

export function listarAprobadasSinCheque(): Promise<VistaLiquidacion[]> {
  return llamarApi<VistaLiquidacion[]>("/comisiones/aprobadas-sin-cheque");
}

export function calcularComisiones(desde: string, hasta: string): Promise<RespuestaCalculoComisiones> {
  return llamarApi<RespuestaCalculoComisiones>(`/comisiones/calcular${consulta({ desde, hasta })}`, {
    method: "POST",
  });
}

export function aprobarLiquidacion(id: number): Promise<VistaLiquidacion> {
  return llamarApi<VistaLiquidacion>(`/comisiones/liquidaciones/${id}/aprobar`, { method: "POST" });
}

export function girarCheque(id: number): Promise<VistaCheque> {
  return llamarApi<VistaCheque>(`/comisiones/liquidaciones/${id}/cheque`, { method: "POST" });
}
