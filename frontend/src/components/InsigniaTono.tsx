import styles from "./InsigniaTono.module.css";

export type Tono = "neutro" | "info" | "alerta" | "exito" | "error";

export function InsigniaTono({ tono, texto }: { tono: Tono; texto: string }) {
  return <span className={`${styles.insignia} ${styles[tono]}`}>{texto}</span>;
}
