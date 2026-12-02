import { Icono } from "./Icono";
import styles from "./EnConstruccion.module.css";

export function AccesoDenegado({ titulo, detalle }: { titulo: string; detalle?: string }) {
  return (
    <section className={styles.tarjeta} role="alert">
      <span className={styles.icono}>
        <Icono nombre="escudo" tamanio={24} />
      </span>
      <h1>{titulo}</h1>
      <p>{detalle ?? "Error 403: tu rol no tiene permiso para usar esta pantalla."}</p>
    </section>
  );
}
