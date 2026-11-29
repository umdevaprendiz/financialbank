import { useNavigate } from "react-router-dom";
import { useNotifications } from "../context/useNotifications";
import { CloseIcon } from "./Icons";
import { NotificationItem } from "./NotificationBell";

/** Avisos que chegam enquanto a pessoa usa o app; somem sozinhos depois de alguns segundos. */
export function Toasts() {
  const { toasts, dismissToast, markRead } = useNotifications();
  const navigate = useNavigate();

  return (
    <div className="toast-stack" role="status" aria-live="polite">
      {toasts.map(({ key, notification }) => (
        <div key={key} className="toast">
          <NotificationItem
            n={notification}
            onOpen={(n) => {
              markRead(n.id);
              dismissToast(key);
              if (n.link) navigate(n.link);
            }}
          />
          <button type="button" className="icon-btn toast-close" aria-label="Fechar aviso" onClick={() => dismissToast(key)}>
            <CloseIcon size={16} />
          </button>
        </div>
      ))}
    </div>
  );
}
