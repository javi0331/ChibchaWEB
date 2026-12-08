"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { BuscadorPersona } from "@/components/BuscadorPersona";
import { Icono } from "@/components/Icono";
import { InsigniaEstado } from "@/components/InsigniaEstado";
import { ErrorApi, llamarApi } from "@/lib/api";
import { buscarClientes, type Candidato } from "@/lib/busqueda";
import { TAMANIO_PAGINA, consulta } from "@/lib/gestion";
import { tieneAlgunRol } from "@/lib/sesion";
import {
  ESTADOS,
  ETIQUETA_CONTACTO,
  ETIQUETA_ESTADO,
  ETIQUETA_TIPO,
  formatearFecha,
  formatearFechaHora,
  formatearTelefono,
  type VistaRegistrador,
  type VistaSolicitud,
} from "@/lib/dominios";
import styles from "./bandeja.module.css";

interface Filtros {
  estado: string;
  idRegistrador: string;
  idCliente: string;
  desde: string;
  hasta: string;
}

const SIN_FILTROS: Filtros = { estado: "", idRegistrador: "", idCliente: "", desde: "", hasta: "" };

interface ResultadoEnvio {
  tipo: "exito" | "error";
  texto: string;
}

export default function PaginaBandejaSolicitudes() {
  const sesion = useSesion();
  const esPersonal = tieneAlgunRol(sesion, "EMPLEADO", "ADMINISTRADOR", "RESPONSABLE_FINANCIERO");
  const [solicitudes, setSolicitudes] = useState<VistaSolicitud[] | null>(null);
  const [registradores, setRegistradores] = useState<VistaRegistrador[]>([]);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [filtros, setFiltros] = useState<Filtros>(SIN_FILTROS);
  const [aplicados, setAplicados] = useState<Filtros>(SIN_FILTROS);
  const [clienteFiltro, setClienteFiltro] = useState<Candidato | null>(null);
  const [pagina, setPagina] = useState(1);
  const [idSeleccionada, setIdSeleccionada] = useState<number | null>(null);
  const [idEnviando, setIdEnviando] = useState<number | null>(null);
  const [resultado, setResultado] = useState<ResultadoEnvio | null>(null);

  const cargar = useCallback(() => {
    llamarApi<VistaSolicitud[]>(`/solicitudes-dominio${consulta({ ...aplicados, pagina, tamanio: TAMANIO_PAGINA })}`)
      .then((lista) => {
        setSolicitudes(lista);
        setErrorCarga(null);
      })
      .catch((e) => {
        setSolicitudes([]);
        setErrorCarga(e instanceof ErrorApi ? e.message : "No pudimos cargar las solicitudes.");
      });
  }, [aplicados, pagina]);

  useEffect(() => {
    if (esPersonal) cargar();
  }, [esPersonal, cargar]);

  useEffect(() => {
    if (!esPersonal) return;
    llamarApi<VistaRegistrador[]>("/registradores").then(setRegistradores).catch(() => setRegistradores([]));
  }, [esPersonal]);

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setPagina(1);
    setAplicados(filtros);
  }

  function limpiarFiltros() {
    setFiltros(SIN_FILTROS);
    setClienteFiltro(null);
    setAplicados(SIN_FILTROS);
    setPagina(1);
  }

  const visibles = solicitudes ?? [];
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
        texto: `${enviada.numero} (${enviada.nombreDominio}) fue enviada al registrador. Acuse de recibo: ${enviada.acuseRecibo}. Nuevo estado: ${ETIQUETA_ESTADO[enviada.estado]}.`,
      });
    } catch (e) {
      const mensaje = e instanceof ErrorApi ? e.message : "No pudimos enviar la solicitud.";
      setResultado({ tipo: "error", texto: `${solicitud.numero} no se envió. ${mensaje}` });
      cargar();
    } finally {
      setIdEnviando(null);
    }
  }

  if (!esPersonal) {
    return <EnConstruccion titulo="Bandeja de solicitudes de dominio" detalle="" rolRequerido="EMPLEADO" />;
  }

  return (
    <div className={styles.distribucion}>
      <section className={styles.tarjeta}>
        <header className={styles.encabezado}>
          <h1>Solicitudes de dominio</h1>
          <p>Revisa las solicitudes de los clientes y envía las registradas al registrador.</p>
        </header>

        <form className={styles.filtros} onSubmit={buscar}>
          <label className={styles.campoFiltro}>
            <span>Estado</span>
            <select value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })}>
              <option value="">Todos</option>
              {ESTADOS.map((estado) => (
                <option key={estado} value={estado}>
                  {ETIQUETA_ESTADO[estado]}
                </option>
              ))}
            </select>
          </label>
          <label className={styles.campoFiltro}>
            <span>Registrador</span>
            <select
              value={filtros.idRegistrador}
              onChange={(e) => setFiltros({ ...filtros, idRegistrador: e.target.value })}
            >
              <option value="">Todos</option>
              {registradores.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.nombre}
                </option>
              ))}
            </select>
          </label>
          <div className={styles.campoFiltro}>
            <BuscadorPersona
              etiqueta="Cliente"
              buscar={(texto) => buscarClientes(texto)}
              elegido={clienteFiltro}
              alElegir={(c) => {
                setClienteFiltro(c);
                setFiltros({ ...filtros, idCliente: c ? String(c.id) : "" });
              }}
            />
          </div>
          <label className={styles.campoFiltro}>
            <span>Desde</span>
            <input type="date" value={filtros.desde} onChange={(e) => setFiltros({ ...filtros, desde: e.target.value })} />
          </label>
          <label className={styles.campoFiltro}>
            <span>Hasta</span>
            <input type="date" value={filtros.hasta} onChange={(e) => setFiltros({ ...filtros, hasta: e.target.value })} />
          </label>
          <button type="submit" className={styles.botonEnviar}>
            <Icono nombre="buscar" tamanio={16} />
            Buscar
          </button>
          <button type="button" className={styles.botonLimpiar} onClick={limpiarFiltros}>
            Limpiar
          </button>
        </form>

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
        {solicitudes && visibles.length === 0 && <p className={styles.vacio}>No hay solicitudes con esos criterios.</p>}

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

        <div className={styles.paginacion}>
          <button type="button" className={styles.botonLimpiar} disabled={pagina === 1} onClick={() => setPagina((p) => p - 1)}>
            Anterior
          </button>
          <span>Página {pagina}</span>
          <button
            type="button"
            className={styles.botonLimpiar}
            disabled={!solicitudes || solicitudes.length < TAMANIO_PAGINA}
            onClick={() => setPagina((p) => p + 1)}
          >
            Siguiente
          </button>
        </div>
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
