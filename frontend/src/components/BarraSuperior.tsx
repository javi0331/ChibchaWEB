"use client";

import { useEffect, useRef, useState } from "react";
import { usePathname } from "next/navigation";
import { Icono } from "./Icono";
import { migasDeRuta } from "@/lib/menu";
import { etiquetaRol, iniciales, type DatosSesion } from "@/lib/sesion";
import styles from "./BarraSuperior.module.css";

interface PropiedadesBarraSuperior {
  sesion: DatosSesion;
  alCerrarSesion: () => void;
}

export function BarraSuperior({ sesion, alCerrarSesion }: PropiedadesBarraSuperior) {
  const migas = migasDeRuta(usePathname());
  const [menuAbierto, setMenuAbierto] = useState(false);
  const contenedor = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!menuAbierto) return;
    function cerrarAlHacerClicFuera(evento: MouseEvent) {
      if (!contenedor.current?.contains(evento.target as Node)) setMenuAbierto(false);
    }
    document.addEventListener("mousedown", cerrarAlHacerClicFuera);
    return () => document.removeEventListener("mousedown", cerrarAlHacerClicFuera);
  }, [menuAbierto]);

  return (
    <header className={styles.barra}>
      <nav className={styles.migas} aria-label="Ruta de navegación">
        <Icono nombre="buscar" tamanio={20} className={styles.lupa} />
        <ol>
          {migas.map((miga, indice) => {
            const ultima = indice === migas.length - 1;
            return (
              <li key={miga} className={ultima ? styles.migaActual : undefined} aria-current={ultima ? "page" : undefined}>
                {miga}
              </li>
            );
          })}
        </ol>
      </nav>

      <div className={styles.acciones}>
        <button type="button" className={styles.campana} aria-label="Notificaciones">
          <Icono nombre="campana" tamanio={20} />
          <span className={styles.punto} />
        </button>

        <div className={styles.usuario} ref={contenedor}>
          <button
            type="button"
            className={styles.botonUsuario}
            onClick={() => setMenuAbierto((v) => !v)}
            aria-expanded={menuAbierto}
            aria-haspopup="menu"
          >
            <span className={styles.avatar}>{iniciales(sesion.nombre)}</span>
            <span className={styles.datos}>
              <span className={styles.nombre}>{sesion.nombre}</span>
              <span className={styles.rol}>{etiquetaRol(sesion.rol)}</span>
            </span>
            <Icono nombre="flechaAbajo" tamanio={18} />
          </button>
          {menuAbierto && (
            <div className={styles.menu} role="menu">
              <div className={styles.menuCabecera}>
                <strong>{sesion.nombreCompleto}</strong>
                <span>{sesion.correo}</span>
              </div>
              <button type="button" role="menuitem" onClick={alCerrarSesion}>
                <Icono nombre="salir" tamanio={18} />
                Cerrar sesión
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
