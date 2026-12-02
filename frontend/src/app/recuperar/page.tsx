"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { Icono } from "@/components/Icono";
import { Logo } from "@/components/Logo";
import { ErrorApi } from "@/lib/api";
import { solicitarRecuperacion, type RespuestaRecuperacion } from "@/lib/autenticacion";
import styles from "./recuperar.module.css";

export default function PaginaRecuperacion() {
  const [correo, setCorreo] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [respuesta, setRespuesta] = useState<RespuestaRecuperacion | null>(null);
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setRespuesta(null);
    if (!correo.trim()) {
      setError("Escribe el correo con el que ingresas.");
      return;
    }
    setEnviando(true);
    try {
      setRespuesta(await solicitarRecuperacion(correo.trim()));
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "Ocurrió un error inesperado. Inténtalo de nuevo.");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <main className={styles.pagina}>
      <section className={styles.tarjeta}>
        <Logo variante="oscuro" />

        <ol className={styles.pasos}>
          <li className={styles.pasoActivo}>1 Solicitar</li>
          <li>2 Abrir el enlace</li>
          <li>3 Restablecer</li>
        </ol>

        <header className={styles.encabezado}>
          <h1>Solicitar enlace de recuperación</h1>
          <p>Escribe el correo con el que ingresas. Si corresponde a una cuenta, te enviaremos un enlace.</p>
        </header>

        <form className={styles.formulario} onSubmit={enviar} noValidate>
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

          <button type="submit" className={styles.boton} disabled={enviando}>
            <Icono nombre="enviar" tamanio={18} />
            {enviando ? "Enviando…" : "Enviar enlace"}
          </button>
        </form>

        {error && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{error}</span>
          </div>
        )}

        {respuesta && (
          <div className={styles.alertaExito} role="status">
            <Icono nombre="informacion" tamanio={20} />
            <span>
              {respuesta.mensaje}
              {respuesta.enlace && (
                <>
                  <br />
                  <a className={styles.enlaceRecuperacion} href={respuesta.enlace}>
                    {respuesta.enlace}
                  </a>
                </>
              )}
            </span>
          </div>
        )}

        <div className={styles.alertaInfo}>
          <Icono nombre="informacion" tamanio={20} />
          <span>
            El enlace es de un solo uso y vence a los 30 minutos. Por seguridad, el mensaje es el mismo
            exista o no la cuenta.
          </span>
        </div>

        <Link href="/login" className={styles.volver}>
          Volver al inicio de sesión
        </Link>
      </section>
    </main>
  );
}
