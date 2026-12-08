import { llamarApi } from "./api";
import { consulta } from "./gestion";

export interface Candidato {
  id: number;
  nombre: string;
  documento: string;
  correo: string;
  tipo?: string;
}

interface ClienteResumen {
  id: number;
  nombres: string;
  apellidos: string;
  numeroDocumento: string;
  correo: string;
}

export function criterioDeTexto(texto: string): Record<string, string> {
  const limpio = texto.trim();
  if (limpio.includes("@")) return { correo: limpio };
  if (/^[0-9A-Za-z-]+$/.test(limpio) && /[0-9]/.test(limpio)) return { documento: limpio };
  return { nombre: limpio };
}

export async function buscarClientes(texto: string, extra: Record<string, string> = {}): Promise<Candidato[]> {
  const lista = await llamarApi<ClienteResumen[]>(`/consultas/clientes${consulta({ ...criterioDeTexto(texto), ...extra })}`);
  return lista.map((c) => ({
    id: c.id,
    nombre: `${c.nombres} ${c.apellidos}`,
    documento: c.numeroDocumento,
    correo: c.correo,
  }));
}

export function buscarPagadores(texto: string): Promise<Candidato[]> {
  return llamarApi<Candidato[]>(`/cobros/pagadores${consulta({ texto })}`);
}

interface DistribuidorResumen {
  id: number;
  nit: string;
  razonSocial: string;
  correo: string;
}

export async function buscarDistribuidores(texto: string): Promise<Candidato[]> {
  const limpio = texto.trim();
  const esNit = /^[0-9-]+$/.test(limpio);
  const lista = await llamarApi<DistribuidorResumen[]>(
    `/consultas/distribuidores${consulta(esNit ? { nit: limpio } : { razonSocial: limpio })}`,
  );
  return lista.map((d) => ({ id: d.id, nombre: d.razonSocial, documento: d.nit, correo: d.correo, tipo: "DISTRIBUIDOR" }));
}
