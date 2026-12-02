import { llamarApi } from "./api";

export interface VistaDireccion {
  lineaDireccion: string;
  ciudad: string;
  region: string;
  codigoPostal: string;
  codigoPais: string;
}

export interface VistaTarjeta {
  id: number;
  franquicia: string;
  numero: string;
  nombreTitular: string;
  mesVencimiento: number;
  anioVencimiento: number;
}

export interface VistaPerfil {
  id: number;
  tipoDocumento: string;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  estado: string;
  direccion: VistaDireccion;
  tarjetas: VistaTarjeta[];
}

export interface DatosPersonales {
  nombres: string;
  apellidos: string;
  telefono: string;
}

export interface DatosTarjeta {
  franquicia: string;
  numero: string;
  nombreTitular: string;
  mesVencimiento: number;
  anioVencimiento: number;
}

export interface TarifaPaquete {
  idPlan: number;
  monto: number;
  moneda: string;
}

export interface PaqueteCatalogo {
  id: number;
  nombre: string;
  descripcion: string;
  tarifas: TarifaPaquete[];
}

export interface PlanCatalogo {
  id: number;
  nombre: string;
  mesesPeriodo: number;
}

export interface Catalogo {
  paquetes: PaqueteCatalogo[];
  planes: PlanCatalogo[];
}

export type EstadoSitio = "ACTIVO" | "SUSPENDIDO" | "DADO_DE_BAJA";
export type Plataforma = "UNIX" | "WINDOWS";

export interface SitioCliente {
  id: number;
  nombre: string;
  plataforma: Plataforma;
  paquete: string;
  plan: string;
  estado: EstadoSitio;
  fechaContratacion: string | null;
  fechaProximoCobro: string | null;
  valorPeriodo: { monto: number; moneda: string } | null;
}

export interface DatosSitioNuevo {
  nombre: string;
  plataforma: Plataforma;
  idPaquete: number;
  idPlan: number;
}

export interface DatosSitioCambio {
  plataforma?: Plataforma;
  idPaquete?: number;
  idPlan?: number;
}

export interface RespuestaBajaSitio {
  id: number;
  estado: EstadoSitio;
  ultimoSitio: boolean;
}

const enviar = (cuerpo: unknown) => JSON.stringify(cuerpo);

export const consultarPerfil = () => llamarApi<VistaPerfil>("/clientes/mi-perfil");

export const actualizarDatosPersonales = (datos: DatosPersonales) =>
  llamarApi<VistaPerfil>("/clientes/mi-perfil/datos", { method: "PUT", body: enviar(datos) });

export const actualizarDireccion = (direccion: VistaDireccion) =>
  llamarApi<VistaPerfil>("/clientes/mi-perfil/direccion", { method: "PUT", body: enviar(direccion) });

export const agregarTarjeta = (datos: DatosTarjeta) =>
  llamarApi<VistaPerfil>("/clientes/mi-perfil/tarjetas", { method: "POST", body: enviar(datos) });

export const retirarTarjeta = (idTarjeta: number) =>
  llamarApi<VistaPerfil>(`/clientes/mi-perfil/tarjetas/${idTarjeta}`, { method: "DELETE" });

export const darDeBajaCliente = () => llamarApi<void>("/clientes/mi-perfil", { method: "DELETE" });

export const consultarCatalogo = () => llamarApi<Catalogo>("/sitios-web/catalogo");

export const listarSitios = () => llamarApi<SitioCliente[]>("/sitios-web/mios");

export const registrarSitio = (datos: DatosSitioNuevo) =>
  llamarApi<SitioCliente>("/sitios-web", { method: "POST", body: enviar(datos) });

export const modificarSitio = (id: number, datos: DatosSitioCambio) =>
  llamarApi<SitioCliente>(`/sitios-web/${id}`, { method: "PUT", body: enviar(datos) });

export const darDeBajaSitio = (id: number) =>
  llamarApi<RespuestaBajaSitio>(`/sitios-web/${id}`, { method: "DELETE" });

export function formatearMonto(monto: number, moneda: string): string {
  return `${new Intl.NumberFormat("es-CO", { maximumFractionDigits: 0 }).format(monto)} ${moneda}`;
}

export function normalizarNumeroTarjeta(texto: string): string {
  return texto.replace(/[\s-]/g, "");
}
