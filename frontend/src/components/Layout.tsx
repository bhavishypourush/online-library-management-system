import { ReactNode } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

interface NavItem {
  to: string;
  label: string;
}

const ADMIN_TABS: NavItem[] = [
  { to: '/admin/books', label: 'Books' },
  { to: '/admin/members', label: 'Members' },
  { to: '/admin/transactions', label: 'Transactions' },
  { to: '/admin/notifications', label: 'Notifications' },
  { to: '/admin/reports', label: 'Inventory Report' },
];

const MEMBER_TABS: NavItem[] = [
  { to: '/member/catalog', label: 'Book Search' },
  { to: '/member/borrow-return', label: 'Borrow / Return' },
  { to: '/member/borrowings', label: 'Borrowing History' },
  { to: '/member/profile', label: 'Profile' },
  { to: '/member/notifications', label: 'Notifications' },
];

export function Layout({ title, children }: { title: string; children: ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const isAdmin = user?.role === 'ADMIN';
  const tabs = isAdmin ? ADMIN_TABS : MEMBER_TABS;

  const handleLogout = async () => {
    await logout();
    navigate(isAdmin ? '/login/admin' : '/login/member');
  };

  return (
    <div className="app-shell">
      <header className="app-header">
        <div>
          <h1 className="header-title">Library Management System</h1>
          <div className="header-subtitle">
            {isAdmin
              ? 'Librarian Dashboard • Manage your library with ease'
              : 'Member Dashboard • Search, borrow and manage your library activity'}
          </div>
        </div>
        <div className="header-right">
          <span className="header-user">• {user?.fullName || (isAdmin ? 'Library Admin' : 'Member')}</span>
          <button type="button" className="btn btn-outline-light btn-sm" onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </header>

      <nav className="tabs-bar" aria-label="Portal navigation">
        {tabs.map((tab) => (
          <NavLink
            key={tab.to}
            to={tab.to}
            className={({ isActive }) => `tab-link ${isActive ? 'tab-link-active' : ''}`}
          >
            {tab.label}
          </NavLink>
        ))}
      </nav>

      <main className="content-area">
        <div className="workspace-inner">
          <h2 style={{ fontSize: '1.3rem', marginBottom: '1rem', color: '#0f172a' }}>{title}</h2>
          {children}
        </div>
      </main>
    </div>
  );
}
