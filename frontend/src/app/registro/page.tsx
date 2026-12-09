"use client";

import { useState, type FormEvent, type ReactNode } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Icono } from "@/components/Icono";
import { Logo } from "@/components/Logo";
import { ErrorApi } from "@/lib/api";
import { AYUDAS, ayudaFranquicia } from "@/lib/ayudasFormulario";
import {
  VERSION_POLITICA,
  detectarFranquicia,
  evaluarContrasenia,
  normalizarNumeroTarjeta,
  pasaLuhn,
  registrarCliente,
} from "@/lib/autenticacion";
import styles from "./registro.module.css";

const TIPOS_DOCUMENTO = [
  { valor: "CC", etiqueta: "Cédula de ciudadanía (CC)" },
  { valor: "CE", etiqueta: "Cédula de extranjería (CE)" },
  { valor: "NIT", etiqueta: "NIT" },
  { valor: "PASAPORTE", etiqueta: "Pasaporte" },
];

const PAISES = [
  { valor: "CO", etiqueta: "Colombia (CO)" },
  { valor: "EC", etiqueta: "Ecuador (EC)" },
  { valor: "PE", etiqueta: "Perú (PE)" },
  { valor: "VE", etiqueta: "Venezuela (VE)" },
  { valor: "PA", etiqueta: "Panamá (PA)" },
  { valor: "MX", etiqueta: "México (MX)" },
  { valor: "US", etiqueta: "Estados Unidos (US)" },
  { valor: "ES", etiqueta: "España (ES)" },
];

const MESES = Array.from({ length: 12 }, (_, i) => i + 1);

interface Formulario {
  tipoDocumento: string;
  numeroDocumento: string;
  telefono: string;
  nombres: string;
  apellidos: string;
  correo: string;
  lineaDireccion: string;
  codigoPais: string;
  region: string;
  ciudad: string;
  codigoPostal: string;
  numeroTarjeta: string;
  mes: string;
  anio: string;
  nombreTitular: string;
  contrasenia: string;
  confirmacion: string;
  aceptada: boolean;
}

const INICIAL: Formulario = {
  tipoDocumento: "CC",
  numeroDocumento: "",
  telefono: "",
  nombres: "",
  apellidos: "",
  correo: "",
  lineaDireccion: "",
  codigoPais: "CO",
  region: "",
  ciudad: "",
  codigoPostal: "",
  numeroTarjeta: "",
  mes: "",
  anio: "",
  nombreTitular: "",
  contrasenia: "",
  confirmacion: "",
  aceptada: false,
};

type Errores = Partial<Record<keyof Formulario, string>>;

function validar(f: Formulario, anioActual: number, mesActual: number): Errores {
  const e: Errores = {};
  const obligatorio = "Campo obligatorio.";
  if (!f.numeroDocumento.trim()) e.numeroDocumento = obligatorio;
  if (!f.telefono.trim()) e.telefono = obligatorio;
  if (!f.nombres.trim()) e.nombres = obligatorio;
  if (!f.apellidos.trim()) e.apellidos = obligatorio;
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(f.correo.trim())) e.correo = "Escribe un correo válido.";
  if (!f.lineaDireccion.trim()) e.lineaDireccion = obligatorio;
  if (!f.region.trim()) e.region = obligatorio;
  if (!f.ciudad.trim()) e.ciudad = obligatorio;
  if (!f.nombreTitular.trim()) e.nombreTitular = obligatorio;

  const numero = normalizarNumeroTarjeta(f.numeroTarjeta);
  if (!/^\d+$/.test(numero)) e.numeroTarjeta = "Solo dígitos.";
  else if (!detectarFranquicia(numero)) e.numeroTarjeta = "Prefijo no válido: solo VISA, MASTERCARD o DINERS.";
  else if (numero.length < 13 || numero.length > 16) e.numeroTarjeta = "Longitud no válida (13 a 16 dígitos).";
  else if (!pasaLuhn(numero)) e.numeroTarjeta = "El número de tarjeta no es válido.";

  if (!f.mes || !f.anio) {
    e.mes = obligatorio;
  } else if (Number(f.anio) < anioActual || (Number(f.anio) === anioActual && Number(f.mes) < mesActual)) {
    e.mes = "La tarjeta está vencida.";
  }

  const reglas = evaluarContrasenia(f.contrasenia);
  if (!reglas.longitud || !reglas.composicion) {
    e.contrasenia = "De 10 a 128 caracteres con mayúscula, minúscula y número.";
  }
  if (f.contrasenia !== f.confirmacion) e.confirmacion = "Las contraseñas no coinciden.";
  if (!f.aceptada) e.aceptada = "Debes aceptar la política de tratamiento de datos.";
  return e;
}

interface PropiedadesCampo {
  etiqueta: string;
  obligatorio?: boolean;
  error?: string;
  ayuda?: ReactNode;
  clase?: string;
  children: ReactNode;
}

function Campo({ etiqueta, obligatorio = true, error, ayuda, clase, children }: PropiedadesCampo) {
  return (
    <label className={`${styles.campo} ${clase ?? ""}`}>
      <span className={styles.etiqueta}>
        {etiqueta} {obligatorio && <span className={styles.obligatorio}>*</span>}
      </span>
      {children}
      {error ? (
        <span className={styles.mensajeError}>{error}</span>
      ) : (
        ayuda && <span className={styles.ayuda}>{ayuda}</span>
      )}
    </label>
  );
}

export default function PaginaRegistro() {
  const router = useRouter();
  const [f, setF] = useState<Formulario>(INICIAL);
  const [errores, setErrores] = useState<Errores>({});
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [registrado, setRegistrado] = useState<"creado" | "pendiente" | null>(null);

  const anioActual = new Date().getFullYear();
  const anios = Array.from({ length: 13 }, (_, i) => anioActual + i);
  const franquicia = detectarFranquicia(normalizarNumeroTarjeta(f.numeroTarjeta));

  function cambiar<K extends keyof Formulario>(campo: K, valor: Formulario[K]) {
    setF((actual) => ({ ...actual, [campo]: valor }));
  }

  function clase(campo: keyof Formulario): string {
    return `${styles.control} ${errores[campo] ? styles.controlError : ""}`;
  }

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setErrorGeneral(null);
    const ahora = new Date();
    const encontrados = validar(f, ahora.getFullYear(), ahora.getMonth() + 1);
    setErrores(encontrados);
    if (Object.keys(encontrados).length > 0) {
      setErrorGeneral("Revisa los campos marcados antes de crear la cuenta.");
      return;
    }
    const numero = normalizarNumeroTarjeta(f.numeroTarjeta);
    setEnviando(true);
    try {
      const resultado = await registrarCliente({
        tipoDocumento: f.tipoDocumento,
        numeroDocumento: f.numeroDocumento.trim(),
        nombres: f.nombres.trim(),
        apellidos: f.apellidos.trim(),
        correo: f.correo.trim(),
        telefono: f.telefono.trim(),
        direccion: {
          lineaDireccion: f.lineaDireccion.trim(),
          ciudad: f.ciudad.trim(),
          region: f.region.trim(),
          codigoPostal: f.codigoPostal.trim(),
          codigoPais: f.codigoPais,
        },
        tarjeta: {
          franquicia: detectarFranquicia(numero)!,
          numero,
          nombreTitular: f.nombreTitular.trim(),
          mesVencimiento: Number(f.mes),
          anioVencimiento: Number(f.anio),
        },
        autorizacion: { versionPolitica: VERSION_POLITICA, aceptada: true },
        contrasenia: f.contrasenia,
      });
      setF(INICIAL);
      setRegistrado(resultado.pendiente ? "pendiente" : "creado");
    } catch (e) {
      setErrorGeneral(e instanceof ErrorApi ? e.message : "Ocurrió un error inesperado. Inténtalo de nuevo.");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <main className={styles.pagina}>
      <section className={styles.tarjeta}>
        <div className={styles.cabecera}>
          <Logo variante="oscuro" />
          <span>
            ¿Ya tienes cuenta? <Link href="/login">Iniciar sesión</Link>
          </span>
        </div>

        <div className={styles.cuerpo}>
          <form className={styles.formulario} onSubmit={enviar} noValidate autoComplete="off">
            <h1>Registro de cliente</h1>
            <p className={styles.subtitulo}>
              Los campos con * son obligatorios. La dirección y la tarjeta se validan antes de guardar.
            </p>

            {registrado === "pendiente" ? (
              <div className={styles.alertaExito} role="status">
                <span>
                  Recibimos tu registro, pero el servicio de datos no está disponible en este momento. Quedó
                  guardado como pendiente y se completará automáticamente cuando el servicio se restablezca. Podrás iniciar sesión con tu correo y contraseña cuando el registro se confirme.
                </span>
                <button type="button" className={styles.botonPrimario} onClick={() => router.replace("/login")}>
                  Volver al inicio
                </button>
              </div>
            ) : registrado === "creado" ? (
              <div className={styles.alertaExito} role="status">
                <span>Tu cuenta fue creada. Ya puedes iniciar sesión con tu correo y contraseña.</span>
                <button type="button" className={styles.botonPrimario} onClick={() => router.replace("/login")}>
                  Ir a iniciar sesión
                </button>
              </div>
            ) : (
              <>
                <h2 className={styles.seccion}>Datos personales</h2>
                <div className={styles.rejilla}>
                  <Campo etiqueta="Tipo de documento">
                    <select
                      className={styles.control}
                      value={f.tipoDocumento}
                      onChange={(e) => cambiar("tipoDocumento", e.target.value)}
                    >
                      {TIPOS_DOCUMENTO.map((t) => (
                        <option key={t.valor} value={t.valor}>
                          {t.etiqueta}
                        </option>
                      ))}
                    </select>
                  </Campo>
                  <Campo etiqueta="Número de documento" error={errores.numeroDocumento}>
                    <input
                      className={clase("numeroDocumento")}
                      value={f.numeroDocumento}
                      onChange={(e) => cambiar("numeroDocumento", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Teléfono" error={errores.telefono} ayuda={AYUDAS.telefono}>
                    <input
                      className={clase("telefono")}
                      type="tel"
                      placeholder={AYUDAS.telefonoEjemplo}
                      value={f.telefono}
                      onChange={(e) => cambiar("telefono", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Nombres" error={errores.nombres}>
                    <input
                      className={clase("nombres")}
                      value={f.nombres}
                      onChange={(e) => cambiar("nombres", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Apellidos" error={errores.apellidos}>
                    <input
                      className={clase("apellidos")}
                      value={f.apellidos}
                      onChange={(e) => cambiar("apellidos", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Correo electrónico" error={errores.correo} ayuda={AYUDAS.correo}>
                    <input
                      className={clase("correo")}
                      type="email"
                      autoComplete="username"
                      value={f.correo}
                      onChange={(e) => cambiar("correo", e.target.value)}
                    />
                  </Campo>
                </div>

                <h2 className={styles.seccion}>Dirección</h2>
                <div className={styles.rejilla}>
                  <Campo etiqueta="Dirección" error={errores.lineaDireccion} clase={styles.ancho2}>
                    <input
                      className={clase("lineaDireccion")}
                      value={f.lineaDireccion}
                      onChange={(e) => cambiar("lineaDireccion", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="País">
                    <select
                      className={styles.control}
                      value={f.codigoPais}
                      onChange={(e) => cambiar("codigoPais", e.target.value)}
                    >
                      {PAISES.map((p) => (
                        <option key={p.valor} value={p.valor}>
                          {p.etiqueta}
                        </option>
                      ))}
                    </select>
                  </Campo>
                  <Campo etiqueta="Departamento / región" error={errores.region}>
                    <input
                      className={clase("region")}
                      value={f.region}
                      onChange={(e) => cambiar("region", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Ciudad / municipio" error={errores.ciudad}>
                    <input
                      className={clase("ciudad")}
                      value={f.ciudad}
                      onChange={(e) => cambiar("ciudad", e.target.value)}
                    />
                  </Campo>
                  <Campo
                    etiqueta="Código postal"
                    obligatorio={false}
                    ayuda={AYUDAS.codigoPostal}
                  >
                    <input
                      className={styles.control}
                      value={f.codigoPostal}
                      onChange={(e) => cambiar("codigoPostal", e.target.value)}
                    />
                  </Campo>
                </div>

                <h2 className={styles.seccion}>Medio de pago</h2>
                <div className={styles.rejilla}>
                  <Campo
                    etiqueta="Número de tarjeta"
                    error={errores.numeroTarjeta}
                    ayuda={ayudaFranquicia(franquicia)}
                  >
                    <input
                      className={clase("numeroTarjeta")}
                      type="text"
                      inputMode="numeric"
                      autoComplete="off"
                      placeholder={AYUDAS.numeroTarjetaEjemplo}
                      value={f.numeroTarjeta}
                      onChange={(e) => cambiar("numeroTarjeta", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Mes de vencimiento" error={errores.mes}>
                    <select
                      className={clase("mes")}
                      autoComplete="off"
                      value={f.mes}
                      onChange={(e) => cambiar("mes", e.target.value)}
                    >
                      <option value="">Mes</option>
                      {MESES.map((m) => (
                        <option key={m} value={m}>
                          {String(m).padStart(2, "0")}
                        </option>
                      ))}
                    </select>
                  </Campo>
                  <Campo etiqueta="Año de vencimiento">
                    <select
                      className={clase("mes")}
                      autoComplete="off"
                      value={f.anio}
                      onChange={(e) => cambiar("anio", e.target.value)}
                    >
                      <option value="">Año</option>
                      {anios.map((a) => (
                        <option key={a} value={a}>
                          {a}
                        </option>
                      ))}
                    </select>
                  </Campo>
                  <Campo
                    etiqueta="Nombre del titular (como aparece en la tarjeta)"
                    error={errores.nombreTitular}
                    clase={styles.ancho2}
                  >
                    <input
                      className={clase("nombreTitular")}
                      autoComplete="off"
                      value={f.nombreTitular}
                      onChange={(e) => cambiar("nombreTitular", e.target.value)}
                    />
                  </Campo>
                </div>
                <p className={styles.nota}>
                  <Icono nombre="candado" tamanio={16} />
                  El número se cifra antes de guardarse y solo se mostrará con los últimos 4 dígitos. No se
                  solicita ni se guarda el código de seguridad.
                </p>

                <h2 className={styles.seccion}>Cuenta de acceso</h2>
                <div className={styles.rejilla}>
                  <Campo etiqueta="Contraseña" error={errores.contrasenia} ayuda="10 a 128 caracteres">
                    <input
                      className={clase("contrasenia")}
                      type="password"
                      autoComplete="new-password"
                      value={f.contrasenia}
                      onChange={(e) => cambiar("contrasenia", e.target.value)}
                    />
                  </Campo>
                  <Campo etiqueta="Confirmar contraseña" error={errores.confirmacion}>
                    <input
                      className={clase("confirmacion")}
                      type="password"
                      autoComplete="new-password"
                      value={f.confirmacion}
                      onChange={(e) => cambiar("confirmacion", e.target.value)}
                    />
                  </Campo>
                </div>

                <label className={styles.autorizacion}>
                  <input
                    type="checkbox"
                    checked={f.aceptada}
                    onChange={(e) => cambiar("aceptada", e.target.checked)}
                  />
                  <span>
                    Acepto la <strong>Política de tratamiento de datos personales</strong> (versión{" "}
                    {VERSION_POLITICA}), conforme a la Ley 1581 de 2012.
                    {errores.aceptada && <span className={styles.mensajeError}> {errores.aceptada}</span>}
                  </span>
                </label>

                {errorGeneral && (
                  <div className={styles.alertaError} role="alert">
                    <Icono nombre="alerta" tamanio={20} />
                    <span>{errorGeneral}</span>
                  </div>
                )}

                <div className={styles.acciones}>
                  <Link href="/login" className={styles.botonSecundario}>
                    Cancelar
                  </Link>
                  <button type="submit" className={styles.botonPrimario} disabled={enviando}>
                    {enviando ? "Creando…" : "Crear cuenta"}
                  </button>
                </div>
              </>
            )}
          </form>

          <aside className={styles.lateral}>
            <h2>Validación</h2>
            <p className={styles.ayuda}>Se valida al guardar y se marca el campo que hay que corregir.</p>
            <h3>Dirección</h3>
            <ul>
              <li>Campos obligatorios completos</li>
              <li>País en formato ISO 3166-1</li>
              <li>Código postal con el formato del país</li>
            </ul>
            <h3>Tarjeta de crédito</h3>
            <ul>
              <li>1. Fecha de vencimiento vigente</li>
              <li>2. Longitud válida (13 a 16)</li>
              <li>3. Prefijo válido</li>
              <li>4. Solo dígitos</li>
              <li>5. Dígito de control (Luhn)</li>
              <li>6. Cuenta al día: la confirma la franquicia al guardar</li>
            </ul>
            <p className={styles.aviso}>
              Si una validación falla, el formulario marca el campo exacto que hay que corregir y no crea la
              cuenta.
            </p>
          </aside>
        </div>
      </section>
    </main>
  );
}
