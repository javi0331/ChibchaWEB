"use client";

import { useEffect, useState, type FormEvent } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { Icono } from "@/components/Icono";
import { ErrorApi, llamarApi } from "@/lib/api";
import { mensajeDeError, type VistaEmpleado } from "@/lib/gestion";
import { tieneAlgunRol } from "@/lib/sesion";
import { NIVELES_SOPORTE } from "@/lib/tickets";
import styles from "../../gestion.module.css";

const TAMANIO_LISTA = 50;

function mensajeAsignacion(e: unknown): string {
  if (e instanceof ErrorApi && e.estado === 404) return "El agente o el nivel no existe.";
  if (e instanceof ErrorApi && e.estado === 403) return "Tu rol no puede asignar niveles de soporte.";
  return mensajeDeError(e, "No pudimos asignar el nivel. Inténtalo de nuevo.");
}

export default function PaginaNivelesSoporte() {
  const sesion = useSesion();
  const esAdministrador = tieneAlgunRol(sesion, "ADMINISTRADOR");
  const [agentes, setAgentes] = useState<VistaEmpleado[]>([]);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [idAgente, setIdAgente] = useState("");
  const [idNivel, setIdNivel] = useState(String(NIVELES_SOPORTE[0].id));
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);

  useEffect(() => {
    if (!esAdministrador) return;
    llamarApi<VistaEmpleado[]>(`/empleados?estado=ACTIVO&tamanio=${TAMANIO_LISTA}`)
      .then((lista) => setAgentes(lista.filter((e) => e.especialidad !== null)))
      .catch((e) => setErrorCarga(mensajeDeError(e, "No pudimos cargar los agentes de soporte.")));
  }, [esAdministrador]);

  if (!esAdministrador) {
    return <EnConstruccion titulo="Niveles de soporte" detalle="" rolRequerido="ADMINISTRADOR" />;
  }

  const agenteElegido = idAgente || String(agentes[0]?.id ?? "");

  async function asignar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    if (!agenteElegido) {
      setError("Elige el agente de soporte.");
      return;
    }
    setEnviando(true);
    try {
      await llamarApi<void>(`/niveles-soporte/${idNivel}/agentes/${agenteElegido}`, { method: "PUT" });
      const agente = agentes.find((a) => String(a.id) === agenteElegido);
      const nivel = NIVELES_SOPORTE.find((n) => String(n.id) === idNivel);
      setExito(`${agente?.nombres} ${agente?.apellidos} quedó en el nivel ${nivel?.codigo} (${nivel?.nombre}).`);
    } catch (e) {
      setError(mensajeAsignacion(e));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezado}>
        <h1>
          <Icono nombre="gafete" tamanio={22} />
          Niveles de soporte
        </h1>
        <p>Asigna cada agente de soporte al nivel que atiende los tickets: básico, intermedio o especializado.</p>
      </header>

      <form className={styles.formulario} onSubmit={asignar} noValidate>
        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Agente de soporte <span className={styles.obligatorio}>*</span>
            </span>
            <select value={agenteElegido} onChange={(e) => setIdAgente(e.target.value)}>
              {agentes.length === 0 && <option value="">No hay agentes activos</option>}
              {agentes.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.nombres} {a.apellidos}
                </option>
              ))}
            </select>
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Nivel <span className={styles.obligatorio}>*</span>
            </span>
            <select value={idNivel} onChange={(e) => setIdNivel(e.target.value)}>
              {NIVELES_SOPORTE.map((n) => (
                <option key={n.id} value={n.id}>
                  {n.codigo} · {n.nombre}
                </option>
              ))}
            </select>
          </label>
        </div>

        {errorCarga && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{errorCarga}</span>
          </div>
        )}
        {error && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{error}</span>
          </div>
        )}
        {exito && (
          <div className={styles.alertaExito} role="status">
            <Icono nombre="informacion" tamanio={20} />
            <span>{exito}</span>
          </div>
        )}

        <div className={styles.botones}>
          <button type="submit" className={styles.botonPrimario} disabled={enviando || !agenteElegido}>
            {enviando ? "Asignando…" : "Asignar nivel"}
          </button>
        </div>
      </form>
    </section>
  );
}
