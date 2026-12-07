"use client";

import { useState } from "react";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { ETIQUETA_PESTANA, alcanceDeConsulta, type PestanaConsulta } from "@/lib/consultas";
import { PestanaClientes } from "./PestanaClientes";
import { PestanaDistribuidores } from "./PestanaDistribuidores";
import { PestanaEmpleados } from "./PestanaEmpleados";
import gestion from "../gestion.module.css";
import estilos from "./consultas.module.css";

export default function PaginaConsultas() {
  const sesion = useSesion();
  const alcance = alcanceDeConsulta(sesion);
  const [elegida, setElegida] = useState<PestanaConsulta>("clientes");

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
            : "Consulta los clientes de tu cartera, sus sitios web y dominios."}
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
      </div>
    </section>
  );
}
