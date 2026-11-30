import { useCallback, useEffect, useState } from "react";
import { Navigate } from "react-router-dom";
import "../styles/admin.css";
import { blockUser, deleteUser, getUsers, unblockUser, type AdminUser } from "../api/admin";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { Avatar } from "../components/Avatar";
import { SignupDashboard } from "../components/SignupDashboard";
import { AVATAR_COLORS } from "../lib/avatar";
import { monthSignups } from "../lib/signups";
import { parseLocalDate } from "../lib/month";

function messageFrom(err: unknown, fallback: string) {
  // 403 aqui é a sessão aberta antes de a conta virar admin: o papel vale a partir do próximo login.
  if (err instanceof ApiError && err.status === 403) return "Sem acesso de administrador. Saia e entre de novo.";
  return err instanceof ApiError ? err.message : fallback;
}

const signupDate = (user: AdminUser) =>
  user.criadoEm
    ? parseLocalDate(user.criadoEm.slice(0, 10)).toLocaleDateString("pt-BR", { day: "2-digit", month: "short", year: "numeric" })
    : "sem registro";

export function AdminPage() {
  const { user } = useAuth();
  // Só esconde a tela: quem protege os dados é a API, que exige o papel em toda rota de admin.
  if (!user?.admin) return <Navigate to="/financas" replace />;
  return <Dashboard myId={user.id} />;
}

function Dashboard({ myId }: { myId: number }) {
  const [users, setUsers] = useState<AdminUser[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setUsers(await getUsers());
    } catch (err) {
      setError(messageFrom(err, "Erro ao carregar os usuários."));
    }
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar a lista ao montar a página
    load();
  }, [load]);

  if (!users) {
    return (
      <div className="adm">
        {error ? (
          <p className="error-text" role="alert">{error}</p>
        ) : (
          <div className="page-loading">
            <span className="spinner" aria-label="Carregando" />
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="adm">
      <SignupDashboard
        totalAccounts={users.length}
        blocked={users.filter((u) => !u.ativo).length}
        signups={monthSignups(users.map((u) => u.criadoEm))}
      />
      <Accounts users={users} myId={myId} reload={load} />
    </div>
  );
}

type AccountsProps = { users: AdminUser[]; myId: number; reload: () => Promise<void> };

// Lista de um lado, detalhes da conta escolhida do outro. As ações só aparecem para
// a conta aberta, o que torna mais difícil excluir alguém sem querer.
function Accounts({ users, myId, reload }: AccountsProps) {
  const [search, setSearch] = useState("");
  const [selectedId, setSelectedId] = useState<number | null>(null);
  // No celular os detalhes abrem por cima da lista, e só depois de um toque.
  const [sheetOpen, setSheetOpen] = useState(false);
  const [confirmingId, setConfirmingId] = useState<number | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const term = search.trim().toLowerCase();
  // Mais novas primeiro: é o que se quer ver num painel de cadastros.
  const visible = [...users]
    .sort((a, b) => b.id - a.id)
    .filter((u) => !term || u.nome.toLowerCase().includes(term) || u.email.toLowerCase().includes(term));
  const selected =
    users.find((u) => u.id === selectedId) ?? visible.find((u) => u.id !== myId) ?? visible[0] ?? null;

  function open(id: number) {
    setSelectedId(id);
    setSheetOpen(true);
    setConfirmingId(null);
    setError(null);
  }

  async function run(action: () => Promise<unknown>, fallback: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      await reload();
    } catch (err) {
      setError(messageFrom(err, fallback));
    } finally {
      setBusy(false);
      setConfirmingId(null);
    }
  }

  const tint = selected?.avatar ? AVATAR_COLORS[selected.avatar]?.bg : undefined;

  return (
    <section className="panel adm-accounts" aria-labelledby="contas-title">
      <div className="adm-row-head">
        <h2 id="contas-title">Usuários</h2>
        <span className="meta">{users.length} {users.length === 1 ? "conta" : "contas"}</span>
      </div>

      <div className="adm-split">
        <div className="adm-list">
          <input
            type="search"
            className="adm-search"
            placeholder="Buscar por nome ou e-mail"
            aria-label="Buscar por nome ou e-mail"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <ul>
            {visible.map((u) => (
              <li key={u.id}>
                <button
                  type="button"
                  className={`adm-person ${u.id === selected?.id ? "on" : ""} ${u.ativo ? "" : "blocked"}`}
                  aria-pressed={u.id === selected?.id}
                  onClick={() => open(u.id)}
                >
                  <Avatar name={u.nome} color={u.avatar} size={40} />
                  <span className="adm-person-name">{u.nome}</span>
                  {!u.ativo && <span className="pill negative">bloqueada</span>}
                  {u.role === "ADMIN" && <span className="pill accent">admin</span>}
                </button>
              </li>
            ))}
          </ul>
          {visible.length === 0 && <p className="meta">Ninguém com esse nome ou e-mail.</p>}
        </div>

        {selected && (
          <section
            className={`adm-detail ${sheetOpen ? "open" : ""}`}
            aria-label={`Conta de ${selected.nome}`}
            style={tint ? { backgroundImage: `linear-gradient(${tint}99, ${tint}55)` } : undefined}
          >
            <button type="button" className="ghost adm-close" onClick={() => setSheetOpen(false)}>Fechar</button>
            <span className={selected.ativo ? "adm-portrait" : "adm-portrait blocked"}>
              <Avatar name={selected.nome} color={selected.avatar} size={150} />
            </span>
            <h3>{selected.nome}</h3>
            <span className="meta adm-email">{selected.email}</span>
            <span className={`pill ${selected.ativo ? "accent" : "negative"}`}>
              {selected.ativo ? "Liberada" : "Bloqueada"}
            </span>
            <dl className="adm-facts">
              <div><dt>Entrou em</dt><dd>{signupDate(selected)}</dd></div>
              <div><dt>Perfil</dt><dd>{selected.role === "ADMIN" ? "Administrador" : "Usuário"}</dd></div>
            </dl>

            {error && <p className="error-text" role="alert">{error}</p>}

            {selected.id === myId ? (
              <span className="meta">Esta é a sua conta. Não dá para bloquear nem excluir.</span>
            ) : confirmingId === selected.id ? (
              <>
                <p className="adm-confirm-text">
                  Excluir de vez a conta de <strong>{selected.nome}</strong>, com os gastos, a renda e tudo o que ela
                  guardou? Não dá para desfazer.
                </p>
                <div className="adm-actions">
                  <button type="button" className="ghost" onClick={() => setConfirmingId(null)}>Cancelar</button>
                  <button
                    type="button"
                    className="danger"
                    disabled={busy}
                    onClick={() => run(() => deleteUser(selected.id), "Erro ao excluir a conta.")}
                  >
                    Sim, excluir
                  </button>
                </div>
              </>
            ) : (
              <div className="adm-actions">
                <button
                  type="button"
                  className={selected.ativo ? "secondary" : ""}
                  disabled={busy}
                  aria-label={`${selected.ativo ? "Bloquear" : "Desbloquear"} ${selected.nome}`}
                  onClick={() =>
                    run(
                      () => (selected.ativo ? blockUser(selected.id) : unblockUser(selected.id)),
                      "Erro ao mudar o acesso.",
                    )
                  }
                >
                  {selected.ativo ? "Bloquear" : "Desbloquear"}
                </button>
                <button
                  type="button"
                  className="ghost danger-text"
                  disabled={busy}
                  aria-label={`Excluir ${selected.nome}`}
                  onClick={() => setConfirmingId(selected.id)}
                >
                  Excluir conta
                </button>
              </div>
            )}
          </section>
        )}
      </div>
    </section>
  );
}
