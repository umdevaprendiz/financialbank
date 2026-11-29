import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { BASE } from "../api/client";
import {
  getNotifications,
  getUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
  NOTIFICATION_STREAM_PATH,
  type AppNotification,
} from "../api/notifications";
import { NotificationsContext, type Toast } from "./notifications-context";

const TOAST_MS = 7000;

/**
 * Sino de notificações: lista, contador de não lidas e avisos que chegam na hora por
 * Server-Sent Events (EventSource). Só existe dentro da área logada (Layout).
 */
export function NotificationsProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<AppNotification[]>([]);
  const [unread, setUnread] = useState(0);
  const [toasts, setToasts] = useState<Toast[]>([]);
  const toastSeq = useRef(0);

  const reload = useCallback(async () => {
    try {
      const [page, count] = await Promise.all([getNotifications(0, 15), getUnreadCount()]);
      setItems(page.items);
      setUnread(count.count);
    } catch {
      // O sino é secundário: sem ele a página continua funcionando.
    }
  }, []);

  const dismissToast = useCallback((key: number) => {
    setToasts((list) => list.filter((t) => t.key !== key));
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar o sino ao entrar na área logada
    reload();

    // O navegador reconecta sozinho se a conexão cair (deploy, rede); com a sessão
    // expirada a API responde 401 e o EventSource desiste.
    const source = new EventSource(`${BASE}${NOTIFICATION_STREAM_PATH}`, { withCredentials: true });
    source.addEventListener("notification", (event) => {
      const notification = JSON.parse((event as MessageEvent<string>).data) as AppNotification;
      setItems((list) => [notification, ...list.filter((n) => n.id !== notification.id)].slice(0, 15));
      setUnread((n) => n + 1);
      const key = ++toastSeq.current;
      setToasts((list) => [...list, { key, notification }].slice(-3));
      setTimeout(() => dismissToast(key), TOAST_MS);
    });
    return () => source.close();
  }, [reload, dismissToast]);

  const markRead = useCallback(async (id: number) => {
    const target = items.find((n) => n.id === id);
    if (!target || target.read) return;
    setItems((list) => list.map((n) => (n.id === id ? { ...n, read: true } : n)));
    setUnread((n) => Math.max(0, n - 1));
    try {
      await markNotificationRead(id);
    } catch {
      await reload();
    }
  }, [items, reload]);

  const markAllRead = useCallback(async () => {
    setItems((list) => list.map((n) => ({ ...n, read: true })));
    setUnread(0);
    try {
      await markAllNotificationsRead();
    } catch {
      await reload();
    }
  }, [reload]);

  return (
    <NotificationsContext.Provider value={{ items, unread, toasts, reload, markRead, markAllRead, dismissToast }}>
      {children}
    </NotificationsContext.Provider>
  );
}
