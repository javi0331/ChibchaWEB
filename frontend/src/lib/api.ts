import { borrarSesion, leerSesion } from "./sesion";

export class ErrorApi extends Error {
  constructor(
    public readonly estado: number,
    mensaje: string,
  ) {
    super(mensaje);
  }
}

const MENSAJE_SIN_CONEXION =
  "No pudimos comunicarnos con el servidor de ChibchaWEB. Verifica que el backend esté encendido e inténtalo de nuevo.";

export async function llamarApi<T>(ruta: string, opciones: RequestInit = {}): Promise<T> {
  const sesion = leerSesion();
  const encabezados = new Headers(opciones.headers);
  if (opciones.body && !(opciones.body instanceof FormData) && !encabezados.has("Content-Type")) {
    encabezados.set("Content-Type", "application/json");
  }
  if (sesion) {
    encabezados.set("Authorization", `Bearer ${sesion.token}`);
  }

  let respuesta: Response;
  try {
    respuesta = await fetch(`/api${ruta}`, { ...opciones, headers: encabezados, cache: "no-store" });
  } catch {
    throw new ErrorApi(0, MENSAJE_SIN_CONEXION);
  }

  if (respuesta.status === 204) {
    return undefined as T;
  }

  const cuerpo = await respuesta.json().catch(() => null);
  if (!respuesta.ok) {
    const mensaje =
      cuerpo?.mensaje ?? (respuesta.status >= 500 ? MENSAJE_SIN_CONEXION : `Error ${respuesta.status}`);
    if (respuesta.status === 401 && sesion && ruta !== "/auth/login") {
      borrarSesion();
      window.location.replace("/login?motivo=sesion");
    }
    throw new ErrorApi(respuesta.status, mensaje);
  }
  return cuerpo as T;
}
