import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../context/useAuth";

export type LoginRedirectState = { from?: string; expired?: boolean };

export function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading, sessionExpired } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="page-loading">
        <span className="spinner" aria-label="Carregando" />
      </div>
    );
  }
  if (!user) {
    // Guarda onde a pessoa estava para voltar para lá depois de entrar de novo.
    const state: LoginRedirectState = { from: location.pathname + location.search, expired: sessionExpired };
    return <Navigate to="/login" replace state={state} />;
  }

  return <>{children}</>;
}
