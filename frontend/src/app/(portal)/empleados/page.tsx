"use client";

import { useState } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { tieneAlgunRol } from "@/lib/sesion";
import { FormularioEmpleado } from "./FormularioEmpleado";
import { ListaEmpleados } from "./ListaEmpleados";
import styles from "../gestion.module.css";

export default function PaginaEmpleados() {
  const sesion = useSesion();
  const [version, setVersion] = useState(0);

  if (!tieneAlgunRol(sesion, "ADMINISTRADOR")) {
    return <EnConstruccion titulo="Empleados" detalle="" rolRequerido="ADMINISTRADOR" />;
  }

  return (
    <div className={styles.pagina}>
      <FormularioEmpleado alCrear={() => setVersion((v) => v + 1)} />
      <ListaEmpleados version={version} />
    </div>
  );
}
