import { useCallback, useEffect, useRef, type MouseEvent } from "react";

type TiltOptions = {
  /** Inclinação de repouso, em graus. */
  rx: number;
  ry: number;
  rz?: number;
  /** Quanto o mouse consegue inclinar em cada eixo, em graus. */
  rangeX: number;
  rangeY: number;
};

/**
 * Inclina um elemento 3D seguindo o mouse. Escreve o transform direto no elemento
 * (sem re-render a cada movimento) e respeita "reduzir movimento" do sistema.
 */
export function useTilt<T extends HTMLElement>({ rx, ry, rz = 0, rangeX, rangeY }: TiltOptions) {
  const targetRef = useRef<T>(null);
  const lockedRef = useRef(false);

  const apply = useCallback(
    (x: number, y: number) => {
      const el = targetRef.current;
      if (el) el.style.transform = `rotateX(${x.toFixed(2)}deg) rotateY(${y.toFixed(2)}deg) rotateZ(${rz}deg)`;
    },
    [rz],
  );

  useEffect(() => {
    apply(rx, ry);
  }, [apply, rx, ry]);

  const onMouseMove = useCallback(
    (e: MouseEvent<HTMLElement>) => {
      if (lockedRef.current) return;
      if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
      const r = e.currentTarget.getBoundingClientRect();
      const px = (e.clientX - r.left) / r.width - 0.5;
      const py = (e.clientY - r.top) / r.height - 0.5;
      apply(rx - py * rangeX, ry + px * rangeY);
    },
    [apply, rx, ry, rangeX, rangeY],
  );

  const onMouseLeave = useCallback(() => {
    if (!lockedRef.current) apply(rx, ry);
  }, [apply, rx, ry]);

  /** Trava numa pose (ex.: de frente enquanto a pessoa digita). */
  const lock = useCallback(
    (x: number, y: number) => {
      lockedRef.current = true;
      apply(x, y);
    },
    [apply],
  );

  const unlock = useCallback(() => {
    lockedRef.current = false;
    apply(rx, ry);
  }, [apply, rx, ry]);

  return { targetRef, stageHandlers: { onMouseMove, onMouseLeave }, lock, unlock };
}
