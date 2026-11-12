// Logo "Barras": um F formado por barras de gráfico. A barra do meio, em destaque,
// representa o que ainda resta do mês.

type MarkProps = {
  size?: number;
  /** "light": barras claras (para fundo escuro). "dark": barras escuras (para fundo lima). */
  tone?: "light" | "dark" | "muted";
};

const TONES = {
  light: { stem: "var(--ink)", accent: "var(--accent)" },
  dark: { stem: "var(--on-accent)", accent: "#FFFFFF" },
  muted: { stem: "var(--ink-faint)", accent: "var(--accent)" },
};

export function LogoMark({ size = 28, tone = "light" }: MarkProps) {
  const c = TONES[tone];
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" aria-hidden="true">
      <rect x="14" y="10" width="12" height="44" rx="6" fill={c.stem} />
      <rect x="14" y="10" width="38" height="12" rx="6" fill={c.stem} />
      <rect x="14" y="29" width="26" height="12" rx="6" fill={c.accent} />
    </svg>
  );
}

/** Ícone de app: a marca escura sobre um quadrado lima. */
export function LogoTile({ size = 40 }: { size?: number }) {
  return (
    <span className="logo-tile" style={{ width: size, height: size, borderRadius: size * 0.3 }}>
      <LogoMark size={size * 0.68} tone="dark" />
    </span>
  );
}

export function Wordmark({ size = 28 }: { size?: number }) {
  return (
    <span className="wordmark" style={{ fontSize: size * 0.68 }}>
      <LogoMark size={size} />
      <span>
        Financial<span className="wordmark-accent">Bank</span>
      </span>
    </span>
  );
}
