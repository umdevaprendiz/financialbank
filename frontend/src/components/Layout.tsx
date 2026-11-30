import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../context/useAuth";
import { Avatar } from "./Avatar";
import { ChartIcon, LogoutIcon, RepeatIcon, ShieldIcon, TagIcon, UserIcon, WalletIcon } from "./Icons";
import { LogoTile, Wordmark } from "./Logo";
import { NotificationBell } from "./NotificationBell";
import { Toasts } from "./Toasts";
import { NotificationsProvider } from "../context/NotificationsProvider";

const NAV = [
  { to: "/financas", label: "Financeiro", Icon: WalletIcon },
  { to: "/gastos", label: "Gastos", Icon: ChartIcon },
  { to: "/categorias", label: "Orçamentos", Icon: TagIcon },
  { to: "/recorrentes", label: "Recorrentes", Icon: RepeatIcon },
  { to: "/conta", label: "Conta", Icon: UserIcon },
];

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate("/");
  }

  const railClass = ({ isActive }: { isActive: boolean }) => (isActive ? "rail-link active" : "rail-link");
  const tabClass = ({ isActive }: { isActive: boolean }) => (isActive ? "active" : "");

  return (
    <NotificationsProvider>
    <div className="app-shell">
      <aside className="rail">
        <Link to="/" className="rail-logo" aria-label="FinancialBank, início">
          <LogoTile size={40} />
        </Link>
        <nav className="rail-nav" aria-label="Principal">
          {NAV.map(({ to, label, Icon }) => (
            <NavLink key={to} to={to} className={railClass} aria-label={label}>
              <Icon size={22} />
              <span className="rail-tip" aria-hidden="true">{label}</span>
            </NavLink>
          ))}
          {user?.admin && (
            <NavLink to="/admin" className={railClass} aria-label="Admin">
              <ShieldIcon size={22} />
              <span className="rail-tip" aria-hidden="true">Admin</span>
            </NavLink>
          )}
        </nav>
        <div className="rail-bottom">
          <NotificationBell placement="rail" />
          <Link to="/conta" className="rail-avatar" title={user?.nome ?? user?.email} aria-label="Sua conta">
            <Avatar name={user?.nome ?? user?.email} color={user?.avatar} size={40} />
          </Link>
          <button type="button" className="rail-btn" onClick={handleLogout} aria-label="Sair">
            <LogoutIcon size={22} />
            <span className="rail-tip" aria-hidden="true">Sair</span>
          </button>
        </div>
      </aside>

      <header className="mobile-topbar">
        <Link to="/" aria-label="FinancialBank, início">
          <Wordmark size={26} />
        </Link>
        <div className="mobile-actions">
          {/* No celular o atalho fica no topo: a barra de abas já está cheia. */}
          {user?.admin && (
            <NavLink to="/admin" className="icon-btn icon-link" aria-label="Admin">
              <ShieldIcon size={20} />
            </NavLink>
          )}
          <NotificationBell placement="top" />
          <button type="button" className="icon-btn" onClick={handleLogout} aria-label="Sair">
            <LogoutIcon size={20} />
          </button>
        </div>
      </header>

      <main className="app-main">
        <Outlet />
      </main>

      <nav className="tab-bar" aria-label="Principal">
        {NAV.map(({ to, label, Icon }) => (
          <NavLink key={to} to={to} className={tabClass}>
            <Icon size={20} />
            <span>{label}</span>
          </NavLink>
        ))}
      </nav>

      <Toasts />
    </div>
    </NotificationsProvider>
  );
}
