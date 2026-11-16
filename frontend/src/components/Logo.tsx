import styles from "./Logo.module.css";

interface PropiedadesLogo {
  variante: "claro" | "oscuro";
  subtitulo?: string;
}

function Nube({ colorNube, colorTexto }: { colorNube: string; colorTexto: string }) {
  return (
    <svg viewBox="0 0 48 32" className={styles.nube} aria-hidden="true">
      <path
        d="M13 30h23a10 10 0 0 0 1.6-19.9A13 13 0 0 0 12.6 9.3 10.5 10.5 0 0 0 13 30z"
        fill={colorNube}
      />
      <text
        x="24.5"
        y="23.5"
        textAnchor="middle"
        fontSize="11.5"
        fontWeight="800"
        fill={colorTexto}
        fontFamily="inherit"
      >
        CW
      </text>
    </svg>
  );
}

export function Logo({ variante, subtitulo }: PropiedadesLogo) {
  if (variante === "oscuro") {
    return (
      <div className={styles.logo}>
        <span className={styles.insignia}>
          <Nube colorNube="#ffffff" colorTexto="#0b2a5b" />
        </span>
        <span className={`${styles.marca} ${styles.marcaOscura}`}>CHIBCHAWEB</span>
      </div>
    );
  }
  return (
    <div className={styles.logo}>
      <span className={styles.nubeSuelta}>
        <Nube colorNube="#ffffff" colorTexto="#0b2a5b" />
      </span>
      <span className={styles.textos}>
        <span className={`${styles.marca} ${styles.marcaClara}`}>CHIBCHAWEB</span>
        {subtitulo && <span className={styles.subtitulo}>{subtitulo}</span>}
      </span>
    </div>
  );
}
