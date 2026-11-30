import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { changePassword, deleteAccount, exportData, updateProfile } from "../api/account";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { passwordProblem } from "../lib/password";
import { parseLocalDate } from "../lib/month";
import { Avatar } from "../components/Avatar";
import { AvatarCarousel } from "../components/AvatarCarousel";
import type { AvatarChoice } from "../lib/avatar";
import { CheckIcon, DownloadIcon, TrashIcon } from "../components/Icons";

export function AccountPage() {
  const { user } = useAuth();
  if (!user) return null;

  return (
    <div className="page-narrow">
      <div className="page-head">
        <div>
          <h1>Conta</h1>
          <p className="page-sub">Seus dados de cadastro, senha e o que o FinancialBank guarda sobre você.</p>
        </div>
      </div>

      <div className="account-stack">
        <ProfileSection />
        <PasswordSection />
        <DataSection />
        <DeleteSection />
      </div>
    </div>
  );
}

function ProfileSection() {
  const { user, refresh } = useAuth();
  const [nome, setNome] = useState(user?.nome ?? "");
  const [avatar, setAvatar] = useState<AvatarChoice>(user?.avatar ?? null);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState<string | null>(null);
  if (!user) return null;

  const unchanged = nome.trim() === user.nome && avatar === (user.avatar ?? null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    setSaved(false);
    setError(null);
    try {
      await updateProfile(nome, avatar);
      await refresh();
      setSaved(true);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar o perfil.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="perfil-title">
      <div className="account-profile">
        <Avatar name={user.nome} color={user.avatar} size={56} />
        <div>
          <h2 id="perfil-title">{user.nome}</h2>
          <span className="meta">{user.email}</span>
        </div>
      </div>
      <form onSubmit={handleSubmit}>
        <div className="form-row">
          <div className="field">
            <label htmlFor="conta-nome">Nome</label>
            <input id="conta-nome" value={nome} maxLength={120} onChange={(e) => { setNome(e.target.value); setSaved(false); }} required />
          </div>
          <div className="field">
            <label htmlFor="conta-nascimento">Data de nascimento</label>
            <input id="conta-nascimento" value={parseLocalDate(user.dataNascimento).toLocaleDateString("pt-BR")} readOnly disabled />
          </div>
        </div>
        <div className="field account-avatar">
          <span className="account-avatar-title">Seu personagem</span>
          <AvatarCarousel name={nome} value={avatar} onChange={(v) => { setAvatar(v); setSaved(false); }} size={84} />
        </div>
        {error && <p className="error-text" role="alert">{error}</p>}
        <div className="form-actions">
          <button type="submit" disabled={saving || unchanged}>{saving ? "Salvando..." : "Salvar perfil"}</button>
          {saved && <span className="saved-text" role="status"><CheckIcon size={16} /> Salvo</span>}
        </div>
      </form>
    </section>
  );
}

function PasswordSection() {
  const [atual, setAtual] = useState("");
  const [nova, setNova] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setSaved(false);
    const problem = passwordProblem(nova);
    if (problem) return setError(problem);
    if (nova !== confirmacao) return setError("A confirmação não bate com a nova senha.");
    setSaving(true);
    setError(null);
    try {
      await changePassword(atual, nova);
      setAtual("");
      setNova("");
      setConfirmacao("");
      setSaved(true);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao trocar a senha.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="senha-title">
      <h2 id="senha-title">Senha</h2>
      <p className="section-sub">Ao trocar, você sai de todos os outros aparelhos onde estava logado.</p>
      <form onSubmit={handleSubmit}>
        <div className="field">
          <label htmlFor="senha-atual">Senha atual</label>
          <input id="senha-atual" type="password" autoComplete="current-password" value={atual} onChange={(e) => setAtual(e.target.value)} required />
        </div>
        <div className="form-row">
          <div className="field">
            <label htmlFor="senha-nova">Nova senha</label>
            <input id="senha-nova" type="password" autoComplete="new-password" minLength={8} placeholder="8+ caracteres, letra e número" value={nova} onChange={(e) => setNova(e.target.value)} required />
          </div>
          <div className="field">
            <label htmlFor="senha-confirmacao">Repita a nova senha</label>
            <input id="senha-confirmacao" type="password" autoComplete="new-password" value={confirmacao} onChange={(e) => setConfirmacao(e.target.value)} required />
          </div>
        </div>
        {error && <p className="error-text" role="alert">{error}</p>}
        <div className="form-actions">
          <button type="submit" disabled={saving}>{saving ? "Trocando..." : "Trocar senha"}</button>
          {saved && <span className="saved-text" role="status"><CheckIcon size={16} /> Senha trocada</span>}
        </div>
      </form>
    </section>
  );
}

function DataSection() {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleExport() {
    setBusy(true);
    setError(null);
    try {
      await exportData();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao gerar a cópia dos dados.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="dados-title">
      <h2 id="dados-title">Seus dados</h2>
      <p className="section-sub">
        Baixe uma cópia de tudo o que está guardado sobre você: cadastro, renda, categorias e cada gasto lançado,
        num arquivo JSON que dá para abrir em qualquer editor ou levar para outro app.
      </p>
      {error && <p className="error-text" role="alert">{error}</p>}
      <button type="button" className="secondary" onClick={handleExport} disabled={busy}>
        <DownloadIcon size={16} /> {busy ? "Gerando..." : "Baixar meus dados"}
      </button>
    </section>
  );
}

function DeleteSection() {
  const { logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const [senha, setSenha] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleDelete(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await deleteAccount(senha);
      await logout();
      navigate("/", { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao excluir a conta.");
      setBusy(false);
    }
  }

  return (
    <section className="panel panel-danger" aria-labelledby="excluir-title">
      <h2 id="excluir-title">Excluir conta</h2>
      <p className="section-sub">
        Apaga de vez a sua conta e todos os gastos, categorias e configurações. Não dá para desfazer:
        se quiser guardar alguma coisa, baixe seus dados antes.
      </p>
      {!open ? (
        <button type="button" className="ghost danger-text" onClick={() => setOpen(true)}>
          <TrashIcon size={16} /> Quero excluir minha conta
        </button>
      ) : (
        <form onSubmit={handleDelete}>
          <div className="field">
            <label htmlFor="excluir-senha">Confirme com a sua senha</label>
            <input id="excluir-senha" type="password" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} required autoFocus />
          </div>
          {error && <p className="error-text" role="alert">{error}</p>}
          <div className="form-actions">
            <button type="submit" className="danger" disabled={busy}>{busy ? "Excluindo..." : "Excluir conta e dados"}</button>
            <button type="button" className="ghost" onClick={() => { setOpen(false); setSenha(""); setError(null); }}>Cancelar</button>
          </div>
        </form>
      )}
    </section>
  );
}
