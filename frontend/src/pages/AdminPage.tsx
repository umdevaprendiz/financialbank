import { useCallback, useEffect, useRef, useState } from "react";
import { Navigate } from "react-router-dom";
import { blockUser, deleteUser, getUsers, unblockUser, type AdminUser } from "../api/admin";
import { ApiError } from "../api/client";
import { useAuth } from "../context/useAuth";
import { Avatar } from "../components/Avatar";
import { Dialog } from "../components/Dialog";
import { TrashIcon } from "../components/Icons";

function messageFrom(err: unknown, fallback: string) {
  // 403 aqui é a sessão aberta antes de a conta virar admin: o papel vale a partir do próximo login.
  if (err instanceof ApiError && err.status === 403) return "Sem acesso de administrador. Saia e entre de novo.";
  return err instanceof ApiError ? err.message : fallback;
}

export function AdminPage() {
  const { user } = useAuth();
  // Só esconde a tela: quem protege os dados é a API, que exige o papel em toda rota de admin.
  if (!user?.admin) return <Navigate to="/financas" replace />;
  return <UserAdmin myId={user.id} />;
}

function UserAdmin({ myId }: { myId: number }) {
  const [users, setUsers] = useState<AdminUser[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [removing, setRemoving] = useState<AdminUser | null>(null);
  const dialog = useRef<HTMLDialogElement>(null);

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

  async function run(id: number, action: () => Promise<unknown>, fallback: string) {
    setBusyId(id);
    setError(null);
    try {
      await action();
      await load();
    } catch (err) {
      setError(messageFrom(err, fallback));
    } finally {
      setBusyId(null);
    }
  }

  function askRemoval(target: AdminUser) {
    setRemoving(target);
    dialog.current?.showModal();
  }

  async function confirmRemoval() {
    if (!removing) return;
    const { id } = removing;
    dialog.current?.close();
    await run(id, () => deleteUser(id), "Erro ao excluir a conta.");
  }

  if (!users) {
    return error ? (
      <p className="error-text" role="alert">{error}</p>
    ) : (
      <div className="page-loading">
        <span className="spinner" aria-label="Carregando" />
      </div>
    );
  }

  const blocked = users.filter((u) => !u.ativo).length;

  return (
    <div className="page-narrow">
      <div className="page-head">
        <div>
          <h1>Admin</h1>
          <p className="page-sub">Contas cadastradas. Os gastos e a renda de cada pessoa não aparecem aqui.</p>
        </div>
      </div>

      <div className="stat-tiles">
        <section className="panel stat-tile">
          <span className="stat-tile-label">Usuários</span>
          <span className="stat-tile-value">{users.length}</span>
          <span className="meta">contas cadastradas</span>
        </section>
        <section className="panel stat-tile">
          <span className="stat-tile-label">Bloqueados</span>
          <span className="stat-tile-value">{blocked}</span>
          <span className="meta">sem acesso ao app</span>
        </section>
      </div>

      {error && <p className="error-text" role="alert">{error}</p>}

      <section className="panel">
        <ul className="row-list">
          {users.map((u) => (
            <li key={u.id} className={`row-item admin-row ${u.ativo ? "" : "row-muted"}`}>
              <Avatar name={u.nome} size={38} />
              <div className="row-main">
                <span className="row-title">{u.nome}</span>
                <span className="meta admin-email">{u.email}</span>
              </div>
              <div className="admin-actions">
                {u.role === "ADMIN" && <span className="pill accent">admin</span>}
                {!u.ativo && <span className="pill negative">bloqueado</span>}
                {u.id === myId ? (
                  <span className="meta">sua conta</span>
                ) : (
                  <>
                    <button
                      type="button"
                      className="secondary admin-toggle"
                      disabled={busyId === u.id}
                      aria-label={`${u.ativo ? "Bloquear" : "Desbloquear"} ${u.nome}`}
                      onClick={() =>
                        run(u.id, () => (u.ativo ? blockUser(u.id) : unblockUser(u.id)), "Erro ao mudar o acesso.")
                      }
                    >
                      {u.ativo ? "Bloquear" : "Desbloquear"}
                    </button>
                    <button
                      type="button"
                      className="icon-btn"
                      disabled={busyId === u.id}
                      aria-label={`Excluir ${u.nome}`}
                      onClick={() => askRemoval(u)}
                    >
                      <TrashIcon size={18} />
                    </button>
                  </>
                )}
              </div>
            </li>
          ))}
        </ul>
      </section>

      <Dialog dialogRef={dialog} title="Excluir conta" onClose={() => setRemoving(null)}>
        {removing && (
          <>
            <p className="dialog-text">
              Excluir de vez a conta de <strong>{removing.nome}</strong> ({removing.email}), com os gastos, a renda e
              tudo o que ela guardou? Não dá para desfazer.
            </p>
            <div className="admin-confirm">
              <button type="button" className="danger" onClick={confirmRemoval}>Excluir conta</button>
              <button type="button" className="ghost" onClick={() => dialog.current?.close()}>Cancelar</button>
            </div>
          </>
        )}
      </Dialog>
    </div>
  );
}
