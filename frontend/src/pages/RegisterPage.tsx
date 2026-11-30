import { useRef, useState, type FocusEvent } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import "../styles/scene.css";
import "../styles/auth.css";
import { register } from "../api/auth";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { LogoMark, LogoTile, Wordmark } from "../components/Logo";
import { Notif, PhoneBody } from "../components/Scene3D";
import { Avatar } from "../components/Avatar";
import { AvatarCarousel } from "../components/AvatarCarousel";
import type { AvatarChoice } from "../lib/avatar";
import { firstName } from "../lib/format";
import { useTilt } from "../lib/useTilt";
import { passwordProblem } from "../lib/password";

const PREVIEW_BARS = [30, 70, 45, 90, 25];

export function RegisterPage() {
  const { user, loading: authLoading, login } = useAuth();
  const navigate = useNavigate();
  const { targetRef, stageHandlers, lock, unlock } = useTilt<HTMLDivElement>({ rx: 4, ry: -14, rangeX: 10, rangeY: 20 });

  const [nome, setNome] = useState("");
  const [dataNascimento, setDataNascimento] = useState("");
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [aceitouTermos, setAceitouTermos] = useState(false);
  const [avatar, setAvatar] = useState<AvatarChoice>("AMARELO");
  const formRef = useRef<HTMLFormElement>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  if (!authLoading && user) return <Navigate to="/financas" replace />;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const problem = passwordProblem(senha);
    if (problem) {
      setError(problem);
      return;
    }
    if (!aceitouTermos) {
      setError("Para criar a conta, aceite os Termos de Uso e a Política de Privacidade.");
      return;
    }
    setError(null);
    setLoading(true);
    try {
      await register(nome, dataNascimento, email, senha, aceitouTermos, avatar);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao criar conta.");
      setLoading(false);
      return;
    }
    // Conta criada: já entra direto. Se o login falhar por algum motivo, manda para a tela de entrar.
    try {
      await login(email, senha);
      navigate("/financas");
    } catch {
      navigate("/login");
    }
  }

  // Enquanto a pessoa digita, o celular para de inclinar e fica de frente.
  function handleFocus() {
    lock(0, -2);
  }
  function handleBlur(e: FocusEvent<HTMLFormElement>) {
    if (!e.currentTarget.contains(e.relatedTarget as Node | null)) unlock();
  }

  // Mexendo no celular do personagem a cena também para, senão os botões fogem do mouse.
  function handleWidgetLeave() {
    if (!formRef.current?.contains(document.activeElement)) unlock();
  }

  const previewName = firstName(nome) || "Usuário";

  return (
    <div className="reg-page">
      <section className="reg-copy">
        <Link to="/" aria-label="FinancialBank, início">
          <Wordmark size={30} />
        </Link>
        <div className="reg-copy-main">
          <p className="reg-title">Comece de onde <span>estiver.</span></p>
          <p className="reg-lead">Crie sua conta pelo formulário dentro do celular. Leva menos de um minuto.</p>
          <ul className="reg-checks">
            <li><b>✓</b>Grátis</li>
            <li><b>✓</b>Sem conectar seu banco</li>
            <li><b>✓</b>Abre no navegador</li>
          </ul>
        </div>
        <Link to="/" className="reg-back">← Voltar ao início</Link>
      </section>

      <section className="reg-stage" {...stageHandlers}>
        <div className="reg-shadow" aria-hidden="true" />
        <div className="reg-scene tilt-target" ref={targetRef}>
          <div className="laptop reg-laptop" aria-hidden="true">
            <div className="laptop-base">
              <div className="laptop-layer" style={{ background: "#0E0F12", transform: "translateZ(-10px)" }} />
              <div className="laptop-layer" style={{ background: "#15161A", transform: "translateZ(-5px)" }} />
              <div className="laptop-deck" />
            </div>
            <div className="laptop-lid">
              <div className="laptop-layer" style={{ background: "#121317", transform: "translateZ(-5px)" }} />
              <div className="laptop-bezel">
                <div className="laptop-screen">
                  <div className="reg-preview">
                    <div className="reg-preview-hello">
                      <Avatar name={nome || "Usuário"} color={avatar} size={34} /> Olá, {previewName}
                    </div>
                    <div className="reg-preview-row">
                      <div className="reg-preview-card">
                        <small>Disponível este mês</small>
                        <strong>R$ 0,00</strong>
                      </div>
                      <div className="reg-preview-bars">
                        {PREVIEW_BARS.map((h, i) => (
                          <span key={i} style={{ height: `${h}%`, background: i === PREVIEW_BARS.length - 1 ? "var(--accent)" : undefined }} />
                        ))}
                      </div>
                    </div>
                    <div className="reg-preview-empty">+ Lançar o primeiro gasto</div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div className="reg-phone-wrap">
            <PhoneBody className="reg-phone">
              <form ref={formRef} className="reg-form" onSubmit={handleSubmit} onFocus={handleFocus} onBlur={handleBlur}>
                <LogoTile size={48} />
                <h1>Criar conta</h1>
                <p className="subtitle">Leva menos de um minuto.</p>
                <div className="field">
                  <label htmlFor="nome">Nome</label>
                  <input id="nome" autoComplete="name" placeholder="Seu nome" value={nome} onChange={(e) => setNome(e.target.value)} required />
                </div>
                {/* Em tela estreita não há lugar para o segundo celular: o carrossel vem no formulário. */}
                <div className="reg-inline-avatar">
                  <span className="reg-avatar-title">Seu personagem</span>
                  <AvatarCarousel name={nome} value={avatar} onChange={setAvatar} size={84} />
                </div>
                <div className="field">
                  <label htmlFor="dataNascimento">Data de nascimento</label>
                  <input id="dataNascimento" type="date" value={dataNascimento} onChange={(e) => setDataNascimento(e.target.value)} required />
                </div>
                <div className="field">
                  <label htmlFor="email">E-mail</label>
                  <input id="email" type="email" autoComplete="email" placeholder="voce@email.com" value={email} onChange={(e) => setEmail(e.target.value)} required />
                </div>
                <div className="field">
                  <label htmlFor="senha">Senha</label>
                  <input id="senha" type="password" autoComplete="new-password" minLength={8} placeholder="8+ caracteres, letra e número" value={senha} onChange={(e) => setSenha(e.target.value)} required />
                </div>
                <label className="consent">
                  <input type="checkbox" checked={aceitouTermos} onChange={(e) => setAceitouTermos(e.target.checked)} required />
                  <span>
                    Li e aceito os <Link to="/termos" target="_blank">Termos de Uso</Link> e a{" "}
                    <Link to="/privacidade" target="_blank">Política de Privacidade</Link>.
                  </span>
                </label>
                {error && <p className="error-text" role="alert">{error}</p>}
                <button type="submit" className="btn-block" disabled={loading}>
                  {loading ? "Criando..." : "Criar conta"}
                </button>
                <p className="auth-foot">Já tem conta? <Link to="/login">Entrar</Link></p>
              </form>
            </PhoneBody>
          </div>

          <div className="reg-avatar-wrap" onPointerEnter={() => lock(0, -2)} onPointerLeave={handleWidgetLeave}>
            <PhoneBody className="reg-avatar-phone">
              <p className="reg-avatar-heading">Seu personagem</p>
              <p className="reg-avatar-hint">Deslize para escolher</p>
            </PhoneBody>
            <AvatarCarousel name={nome} value={avatar} onChange={setAvatar} size={120} className="reg-avatar-carousel" />
          </div>

          <Notif
            className="reg-notif"
            iconTone="teal"
            icon={<LogoMark size={20} />}
            title="Conta grátis"
            body="Depois é só lançar o primeiro gasto."
          />
        </div>
      </section>
    </div>
  );
}
