import type { CSSProperties, ReactNode } from "react";
import { LogoMark } from "./Logo";

// Camadas empilhadas em Z dão espessura ao celular (mais escuras atrás).
const PHONE_LAYERS = Array.from({ length: 12 }, (_, i) => {
  const shade = 14 + i * 2;
  return { z: -12 + i * 2, bg: `rgb(${shade}, ${shade + 1}, ${shade + 4})` };
});

export function PhoneBody({ children, className = "" }: { children: ReactNode; className?: string }) {
  return (
    <div className={`phone3d ${className}`}>
      {PHONE_LAYERS.map((l) => (
        <div key={l.z} className="phone3d-layer" style={{ transform: `translateZ(${l.z}px)`, background: l.bg }} />
      ))}
      <div className="phone3d-face">
        <div className="phone3d-screen">
          <div className="phone3d-island" aria-hidden="true" />
          {children}
        </div>
      </div>
    </div>
  );
}

type NotifProps = {
  title: string;
  body: string;
  time?: string;
  icon?: ReactNode;
  iconTone?: "accent" | "warning" | "teal" | "negative";
  /** Classe com a posição e a profundidade dentro da cena 3D. */
  className?: string;
  style?: CSSProperties;
  delay?: string;
};

export function Notif({ title, body, time, icon, iconTone = "accent", className = "", style, delay }: NotifProps) {
  return (
    <div className={`notif-float ${className}`} style={style}>
      <div className="notif-card fb-bob" style={delay ? { animationDelay: delay } : undefined}>
        <span className={`notif-icon tone-${iconTone}`}>{icon ?? <LogoMark size={22} tone="dark" />}</span>
        <div className="notif-text">
          <div className="notif-top">
            <span>FinancialBank</span>
            {time && <span>{time}</span>}
          </div>
          <strong>{title}</strong>
          <span>{body}</span>
        </div>
      </div>
    </div>
  );
}
