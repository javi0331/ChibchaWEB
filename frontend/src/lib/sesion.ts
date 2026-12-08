import { useSyncExternalStore } from "react";

export type Rol =
  | "CONTRATANTE"
  | "CLIENTE"
  | "DISTRIBUIDOR"
  | "EMPLEADO"
  | "AGENTE_SOPORTE"
  | "RESPONSABLE_FINANCIERO"
  | "ADMINISTRADOR";

export interface DatosSesion {
  token: string;
  nombre: string;
  nombreCompleto: string;
  correo: string;
  telefono?: string;
  rol: Rol;
  roles: Rol[];
  vencimiento?: string;
}

const CLAVE = "chibchaweb.sesion";
const suscriptores = new Set<() => void>();
let textoEnCache: string | null = null;
let sesionEnCache: DatosSesion | null = null;

function notificar(): void {
  suscriptores.forEach((avisar) => avisar());
}

export function leerSesion(): DatosSesion | null {
  let texto: string | null = null;
  try {
    texto = window.sessionStorage.getItem(CLAVE);
  } catch {
    texto = null;
  }
  if (texto !== textoEnCache) {
    textoEnCache = texto;
    try {
      sesionEnCache = texto ? (JSON.parse(texto) as DatosSesion) : null;
    } catch {
      sesionEnCache = null;
    }
  }
  return sesionEnCache;
}

export function guardarSesion(sesion: DatosSesion): void {
  window.sessionStorage.setItem(CLAVE, JSON.stringify(sesion));
  notificar();
}

export function limpiarRastroLocal(): void {
  try {
    window.sessionStorage.clear();
  } catch {}
  try {
    window.localStorage.clear();
  } catch {}
  if (typeof window.caches !== "undefined") {
    window.caches
      .keys()
      .then((nombres) => Promise.all(nombres.map((nombre) => window.caches.delete(nombre))))
      .catch(() => {});
  }
  textoEnCache = null;
  sesionEnCache = null;
}

export function borrarSesion(): void {
  limpiarRastroLocal();
  notificar();
}

function suscribir(avisar: () => void): () => void {
  suscriptores.add(avisar);
  window.addEventListener("storage", avisar);
  return () => {
    suscriptores.delete(avisar);
    window.removeEventListener("storage", avisar);
  };
}

export function useSesionGuardada(): DatosSesion | null | undefined {
  return useSyncExternalStore<DatosSesion | null | undefined>(suscribir, leerSesion, () => undefined);
}

const ETIQUETAS_ROL: Record<Rol, string> = {
  CONTRATANTE: "Contratante",
  CLIENTE: "Cliente",
  DISTRIBUIDOR: "Distribuidor",
  EMPLEADO: "Empleado",
  AGENTE_SOPORTE: "Agente de soporte",
  RESPONSABLE_FINANCIERO: "Responsable financiero",
  ADMINISTRADOR: "Administrador",
};

export function etiquetaRol(rol: Rol): string {
  return ETIQUETAS_ROL[rol] ?? rol;
}

export function iniciales(nombre: string): string {
  return nombre
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((palabra) => palabra[0]!.toUpperCase())
    .join("");
}

export function tieneAlgunRol(sesion: Pick<DatosSesion, "rol" | "roles">, ...requeridos: Rol[]): boolean {
  return requeridos.some((rol) => sesion.rol === rol || sesion.roles.includes(rol));
}
