"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Icono } from "./Icono";
import { Logo } from "./Logo";
import { menuDelRol } from "@/lib/menu";
import type { Rol } from "@/lib/sesion";
import styles from "./BarraLateral.module.css";

interface PropiedadesBarraLateral {
  rol: Rol;
  alCerrarSesion: () => void;
}

export function BarraLateral({ rol, alCerrarSesion }: PropiedadesBarraLateral) {
  const rutaActual = usePathname();
  const opciones = menuDelRol(rol);

  return (
    <nav className={styles.barra} aria-label="Menú principal">
      <div className={styles.logo}>
        <Logo variante="claro" subtitulo="Portal de autoservicio" />
      </div>

      <ul className={styles.lista}>
        {opciones.map((opcion) => {
          if (!opcion.ruta) {
            return (
              <li key={opcion.clave}>
                <span className={`${styles.opcion} ${styles.deshabilitada}`} aria-disabled="true">
                  <Icono nombre={opcion.icono} />
                  <span className={styles.textos}>
                    <span className={styles.etiqueta}>{opcion.etiqueta}</span>
                    <span className={styles.proximamente}>Próximamente</span>
                  </span>
                </span>
              </li>
            );
          }
          const raiz = "/" + opcion.ruta.split("/")[1];
          const activa = rutaActual === opcion.ruta || rutaActual.startsWith(raiz + "/") || rutaActual === raiz;
          return (
            <li key={opcion.clave}>
              <Link
                href={opcion.ruta}
                className={`${styles.opcion} ${activa ? styles.activa : ""}`}
                aria-current={activa ? "page" : undefined}
              >
                <Icono nombre={opcion.icono} />
                <span className={styles.etiqueta}>{opcion.etiqueta}</span>
              </Link>
            </li>
          );
        })}
      </ul>

      <div className={styles.separador} />

      <button type="button" className={`${styles.opcion} ${styles.salir}`} onClick={alCerrarSesion}>
        <Icono nombre="salir" />
        <span className={styles.etiqueta}>Cerrar sesión</span>
      </button>
    </nav>
  );
}
