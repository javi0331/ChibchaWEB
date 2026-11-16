export type EstadoSolicitud = "REGISTRADA" | "ENVIADA" | "EN_TRAMITE" | "APROBADA" | "RECHAZADA";
export type TipoSolicitud = "REGISTRO" | "TRANSFERENCIA";
export type TipoContacto = "TITULAR" | "ADMINISTRATIVO" | "TECNICO" | "FACTURACION";

export interface VistaContacto {
  tipo: TipoContacto;
  nombre: string;
  organizacion: string | null;
  correo: string;
  telefono: string;
}

export interface VistaSolicitud {
  id: number;
  numero: string;
  tipo: TipoSolicitud;
  nombreDominio: string;
  periodoAnios: number;
  tieneCodigoAutorizacion: boolean;
  estado: EstadoSolicitud;
  fechaSolicitud: string;
  fechaEnvio: string | null;
  acuseRecibo: string | null;
  fechaRespuesta: string | null;
  codigoRespuesta: string | null;
  mensajeRespuesta: string | null;
  idSolicitante: number;
  solicitante: string;
  idSitioWeb: number;
  sitioWeb: string;
  idRegistrador: number;
  registrador: string;
  contactos: VistaContacto[];
}

export interface VistaRegistrador {
  id: number;
  nombre: string;
  extensiones: string[];
}

export interface VistaSitioWeb {
  id: number;
  nombre: string;
  plataforma: string;
  paquete: string;
  plan: string;
  estado: string;
}

export const ESTADOS: EstadoSolicitud[] = ["REGISTRADA", "ENVIADA", "EN_TRAMITE", "APROBADA", "RECHAZADA"];

export const ETIQUETA_ESTADO: Record<EstadoSolicitud, string> = {
  REGISTRADA: "Registrada",
  ENVIADA: "Enviada",
  EN_TRAMITE: "En trámite",
  APROBADA: "Aprobada",
  RECHAZADA: "Rechazada",
};

export const ETIQUETA_TIPO: Record<TipoSolicitud, string> = {
  REGISTRO: "Registro",
  TRANSFERENCIA: "Transferencia",
};

export const ETIQUETA_CONTACTO: Record<TipoContacto, string> = {
  TITULAR: "Titular",
  ADMINISTRATIVO: "Administrativo",
  TECNICO: "Técnico",
  FACTURACION: "Facturación",
};

const ZONA = "America/Bogota";
const FORMATO_FECHA = new Intl.DateTimeFormat("es-CO", {
  timeZone: ZONA,
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
});
const FORMATO_HORA = new Intl.DateTimeFormat("es-CO", {
  timeZone: ZONA,
  hour: "2-digit",
  minute: "2-digit",
  hourCycle: "h23",
});

export function formatearFecha(iso: string | null): string {
  return iso ? FORMATO_FECHA.format(new Date(iso)) : "—";
}

export function formatearFechaHora(iso: string | null): string {
  if (!iso) return "—";
  const fecha = new Date(iso);
  return `${FORMATO_FECHA.format(fecha)} ${FORMATO_HORA.format(fecha)}`;
}

export function formatearTelefono(telefono: string | null | undefined): string {
  if (!telefono) return "";
  const colombiano = /^\+57(\d{3})(\d{3})(\d{4})$/.exec(telefono);
  return colombiano ? `+57 ${colombiano[1]} ${colombiano[2]} ${colombiano[3]}` : telefono;
}
