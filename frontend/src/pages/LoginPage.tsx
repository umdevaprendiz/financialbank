import { useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import "../styles/scene.css";
import "../styles/auth.css";
import { useAuth } from "../context/useAuth";
import { ApiError } from "../api/client";
import { Wordmark } from "../components/Logo";
import { Notif } from "../components/Scene3D";
import type { LoginRedirectState } from "../components/ProtectedRoute";

export function LoginPage() {
  const { user, loading: authLoading, login } = useAuth();
  const navigate = useNavigate();
  const redirect = (useLocation().state ?? {}) as LoginRedirectState;
  // Só caminhos internos: nada de voltar para um endereço montado por outra pessoa.
  const target = redirect.from?.startsWith("/") && !redirect.from.startsWith("//") ? redirect.from : "/financas";
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  if (!authLoading && user) return <Navigate to={target} replace />;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await login(email, password);
      navigate(target, { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao entrar.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="login-page">
      <DeskScene />

      <header className="login-header">
        <Link to="/" aria-label="FinancialBank, início">
          <Wordmark size={30} />
        </Link>
        <Link to="/" className="ld-pill">← Início</Link>
      </header>

      <main className="login-card">
        <h1>Sua mesa de finanças está pronta.</h1>
        <p className="subtitle">Entre para continuar de onde parou.</p>
        {redirect.expired && (
          <p className="notice-text" role="status">Sua sessão expirou. Entre de novo para continuar.</p>
        )}
        <form onSubmit={handleSubmit}>
          <div className="field">
            <label htmlFor="email">E-mail</label>
            <input id="email" type="email" autoComplete="email" placeholder="voce@email.com" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
          </div>
          <div className="field">
            <label htmlFor="password">Senha</label>
            <input id="password" type="password" autoComplete="current-password" placeholder="Sua senha" value={password} onChange={(e) => setPassword(e.target.value)} required />
          </div>
          {error && <p className="error-text" role="alert">{error}</p>}
          <button type="submit" className="btn-block" disabled={loading}>
            {loading ? "Entrando..." : "Entrar"}
          </button>
        </form>
        <p className="auth-foot">Não tem conta? <Link to="/registrar">Criar conta</Link></p>
      </main>
    </div>
  );
}

/** Mesa vista de cima: notebook com a tela de login, celular, café e um bilhete. Só decoração. */
function DeskScene() {
  return (
    <div className="desk-stage" aria-hidden="true">
      <div className="desk">
        <div className="desk-grid" />

        <div className="desk-laptop">
          <div className="desk-laptop-bottom" />
          <div className="desk-laptop-deck">
            <div className="laptop-keys" />
            <div className="laptop-pad" />
          </div>
          <div className="desk-laptop-lid">
            <div className="desk-laptop-lid-back" />
            <div className="laptop-bezel">
              <div className="laptop-screen">
                <div className="desk-screen-title">Entrar</div>
                <div className="desk-screen-field" />
                <div className="desk-screen-field" />
                <div className="desk-screen-btn" />
              </div>
            </div>
          </div>
        </div>

        <div className="desk-phone">
          <div className="desk-phone-bottom" />
          <div className="desk-phone-face">
            <div className="desk-phone-screen">
              <div className="desk-phone-notif"><b>R$ 48,90 no PIX</b><span>Restam R$ 1.352,10</span></div>
              <div className="desk-phone-notif"><b>66% da renda</b><span>R$ 71 por dia</span></div>
            </div>
          </div>
        </div>

        <div className="desk-mug"><span /></div>
        <div className="desk-mug-handle" />
        <div className="desk-note">Meta do mês: fechar no azul</div>
      </div>

      <Notif className="desk-notif" title="R$ 48,90 no PIX" body="Restam R$ 1.352,10 este mês." />
    </div>
  );
}
