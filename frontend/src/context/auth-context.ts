import { createContext } from "react";
import type { Me } from "../api/auth";

export type AuthContextValue = {
  user: Me | null;
  loading: boolean;
  /** A sessão caiu enquanto a pessoa usava o app (401 numa chamada qualquer). */
  sessionExpired: boolean;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  /** Recarrega os dados da conta (ex.: depois de trocar o nome ou confirmar o e-mail). */
  refresh: () => Promise<void>;
};

export const AuthContext = createContext<AuthContextValue | null>(null);
