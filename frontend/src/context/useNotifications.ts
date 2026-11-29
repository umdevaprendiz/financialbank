import { useContext } from "react";
import { NotificationsContext } from "./notifications-context";

export function useNotifications() {
  const ctx = useContext(NotificationsContext);
  if (!ctx) throw new Error("useNotifications precisa estar dentro de <NotificationsProvider>");
  return ctx;
}
