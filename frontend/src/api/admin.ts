import { del, get, patch } from "./client";
import type { AvatarChoice } from "../lib/avatar";

// Contas vistas por quem administra: dados de cadastro e acesso, nada de finanças.
export type AdminUser = {
  id: number;
  nome: string;
  email: string;
  dataNascimento: string;
  role: string | null;
  ativo: boolean;
  atualizadoEm: string | null;
  /** Data do cadastro, no fuso do app; null em contas anteriores ao aceite dos termos. */
  criadoEm: string | null;
  avatar: AvatarChoice;
};

export const getUsers = () => get<AdminUser[]>("/api/admin/users");
export const blockUser = (id: number) => patch<AdminUser>(`/api/admin/users/${id}/bloquear`);
export const unblockUser = (id: number) => patch<AdminUser>(`/api/admin/users/${id}/desbloquear`);
export const deleteUser = (id: number) => del<void>(`/api/admin/users/${id}`);
