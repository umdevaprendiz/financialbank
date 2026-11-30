import { del, download, put } from "./client";
import type { Me } from "./auth";
import type { AvatarChoice } from "../lib/avatar";

export const updateProfile = (nome: string, avatar: AvatarChoice) =>
  put<Me>("/api/account/profile", { nome, avatar });

export const changePassword = (senhaAtual: string, novaSenha: string) =>
  put<void>("/api/account/password", { senhaAtual, novaSenha });

export const exportData = () => download("/api/account/export", "financialbank-meus-dados.json");

export const deleteAccount = (senha: string) => del<void>("/api/account", { senha });
