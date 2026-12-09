"use client";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { ETIQUETA_PESTANA, alcanceDeConsulta, type PestanaConsulta } from "@/lib/consultas";
import { PestanaClientes } from "./PestanaClientes";
import { PestanaDistribuidores } from "./PestanaDistribuidores";
import { PestanaEmpleados } from "./PestanaEmpleados";
import { SeccionLiquidaciones, SeccionPagos, SeccionTickets } from "./Secciones";
import gestion from "../gestion.module.css";
import estilos from "./consultas.module.css";

const PESTANA_POR_PARAMETRO: Record<string, PestanaConsulta> = {
  clientes: "clientes",
  pagos: "misPagos",
  tickets: "misTickets",
  liquidaciones: "misLiquidaciones",
};

export default function PaginaConsultas() {
  return (
    <Suspense fallback={null}>
      <ContenidoConsultas />
    </Suspense>
  );
}

function ContenidoConsultas() {
  const parametro = useSearchParams().get("pestana") ?? "";
  return <ConsultasConPestana key={parametro} inicial={PESTANA_POR_PARAMETRO[parametro] ?? "clientes"} />;
}

function ConsultasConPestana({ inicial }: { inicial: PestanaConsulta }) {
  const sesion = useSesion();
  const alcance = alcanceDeConsulta(sesion);
  const [elegida, setElegida] = useState<PestanaConsulta>(inicial);

  if (alcance.pestanas.length === 0) {
    return <AccesoDenegado titulo="Consultas" />;
  }

  const activa = alcance.pestanas.includes(elegida) ? elegida : alcance.pestanas[0];

  return (
    <section className={gestion.tarjeta}>
      <header className={gestion.encabezado}>
        <h1>{alcance.esPersonal ? "Consultas" : "Mi cartera"}</h1>
        <p>
          {alcance.esPersonal
            ? "Busca clientes, empleados y distribuidores y revisa su detalle. Las tarjetas se muestran enmascaradas."
            : "Consulta los clientes de tu cartera, sus sitios web y dominios, y tus propios pagos, tickets y liquidaciones."}
        </p>
      </header>

      {alcance.pestanas.length > 1 && (
        <div className={estilos.pestanas} role="tablist" aria-label="Tipo de consulta">
          {alcance.pestanas.map((pestana) => (
            <button
              key={pestana}
              type="button"
              role="tab"
              id={`pestana-${pestana}`}
              aria-selected={activa === pestana}
              aria-controls="panel-consulta"
              className={`${estilos.pestana} ${activa === pestana ? estilos.pestanaActiva : ""}`}
              onClick={() => setElegida(pestana)}
            >
              {ETIQUETA_PESTANA[pestana]}
            </button>
          ))}
        </div>
      )}

      <div id="panel-consulta" role={alcance.pestanas.length > 1 ? "tabpanel" : undefined} aria-labelledby={alcance.pestanas.length > 1 ? `pestana-${activa}` : undefined}>
        {activa === "clientes" && <PestanaClientes esPersonal={alcance.esPersonal} />}
        {activa === "empleados" && <PestanaEmpleados />}
        {activa === "distribuidores" && <PestanaDistribuidores />}
        {activa === "misPagos" && <SeccionPagos ruta="/consultas/mis-pagos" />}
        {activa === "misTickets" && <SeccionTickets ruta="/consultas/mis-tickets" titulo="Mis tickets" />}
        {activa === "misLiquidaciones" && <SeccionLiquidaciones ruta="/consultas/mis-liquidaciones" />}
      </div>
    </section>
  );
}
