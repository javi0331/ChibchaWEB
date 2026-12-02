"use client";

import Link from "next/link";
import { Icono } from "@/components/Icono";
import { useSesion } from "@/components/ContextoSesion";
import { menuDelRol } from "@/lib/menu";
import { etiquetaRol } from "@/lib/sesion";
import styles from "./inicio.module.css";

const DESCRIPCIONES: Record<string, string> = {
  "/dominios/nueva": "Solicita el registro o la transferencia de un dominio y sigue su estado.",
  "/dominios/bandeja": "Revisa todas las solicitudes de dominio y envíalas al registrador.",
  "/distribuidores": "Crea distribuidores, asocia clientes y revisa su categoría.",
  "/empleados": "Registra al personal y crea sus cuentas de acceso.",
};

export default function PaginaInicio() {
  const sesion = useSesion();
  const primerNombre = sesion.nombre.split(" ")[0];
  const accesos = menuDelRol(sesion.rol).filter((o) => o.clave !== "inicio");

  return (
    <div className={styles.inicio}>
      <section className={styles.bienvenida}>
        <h1>Hola, {primerNombre}</h1>
        <p>
          Ingresaste como <strong>{etiquetaRol(sesion.rol)}</strong>. Desde aquí llegas a las opciones de tu
          cuenta.
        </p>
      </section>

      <section className={styles.accesos} aria-label="Accesos rápidos">
        {accesos.map((opcion) =>
          opcion.ruta ? (
            <Link key={opcion.clave} href={opcion.ruta} className={styles.acceso}>
              <span className={styles.icono}>
                <Icono nombre={opcion.icono} tamanio={22} />
              </span>
              <strong>{opcion.etiqueta}</strong>
              <span className={styles.descripcion}>{DESCRIPCIONES[opcion.ruta]}</span>
            </Link>
          ) : (
            <div key={opcion.clave} className={`${styles.acceso} ${styles.inactivo}`} aria-disabled="true">
              <span className={styles.icono}>
                <Icono nombre={opcion.icono} tamanio={22} />
              </span>
              <strong>{opcion.etiqueta}</strong>
              <span className={styles.descripcion}>Próximamente</span>
            </div>
          ),
        )}
      </section>
    </div>
  );
}
