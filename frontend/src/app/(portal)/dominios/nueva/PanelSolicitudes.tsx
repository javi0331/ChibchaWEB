"use client";

import { Icono } from "@/components/Icono";
import { InsigniaEstado } from "@/components/InsigniaEstado";
import {
  ETIQUETA_TIPO,
  formatearFecha,
  formatearFechaHora,
  type VistaSolicitud,
} from "@/lib/dominios";
import styles from "./nueva.module.css";

interface PropiedadesPanel {
  solicitudes: VistaSolicitud[] | null;
  error: string | null;
  idSeleccionada: number | null;
  alSeleccionar: (id: number) => void;
}

function textoEnvio(s: VistaSolicitud): string {
  if (!s.fechaEnvio) return "Pendiente de envío al registrador";
  return `${formatearFechaHora(s.fechaEnvio)}${s.acuseRecibo ? ` (acuse ${s.acuseRecibo})` : ""}`;
}

function textoRespuesta(s: VistaSolicitud): string {
  if (!s.fechaRespuesta) return "Sin respuesta todavía";
  return `${formatearFechaHora(s.fechaRespuesta)}${s.codigoRespuesta ? ` · código ${s.codigoRespuesta}` : ""}`;
}

export function PanelSolicitudes({ solicitudes, error, idSeleccionada, alSeleccionar }: PropiedadesPanel) {
  const seleccionada = solicitudes?.find((s) => s.id === idSeleccionada) ?? null;

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezadoTarjeta}>
        <h2 className={styles.tituloPanel}>Mis solicitudes</h2>
        <p>Estados: registrada → enviada → en trámite → aprobada o rechazada.</p>
      </header>

      {error && (
        <div className={styles.alertaError} role="alert">
          <Icono nombre="alerta" tamanio={20} />
          <span>{error}</span>
        </div>
      )}

      {!error && solicitudes === null && <p className={styles.vacio}>Cargando solicitudes…</p>}
      {!error && solicitudes?.length === 0 && (
        <p className={styles.vacio}>Todavía no tienes solicitudes de dominio.</p>
      )}

      {solicitudes && solicitudes.length > 0 && (
        <div className={styles.contenedorTabla}>
          <table className={styles.tabla}>
            <thead>
              <tr>
                <th>Número</th>
                <th>Dominio</th>
                <th>Registrador</th>
                <th>Estado</th>
                <th>Fecha</th>
              </tr>
            </thead>
            <tbody>
              {solicitudes.map((s) => (
                <tr
                  key={s.id}
                  className={s.id === idSeleccionada ? styles.filaSeleccionada : undefined}
                  onClick={() => alSeleccionar(s.id)}
                  onKeyDown={(e) => {
                    if (e.key === "Enter" || e.key === " ") {
                      e.preventDefault();
                      alSeleccionar(s.id);
                    }
                  }}
                  tabIndex={0}
                  aria-selected={s.id === idSeleccionada}
                >
                  <td className={styles.numero}>{s.numero}</td>
                  <td>
                    <span className={styles.dominio}>{s.nombreDominio}</span>
                    <span className={styles.secundario}>{ETIQUETA_TIPO[s.tipo]}</span>
                  </td>
                  <td>{s.registrador}</td>
                  <td>
                    <InsigniaEstado estado={s.estado} />
                  </td>
                  <td className={styles.fecha}>{formatearFecha(s.fechaSolicitud)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {seleccionada && (
        <div className={styles.detalle}>
          <h3>Detalle de {seleccionada.numero}</h3>
          <dl>
            <dt>Enviada</dt>
            <dd>{textoEnvio(seleccionada)}</dd>
            <dt>Respuesta</dt>
            <dd>{textoRespuesta(seleccionada)}</dd>
            <dt>Mensaje</dt>
            <dd>{seleccionada.mensajeRespuesta ?? "—"}</dd>
          </dl>
        </div>
      )}

      <div className={styles.nota}>
        <Icono nombre="informacion" tamanio={20} />
        <span>
          La solicitud viaja al registrador en formato XML. Cuando se aprueba, el dominio queda asociado al sitio
          web elegido.
        </span>
      </div>
    </section>
  );
}
