import { useId, type ReactNode, type RefObject } from "react";
import { CloseIcon } from "./Icons";

type Props = {
  dialogRef: RefObject<HTMLDialogElement | null>;
  title: string;
  children: ReactNode;
  onClose?: () => void;
};

export function Dialog({ dialogRef, title, children, onClose }: Props) {
  const titleId = useId();
  return (
    <dialog
      ref={dialogRef}
      className="dialog"
      aria-labelledby={titleId}
      onClose={onClose}
      onClick={(e) => {
        // Clique no fundo escuro (fora do cartão) fecha.
        if (e.target === e.currentTarget) e.currentTarget.close();
      }}
    >
      <div className="dialog-card">
        <div className="dialog-head">
          <h2 id={titleId}>{title}</h2>
          <button type="button" className="icon-btn" aria-label="Fechar" onClick={() => dialogRef.current?.close()}>
            <CloseIcon />
          </button>
        </div>
        {children}
      </div>
    </dialog>
  );
}
