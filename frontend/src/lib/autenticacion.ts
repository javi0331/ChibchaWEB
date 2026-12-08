import { llamarApi } from "./api";

export interface RespuestaRecuperacion {
  mensaje: string;
  enlace?: string;
}

export type Franquicia = "VISA" | "MASTERCARD" | "DINERS";

export interface SolicitudRegistroCliente {
  tipoDocumento: string;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  direccion: {
    lineaDireccion: string;
    ciudad: string;
    region: string;
    codigoPostal: string;
    codigoPais: string;
  };
  tarjeta: {
    franquicia: Franquicia;
    numero: string;
    nombreTitular: string;
    mesVencimiento: number;
    anioVencimiento: number;
  };
  autorizacion: { versionPolitica: string; aceptada: boolean };
  contrasenia: string;
}

export const VERSION_POLITICA = "2026.1";

export function solicitarRecuperacion(nombreUsuario: string): Promise<RespuestaRecuperacion> {
  return llamarApi<RespuestaRecuperacion>("/auth/recuperacion", {
    method: "POST",
    body: JSON.stringify({ nombreUsuario }),
  });
}

export function restablecerContrasenia(token: string, nuevaContrasenia: string): Promise<void> {
  return llamarApi<void>("/auth/restablecer", {
    method: "POST",
    body: JSON.stringify({ token, nuevaContrasenia }),
  });
}

export interface ResultadoRegistroCliente {
  pendiente: boolean;
}

export async function registrarCliente(solicitud: SolicitudRegistroCliente): Promise<ResultadoRegistroCliente> {
  const cuerpo = await llamarApi<{ estado?: string } | null>("/clientes/registro", {
    method: "POST",
    body: JSON.stringify(solicitud),
  });
  return { pendiente: cuerpo?.estado === "PENDIENTE_SINCRONIZACION" };
}

export interface ReglasContrasenia {
  longitud: boolean;
  composicion: boolean;
}

export function evaluarContrasenia(valor: string): ReglasContrasenia {
  return {
    longitud: valor.length >= 10 && valor.length <= 128,
    composicion: /[A-Z]/.test(valor) && /[a-z]/.test(valor) && /\d/.test(valor),
  };
}

export function normalizarNumeroTarjeta(valor: string): string {
  return valor.replace(/[\s-]/g, "");
}

export function detectarFranquicia(numero: string): Franquicia | null {
  if (/^4/.test(numero)) return "VISA";
  if (/^5[1-5]/.test(numero)) return "MASTERCARD";
  if (/^\d{4}/.test(numero)) {
    const prefijo = Number(numero.slice(0, 4));
    if (prefijo >= 2221 && prefijo <= 2720) return "MASTERCARD";
  }
  if (/^(36|38|30[0-5])/.test(numero)) return "DINERS";
  return null;
}

export function pasaLuhn(numero: string): boolean {
  if (!/^\d+$/.test(numero)) return false;
  let suma = 0;
  let doble = false;
  for (let i = numero.length - 1; i >= 0; i--) {
    let digito = Number(numero[i]);
    if (doble) {
      digito *= 2;
      if (digito > 9) digito -= 9;
    }
    suma += digito;
    doble = !doble;
  }
  return suma % 10 === 0;
}
