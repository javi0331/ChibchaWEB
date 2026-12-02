"use client";

import { useEffect, useSyncExternalStore, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Icono } from "@/components/Icono";
import { Logo } from "@/components/Logo";
import { ErrorApi } from "@/lib/api";
import { evaluarContrasenia, restablecerContrasenia } from "@/lib/autenticacion";
import styles from "../recuperar/recuperar.module.css";

function suscribirSinCambios(): () => void {
  return () => {};
}

let tokenGuardado = "";

function leerToken(): string {
  if (!tokenGuardado) {
    tokenGuardado = new URLSearchParams(window.location.hash.replace(/^#/, "")).get("token") ?? "";
  }
  return tokenGuardado;
}

export default function PaginaRestablecer() {
  const router = useRouter();
  const token = useSyncExternalStore(suscribirSinCambios, leerToken, () => "");

  useEffect(() => {
    if (token && window.location.hash) {
      window.history.replaceState(null, "", window.location.pathname + window.location.search);
    }
  }, [token]);

  const [contrasenia, setContrasenia] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [mostrar, setMostrar] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const reglas = evaluarContrasenia(contrasenia);
  const coinciden = confirmacion.length > 0 && contrasenia === confirmacion;
  const tipo = mostrar ? "text" : "password";

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    if (!token) {
      setError("El enlace no es válido. Solicita uno nuevo.");
      return;
    }
    if (!reglas.longitud || !reglas.composicion) {
      setError("La contraseña no cumple la política indicada.");
      return;
    }
    if (!coinciden) {
      setError("Las contraseñas no coinciden.");
      return;
    }
    setEnviando(true);
    try {
      await restablecerContrasenia(token, contrasenia);
      router.replace("/login");
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "Ocurrió un error inesperado. Inténtalo de nuevo.");
      setEnviando(false);
    }
  }

  return (
    <main className={styles.pagina}>
      <section className={styles.tarjeta}>
        <Logo variante="oscuro" />

        <ol className={styles.pasos}>
          <li className={styles.pasoHecho}>1 Solicitar</li>
          <li className={styles.pasoHecho}>2 Abrir el enlace</li>
          <li className={styles.pasoActivo}>3 Restablecer</li>
        </ol>

        <header className={styles.encabezado}>
          <h1>Nueva contraseña</h1>
          <p>Elige la nueva contraseña de tu cuenta.</p>
        </header>

        {!token && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>
              El enlace no es válido o está incompleto. <Link href="/recuperar">Solicita uno nuevo</Link>.
            </span>
          </div>
        )}

        <form className={styles.formulario} onSubmit={guardar} noValidate>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Nueva contraseña <span className={styles.obligatorio}>*</span>
            </span>
            <span className={styles.entrada}>
              <Icono nombre="candado" tamanio={18} />
              <input
                type={tipo}
                name="nuevaContrasenia"
                autoComplete="new-password"
                value={contrasenia}
                onChange={(e) => setContrasenia(e.target.value)}
                required
              />
              <button
                type="button"
                className={styles.verContrasenia}
                onClick={() => setMostrar((v) => !v)}
                aria-label={mostrar ? "Ocultar contraseña" : "Mostrar contraseña"}
              >
                <Icono nombre={mostrar ? "ojoTachado" : "ojo"} tamanio={18} />
              </button>
            </span>
          </label>

          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Confirmar contraseña <span className={styles.obligatorio}>*</span>
            </span>
            <span className={`${styles.entrada} ${coinciden ? styles.entradaOk : ""}`}>
              <Icono nombre="candado" tamanio={18} />
              <input
                type={tipo}
                name="confirmacion"
                autoComplete="new-password"
                value={confirmacion}
                onChange={(e) => setConfirmacion(e.target.value)}
                required
              />
            </span>
            {confirmacion.length > 0 && (
              <span className={`${styles.ayuda} ${coinciden ? styles.ayudaOk : styles.ayudaError}`}>
                {coinciden ? "Las contraseñas coinciden" : "Las contraseñas no coinciden"}
              </span>
            )}
          </label>

          <ul className={styles.reglas}>
            <li className={reglas.longitud ? styles.reglaOk : ""}>Entre 10 y 128 caracteres</li>
            <li className={reglas.composicion ? styles.reglaOk : ""}>
              Al menos una mayúscula, una minúscula y un número
            </li>
          </ul>

          {error && (
            <div className={styles.alertaError} role="alert">
              <Icono nombre="alerta" tamanio={20} />
              <span>{error}</span>
            </div>
          )}

          <button type="submit" className={styles.boton} disabled={enviando}>
            {enviando ? "Guardando…" : "Guardar contraseña"}
          </button>
          <p className={styles.nota}>
            Al guardar se desbloquea la cuenta si estaba bloqueada y el enlace deja de servir.
          </p>
        </form>

        <Link href="/login" className={styles.volver}>
          Volver al inicio de sesión
        </Link>
      </section>
    </main>
  );
}
