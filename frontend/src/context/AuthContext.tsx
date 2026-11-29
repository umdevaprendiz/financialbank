import { useEffect, useRef, useState, type ReactNode } from "react";
import { login as apiLogin, logout as apiLogout, me as apiMe, type Me } from "../api/auth";
import { ApiError, onUnauthorized } from "../api/client";
import { AuthContext } from "./auth-context";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null);
  const [loading, setLoading] = useState(true);
  const [sessionExpired, setSessionExpired] = useState(false);
  const loggedIn = useRef(false);

  useEffect(() => {
    loggedIn.current = user !== null;
  }, [user]);

  useEffect(() => {
    apiMe()
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  }, []);

  // Qualquer 401 fora de /api/auth: a sessão expirou ou foi encerrada (senha trocada em
  // outro aparelho, conta bloqueada). Sem isso a tela ficava "logada" mostrando erros.
  useEffect(
    () =>
      onUnauthorized(() => {
        if (!loggedIn.current) return;
        setSessionExpired(true);
        setUser(null);
      }),
    [],
  );

  async function login(email: string, password: string) {
    await apiLogin(email, password);
    const profile = await apiMe();
    setSessionExpired(false);
    setUser(profile);
  }

  async function logout() {
    try {
      await apiLogout();
    } catch (e) {
      if (!(e instanceof ApiError)) throw e;
    }
    setSessionExpired(false);
    setUser(null);
  }

  async function refresh() {
    setUser(await apiMe());
  }

  return (
    <AuthContext.Provider value={{ user, loading, sessionExpired, login, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  );
}
