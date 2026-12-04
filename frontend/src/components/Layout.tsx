import { ReactNode, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

interface NavItem {
  to: string;
  label: string;
}

const ADMIN_NAV: NavItem[] = [
  { to: '/admin/dashboard', label: 'Dashboard' },
  { to: '/admin/books', label: 'Books' },
  { to: '/admin/members', label: 'Members' },
  { to: '/admin/transactions', label: 'Issue & Return' },
  { to: '/admin/notifications', label: 'Notifications' },
  { to: '/admin/reports', label: 'Reports' },
];

const MEMBER_NAV: NavItem[] = [
  { to: '/member/dashboard', label: 'Dashboard' },
  { to: '/member/catalog', label: 'Browse Books' },
  { to: '/member/borrowings', label: 'My Borrowings' },
  { to: '/member/notifications', label: 'Notifications' },
  { to: '/member/profile', label: 'Profile' },
];

export function Layout({ title, children }: { title: string; children: ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  const isAdmin = user?.role === 'ADMIN';
  const navItems = isAdmin ? ADMIN_NAV : MEMBER_NAV;

  const handleLogout = async () => {
    await logout();
    navigate(isAdmin ? '/login/admin' : '/login/member');
  };

  return (
    <div className="app-shell">
      <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">UL</div>
          <div>
            <div className="brand-title">University Library</div>
            <div className={`portal-tag ${isAdmin ? 'tag-admin' : 'tag-member'}`}>
              {isAdmin ? 'Admin Portal' : 'Member Portal'}
            </div>
          </div>
        </div>

        <nav className="sidebar-nav" aria-label="Main navigation">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) => `nav-link ${isActive ? 'nav-link-active' : ''}`}
              onClick={() => setMenuOpen(false)}
            >
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="user-chip">
            <div className="user-name">{user?.fullName}</div>
            <div className="user-meta">{user?.email}</div>
          </div>
          <button type="button" className="btn btn-outline-light btn-full" onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </aside>

      {menuOpen && <div className="sidebar-overlay" onClick={() => setMenuOpen(false)} />}

      <div className="main-area">
        <header className="topbar">
          <button
            type="button"
            className="menu-toggle"
            onClick={() => setMenuOpen(!menuOpen)}
            aria-label="Toggle navigation"
          >
            ☰
          </button>
          <h1 className="page-title">{title}</h1>
          <div className="topbar-right">
            <span className="badge badge-neutral">{user?.role}</span>
          </div>
        </header>

        <main className="content-area">{children}</main>
      </div>
    </div>
  );
}
