import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../context/useAuth";
import { Avatar } from "./Avatar";
import { FeedIcon, LogoutIcon, UserIcon, WalletIcon } from "./Icons";
import { LogoTile, Wordmark } from "./Logo";

const NAV = [
  { to: "/financas", label: "Financeiro", Icon: WalletIcon },
  { to: "/feed", label: "Feed", Icon: FeedIcon },
  { to: "/perfil", label: "Perfil", Icon: UserIcon },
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
        </nav>
        <div className="rail-bottom">
          <span title={user?.nome ?? user?.email}>
            <Avatar name={user?.nome ?? user?.email} size={40} />
          </span>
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
        <button type="button" className="icon-btn" onClick={handleLogout} aria-label="Sair">
          <LogoutIcon size={20} />
        </button>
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
    </div>
  );
}
