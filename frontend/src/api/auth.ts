import { get, post, resetCsrf } from "./client";

export type Me = { id: number; email: string; nome: string; dataNascimento: string; admin: boolean };

// O login e o logout trocam a sessão no servidor, e com ela o token CSRF.
export const login = (email: string, password: string) =>
  post<{ email: string }>("/api/auth/login", { email, password }).finally(resetCsrf);

export const logout = () => post<void>("/api/auth/logout").finally(resetCsrf);

export const me = () => get<Me>("/api/auth/me");

export const register = (nome: string, dataNascimento: string, email: string, senha: string, aceitouTermos: boolean) =>
  post<{ id: number; nome: string; email: string }>("/api/auth/register", { nome, dataNascimento, email, senha, aceitouTermos });
