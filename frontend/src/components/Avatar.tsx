import { useState } from "react";
import { AVATAR_COLORS, type AvatarChoice } from "../lib/avatar";
import { initials } from "../lib/format";

type Props = {
  name: string | null | undefined;
  src?: string | null;
  /** Cor do personagem; sem ela, aparecem as iniciais. */
  color?: AvatarChoice;
  size?: number;
};

export function Avatar({ name, src, color, size = 36 }: Props) {
  // Guarda qual URL falhou (e não um booleano) pra tentar de novo quando a URL mudar.
  const [brokenSrc, setBrokenSrc] = useState<string | null>(null);
  const style = { width: size, height: size, fontSize: Math.round(size * 0.38) };

  if (src && src !== brokenSrc) {
    return <img className="avatar" style={style} src={src} alt="" onError={() => setBrokenSrc(src)} />;
  }
  // Confere se a cor existe: um valor desconhecido (API mais nova) cai nas iniciais.
  const palette = color ? AVATAR_COLORS[color] : undefined;
  if (palette) {
    return (
      <span className="avatar avatar-character" style={style} data-color={color} aria-hidden="true">
        <svg viewBox="0 0 120 120" width="100%" height="100%">
          <rect width="120" height="120" fill={palette.bg} />
          <path d="M20 124c0-28 17-41 40-41s40 13 40 41z" fill={palette.fg} />
          <circle cx="60" cy="50" r="25" fill={palette.fg} />
          <circle cx="51" cy="48" r="3" fill="#17181C" />
          <circle cx="69" cy="48" r="3" fill="#17181C" />
          <path d="M51 59q9 8 18 0" fill="none" stroke="#17181C" strokeWidth="3" strokeLinecap="round" />
        </svg>
      </span>
    );
  }
  return (
    <span className="avatar avatar-fallback" style={style} aria-hidden="true">
      {initials(name)}
    </span>
  );
}
