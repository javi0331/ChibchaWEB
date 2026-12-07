"use client";

import { useState, type FormEvent } from "react";
import { InsigniaTono } from "@/components/InsigniaTono";
import {
  nombreCompleto,
  validarTexto,
  type VistaEmpleadoConsulta,
  type VistaNivelConsulta,
} from "@/lib/consultas";
import { formatearTelefono } from "@/lib/dominios";
import { formatearFechaIso } from "@/lib/dinero";
import { AccionesFiltro, AlertaError, CampoTexto, Dato, ListaConsulta, Seccion } from "./Bloques";
import { SeccionTickets } from "./Secciones";
import { useCarga } from "./useCarga";
import gestion from "../gestion.module.css";
import estilos from "./consultas.module.css";

interface Filtros {
  documento: string;
  nombre: string;
  cargo: string;
  estado: string;
}

const SIN_FILTROS: Filtros = { documento: "", nombre: "", cargo: "", estado: "" };

type ErroresFiltros = Partial<Record<keyof Filtros, string>>;

function validar(filtros: Filtros): ErroresFiltros {
  const errores: ErroresFiltros = {};
  const documento = validarTexto(filtros.documento, 20, "El documento");
  const nombre = validarTexto(filtros.nombre, 80, "El nombre");
  const cargo = validarTexto(filtros.cargo, 60, "El cargo");
  if (documento) errores.documento = documento;
  if (nombre) errores.nombre = nombre;
  if (cargo) errores.cargo = cargo;
  return errores;
}

export function PestanaEmpleados() {
  const [borrador, setBorrador] = useState<Filtros>(SIN_FILTROS);
  const [aplicados, setAplicados] = useState<Filtros>(SIN_FILTROS);
  const [version, setVersion] = useState(0);
  const [errores, setErrores] = useState<ErroresFiltros>({});
  const [seleccionado, setSeleccionado] = useState<number | null>(null);

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const nuevos = validar(borrador);
    setErrores(nuevos);
    if (Object.keys(nuevos).length > 0) return;
    setAplicados(borrador);
    setVersion((v) => v + 1);
  }

  function limpiar() {
    setBorrador(SIN_FILTROS);
    setAplicados(SIN_FILTROS);
    setErrores({});
    setVersion((v) => v + 1);
  }

  if (seleccionado !== null) {
    return <DetalleEmpleado id={seleccionado} alVolver={() => setSeleccionado(null)} />;
  }

  return (
    <div className={estilos.bloque}>
      <form className={gestion.filtros} onSubmit={buscar} noValidate aria-label="Filtros de empleados">
        <CampoTexto id="emp-documento" etiqueta="Documento" valor={borrador.documento} maximo={20} error={errores.documento ?? null} alCambiar={(v) => setBorrador({ ...borrador, documento: v })} />
        <CampoTexto id="emp-nombre" etiqueta="Nombre" valor={borrador.nombre} maximo={80} error={errores.nombre ?? null} alCambiar={(v) => setBorrador({ ...borrador, nombre: v })} />
        <CampoTexto id="emp-cargo" etiqueta="Cargo" valor={borrador.cargo} maximo={60} error={errores.cargo ?? null} alCambiar={(v) => setBorrador({ ...borrador, cargo: v })} />
        <div className={gestion.campo}>
          <label htmlFor="emp-estado">Estado</label>
          <select id="emp-estado" value={borrador.estado} onChange={(e) => setBorrador({ ...borrador, estado: e.target.value })}>
            <option value="">Todos</option>
            <option value="ACTIVO">Activo</option>
            <option value="INACTIVO">Inactivo</option>
          </select>
        </div>
        <AccionesFiltro alLimpiar={limpiar} />
      </form>
      <ListaConsulta<VistaEmpleadoConsulta>
        key={version}
        ruta="/consultas/empleados"
        parametros={{ ...aplicados }}
        descripcion="Empleados"
        clave={(e) => e.id}
        nombre={(e) => nombreCompleto(e.nombres, e.apellidos)}
        alSeleccionar={(e) => setSeleccionado(e.id)}
        columnas={[
          { titulo: "Nombre", celda: (e) => nombreCompleto(e.nombres, e.apellidos) },
          { titulo: "Cargo", celda: (e) => e.cargo },
          { titulo: "Área", celda: (e) => e.area },
          { titulo: "Correo", celda: (e) => e.correo },
          { titulo: "Estado", celda: (e) => <InsigniaTono tono={e.estado === "ACTIVO" ? "exito" : "neutro"} texto={e.estado === "ACTIVO" ? "Activo" : "Inactivo"} /> },
        ]}
      />
    </div>
  );
}

function SeccionNivel({ id }: { id: number }) {
  const { datos, error, estado, cargando } = useCarga<VistaNivelConsulta>(`/consultas/empleados/${id}/nivel`, "No pudimos cargar el nivel de soporte.");
  return (
    <Seccion titulo="Nivel de soporte">
      {cargando && <p className={gestion.vacio} role="status">Cargando…</p>}
      {estado === 404 && <p>No tiene un nivel de soporte asignado.</p>}
      {error && estado !== 404 && <AlertaError texto={error} />}
      {datos && (
        <p>
          {datos.codigo} · {datos.nombre}
        </p>
      )}
    </Seccion>
  );
}

export function DetalleEmpleado({ id, alVolver }: { id: number; alVolver: () => void }) {
  const { datos, error, cargando } = useCarga<VistaEmpleadoConsulta>(`/consultas/empleados/${id}`, "No pudimos cargar el empleado.");

  return (
    <div className={estilos.detalle}>
      <div className={estilos.cabeceraDetalle}>
        <button type="button" className={gestion.botonSecundario} onClick={alVolver}>
          Volver a la lista
        </button>
      </div>
      {cargando && <p className={gestion.vacio} role="status">Cargando empleado…</p>}
      {error && <AlertaError texto={error} />}
      {datos && (
        <>
          <h2>{nombreCompleto(datos.nombres, datos.apellidos)}</h2>
          <Seccion titulo="Datos del empleado">
            <dl className={gestion.datos}>
              <Dato etiqueta="Tipo de documento" valor={datos.tipoDocumento} />
              <Dato etiqueta="Correo" valor={datos.correo} />
              <Dato etiqueta="Teléfono" valor={formatearTelefono(datos.telefono)} />
              <Dato etiqueta="Cargo" valor={datos.cargo} />
              <Dato etiqueta="Área" valor={datos.area} />
              <Dato etiqueta="Estado" valor={datos.estado === "ACTIVO" ? "Activo" : "Inactivo"} />
              <Dato etiqueta="Ingreso" valor={formatearFechaIso(datos.fechaIngreso)} />
              {datos.especialidad !== null && <Dato etiqueta="Especialidad" valor={datos.especialidad} />}
              {datos.habilitado !== null && <Dato etiqueta="Habilitado" valor={datos.habilitado ? "Sí" : "No"} />}
            </dl>
          </Seccion>
          {datos.especialidad !== null && <SeccionNivel id={id} />}
          {datos.especialidad !== null && <SeccionTickets titulo="Tickets atendidos" ruta={`/consultas/empleados/${id}/tickets`} />}
        </>
      )}
    </div>
  );
}
