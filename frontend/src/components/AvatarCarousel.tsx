import { useId, useRef, useState, type PointerEvent, type MouseEvent } from "react";
import "../styles/avatar.css";
import { AVATAR_CHOICES, AVATAR_COLORS, avatarLabel, type AvatarChoice } from "../lib/avatar";
import { initials } from "../lib/format";
import { Avatar } from "./Avatar";

type Props = {
  /** Nome digitado, para mostrar as iniciais. */
  name: string;
  value: AvatarChoice;
  onChange: (value: AvatarChoice) => void;
  size?: number;
  className?: string;
};

/** Distância, em pixels, para um arrasto contar como "deslizou". */
const SWIPE = 30;

// Escolha do personagem em carrossel: desliza com o dedo ou o mouse, usa as setas,
// toca no personagem do lado ou marca uma bolinha (que também funciona pelo teclado).
export function AvatarCarousel({ name, value, onChange, size = 96, className = "" }: Props) {
  const group = useId();
  const startX = useRef<number | null>(null);
  const swiped = useRef(false);
  const [direction, setDirection] = useState<"next" | "prev">("next");

  const total = AVATAR_CHOICES.length;
  const index = Math.max(0, AVATAR_CHOICES.indexOf(value));
  const at = (offset: number) => AVATAR_CHOICES[(index + offset + total) % total];
  const shownName = name.trim() || "Seu Nome";

  function step(offset: 1 | -1) {
    setDirection(offset === 1 ? "next" : "prev");
    onChange(at(offset));
  }

  function handlePointerDown(e: PointerEvent) {
    startX.current = e.clientX;
    swiped.current = false;
  }

  function handlePointerUp(e: PointerEvent) {
    if (startX.current === null) return;
    const moved = e.clientX - startX.current;
    startX.current = null;
    if (Math.abs(moved) < SWIPE) return;
    swiped.current = true;
    // Arrastar para a esquerda puxa o próximo, como numa galeria de fotos.
    step(moved < 0 ? 1 : -1);
  }

  // Um arrasto que termina em cima de um botão não pode contar também como clique nele.
  function handleClickCapture(e: MouseEvent) {
    if (!swiped.current) return;
    swiped.current = false;
    e.preventDefault();
    e.stopPropagation();
  }

  return (
    <div className={`avc ${className}`}>
      <div
        className="avc-stage"
        onPointerDown={handlePointerDown}
        onPointerUp={handlePointerUp}
        onPointerCancel={() => (startX.current = null)}
        onClickCapture={handleClickCapture}
        onDragStart={(e) => e.preventDefault()}
      >
        <button type="button" className="avc-side" onClick={() => step(-1)} aria-label="Personagem anterior">
          <Avatar name={shownName} color={at(-1)} size={Math.round(size * 0.56)} />
          <span aria-hidden="true">‹</span>
        </button>
        <span key={index} className={`avc-current from-${direction}`} title={initials(shownName)}>
          <Avatar name={shownName} color={at(0)} size={size} />
        </span>
        <button type="button" className="avc-side" onClick={() => step(1)} aria-label="Próximo personagem">
          <Avatar name={shownName} color={at(1)} size={Math.round(size * 0.56)} />
          <span aria-hidden="true">›</span>
        </button>
      </div>

      <p className="avc-label" aria-live="polite">{avatarLabel(value)}</p>

      <div className="avc-dots" role="radiogroup" aria-label="Cor do personagem">
        {AVATAR_CHOICES.map((choice) => (
          <label
            key={choice ?? "iniciais"}
            className={`avc-dot ${choice === value ? "selected" : ""}`}
            style={choice ? { background: AVATAR_COLORS[choice].fg } : undefined}
          >
            <input
              type="radio"
              name={group}
              checked={choice === value}
              onChange={() => onChange(choice)}
              aria-label={avatarLabel(choice)}
            />
            {!choice && <span aria-hidden="true">AB</span>}
          </label>
        ))}
      </div>
    </div>
  );
}
