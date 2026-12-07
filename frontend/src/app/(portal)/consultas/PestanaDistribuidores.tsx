"use client";

import { useState, type FormEvent } from "react";
import { InsigniaTono } from "@/components/InsigniaTono";
import {
  validarPais,
  validarTexto,
  type VistaDetalleDistribuidorConsulta,
  type VistaDistribuidorConsulta,
} from "@/lib/consultas";
import { ETIQUETA_CATEGORIA, type CategoriaDistribuidor } from "@/lib/gestion";
import { formatearTelefono } from "@/lib/dominios";
import { formatearFechaIso } from "@/lib/dinero";
import { AccionesFiltro, AlertaError, CampoTexto, Dato, ListaConsulta, Seccion, TablaSimple } from "./Bloques";
import { SeccionLiquidaciones, SeccionPagos, SeccionTickets } from "./Secciones";
import { useCarga } from "./useCarga";
import gestion from "../gestion.module.css";
import estilos from "./consultas.module.css";

interface Filtros {
  razonSocial: string;
  nit: string;
  codigoPais: string;
  categoria: string;
}

const SIN_FILTROS: Filtros = { razonSocial: "", nit: "", codigoPais: "", categoria: "" };

type ErroresFiltros = Partial<Record<keyof Filtros, string>>;

function validar(filtros: Filtros): ErroresFiltros {
  const errores: ErroresFiltros = {};
  const razon = validarTexto(filtros.razonSocial, 120, "La razón social");
  const nit = validarTexto(filtros.nit, 20, "El NIT");
  const pais = validarPais(filtros.codigoPais);
  if (razon) errores.razonSocial = razon;
  if (nit) errores.nit = nit;
  if (pais) errores.codigoPais = pais;
  return errores;
}

function etiquetaCategoria(categoria: string): string {
  return ETIQUETA_CATEGORIA[categoria as CategoriaDistribuidor] ?? categoria;
}

export function PestanaDistribuidores() {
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
    return <DetalleDistribuidor id={seleccionado} alVolver={() => setSeleccionado(null)} />;
  }

  return (
    <div className={estilos.bloque}>
      <form className={gestion.filtros} onSubmit={buscar} noValidate aria-label="Filtros de distribuidores">
        <CampoTexto id="dis-razon" etiqueta="Razón social" valor={borrador.razonSocial} maximo={120} error={errores.razonSocial ?? null} alCambiar={(v) => setBorrador({ ...borrador, razonSocial: v })} />
        <CampoTexto id="dis-nit" etiqueta="NIT" valor={borrador.nit} maximo={20} error={errores.nit ?? null} alCambiar={(v) => setBorrador({ ...borrador, nit: v })} />
        <CampoTexto id="dis-pais" etiqueta="País (2 letras)" valor={borrador.codigoPais} maximo={2} error={errores.codigoPais ?? null} alCambiar={(v) => setBorrador({ ...borrador, codigoPais: v })} />
        <div className={gestion.campo}>
          <label htmlFor="dis-categoria">Categoría</label>
          <select id="dis-categoria" value={borrador.categoria} onChange={(e) => setBorrador({ ...borrador, categoria: e.target.value })}>
            <option value="">Todas</option>
            <option value="BASICO">Básico</option>
            <option value="PREMIUM">Premium</option>
          </select>
        </div>
        <AccionesFiltro alLimpiar={limpiar} />
      </form>
      <ListaConsulta<VistaDistribuidorConsulta>
        key={version}
        ruta="/consultas/distribuidores"
        parametros={{ ...aplicados }}
        descripcion="Distribuidores"
        clave={(d) => d.id}
        nombre={(d) => d.razonSocial}
        alSeleccionar={(d) => setSeleccionado(d.id)}
        columnas={[
          { titulo: "Razón social", celda: (d) => d.razonSocial },
          { titulo: "NIT", celda: (d) => d.nit },
          { titulo: "Ubicación", celda: (d) => `${d.ciudad}, ${d.codigoPais}` },
          { titulo: "Categoría", celda: (d) => etiquetaCategoria(d.categoria) },
          { titulo: "Estado", celda: (d) => <InsigniaTono tono={d.estado === "ACTIVO" ? "exito" : "neutro"} texto={d.estado === "ACTIVO" ? "Activo" : "Inactivo"} /> },
        ]}
      />
    </div>
  );
}

export function DetalleDistribuidor({ id, alVolver }: { id: number; alVolver: () => void }) {
  const { datos, error, cargando } = useCarga<VistaDetalleDistribuidorConsulta>(`/consultas/distribuidores/${id}`, "No pudimos cargar el distribuidor.");

  return (
    <div className={estilos.detalle}>
      <div className={estilos.cabeceraDetalle}>
        <button type="button" className={gestion.botonSecundario} onClick={alVolver}>
          Volver a la lista
        </button>
      </div>
      {cargando && <p className={gestion.vacio} role="status">Cargando distribuidor…</p>}
      {error && <AlertaError texto={error} />}
      {datos && (
        <>
          <h2>{datos.distribuidor.razonSocial}</h2>
          <Seccion titulo="Datos del distribuidor">
            <dl className={gestion.datos}>
              <Dato etiqueta="NIT" valor={datos.distribuidor.nit} />
              <Dato etiqueta="Contacto" valor={datos.distribuidor.nombreContacto} />
              <Dato etiqueta="Correo" valor={datos.distribuidor.correo} />
              <Dato etiqueta="Teléfono" valor={formatearTelefono(datos.distribuidor.telefono)} />
              <Dato etiqueta="Ubicación" valor={`${datos.distribuidor.ciudad}, ${datos.distribuidor.codigoPais}`} />
              <Dato etiqueta="Beneficiario del cheque" valor={datos.distribuidor.beneficiarioCheque} />
              <Dato etiqueta="Categoría" valor={etiquetaCategoria(datos.distribuidor.categoria)} />
              <Dato etiqueta="Vigencia de categoría" valor={formatearFechaIso(datos.distribuidor.fechaVigenciaCategoria)} />
              <Dato etiqueta="Clientes en cartera" valor={datos.distribuidor.totalClientes} />
              <Dato etiqueta="Dominios activos" valor={datos.distribuidor.totalDominiosActivos} />
            </dl>
          </Seccion>
          <Seccion titulo="Cartera de clientes">
            {datos.cartera.length === 0 ? (
              <p className={gestion.vacio}>La cartera no tiene clientes.</p>
            ) : (
              <TablaSimple
                descripcion="Cartera de clientes"
                filas={datos.cartera}
                clave={(c) => c.cliente.id}
                columnas={[
                  { titulo: "Cliente", celda: (c) => `${c.cliente.nombres} ${c.cliente.apellidos}` },
                  { titulo: "Correo", celda: (c) => c.cliente.correo },
                  { titulo: "Sitios web", celda: (c) => c.sitiosWeb.map((s) => s.sitio.nombre).join(", ") || "—" },
                  { titulo: "Estado", celda: (c) => (c.cliente.estado === "ACTIVO" ? "Activo" : "Inactivo") },
                ]}
              />
            )}
          </Seccion>
          <SeccionLiquidaciones ruta={`/consultas/distribuidores/${id}/liquidaciones`} />
          <SeccionPagos ruta={`/consultas/distribuidores/${id}/pagos`} />
          <SeccionTickets titulo="Tickets" ruta={`/consultas/distribuidores/${id}/tickets`} />
        </>
      )}
    </div>
  );
}
