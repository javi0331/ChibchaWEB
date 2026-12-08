"use client";

import { Fragment, useCallback, useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { Icono } from "@/components/Icono";
import { ErrorApi, llamarApi } from "@/lib/api";
import { mensajeDeError } from "@/lib/gestion";
import {
  ETIQUETA_CLASIFICACION,
  ETIQUETA_ESTADO_LOTE,
  formatearTamano,
  pasoDelLote,
  validarNombreArchivo,
  type ClasificacionRegistro,
  type RespuestaArchivos,
  type LineaRechazada,
  type RespuestaCarga,
  type VistaLote,
  type VistaRegistroLegado,
} from "@/lib/migracion";
import { tieneAlgunRol } from "@/lib/sesion";
import gestion from "../gestion.module.css";
import estilos from "./migracion.module.css";

const PASOS = ["Cargar", "Validar", "Consolidar"];
type Accion = "carga" | "subida" | "validacion" | "consolidacion" | "registros";

function clasePorClasificacion(clasificacion: ClasificacionRegistro): string {
  if (clasificacion === "CONFIABLE") return gestion.insigniaVerde;
  if (clasificacion === "SIN_VALIDAR") return "";
  return estilos.insigniaAlerta;
}

function mensajeMigracion(e: unknown, respaldo: string): string {
  if (e instanceof ErrorApi && e.estado === 409) {
    return `${e.message} Puedes reintentar para reanudar desde el último registro procesado.`;
  }
  if (e instanceof ErrorApi && e.estado === 403) return "Solo el administrador puede migrar datos legados.";
  return mensajeDeError(e, respaldo);
}

export default function PaginaMigracion() {
  const sesion = useSesion();
  const [nombre, setNombre] = useState("");
  const [errorNombre, setErrorNombre] = useState<string | null>(null);
  const [lote, setLote] = useState<VistaLote | null>(null);
  const [rechazadas, setRechazadas] = useState<LineaRechazada[]>([]);
  const [totalRechazadas, setTotalRechazadas] = useState(0);
  const [registros, setRegistros] = useState<VistaRegistroLegado[] | null>(null);
  const [filtro, setFiltro] = useState<ClasificacionRegistro | "">("");
  const [abierta, setAbierta] = useState<number | null>(null);
  const [ocupado, setOcupado] = useState<Accion | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [confirmando, setConfirmando] = useState(false);
  const [disponibles, setDisponibles] = useState<RespuestaArchivos | null>(null);

  const listarArchivos = useCallback(async (seleccionar?: string) => {
    try {
      const respuesta = await llamarApi<RespuestaArchivos>("/migracion/archivos");
      setDisponibles(respuesta);
      setNombre((actual) => seleccionar ?? (respuesta.archivos.some((a) => a.nombre === actual) ? actual : respuesta.archivos[0]?.nombre ?? ""));
    } catch (e) {
      setError(mensajeMigracion(e, "No pudimos listar los archivos disponibles."));
    }
  }, []);

  useEffect(() => {
    if (!tieneAlgunRol(sesion, "ADMINISTRADOR")) return;
    let vigente = true;
    llamarApi<RespuestaArchivos>("/migracion/archivos")
      .then((respuesta) => {
        if (!vigente) return;
        setDisponibles(respuesta);
        setNombre((actual) => actual || (respuesta.archivos[0]?.nombre ?? ""));
      })
      .catch((e) => {
        if (vigente) setError(mensajeMigracion(e, "No pudimos listar los archivos disponibles."));
      });
    return () => {
      vigente = false;
    };
  }, [sesion]);

  if (!tieneAlgunRol(sesion, "ADMINISTRADOR")) {
    return <AccesoDenegado titulo="Migración de datos legados" />;
  }

  const paso = pasoDelLote(lote?.estado ?? null);

  async function cargarRegistros(id: number) {
    setOcupado("registros");
    try {
      setRegistros(await llamarApi<VistaRegistroLegado[]>(`/migracion/lotes/${id}/inconsistencias`));
    } catch (e) {
      setError(mensajeMigracion(e, "No pudimos cargar los registros del lote."));
    } finally {
      setOcupado(null);
    }
  }

  async function subir(evento: ChangeEvent<HTMLInputElement>) {
    const archivo = evento.target.files?.[0];
    evento.target.value = "";
    if (!archivo) return;
    const problema = validarNombreArchivo(archivo.name);
    if (problema) {
      setError(problema);
      return;
    }
    if (disponibles && archivo.size > disponibles.tamanoMaximoBytes) {
      setError(`El archivo supera el tamaño máximo de ${formatearTamano(disponibles.tamanoMaximoBytes)}.`);
      return;
    }
    setError(null);
    setOcupado("subida");
    try {
      const datos = new FormData();
      datos.append("archivo", archivo);
      await llamarApi("/migracion/archivos", { method: "POST", body: datos });
      await listarArchivos(archivo.name);
    } catch (e) {
      setError(mensajeMigracion(e, "No pudimos subir el archivo."));
    } finally {
      setOcupado(null);
    }
  }

  async function cargar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const problema = validarNombreArchivo(nombre);
    setErrorNombre(problema);
    if (problema) return;
    setError(null);
    setOcupado("carga");
    try {
      const respuesta = await llamarApi<RespuestaCarga>("/migracion/lotes", {
        method: "POST",
        body: JSON.stringify({ nombreArchivo: nombre.trim() }),
      });
      setLote(respuesta.lote);
      setRechazadas(respuesta.lineasRechazadas);
      setTotalRechazadas(respuesta.totalRechazadas);
      setRegistros(null);
      setFiltro("");
      setAbierta(null);
      setConfirmando(false);
    } catch (e) {
      setError(mensajeMigracion(e, "No pudimos cargar el archivo legado."));
    } finally {
      setOcupado(null);
    }
  }

  async function ejecutar(accion: "validacion" | "consolidacion") {
    if (!lote) return;
    setError(null);
    setOcupado(accion);
    try {
      const actualizado = await llamarApi<VistaLote>(`/migracion/lotes/${lote.id}/${accion}`, { method: "POST" });
      setLote(actualizado);
      setConfirmando(false);
      await cargarRegistros(actualizado.id);
    } catch (e) {
      setError(mensajeMigracion(e, `No pudimos completar la ${accion === "validacion" ? "validación" : "consolidación"}.`));
      setOcupado(null);
    }
  }

  async function refrescar() {
    if (!lote) return;
    setError(null);
    try {
      const actualizado = await llamarApi<VistaLote>(`/migracion/lotes/${lote.id}`);
      setLote(actualizado);
      if (actualizado.estado !== "CARGADO") await cargarRegistros(actualizado.id);
    } catch (e) {
      setError(mensajeMigracion(e, "No pudimos consultar el lote."));
    }
  }

  const visibles = (registros ?? []).filter((r) => filtro === "" || r.clasificacion === filtro);
  const ocupadoValidando = ocupado === "validacion";

  return (
    <section className={gestion.tarjeta}>
      <header className={gestion.encabezado}>
        <h1>
          <Icono nombre="baseDatos" tamanio={22} />
          Migración de datos legados
        </h1>
        <p>Carga un archivo legado, valida sus registros y consolida los confiables. El contenido se muestra enmascarado.</p>
      </header>

      <ol className={estilos.pasos} aria-label="Pasos de la migración">
        {PASOS.map((etiqueta, indice) => (
          <li
            key={etiqueta}
            className={`${estilos.paso} ${indice === paso ? estilos.pasoActivo : ""} ${indice < paso || lote?.estado === "CONSOLIDADO" ? estilos.pasoHecho : ""}`}
            aria-current={indice === paso && lote?.estado !== "CONSOLIDADO" ? "step" : undefined}
          >
            {indice + 1}. {etiqueta}
          </li>
        ))}
      </ol>

      <form className={gestion.formulario} onSubmit={cargar} noValidate>
        {disponibles && disponibles.archivos.length === 0 ? (
          <p className={gestion.vacio} role="status">
            No hay archivos disponibles. Copia el archivo exportado del sistema legado (.csv o .txt) en la carpeta{" "}
            <strong>backend/{disponibles.carpeta}</strong> del servidor y recarga la lista, o súbelo desde aquí.
          </p>
        ) : (
          <label className={gestion.campo}>
            <span className={gestion.etiqueta}>
              Archivo legado <span className={gestion.obligatorio}>*</span>
            </span>
            <select
              value={nombre}
              onChange={(e) => setNombre(e.target.value)}
              aria-invalid={errorNombre !== null}
              aria-describedby="ayuda-archivo"
              disabled={ocupado !== null || disponibles === null}
            >
              {(disponibles?.archivos ?? []).map((a) => (
                <option key={a.nombre} value={a.nombre}>
                  {a.nombre} ({formatearTamano(a.tamanoBytes)})
                </option>
              ))}
            </select>
            <span id="ayuda-archivo" className={errorNombre ? estilos.errorCampo : gestion.ayuda} role={errorNombre ? "alert" : undefined}>
              {errorNombre ?? `Archivos de la carpeta backend/${disponibles?.carpeta ?? "migracion-entrada"}.`}
            </span>
          </label>
        )}
        <label className={gestion.campo}>
          <span className={gestion.etiqueta}>O sube un archivo (.csv o .txt)</span>
          <input type="file" accept=".csv,.txt" onChange={subir} disabled={ocupado !== null} />
          <span className={gestion.ayuda}>
            Máximo {formatearTamano(disponibles?.tamanoMaximoBytes ?? 5242880)}. Se guarda en la carpeta de migración.
          </span>
        </label>
        <div className={gestion.botones}>
          <button type="submit" className={gestion.botonPrimario} disabled={ocupado !== null || nombre === ""}>
            {ocupado === "carga" ? "Cargando…" : "Cargar archivo"}
          </button>
          <button type="button" className={gestion.botonSecundario} disabled={ocupado !== null} onClick={() => void listarArchivos()}>
            Actualizar lista
          </button>
        </div>
      </form>

      {error && (
        <div className={gestion.alertaError} role="alert">
          <Icono nombre="alerta" tamanio={20} />
          <span>{error}</span>
        </div>
      )}

      {lote && (
        <section className={estilos.bloque} aria-labelledby="titulo-lote">
          <div className={estilos.cabecera}>
            <h2 id="titulo-lote">
              Lote {lote.id} · {lote.nombreArchivo}
            </h2>
            <span className={`${gestion.insignia} ${lote.estado === "CONSOLIDADO" ? gestion.insigniaVerde : gestion.insigniaAzul}`}>
              {ETIQUETA_ESTADO_LOTE[lote.estado]}
            </span>
          </div>

          <dl className={estilos.cifras} aria-label="Cifras de control">
            <div><dt>Leídos</dt><dd>{lote.totalLeidos}</dd></div>
            <div><dt>Confiables</dt><dd>{lote.totalConfiables}</dd></div>
            <div><dt>Dudosos</dt><dd>{lote.totalDudosos}</dd></div>
            <div><dt>No confiables</dt><dd>{lote.totalNoConfiables}</dd></div>
            <div><dt>Consolidados</dt><dd>{lote.totalConsolidados}</dd></div>
          </dl>

          {lote.cuadraControl === null ? (
            <p className={gestion.vacio}>Las cifras de control se verifican al consolidar.</p>
          ) : lote.cuadraControl ? (
            <div className={gestion.alertaExito} role="status">
              <Icono nombre="informacion" tamanio={20} />
              <span>Las cifras de control cuadran: leídos = confiables + dudosos + no confiables.</span>
            </div>
          ) : (
            <div className={gestion.alertaError} role="alert">
              <Icono nombre="alerta" tamanio={20} />
              <span>Las cifras de control no cuadran. Revisa el lote antes de continuar.</span>
            </div>
          )}

          <div className={gestion.botones}>
            {lote.estado === "CARGADO" && (
              <button type="button" className={gestion.botonPrimario} disabled={ocupado !== null} onClick={() => ejecutar("validacion")}>
                {ocupadoValidando ? "Validando…" : error ? "Reintentar validación" : "Validar lote"}
              </button>
            )}
            {lote.estado === "VALIDADO" && !confirmando && (
              <button type="button" className={gestion.botonPrimario} disabled={ocupado !== null} onClick={() => setConfirmando(true)}>
                Consolidar lote
              </button>
            )}
            <button type="button" className={gestion.botonSecundario} disabled={ocupado !== null} onClick={refrescar}>
              Actualizar estado
            </button>
          </div>

          {lote.estado === "VALIDADO" && confirmando && (
            <div className={estilos.confirmacion} role="alertdialog" aria-labelledby="titulo-confirmar" aria-describedby="texto-confirmar">
              <strong id="titulo-confirmar">Confirmar consolidación</strong>
              <p id="texto-confirmar">
                Se consolidarán los registros confiables del lote {lote.id} ({lote.totalConfiables}). La operación no se puede deshacer.
              </p>
              <div className={gestion.botones}>
                <button type="button" className={gestion.botonSecundario} disabled={ocupado !== null} onClick={() => setConfirmando(false)}>
                  Cancelar
                </button>
                <button type="button" className={gestion.botonPrimario} disabled={ocupado !== null} onClick={() => ejecutar("consolidacion")}>
                  {ocupado === "consolidacion" ? "Consolidando…" : "Sí, consolidar"}
                </button>
              </div>
            </div>
          )}

          {lote.estado === "CONSOLIDADO" && lote.fechaConsolidacion && (
            <p className={gestion.ayuda}>Consolidado el {lote.fechaConsolidacion}.</p>
          )}
        </section>
      )}

      {lote && totalRechazadas > 0 && (
        <section className={estilos.bloque} aria-labelledby="titulo-rechazadas">
          <h2 id="titulo-rechazadas">Líneas rechazadas ({totalRechazadas})</h2>
          <div className={gestion.contenedorTabla}>
            <table className={gestion.tabla}>
              <caption className={estilos.soloLectores}>Líneas rechazadas en la carga</caption>
              <thead>
                <tr><th scope="col">Línea</th><th scope="col">Motivo</th></tr>
              </thead>
              <tbody>
                {rechazadas.map((l) => (
                  <tr key={l.numeroLinea} className={estilos.filaEstatica}>
                    <td className={gestion.sinCorte}>{l.numeroLinea}</td>
                    <td>{l.motivo}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {lote && lote.estado !== "CARGADO" && (
        <section className={estilos.bloque} aria-labelledby="titulo-registros">
          <h2 id="titulo-registros">Registros del lote</h2>
          <div className={gestion.filtros}>
            <label className={gestion.campo}>
              <span className={gestion.etiqueta}>Clasificación</span>
              <select value={filtro} onChange={(e) => setFiltro(e.target.value as ClasificacionRegistro | "")}>
                <option value="">Todas</option>
                {(Object.keys(ETIQUETA_CLASIFICACION) as ClasificacionRegistro[]).map((c) => (
                  <option key={c} value={c}>{ETIQUETA_CLASIFICACION[c]}</option>
                ))}
              </select>
            </label>
          </div>
          {ocupado === "registros" || registros === null ? (
            <p className={gestion.vacio} role="status">Cargando registros…</p>
          ) : visibles.length === 0 ? (
            <p className={gestion.vacio}>No hay registros con ese filtro.</p>
          ) : (
            <div className={gestion.contenedorTabla}>
              <table className={gestion.tabla}>
                <caption className={estilos.soloLectores}>Registros legados y sus inconsistencias</caption>
                <thead>
                  <tr>
                    <th scope="col">Línea</th>
                    <th scope="col">Tipo</th>
                    <th scope="col">Clave legada</th>
                    <th scope="col">Contenido</th>
                    <th scope="col">Clasificación</th>
                    <th scope="col">Consolidado</th>
                    <th scope="col">Inconsistencias</th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((r) => (
                    <Fragment key={r.numeroLinea}>
                      <tr className={estilos.filaEstatica}>
                        <td className={gestion.sinCorte}>{r.numeroLinea}</td>
                        <td>{r.tipo}</td>
                        <td>{r.claveLegada}</td>
                        <td className={estilos.contenido}>{r.contenido}</td>
                        <td>
                          <span className={`${gestion.insignia} ${clasePorClasificacion(r.clasificacion)}`}>
                            {ETIQUETA_CLASIFICACION[r.clasificacion]}
                          </span>
                        </td>
                        <td>{r.consolidado ? "Sí" : "No"}</td>
                        <td>
                          {r.inconsistencias.length === 0 ? (
                            "Ninguna"
                          ) : (
                            <button
                              type="button"
                              className={estilos.enlace}
                              aria-expanded={abierta === r.numeroLinea}
                              aria-controls={`detalle-${r.numeroLinea}`}
                              onClick={() => setAbierta(abierta === r.numeroLinea ? null : r.numeroLinea)}
                            >
                              {abierta === r.numeroLinea ? "Ocultar" : "Ver"} ({r.inconsistencias.length})
                            </button>
                          )}
                        </td>
                      </tr>
                      {abierta === r.numeroLinea && (
                        <tr id={`detalle-${r.numeroLinea}`} className={estilos.filaEstatica}>
                          <td colSpan={7}>
                            <ul className={estilos.reglas}>
                              {r.inconsistencias.map((i) => (
                                <li key={`${i.regla}-${i.detalle}`}>
                                  <strong>{i.regla}</strong> ({ETIQUETA_CLASIFICACION[i.clasificacionSiFalla]} si falla): {i.detalle}
                                </li>
                              ))}
                            </ul>
                          </td>
                        </tr>
                      )}
                    </Fragment>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </section>
  );
}
