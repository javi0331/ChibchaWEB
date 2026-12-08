"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { Icono } from "@/components/Icono";
import { InsigniaTono, type Tono } from "@/components/InsigniaTono";
import { textoError } from "@/lib/cobros";
import {
  ESTADOS_LIQUIDACION,
  ETIQUETA_LIQUIDACION,
  aprobarLiquidacion,
  calcularComisiones,
  girarCheque,
  listarAprobadasSinCheque,
  listarCalculadas,
  listarLiquidaciones,
  mesAnterior,
  type VistaCheque,
  type VistaLiquidacion,
} from "@/lib/comisiones";
import { formatearDinero, formatearFechaIso, formatearPorcentaje } from "@/lib/dinero";
import { tieneAlgunRol } from "@/lib/sesion";
import styles from "./comisiones.module.css";

type Pestania = "todas" | "porAprobar" | "sinCheque";

const TONO_LIQUIDACION: Record<string, Tono> = {
  CONTABILIZADA: "neutro",
  CALCULADA: "info",
  APROBADA: "exito",
  GIRADA: "exito",
  ANULADA: "error",
};

interface Aviso {
  tipo: "exito" | "error";
  texto: string;
}

export default function PaginaComisiones() {
  const sesion = useSesion();
  const esPersonal = tieneAlgunRol(sesion, "RESPONSABLE_FINANCIERO");
  const esDistribuidor = tieneAlgunRol(sesion, "DISTRIBUIDOR");
  const [pestania, setPestania] = useState<Pestania>("todas");
  const [estado, setEstado] = useState("");
  const [desde, setDesde] = useState(() => mesAnterior().desde);
  const [hasta, setHasta] = useState(() => mesAnterior().hasta);
  const [filas, setFilas] = useState<VistaLiquidacion[] | null>(null);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [aviso, setAviso] = useState<Aviso | null>(null);
  const [ocupado, setOcupado] = useState<string | null>(null);
  const [cheque, setCheque] = useState<VistaCheque | null>(null);

  const cargar = useCallback(() => {
    const peticion =
      pestania === "porAprobar"
        ? listarCalculadas()
        : pestania === "sinCheque"
          ? listarAprobadasSinCheque()
          : listarLiquidaciones(estado);
    peticion
      .then((lista) => {
        setFilas(lista);
        setErrorCarga(null);
      })
      .catch((e) => {
        setFilas([]);
        setErrorCarga(textoError(e, "No pudimos cargar las liquidaciones."));
      });
  }, [pestania, estado]);

  const autorizado = esPersonal || esDistribuidor;

  useEffect(() => {
    if (autorizado) cargar();
  }, [autorizado, cargar]);

  function cambiarPestania(nueva: Pestania) {
    setFilas(null);
    setPestania(nueva);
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

  function calcular(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (!desde || !hasta) {
      setAviso({ tipo: "error", texto: "Indica las dos fechas del periodo, desde y hasta." });
      return;
    }
    void ejecutar(
      "calcular",
      async () => {
        const r = await calcularComisiones(desde, hasta);
        const periodo = `Periodo ${formatearFechaIso(r.desde)} a ${formatearFechaIso(r.hasta)}`;
        setAviso(
          r.liquidacionesCalculadas > 0
            ? { tipo: "exito", texto: `${periodo}: se calcularon ${r.liquidacionesCalculadas} liquidaciones.` }
            : {
                tipo: "error",
                texto: `${periodo}: no se calculó ninguna liquidación. ${r.motivoSinCalculo ?? ""}`.trim(),
              },
        );
        cargar();
      },
      "No pudimos calcular las comisiones.",
    );
  }

  function aprobar(l: VistaLiquidacion) {
    return ejecutar(
      `aprobar-${l.id}`,
      async () => {
        await aprobarLiquidacion(l.id);
        setAviso({ tipo: "exito", texto: `La liquidación ${l.numero} quedó aprobada.` });
        cargar();
      },
      `No pudimos aprobar la liquidación ${l.numero}.`,
    );
  }

  function girar(l: VistaLiquidacion) {
    return ejecutar(
      `cheque-${l.id}`,
      async () => {
        const generado = await girarCheque(l.id);
        setCheque(generado);
        setAviso({ tipo: "exito", texto: `Cheque ${generado.consecutivo} girado para la liquidación ${l.numero}.` });
        cargar();
      },
      `No pudimos girar el cheque de la liquidación ${l.numero}.`,
    );
  }

  if (!autorizado) {
    return <AccesoDenegado titulo="Comisiones" detalle="Error 403: tu rol no tiene permiso para consultar comisiones." />;
  }

  const lista = filas ?? [];
  const accionable = esPersonal && pestania !== "todas";

  return (
    <div className={styles.distribucion}>
      <section className={styles.tarjeta}>
        <header className={styles.encabezado}>
          <h1>{esPersonal ? "Comisiones y cheques" : "Mis comisiones"}</h1>
          <p>
            {esPersonal
              ? "Calcula las comisiones de un periodo, aprueba las liquidaciones y gira los cheques."
              : "Consulta tus liquidaciones de comisión."}
          </p>
        </header>

        {esPersonal && (
          <form className={styles.filtros} onSubmit={calcular}>
            <label className={styles.campoFiltro}>
              <span>Periodo desde</span>
              <input type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
            </label>
            <label className={styles.campoFiltro}>
              <span>Periodo hasta</span>
              <input type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
            </label>
            <button type="submit" className={styles.botonEnviar} disabled={ocupado !== null}>
              <Icono nombre="cheque" tamanio={16} />
              {ocupado === "calcular" ? "Calculando…" : "Calcular comisiones"}
            </button>
          </form>
        )}

        {esPersonal && (
          <p className={styles.vacio}>
            Por defecto se propone el mes calendario anterior. La base de la comisión son los pagos APROBADOS del
            distribuidor dentro del periodo (fechas inclusive, hora UTC); si el distribuidor ya tiene una liquidación que
            cubre ese periodo no se vuelve a calcular.
          </p>
        )}

        {esPersonal && (
          <div className={styles.chips} role="tablist">
            {(
              [
                ["todas", "Liquidaciones"],
                ["porAprobar", "Por aprobar"],
                ["sinCheque", "Aprobadas sin cheque"],
              ] as [Pestania, string][]
            ).map(([clave, etiqueta]) => (
              <button
                key={clave}
                type="button"
                role="tab"
                aria-selected={pestania === clave}
                className={`${styles.chip} ${pestania === clave ? styles.chipActivo : ""}`}
                onClick={() => cambiarPestania(clave)}
              >
                {etiqueta}
              </button>
            ))}
          </div>
        )}

        {pestania === "todas" && (
          <div className={styles.filtros}>
            <label className={styles.campoFiltro}>
              <span>Estado</span>
              <select
                value={estado}
                onChange={(e) => {
                  setFilas(null);
                  setEstado(e.target.value);
                }}
              >
                <option value="">Todos</option>
                {ESTADOS_LIQUIDACION.map((e) => (
                  <option key={e} value={e}>
                    {ETIQUETA_LIQUIDACION[e]}
                  </option>
                ))}
              </select>
            </label>
          </div>
        )}

        {aviso && (
          <div className={aviso.tipo === "exito" ? styles.alertaExito : styles.alertaError} role="status">
            <Icono nombre={aviso.tipo === "exito" ? "informacion" : "alerta"} tamanio={20} />
            <span>{aviso.texto}</span>
          </div>
        )}
        {errorCarga && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{errorCarga}</span>
          </div>
        )}
        {!errorCarga && filas === null && <p className={styles.vacio}>Cargando liquidaciones…</p>}
        {filas && lista.length === 0 && !errorCarga && <p className={styles.vacio}>No hay liquidaciones para mostrar.</p>}

        {lista.length > 0 && (
          <div className={styles.contenedorTabla}>
            <table className={styles.tabla}>
              <thead>
                <tr>
                  <th>Número</th>
                  {esPersonal && <th>Distribuidor</th>}
                  <th>Periodo</th>
                  <th>Dominios</th>
                  <th>Base</th>
                  <th>Tasa</th>
                  <th>Comisión</th>
                  <th>Estado</th>
                  {accionable && <th>Acción</th>}
                </tr>
              </thead>
              <tbody>
                {lista.map((l) => (
                  <tr key={l.id} className={styles.sinClic}>
                    <td className={styles.sinCorte}>{l.numero}</td>
                    {esPersonal && (
                      <td>
                        <span className={styles.principal}>{l.distribuidor}</span>
                        <span className={styles.secundario}>{l.categoriaAplicada ?? ""}</span>
                      </td>
                    )}
                    <td className={styles.sinCorte}>
                      {formatearFechaIso(l.periodoInicio)} a {formatearFechaIso(l.periodoFin)}
                    </td>
                    <td>{l.numeroDominios}</td>
                    <td className={styles.derecha}>{formatearDinero(l.baseComision, l.moneda)}</td>
                    <td>{formatearPorcentaje(l.tasaAplicada)}</td>
                    <td className={styles.derecha}>{formatearDinero(l.valorComision, l.moneda)}</td>
                    <td>
                      <InsigniaTono tono={TONO_LIQUIDACION[l.estado] ?? "neutro"} texto={ETIQUETA_LIQUIDACION[l.estado] ?? l.estado} />
                    </td>
                    {accionable && (
                      <td className={styles.sinCorte}>
                        {pestania === "porAprobar" ? (
                          <button
                            type="button"
                            className={styles.botonEnviar}
                            onClick={() => void aprobar(l)}
                            disabled={ocupado !== null}
                          >
                            {ocupado === `aprobar-${l.id}` ? "Aprobando…" : "Aprobar"}
                          </button>
                        ) : (
                          <button
                            type="button"
                            className={styles.botonEnviar}
                            onClick={() => void girar(l)}
                            disabled={ocupado !== null}
                          >
                            <Icono nombre="cheque" tamanio={16} />
                            {ocupado === `cheque-${l.id}` ? "Girando…" : "Girar cheque"}
                          </button>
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

      {esPersonal && (
        <aside className={styles.tarjeta}>
          <header className={styles.encabezado}>
            <h2>Último cheque</h2>
            <p>Cheque girado más reciente en esta sesión.</p>
          </header>
          {cheque ? (
            <div className={styles.cheque}>
              <strong>Cheque {cheque.consecutivo}</strong>
              <span>Beneficiario: {cheque.beneficiario}</span>
              <span>Valor: {formatearDinero(cheque.valor, cheque.moneda)}</span>
              <span>Valor en letras: {cheque.valorEnLetras}</span>
              <span className={styles.secundario}>
                Fecha {formatearFechaIso(cheque.fecha)} · Liquidación {cheque.numeroLiquidacion} · {cheque.estado}
              </span>
            </div>
          ) : (
            <p className={styles.vacio}>Aún no has girado ningún cheque en esta sesión.</p>
          )}
        </aside>
      )}
    </div>
  );
}
