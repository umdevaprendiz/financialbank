import { useRef, useState, type FocusEvent } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import "../styles/scene.css";
import "../styles/auth.css";
import { register } from "../api/auth";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { LogoMark, LogoTile, Wordmark } from "../components/Logo";
import { Notif, PhoneBody } from "../components/Scene3D";
import { AvatarCarousel } from "../components/AvatarCarousel";
import type { AvatarChoice } from "../lib/avatar";
import { useTilt } from "../lib/useTilt";
import { passwordProblem } from "../lib/password";

// No computador a tela de cadastro aparece ora como notebook, ora como celulares.
// Em tela estreita as duas viram o mesmo formulário simples.
const SCENES = {
  notebook: { tilt: { rx: 2, ry: -9, rangeX: 6, rangeY: 14 }, front: [0, 0] },
  celular: { tilt: { rx: 4, ry: -14, rangeX: 10, rangeY: 20 }, front: [0, -2] },
} as const;

export function RegisterPage() {
  const { user, loading: authLoading, login } = useAuth();
  const navigate = useNavigate();
  // Sorteada uma vez por visita: não troca enquanto a pessoa preenche.
  const [scene] = useState<keyof typeof SCENES>(() => (Math.random() < 0.5 ? "notebook" : "celular"));
  const { targetRef, stageHandlers, lock, unlock } = useTilt<HTMLDivElement>(SCENES[scene].tilt);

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

  // Com o mouse em cima ou alguém digitando, a cena para de inclinar e fica de frente,
  // senão os campos e os botões fogem do ponteiro.
  const [frontX, frontY] = SCENES[scene].front;
  const faceFront = () => lock(frontX, frontY);

  function handleBlur(e: FocusEvent<HTMLFormElement>) {
    const leftForm = !e.currentTarget.contains(e.relatedTarget as Node | null);
    if (leftForm && !targetRef.current?.matches(":hover")) unlock();
  }

  function handleDeviceLeave() {
    if (!formRef.current?.contains(document.activeElement)) unlock();
  }

  const form = (
    <form ref={formRef} className="reg-form" onSubmit={handleSubmit} onFocus={faceFront} onBlur={handleBlur}>
      <div className="reg-head">
        <div className="reg-logo"><LogoTile size={48} /></div>
        <h1>Criar conta</h1>
        <p className="subtitle">Leva menos de um minuto.</p>
      </div>
      <div className="field">
        <label htmlFor="nome">Nome</label>
        <input id="nome" autoComplete="name" placeholder="Seu nome" value={nome} onChange={(e) => setNome(e.target.value)} required />
      </div>
      <div className="reg-avatar">
        <p className="reg-avatar-title">Seu personagem</p>
        <p className="reg-avatar-hint">Deslize para escolher</p>
        <AvatarCarousel name={nome} value={avatar} onChange={setAvatar} size={96} />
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
  );

  const notif = (
    <Notif
      className="reg-notif"
      iconTone="teal"
      icon={<LogoMark size={20} />}
      title="Conta grátis"
      body="Depois é só lançar o primeiro gasto."
    />
  );

  return (
    <div className="reg-page">
      <section className="reg-copy">
        <Link to="/" aria-label="FinancialBank, início">
          <Wordmark size={30} />
        </Link>
        <div className="reg-copy-main">
          <p className="reg-title">Comece de onde <span>estiver.</span></p>
          <p className="reg-lead">Preencha seus dados e escolha o seu personagem.</p>
          <ul className="reg-checks">
            <li><b>✓</b>Grátis</li>
            <li><b>✓</b>Sem conectar seu banco</li>
            <li><b>✓</b>Abre no navegador</li>
          </ul>
        </div>
        <Link to="/" className="reg-back">← Voltar ao início</Link>
      </section>

      <section className={`reg-stage is-${scene}`} {...stageHandlers}>
        {scene === "notebook" ? (
          <div className="reg-device tilt-target" ref={targetRef} onPointerEnter={faceFront} onPointerLeave={handleDeviceLeave}>
            <div className="reg-lid">{form}</div>
            <div className="reg-base" aria-hidden="true">
              <div className="laptop-deck reg-deck">
                <div className="laptop-keys" />
                <div className="laptop-pad" />
              </div>
            </div>
            {notif}
          </div>
        ) : (
          <>
            <div className="reg-shadow" aria-hidden="true" />
            <div className="reg-scene tilt-target" ref={targetRef} onPointerLeave={handleDeviceLeave}>
              <div className="reg-phone-wrap">
                <PhoneBody className="reg-phone">{form}</PhoneBody>
              </div>
              <div className="reg-avatar-wrap" onPointerEnter={faceFront}>
                <PhoneBody className="reg-avatar-phone">
                  <p className="reg-avatar-heading">Seu personagem</p>
                  <p className="reg-avatar-hint">Deslize para escolher</p>
                </PhoneBody>
                <AvatarCarousel name={nome} value={avatar} onChange={setAvatar} size={120} className="reg-avatar-carousel" />
              </div>
              {notif}
            </div>
          </>
        )}
      </section>
    </div>
  );
}
