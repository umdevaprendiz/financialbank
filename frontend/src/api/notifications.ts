import { get, patch, post } from "./client";
import type { Page } from "./finance";

export type NotificationType = "INCOME_ALERT" | "BUDGET_ALERT" | "RECURRING_REMINDER" | "RECURRING_POSTED" | "MONTH_CLOSED" | string;

export type AppNotification = {
  id: number;
  type: NotificationType;
  title: string;
  body: string;
  link: string | null;
  createdAt: string;
  read: boolean;
};

export const getNotifications = (page = 0, size = 15) =>
  get<Page<AppNotification>>(`/api/notifications?page=${page}&size=${size}`);
export const getUnreadCount = () => get<{ count: number }>("/api/notifications/unread-count");
export const markNotificationRead = (id: number) => patch<AppNotification>(`/api/notifications/${id}/read`);
export const markAllNotificationsRead = () => post<{ updated: number }>("/api/notifications/read-all");

/** Caminho do stream (Server-Sent Events), na mesma origem da API. */
export const NOTIFICATION_STREAM_PATH = "/api/notifications/stream";
