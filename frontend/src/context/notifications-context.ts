import { createContext } from "react";
import type { AppNotification } from "../api/notifications";

export type Toast = { key: number; notification: AppNotification };

export type NotificationsContextValue = {
  items: AppNotification[];
  unread: number;
  toasts: Toast[];
  /** Busca de novo a lista e o contador (ao abrir o sino). */
  reload: () => Promise<void>;
  markRead: (id: number) => Promise<void>;
  markAllRead: () => Promise<void>;
  dismissToast: (key: number) => void;
};

export const NotificationsContext = createContext<NotificationsContextValue | null>(null);
