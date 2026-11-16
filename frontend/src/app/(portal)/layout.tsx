"use client";

import { useCallback, useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { BarraLateral } from "@/components/BarraLateral";
import { BarraSuperior } from "@/components/BarraSuperior";
import { ContextoSesion } from "@/components/ContextoSesion";
import { llamarApi } from "@/lib/api";
import { borrarSesion, guardarSesion, leerSesion, useSesionGuardada, type DatosSesion } from "@/lib/sesion";
import styles from "./portal.module.css";

export default function LayoutPortal({ children }: { children: ReactNode }) {
  const router = useRouter();
  const sesion = useSesionGuardada();

  useEffect(() => {
    if (sesion === null) {
      router.replace("/login");
    }
  }, [sesion, router]);

  useEffect(() => {
    if (!leerSesion()) return;
    llamarApi<DatosSesion>("/auth/sesion")
      .then((vigente) => {
        const guardada = leerSesion();
        if (guardada) guardarSesion({ ...guardada, ...vigente, vencimiento: guardada.vencimiento });
      })
      .catch(() => {});
  }, []);

  const cerrarSesion = useCallback(async () => {
    try {
      await llamarApi<void>("/auth/logout", { method: "POST" });
    } catch {}
    borrarSesion();
    router.replace("/login");
  }, [router]);

  if (!sesion) {
    return <div className={styles.cargando} aria-busy="true" />;
  }

  return (
    <ContextoSesion.Provider value={sesion}>
      <div className={styles.portal}>
        <BarraLateral rol={sesion.rol} alCerrarSesion={cerrarSesion} />
        <div className={styles.principal}>
          <BarraSuperior sesion={sesion} alCerrarSesion={cerrarSesion} />
          <main className={styles.contenido}>{children}</main>
        </div>
      </div>
    </ContextoSesion.Provider>
  );
}
