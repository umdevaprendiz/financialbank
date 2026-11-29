import { useEffect, useId, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import type { AppNotification } from "../api/notifications";
import { useNotifications } from "../context/useNotifications";
import { relativeTime } from "../lib/format";
import { BellIcon, CheckIcon, RepeatIcon, TargetIcon, WalletIcon } from "./Icons";

function TypeIcon({ type }: { type: string }) {
  if (type === "BUDGET_ALERT") return <TargetIcon size={18} />;
  if (type.startsWith("RECURRING")) return <RepeatIcon size={18} />;
  if (type === "MONTH_CLOSED") return <CheckIcon size={18} />;
  return <WalletIcon size={18} />;
}

export function NotificationItem({ n, onOpen }: { n: AppNotification; onOpen: (n: AppNotification) => void }) {
  return (
    <button type="button" className={`notif-item ${n.read ? "" : "unread"} notif-${n.type}`} onClick={() => onOpen(n)}>
      <span className="notif-icon" aria-hidden="true"><TypeIcon type={n.type} /></span>
      <span className="notif-text">
        <span className="notif-title">{n.title}</span>
        <span className="notif-body">{n.body}</span>
        <span className="meta">{relativeTime(n.createdAt)}</span>
      </span>
      {!n.read && <span className="notif-dot" aria-label="não lida" />}
    </button>
  );
}

/** Sino com contador; abre a lista das notificações mais recentes. */
export function NotificationBell({ placement = "rail" }: { placement?: "rail" | "top" }) {
  const { items, unread, reload, markRead, markAllRead } = useNotifications();
  const [open, setOpen] = useState(false);
  const panelId = useId();
  const wrapper = useRef<HTMLDivElement>(null);
  const navigate = useNavigate();

  useEffect(() => {
    if (!open) return;
    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") setOpen(false);
    }
    function onClick(e: MouseEvent) {
      if (wrapper.current && !wrapper.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("keydown", onKey);
    document.addEventListener("mousedown", onClick);
    return () => {
      document.removeEventListener("keydown", onKey);
      document.removeEventListener("mousedown", onClick);
    };
  }, [open]);

  function toggle() {
    if (!open) reload();
    setOpen((v) => !v);
  }

  function openNotification(n: AppNotification) {
    markRead(n.id);
    setOpen(false);
    if (n.link) navigate(n.link);
  }

  const label = unread > 0 ? `Notificações, ${unread} não lida(s)` : "Notificações";

  return (
    <div className={`bell bell-${placement}`} ref={wrapper}>
      <button
        type="button"
        className={placement === "rail" ? "rail-btn" : "icon-btn"}
        aria-label={label}
        aria-expanded={open}
        aria-controls={panelId}
        onClick={toggle}
      >
        <BellIcon size={placement === "rail" ? 22 : 20} />
        {unread > 0 && <span className="bell-badge" aria-hidden="true">{unread > 9 ? "9+" : unread}</span>}
        {placement === "rail" && <span className="rail-tip" aria-hidden="true">Notificações</span>}
      </button>
      {open && (
        <div className="bell-panel" id={panelId} role="dialog" aria-label="Notificações">
          <div className="bell-head">
            <h2>Notificações</h2>
            {unread > 0 && (
              <button type="button" className="ghost" onClick={markAllRead}>Marcar todas como lidas</button>
            )}
          </div>
          {items.length === 0 ? (
            <p className="empty-state">Nada por aqui ainda. Avisos de renda, orçamento e lembretes aparecem neste sino.</p>
          ) : (
            <ul className="bell-list">
              {items.map((n) => (
                <li key={n.id}><NotificationItem n={n} onOpen={openNotification} /></li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}
