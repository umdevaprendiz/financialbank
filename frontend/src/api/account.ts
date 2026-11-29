import { del, download, put } from "./client";
import type { Me } from "./auth";

export const updateProfile = (nome: string) => put<Me>("/api/account/profile", { nome });

export const changePassword = (senhaAtual: string, novaSenha: string) =>
  put<void>("/api/account/password", { senhaAtual, novaSenha });

export const exportData = () => download("/api/account/export", "financialbank-meus-dados.json");

export const deleteAccount = (senha: string) => del<void>("/api/account", { senha });
