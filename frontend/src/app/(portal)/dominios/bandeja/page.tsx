"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { Icono } from "@/components/Icono";
import { InsigniaEstado } from "@/components/InsigniaEstado";
import { ErrorApi, llamarApi } from "@/lib/api";
import {
  ESTADOS,
  ETIQUETA_CONTACTO,
  ETIQUETA_ESTADO,
  ETIQUETA_TIPO,
  formatearFecha,
  formatearFechaHora,
  formatearTelefono,
  type EstadoSolicitud,
  type VistaSolicitud,
} from "@/lib/dominios";
import styles from "./bandeja.module.css";

type Filtro = EstadoSolicitud | "TODAS";

interface ResultadoEnvio {
  tipo: "exito" | "error";
  texto: string;
}

export default function PaginaBandejaSolicitudes() {
  const sesion = useSesion();
  const esAdministrador = sesion.roles.includes("ADMINISTRADOR");
  const [solicitudes, setSolicitudes] = useState<VistaSolicitud[] | null>(null);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [filtro, setFiltro] = useState<Filtro>("TODAS");
  const [idSeleccionada, setIdSeleccionada] = useState<number | null>(null);
  const [idEnviando, setIdEnviando] = useState<number | null>(null);
  const [resultado, setResultado] = useState<ResultadoEnvio | null>(null);

  const cargar = useCallback(() => {
    llamarApi<VistaSolicitud[]>("/solicitudes-dominio")
      .then((lista) => {
        setSolicitudes(lista);
        setErrorCarga(null);
      })
      .catch((e) => setErrorCarga(e instanceof ErrorApi ? e.message : "No pudimos cargar las solicitudes."));
  }, []);

  useEffect(() => {
    if (esAdministrador) cargar();
  }, [esAdministrador, cargar]);

  const conteos = useMemo(() => {
    const porEstado = Object.fromEntries(ESTADOS.map((e) => [e, 0])) as Record<EstadoSolicitud, number>;
    solicitudes?.forEach((s) => porEstado[s.estado]++);
    return porEstado;
  }, [solicitudes]);

  const visibles = useMemo(
    () => (solicitudes ?? []).filter((s) => filtro === "TODAS" || s.estado === filtro),
    [solicitudes, filtro],
  );
  const seleccionada =
    visibles.find((s) => s.id === idSeleccionada) ?? visibles.find((s) => s.estado === "REGISTRADA") ?? visibles[0] ?? null;

  async function enviar(solicitud: VistaSolicitud) {
    setIdEnviando(solicitud.id);
    setResultado(null);
    setIdSeleccionada(solicitud.id);
    try {
      const enviada = await llamarApi<VistaSolicitud>(`/solicitudes-dominio/${solicitud.id}/envio`, { method: "POST" });
      setSolicitudes((actuales) => actuales?.map((s) => (s.id === enviada.id ? enviada : s)) ?? null);
      setResultado({
        tipo: "exito",
        texto: `${enviada.numero} (${enviada.nombreDominio}) pasó por el bus de servicios. Acuse de recibo: ${enviada.acuseRecibo}. Nuevo estado: ${ETIQUETA_ESTADO[enviada.estado]}.`,
      });
    } catch (e) {
      const mensaje = e instanceof ErrorApi ? e.message : "No pudimos enviar la solicitud.";
      setResultado({ tipo: "error", texto: `${solicitud.numero} no se envió. ${mensaje}` });
      cargar();
    } finally {
      setIdEnviando(null);
    }
  }

  if (!esAdministrador) {
    return <EnConstruccion titulo="Bandeja de solicitudes de dominio" detalle="" rolRequerido="ADMINISTRADOR" />;
  }

  const filtros: Filtro[] = ["TODAS", ...ESTADOS];

  return (
    <div className={styles.distribucion}>
      <section className={styles.tarjeta}>
        <header className={styles.encabezado}>
          <h1>Solicitudes de dominio</h1>
          <p>Revisa las solicitudes de los clientes y envía las registradas al registrador a través del bus de servicios.</p>
        </header>

        <div className={styles.chips} role="tablist" aria-label="Filtrar por estado">
          {filtros.map((opcion) => {
            const cantidad = opcion === "TODAS" ? solicitudes?.length ?? 0 : conteos[opcion];
            const etiqueta = opcion === "TODAS" ? "Todas" : ETIQUETA_ESTADO[opcion];
            return (
              <button
                key={opcion}
                type="button"
                role="tab"
                aria-selected={filtro === opcion}
                className={`${styles.chip} ${filtro === opcion ? styles.chipActivo : ""}`}
                onClick={() => setFiltro(opcion)}
              >
                {etiqueta} ({cantidad})
              </button>
            );
          })}
        </div>

        {resultado && (
          <div className={resultado.tipo === "exito" ? styles.alertaExito : styles.alertaError} role="status">
            <Icono nombre={resultado.tipo === "exito" ? "enviar" : "alerta"} tamanio={20} />
            <span>{resultado.texto}</span>
          </div>
        )}

        {errorCarga && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{errorCarga}</span>
          </div>
        )}

        {!errorCarga && solicitudes === null && <p className={styles.vacio}>Cargando solicitudes…</p>}
        {solicitudes && visibles.length === 0 && <p className={styles.vacio}>No hay solicitudes en este estado.</p>}

        {visibles.length > 0 && (
          <div className={styles.contenedorTabla}>
            <table className={styles.tabla}>
              <thead>
                <tr>
                  <th>Número</th>
                  <th>Dominio</th>
                  <th>Solicitante</th>
                  <th>Registrador</th>
                  <th>Estado</th>
                  <th>Fecha</th>
                  <th>Acción</th>
                </tr>
              </thead>
              <tbody>
                {visibles.map((s) => (
                  <tr
                    key={s.id}
                    className={s.id === seleccionada?.id ? styles.filaSeleccionada : undefined}
                    onClick={() => setIdSeleccionada(s.id)}
                  >
                    <td className={styles.sinCorte}>{s.numero}</td>
                    <td>
                      <span className={styles.principal}>{s.nombreDominio}</span>
                      <span className={styles.secundario}>{ETIQUETA_TIPO[s.tipo]}</span>
                    </td>
                    <td>
                      <span className={styles.principal}>{s.solicitante}</span>
                      <span className={styles.secundario}>{s.sitioWeb}</span>
                    </td>
                    <td>{s.registrador}</td>
                    <td>
                      <InsigniaEstado estado={s.estado} />
                    </td>
                    <td className={styles.sinCorte}>{formatearFecha(s.fechaSolicitud)}</td>
                    <td className={styles.sinCorte}>
                      {s.estado === "REGISTRADA" ? (
                        <button
                          type="button"
                          className={styles.botonEnviar}
                          onClick={(e) => {
                            e.stopPropagation();
                            void enviar(s);
                          }}
                          disabled={idEnviando !== null}
                        >
                          <Icono nombre="enviar" tamanio={16} />
                          {idEnviando === s.id ? "Enviando…" : "Enviar al registrador"}
                        </button>
                      ) : (
                        <span className={styles.secundario}>{s.acuseRecibo ? `Acuse ${s.acuseRecibo}` : "—"}</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <aside className={styles.tarjeta}>
        {seleccionada ? (
          <>
            <header className={styles.encabezado}>
              <h2>{seleccionada.numero}</h2>
              <p>
                {seleccionada.nombreDominio} · {ETIQUETA_TIPO[seleccionada.tipo]}
              </p>
            </header>
            <InsigniaEstado estado={seleccionada.estado} />
            <dl className={styles.datos}>
              <dt>Solicitante</dt>
              <dd>{seleccionada.solicitante}</dd>
              <dt>Sitio web</dt>
              <dd>{seleccionada.sitioWeb}</dd>
              <dt>Registrador</dt>
              <dd>{seleccionada.registrador}</dd>
              <dt>Periodo</dt>
              <dd>{seleccionada.periodoAnios === 1 ? "1 año" : `${seleccionada.periodoAnios} años`}</dd>
              <dt>Solicitada</dt>
              <dd>{formatearFechaHora(seleccionada.fechaSolicitud)}</dd>
              <dt>Enviada</dt>
              <dd>
                {seleccionada.fechaEnvio
                  ? `${formatearFechaHora(seleccionada.fechaEnvio)} (acuse ${seleccionada.acuseRecibo})`
                  : "Pendiente de envío"}
              </dd>
              <dt>Respuesta</dt>
              <dd>
                {seleccionada.fechaRespuesta
                  ? `${formatearFechaHora(seleccionada.fechaRespuesta)}${seleccionada.codigoRespuesta ? ` · código ${seleccionada.codigoRespuesta}` : ""}`
                  : "Sin respuesta todavía"}
              </dd>
              <dt>Mensaje</dt>
              <dd>{seleccionada.mensajeRespuesta ?? "—"}</dd>
            </dl>
            <h3 className={styles.subtitulo}>Contactos</h3>
            <ul className={styles.contactos}>
              {seleccionada.contactos.map((c) => (
                <li key={c.tipo}>
                  <strong>{ETIQUETA_CONTACTO[c.tipo]}</strong>
                  <span>
                    {c.nombre}
                    {c.organizacion ? ` · ${c.organizacion}` : ""}
                  </span>
                  <span className={styles.secundario}>
                    {c.correo} · {formatearTelefono(c.telefono)}
                  </span>
                </li>
              ))}
            </ul>
          </>
        ) : (
          <p className={styles.vacio}>Selecciona una solicitud para ver su detalle.</p>
        )}
      </aside>
    </div>
  );
}
