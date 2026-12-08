"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { BuscadorPersona } from "@/components/BuscadorPersona";
import { Icono } from "@/components/Icono";
import { InsigniaTono } from "@/components/InsigniaTono";
import {
  ETIQUETA_ORDEN,
  ETIQUETA_PAGO,
  ETIQUETA_RESULTADO,
  TONO_ESTADO,
  cobrarOrden,
  cobrarPendientes,
  generarCiclo,
  listarHistorico,
  listarOrdenes,
  listarPagos,
  textoError,
  verificarPago,
  type VistaOrdenCobro,
  type VistaPago,
  type VistaResultadoCobro,
} from "@/lib/cobros";
import { buscarPagadores, type Candidato } from "@/lib/busqueda";
import { formatearDinero, formatearFechaIso } from "@/lib/dinero";
import { formatearFechaHora } from "@/lib/dominios";
import { tieneAlgunRol } from "@/lib/sesion";
import styles from "./cobros.module.css";

interface Aviso {
  tipo: "exito" | "error";
  texto: string;
}

export default function PaginaCobros() {
  const sesion = useSesion();
  const puedeCobrar = tieneAlgunRol(sesion, "RESPONSABLE_FINANCIERO");
  const puedeConsultar = puedeCobrar || tieneAlgunRol(sesion, "CONTRATANTE", "CLIENTE");
  const [desde, setDesde] = useState("");
  const [hasta, setHasta] = useState("");
  const [estado, setEstado] = useState("");
  const [periodo, setPeriodo] = useState({ desde: "", hasta: "", estado: "" });
  const [resultados, setResultados] = useState<VistaResultadoCobro[] | null>(null);
  const [pagosGlobales, setPagosGlobales] = useState<VistaResultadoCobro[] | null>(null);
  const [pagador, setPagador] = useState<Candidato | null>(null);
  const [pagadorAplicado, setPagadorAplicado] = useState("");
  const [ordenes, setOrdenes] = useState<VistaOrdenCobro[] | null>(null);
  const [pagos, setPagos] = useState<VistaPago[] | null>(null);
  const [errorOrdenes, setErrorOrdenes] = useState<string | null>(null);
  const [errorPagos, setErrorPagos] = useState<string | null>(null);
  const [aviso, setAviso] = useState<Aviso | null>(null);
  const [ocupado, setOcupado] = useState<string | null>(null);
  const [ultimoPago, setUltimoPago] = useState<VistaPago | null>(null);

  const cargarOrdenes = useCallback(() => {
    listarOrdenes(periodo.desde, periodo.hasta)
      .then((lista) => {
        setOrdenes(lista);
        setErrorOrdenes(null);
      })
      .catch((e) => {
        setOrdenes([]);
        setErrorOrdenes(textoError(e, "No pudimos cargar las órdenes de cobro."));
      });
  }, [periodo]);

  const cargarPagos = useCallback(() => {
    if (puedeCobrar) {
      listarPagos(periodo.estado, periodo.desde, periodo.hasta)
        .then((lista) => {
          setPagosGlobales(lista);
          setErrorPagos(null);
        })
        .catch((e) => {
          setPagosGlobales([]);
          setErrorPagos(textoError(e, "No pudimos cargar el listado de pagos."));
        });
      return;
    }
    listarHistorico(periodo.desde, periodo.hasta, undefined)
      .then((lista) => {
        setPagos(lista);
        setErrorPagos(null);
      })
      .catch((e) => {
        setPagos([]);
        setErrorPagos(textoError(e, "No pudimos cargar el historial de pagos."));
      });
  }, [periodo, puedeCobrar]);

  useEffect(() => {
    if (puedeConsultar) cargarOrdenes();
  }, [puedeConsultar, cargarOrdenes]);

  useEffect(() => {
    if (puedeConsultar) cargarPagos();
  }, [puedeConsultar, cargarPagos]);

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if ((desde && !hasta) || (!desde && hasta)) {
      setAviso({ tipo: "error", texto: "Indica las dos fechas del periodo, desde y hasta." });
      return;
    }
    setAviso(null);
    setPeriodo({ desde, hasta, estado });
    setPagadorAplicado(pagador ? String(pagador.id) : "");
  }

  function limpiar() {
    setDesde("");
    setHasta("");
    setPagador(null);
    setEstado("");
    setPeriodo({ desde: "", hasta: "", estado: "" });
    setPagadorAplicado("");
    setAviso(null);
  }

  async function ejecutar(clave: string, accion: () => Promise<void>, respaldo: string) {
    setOcupado(clave);
    setAviso(null);
    try {
      await accion();
    } catch (e) {
      setAviso({ tipo: "error", texto: textoError(e, respaldo) });
    } finally {
      setOcupado(null);
    }
  }

  function generar() {
    return ejecutar(
      "ciclo",
      async () => {
        const r = await generarCiclo();
        setAviso({ tipo: "exito", texto: `Ciclo del ${formatearFechaIso(r.fecha)}: se generaron ${r.ordenesGeneradas} órdenes de cobro.` });
        cargarOrdenes();
      },
      "No pudimos generar las órdenes del ciclo.",
    );
  }

  function cobrarTodas() {
    return ejecutar(
      "pendientes",
      async () => {
        const r = await cobrarPendientes();
        setResultados(r.resultados);
        const rechazadas = r.resultados.filter((x) => x.estado !== "APROBADO").length;
        setAviso({
          tipo: rechazadas > 0 ? "error" : "exito",
          texto: `Cobro del ${formatearFechaIso(r.fecha)}: ${r.ordenesPagadas} órdenes pagadas de ${r.resultados.length} procesadas${rechazadas > 0 ? ` (${rechazadas} sin aprobar, ver el detalle)` : ""}.`,
        });
        cargarOrdenes();
        cargarPagos();
      },
      "No pudimos cobrar las órdenes pendientes.",
    );
  }

  function cobrar(orden: VistaOrdenCobro) {
    return ejecutar(
      `orden-${orden.id}`,
      async () => {
        const pago = await cobrarOrden(orden.id);
        setUltimoPago(pago);
        setAviso({
          tipo: pago.estado === "RECHAZADO" ? "error" : "exito",
          texto:
            pago.estado === "APROBADO"
              ? `${orden.numero}: cobro aprobado. Comprobante ${pago.numeroComprobante ?? "—"}.`
              : pago.estado === "RECHAZADO"
                ? `${orden.numero}: cobro rechazado${pago.codigoRespuesta ? ` (código ${pago.codigoRespuesta})` : ""}.`
                : `${orden.numero}: el pago quedó en verificación.`,
        });
        cargarOrdenes();
        cargarPagos();
      },
      `No pudimos cobrar la orden ${orden.numero}.`,
    );
  }

  function verificar(referencia: string) {
    return ejecutar(
      `pago-${referencia}`,
      async () => {
        const actualizado = await verificarPago(referencia);
        cargarPagos();
        setAviso({ tipo: "exito", texto: `Pago ${actualizado.referencia}: ${ETIQUETA_PAGO[actualizado.estado]}.` });
      },
      "No pudimos actualizar el estado del pago.",
    );
  }

  if (!puedeConsultar) {
    return <AccesoDenegado titulo="Cobros" detalle="Error 403: tu rol no tiene permiso para consultar cobros." />;
  }

  const listaOrdenes = ordenes ?? [];
  const listaPagos = pagos ?? [];
  const listaGlobal = (pagosGlobales ?? []).filter((p) => !pagadorAplicado || String(p.idPagador) === pagadorAplicado);

  return (
    <div className={styles.distribucion}>
      <section className={styles.tarjeta}>
        <header className={styles.encabezado}>
          <h1>{puedeCobrar ? "Cobros" : "Mis pagos"}</h1>
          <p>
            {puedeCobrar
              ? "Genera las órdenes del ciclo, cóbralas a la tarjeta del pagador y consulta los pagos."
              : "Consulta tus órdenes de cobro y tu historial de pagos."}
          </p>
        </header>

        {puedeCobrar && (
          <div className={styles.acciones}>
            <button type="button" className={styles.botonEnviar} onClick={() => void generar()} disabled={ocupado !== null}>
              <Icono nombre="capas" tamanio={16} />
              {ocupado === "ciclo" ? "Generando…" : "Generar órdenes del ciclo"}
            </button>
            <button type="button" className={styles.botonEnviar} onClick={() => void cobrarTodas()} disabled={ocupado !== null}>
              <Icono nombre="tarjeta" tamanio={16} />
              {ocupado === "pendientes" ? "Cobrando…" : "Cobrar pendientes"}
            </button>
          </div>
        )}

        <form className={styles.filtros} onSubmit={buscar}>
          <label className={styles.campoFiltro}>
            <span>Desde</span>
            <input type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
          </label>
          <label className={styles.campoFiltro}>
            <span>Hasta</span>
            <input type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
          </label>
          {puedeCobrar && (
            <label className={styles.campoFiltro}>
              <span>Estado del pago</span>
              <select value={estado} onChange={(e) => setEstado(e.target.value)}>
                <option value="">Todos</option>
                <option value="APROBADO">Aprobado</option>
                <option value="RECHAZADO">Rechazado</option>
                <option value="EN_VERIFICACION">En verificación</option>
              </select>
            </label>
          )}
          {puedeCobrar && (
            <div className={styles.campoFiltro}>
              <BuscadorPersona
                etiqueta="Pagador"
                buscar={buscarPagadores}
                elegido={pagador}
                alElegir={setPagador}
                ayuda="Busca por nombre, documento o correo del cliente o distribuidor."
              />
            </div>
          )}
          <button type="submit" className={styles.botonEnviar}>
            <Icono nombre="buscar" tamanio={16} />
            Buscar
          </button>
          <button type="button" className={styles.botonLimpiar} onClick={limpiar}>
            Limpiar
          </button>
        </form>

        {aviso && (
          <div className={aviso.tipo === "exito" ? styles.alertaExito : styles.alertaError} role="status">
            <Icono nombre={aviso.tipo === "exito" ? "informacion" : "alerta"} tamanio={20} />
            <span>{aviso.texto}</span>
          </div>
        )}

        {puedeCobrar && resultados && (
          <>
            <h2 className={styles.subtitulo}>Resultado del último cobro de pendientes</h2>
            {resultados.length === 0 ? (
              <p className={styles.vacio}>No había órdenes pendientes por cobrar.</p>
            ) : (
              <div className={styles.contenedorTabla}>
                <table className={styles.tabla}>
                  <thead>
                    <tr>
                      <th>Orden</th>
                      <th>Pagador</th>
                      <th>Monto</th>
                      <th>Estado</th>
                      <th>Comprobante</th>
                      <th>Motivo</th>
                    </tr>
                  </thead>
                  <tbody>
                    {resultados.map((r) => (
                      <tr key={r.idOrden} className={styles.sinClic}>
                        <td className={styles.sinCorte}>{r.numeroOrden}</td>
                        <td>{r.pagador}</td>
                        <td className={styles.derecha}>{formatearDinero(r.monto, r.moneda)}</td>
                        <td>
                          <InsigniaTono tono={TONO_ESTADO[r.estado] ?? "neutro"} texto={ETIQUETA_RESULTADO[r.estado]} />
                        </td>
                        <td className={styles.sinCorte}>{r.numeroComprobante ?? "—"}</td>
                        <td>{r.motivo ?? "—"}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}

        <h2 className={styles.subtitulo}>Órdenes de cobro</h2>
        {errorOrdenes && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{errorOrdenes}</span>
          </div>
        )}
        {!errorOrdenes && ordenes === null && <p className={styles.vacio}>Cargando órdenes…</p>}
        {ordenes && listaOrdenes.length === 0 && !errorOrdenes && <p className={styles.vacio}>No hay órdenes de cobro.</p>}
        {listaOrdenes.length > 0 && (
          <div className={styles.contenedorTabla}>
            <table className={styles.tabla}>
              <thead>
                <tr>
                  <th>Número</th>
                  <th>Pagador</th>
                  <th>Generada</th>
                  <th>Límite de pago</th>
                  <th>Total</th>
                  <th>Estado</th>
                  {puedeCobrar && <th>Acción</th>}
                </tr>
              </thead>
              <tbody>
                {listaOrdenes.map((o) => (
                  <tr key={o.id} className={styles.sinClic}>
                    <td className={styles.sinCorte}>{o.numero}</td>
                    <td>
                      <span className={styles.principal}>{o.pagador}</span>
                      <span className={styles.secundario}>
                        {o.lineas.map((l) => l.sitioWeb).filter((v, i, a) => a.indexOf(v) === i).join(", ")}
                      </span>
                    </td>
                    <td className={styles.sinCorte}>{formatearFechaIso(o.fechaGeneracion)}</td>
                    <td className={styles.sinCorte}>{formatearFechaIso(o.fechaLimitePago)}</td>
                    <td className={styles.derecha}>{formatearDinero(o.total, o.moneda)}</td>
                    <td>
                      <InsigniaTono tono={TONO_ESTADO[o.estado] ?? "neutro"} texto={ETIQUETA_ORDEN[o.estado] ?? o.estado} />
                    </td>
                    {puedeCobrar && (
                      <td className={styles.sinCorte}>
                        {o.estado === "PENDIENTE" ? (
                          <button
                            type="button"
                            className={styles.botonEnviar}
                            onClick={() => void cobrar(o)}
                            disabled={ocupado !== null}
                          >
                            <Icono nombre="tarjeta" tamanio={16} />
                            {ocupado === `orden-${o.id}` ? "Cobrando…" : "Cobrar"}
                          </button>
                        ) : (
                          <span className={styles.secundario}>—</span>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <h2 className={styles.subtitulo}>{puedeCobrar ? "Listado de pagos" : "Historial de pagos"}</h2>
        {errorPagos && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{errorPagos}</span>
          </div>
        )}
        {puedeCobrar && pagosGlobales && listaGlobal.length === 0 && !errorPagos && (
          <p className={styles.vacio}>No hay pagos con esos filtros.</p>
        )}
        {puedeCobrar && listaGlobal.length > 0 && (
          <div className={styles.contenedorTabla}>
            <table className={styles.tabla}>
              <thead>
                <tr>
                  <th>Orden</th>
                  <th>Pagador</th>
                  <th>Fecha</th>
                  <th>Monto</th>
                  <th>Estado</th>
                  <th>Comprobante</th>
                  <th>Motivo</th>
                  <th>Acción</th>
                </tr>
              </thead>
              <tbody>
                {listaGlobal.map((p) => (
                  <tr key={p.referencia ?? p.idOrden} className={styles.sinClic}>
                    <td className={styles.sinCorte}>{p.numeroOrden}</td>
                    <td>{p.pagador}</td>
                    <td className={styles.sinCorte}>{p.fechaHora ? formatearFechaHora(p.fechaHora) : "—"}</td>
                    <td className={styles.derecha}>{formatearDinero(p.monto, p.moneda)}</td>
                    <td>
                      <InsigniaTono tono={TONO_ESTADO[p.estado] ?? "neutro"} texto={ETIQUETA_RESULTADO[p.estado]} />
                    </td>
                    <td className={styles.sinCorte}>{p.numeroComprobante ?? "—"}</td>
                    <td>{p.motivo ?? "—"}</td>
                    <td className={styles.sinCorte}>
                      {p.estado === "EN_VERIFICACION" && p.referencia ? (
                        <button
                          type="button"
                          className={styles.botonLimpiar}
                          onClick={() => void verificar(p.referencia as string)}
                          disabled={ocupado !== null}
                        >
                          {ocupado === `pago-${p.referencia}` ? "Actualizando…" : "Actualizar estado"}
                        </button>
                      ) : (
                        <span className={styles.secundario}>—</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {!puedeCobrar && pagos && listaPagos.length === 0 && !errorPagos && <p className={styles.vacio}>No hay pagos en el periodo.</p>}
        {!puedeCobrar && listaPagos.length > 0 && (
          <div className={styles.contenedorTabla}>
            <table className={styles.tabla}>
              <thead>
                <tr>
                  <th>Referencia</th>
                  <th>Fecha</th>
                  <th>Medio de pago</th>
                  <th>Comprobante</th>
                  <th>Monto</th>
                  <th>Estado</th>
                  {puedeCobrar && <th>Acción</th>}
                </tr>
              </thead>
              <tbody>
                {listaPagos.map((p) => (
                  <tr key={p.referencia} className={styles.sinClic}>
                    <td className={styles.sinCorte}>{p.referencia}</td>
                    <td className={styles.sinCorte}>{formatearFechaHora(p.fechaHora)}</td>
                    <td className={styles.sinCorte}>{p.medioPago}</td>
                    <td className={styles.sinCorte}>{p.numeroComprobante ?? "—"}</td>
                    <td className={styles.derecha}>{formatearDinero(p.monto, p.moneda)}</td>
                    <td>
                      <InsigniaTono tono={TONO_ESTADO[p.estado] ?? "neutro"} texto={ETIQUETA_PAGO[p.estado] ?? p.estado} />
                    </td>
                    {puedeCobrar && (
                      <td className={styles.sinCorte}>
                        {p.estado === "EN_VERIFICACION" ? (
                          <button
                            type="button"
                            className={styles.botonLimpiar}
                            onClick={() => void verificar(p.referencia)}
                            disabled={ocupado !== null}
                          >
                            {ocupado === `pago-${p.referencia}` ? "Actualizando…" : "Actualizar estado"}
                          </button>
                        ) : (
                          <span className={styles.secundario}>—</span>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {puedeCobrar && (
        <aside className={styles.tarjeta}>
          <header className={styles.encabezado}>
            <h2>Último cobro</h2>
            <p>Resultado del cobro individual más reciente.</p>
          </header>
          {ultimoPago ? (
            <>
              <InsigniaTono tono={TONO_ESTADO[ultimoPago.estado] ?? "neutro"} texto={ETIQUETA_PAGO[ultimoPago.estado]} />
              <dl className={styles.datos}>
                <dt>Referencia</dt>
                <dd>{ultimoPago.referencia}</dd>
                <dt>Comprobante</dt>
                <dd>{ultimoPago.numeroComprobante ?? "—"}</dd>
                <dt>Medio de pago</dt>
                <dd>{ultimoPago.medioPago}</dd>
                <dt>Monto</dt>
                <dd>{formatearDinero(ultimoPago.monto, ultimoPago.moneda)}</dd>
                <dt>Código</dt>
                <dd>{ultimoPago.codigoRespuesta ?? "—"}</dd>
              </dl>
            </>
          ) : (
            <p className={styles.vacio}>Aún no has cobrado ninguna orden en esta sesión.</p>
          )}
        </aside>
      )}
    </div>
  );
}
