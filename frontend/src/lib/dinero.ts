export function formatearDinero(monto: number | null | undefined, moneda = "COP"): string {
  if (monto === null || monto === undefined) return "—";
  return new Intl.NumberFormat("es-CO", {
    style: "currency",
    currency: moneda,
    maximumFractionDigits: 0,
  }).format(monto);
}

export function formatearPorcentaje(tasa: number | null | undefined): string {
  if (tasa === null || tasa === undefined) return "—";
  return new Intl.NumberFormat("es-CO", { style: "percent", maximumFractionDigits: 2 }).format(tasa);
}

export function formatearFechaIso(texto: string | null | undefined): string {
  if (!texto) return "—";
  const partes = /^(\d{4})-(\d{2})-(\d{2})/.exec(texto);
  return partes ? `${partes[3]}/${partes[2]}/${partes[1]}` : texto;
}

export function mensajeHttp(estado: number, mensaje: string): string {
  switch (estado) {
    case 401:
      return "Tu sesión expiró. Inicia sesión de nuevo.";
    case 403:
      return "Tu rol no tiene permiso para realizar esta acción.";
    case 404:
      return mensaje || "No encontramos el registro solicitado.";
    case 409:
      return mensaje || "La operación entra en conflicto con el estado actual del registro.";
    case 503:
      return "Servicio no disponible, reintente más tarde.";
    default:
      return mensaje;
  }
}
