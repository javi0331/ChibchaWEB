"use client";

import { useEffect, useState, useSyncExternalStore, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Icono } from "@/components/Icono";
import { Logo } from "@/components/Logo";
import { ErrorApi, llamarApi } from "@/lib/api";
import { borrarSesion, guardarSesion, leerSesion, type DatosSesion } from "@/lib/sesion";
import styles from "./login.module.css";

const PAQUETES = ["Chibcha-Plata", "Chibcha-Oro", "Chibcha-Platino"];
const AVISO_SESION = "Tu sesión venció o se cerró. Ingresa de nuevo para continuar.";

function suscribirSinCambios(): () => void {
  return () => {};
}

function leerMotivo(): string | null {
  return new URLSearchParams(window.location.search).get("motivo");
}

export default function PaginaInicioSesion() {
  const router = useRouter();
  const motivo = useSyncExternalStore(suscribirSinCambios, leerMotivo, () => null);
  const [correo, setCorreo] = useState("");
  const [contrasenia, setContrasenia] = useState("");
  const [mostrarContrasenia, setMostrarContrasenia] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [avisoDescartado, setAvisoDescartado] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const aviso = motivo === "sesion" && !avisoDescartado ? AVISO_SESION : null;

  useEffect(() => {
    if (leerMotivo() !== "sesion" && leerSesion()) {
      router.replace("/inicio");
    }
  }, [router]);

  async function ingresar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setAvisoDescartado(true);
    setEnviando(true);
    try {
      borrarSesion();
      const sesion = await llamarApi<DatosSesion>("/auth/login", {
        method: "POST",
        body: JSON.stringify({ correo: correo.trim(), contrasenia }),
      });
      guardarSesion(sesion);
      router.replace("/inicio");
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "Ocurrió un error inesperado. Inténtalo de nuevo.");
      setEnviando(false);
    }
  }

  return (
    <main className={styles.pagina}>
      <section className={styles.tarjeta}>
        <div className={styles.formulario}>
          <Logo variante="oscuro" />

          <header className={styles.encabezado}>
            <h1>Iniciar sesión</h1>
            <p>Ingresa con el correo y la contraseña de tu cuenta.</p>
          </header>

          <form onSubmit={ingresar} noValidate>
            <label className={styles.campo}>
              <span className={styles.etiqueta}>
                Correo electrónico <span className={styles.obligatorio}>*</span>
              </span>
              <span className={styles.entrada}>
                <Icono nombre="correo" tamanio={18} />
                <input
                  type="email"
                  name="correo"
                  autoComplete="username"
                  placeholder="tucorreo@ejemplo.com"
                  value={correo}
                  onChange={(e) => setCorreo(e.target.value)}
                  required
                />
              </span>
            </label>

            <label className={styles.campo}>
              <span className={styles.etiqueta}>
                Contraseña <span className={styles.obligatorio}>*</span>
              </span>
              <span className={styles.entrada}>
                <Icono nombre="candado" tamanio={18} />
                <input
                  type={mostrarContrasenia ? "text" : "password"}
                  name="contrasenia"
                  autoComplete="current-password"
                  placeholder="••••••••••"
                  value={contrasenia}
                  onChange={(e) => setContrasenia(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className={styles.verContrasenia}
                  onClick={() => setMostrarContrasenia((v) => !v)}
                  aria-label={mostrarContrasenia ? "Ocultar contraseña" : "Mostrar contraseña"}
                >
                  <Icono nombre={mostrarContrasenia ? "ojoTachado" : "ojo"} tamanio={18} />
                </button>
              </span>
            </label>

            {error && (
              <div className={styles.alertaError} role="alert">
                <Icono nombre="alerta" tamanio={20} />
                <span>{error}</span>
              </div>
            )}

            {aviso && !error && (
              <div className={styles.alertaInfo} role="status">
                <Icono nombre="informacion" tamanio={20} />
                <span>{aviso}</span>
              </div>
            )}

            <div className={styles.avisoBloqueo}>
              <Icono nombre="candado" tamanio={20} />
              <span>
                Por seguridad, después de 5 intentos fallidos seguidos la cuenta se bloquea durante 15
                minutos. También puedes desbloquearla recuperando tu contraseña.
              </span>
            </div>

            <div className={styles.olvido}>
              <Link href="/recuperar">¿Olvidaste tu contraseña?</Link>
            </div>

            <button type="submit" className={styles.botonIngresar} disabled={enviando}>
              {enviando ? "Ingresando…" : "Ingresar"}
            </button>
          </form>

          <p className={styles.registro}>
            ¿Aún no tienes cuenta? <Link href="/registro">Crear cuenta de cliente</Link>
          </p>

          <footer className={styles.pie}>© 2026 ChibchaWEB · Sugamuxi, Boyacá</footer>
        </div>

        <aside className={styles.panel}>
          <div className={styles.panelContenido}>
            <h2>Hospedaje web para Colombia y la región</h2>
            <p>Administra tus sitios web, dominios, pagos y solicitudes de soporte desde un solo lugar.</p>
            <ul className={styles.chips}>
              {PAQUETES.map((paquete) => (
                <li key={paquete}>{paquete}</li>
              ))}
            </ul>
            <p className={styles.cifrado}>
              <Icono nombre="candado" tamanio={20} />
              Conexión cifrada (TLS 1.2 o superior)
            </p>
          </div>
        </aside>
      </section>
    </main>
  );
}
