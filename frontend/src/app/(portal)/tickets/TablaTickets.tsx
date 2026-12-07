"use client";

import { useRouter } from "next/navigation";
import { InsigniaTono } from "@/components/InsigniaTono";
import { formatearFechaHora } from "@/lib/dominios";
import {
  ETIQUETA_ESTADO_TICKET,
  ETIQUETA_PRIORIDAD,
  TONO_ESTADO_TICKET,
  TONO_PRIORIDAD,
  type VistaTicketResumen,
} from "@/lib/tickets";
import styles from "../gestion.module.css";

interface PropiedadesTabla {
  tickets: VistaTicketResumen[];
  mostrarCliente: boolean;
}

export function TablaTickets({ tickets, mostrarCliente }: PropiedadesTabla) {
  const router = useRouter();

  return (
    <div className={styles.contenedorTabla}>
      <table className={styles.tabla}>
        <thead>
          <tr>
            <th>Consecutivo</th>
            <th>Problema</th>
            {mostrarCliente && <th>Cliente</th>}
            <th>Estado</th>
            <th>Prioridad</th>
            <th>Nivel</th>
            <th>Agente</th>
            <th>Apertura</th>
          </tr>
        </thead>
        <tbody>
          {tickets.map((t) => (
            <tr key={t.id} onClick={() => router.push(`/tickets/${t.id}`)}>
              <td className={styles.sinCorte}>{t.consecutivo}</td>
              <td>
                {t.categoria}
                <span className={styles.secundario}>{t.sitioWeb}</span>
              </td>
              {mostrarCliente && <td>{t.reportadoPor}</td>}
              <td>
                <InsigniaTono tono={TONO_ESTADO_TICKET[t.estado]} texto={ETIQUETA_ESTADO_TICKET[t.estado]} />
              </td>
              <td>
                <InsigniaTono tono={TONO_PRIORIDAD[t.prioridad]} texto={ETIQUETA_PRIORIDAD[t.prioridad]} />
              </td>
              <td>{t.nivel ?? "—"}</td>
              <td>{t.agenteAsignado ?? "En cola"}</td>
              <td className={styles.sinCorte}>{formatearFechaHora(t.fechaApertura)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
