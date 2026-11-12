import { useState } from "react";
import { initials } from "../lib/format";

type Props = {
  name: string | null | undefined;
  src?: string | null;
  size?: number;
};

export function Avatar({ name, src, size = 36 }: Props) {
  // Guarda qual URL falhou (e não um booleano) pra tentar de novo quando a URL mudar.
  const [brokenSrc, setBrokenSrc] = useState<string | null>(null);
  const style = { width: size, height: size, fontSize: Math.round(size * 0.38) };

  if (src && src !== brokenSrc) {
    return <img className="avatar" style={style} src={src} alt="" onError={() => setBrokenSrc(src)} />;
  }
  return (
    <span className="avatar avatar-fallback" style={style} aria-hidden="true">
      {initials(name)}
    </span>
  );
}
