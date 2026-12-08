import { ErrorApi, llamarApi } from "./api";
import { consulta } from "./gestion";
import { mensajeHttp } from "./dinero";

export type EstadoOrden = "PENDIENTE" | "PAGADA" | "VENCIDA" | "ANULADA" | string;
export type EstadoPago = "EN_VERIFICACION" | "APROBADO" | "RECHAZADO";

export interface VistaLineaCobro {
  concepto: string;
  idSitioWeb: number;
  sitioWeb: string;
  periodoInicio: string;
  periodoFin: string;
  valor: number;
}

export interface VistaOrdenCobro {
  id: number;
  numero: string;
  estado: EstadoOrden;
  fechaGeneracion: string;
  fechaLimitePago: string;
  idPagador: number;
  pagador: string;
  total: number;
  moneda: string;
  lineas: VistaLineaCobro[];
}

export interface VistaPago {
  referencia: string;
  estado: EstadoPago;
  codigoRespuesta: string | null;
  numeroComprobante: string | null;
  fechaHora: string;
  medioPago: string;
  monto: number;
  moneda: string;
}

export interface RespuestaCicloCobro {
  fecha: string;
  ordenesGeneradas: number;
}

export type EstadoResultadoCobro = EstadoPago | "SIN_INTENTO";

export interface VistaResultadoCobro {
  idOrden: number;
  numeroOrden: string;
  idPagador: number;
  pagador: string;
  monto: number;
  moneda: string;
  estado: EstadoResultadoCobro;
  referencia: string | null;
  numeroComprobante: string | null;
  motivo: string | null;
  fechaHora: string | null;
}

export interface RespuestaCobroPendientes {
  fecha: string;
  ordenesPagadas: number;
  resultados: VistaResultadoCobro[];
}

export const ETIQUETA_ORDEN: Record<string, string> = {
  PENDIENTE: "Pendiente",
  PAGADA: "Pagada",
  VENCIDA: "Vencida",
  ANULADA: "Anulada",
};

export const ETIQUETA_RESULTADO: Record<EstadoResultadoCobro, string> = {
  EN_VERIFICACION: "En verificación",
  APROBADO: "Aprobado",
  RECHAZADO: "Rechazado",
  SIN_INTENTO: "Sin cobrar",
};

export const ETIQUETA_PAGO: Record<EstadoPago, string> = {
  EN_VERIFICACION: "En verificación",
  APROBADO: "Aprobado",
  RECHAZADO: "Rechazado",
};

export const TONO_ESTADO: Record<string, "neutro" | "info" | "alerta" | "exito" | "error"> = {
  PENDIENTE: "alerta",
  PAGADA: "exito",
  VENCIDA: "error",
  ANULADA: "neutro",
  EN_VERIFICACION: "info",
  APROBADO: "exito",
  RECHAZADO: "error",
  SIN_INTENTO: "alerta",
  CONTABILIZADA: "neutro",
  CALCULADA: "info",
  APROBADA: "exito",
  GIRADA: "exito",
};

export function textoError(e: unknown, respaldo: string): string {
  return e instanceof ErrorApi ? mensajeHttp(e.estado, e.message) : respaldo;
}

export function listarOrdenes(desde: string, hasta: string): Promise<VistaOrdenCobro[]> {
  return llamarApi<VistaOrdenCobro[]>(`/ordenes-cobro${consulta({ desde, hasta })}`);
}

export function listarHistorico(desde: string, hasta: string, idContratante?: string): Promise<VistaPago[]> {
  return llamarApi<VistaPago[]>(`/cobros/historico${consulta({ desde, hasta, idContratante })}`);
}

export function listarPagos(estado: string, desde: string, hasta: string): Promise<VistaResultadoCobro[]> {
  return llamarApi<VistaResultadoCobro[]>(`/cobros/pagos${consulta({ estado, desde, hasta })}`);
}

export function generarCiclo(): Promise<RespuestaCicloCobro> {
  return llamarApi<RespuestaCicloCobro>("/cobros/ciclo", { method: "POST" });
}

export function cobrarPendientes(): Promise<RespuestaCobroPendientes> {
  return llamarApi<RespuestaCobroPendientes>("/cobros/cobrar", { method: "POST" });
}

export function cobrarOrden(id: number): Promise<VistaPago> {
  return llamarApi<VistaPago>(`/ordenes-cobro/${id}/cobrar`, { method: "POST" });
}

export function verificarPago(referencia: string): Promise<VistaPago> {
  return llamarApi<VistaPago>(`/pagos/${encodeURIComponent(referencia)}/verificacion`, { method: "POST" });
}
