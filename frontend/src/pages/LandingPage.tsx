import { Link, Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function LandingPage() {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <div className="page-loader">
        <div className="spinner" />
        <p>Loading...</p>
      </div>
    );
  }

  if (user) {
    return <Navigate to={user.role === 'ADMIN' ? '/admin/books' : '/member/catalog'} replace />;
  }

  return (
    <div className="landing-page">
      <header className="landing-nav">
        <div className="landing-nav-inner">
          <div className="landing-brand">
            <span className="landing-brand-dot" />
            <span>Library Management System</span>
          </div>
          <nav className="landing-nav-actions" aria-label="Portal login links">
            <Link to="/login/admin" className="btn btn-outline-light btn-sm">
              Admin Login
            </Link>
            <Link to="/login/member" className="btn btn-light btn-sm">
              Member Login
            </Link>
          </nav>
        </div>
      </header>

      <main className="landing-main">
        <section className="hero-section">
          <div className="hero-eyebrow">ONLINE LIBRARY PORTAL</div>
          <h1 className="hero-title">Manage Books, Members &amp; Borrowing in One Place</h1>
          <p className="hero-subtitle">
            A clean, role-based Library Management System built with Java 17, Jakarta Servlets,
            PostgreSQL, and React for seamless catalog search, issue/return tracking, and reporting.
          </p>
          <div className="hero-actions">
            <Link to="/login/admin" className="btn btn-primary btn-lg">
              Librarian / Admin Login
            </Link>
            <Link to="/login/member" className="btn btn-secondary btn-lg">
              Member Login
            </Link>
          </div>
        </section>

        <section className="feature-grid" aria-label="System highlights">
          <div className="feature-card">
            <div className="feature-tag">Catalog &amp; Search</div>
            <h3>Organized Book Inventory</h3>
            <p>
              Search books by title, author, ISBN, or category with real-time copy availability and shelf locations.
            </p>
          </div>

          <div className="feature-card">
            <div className="feature-tag">Borrow &amp; Return</div>
            <h3>Transactional Tracking</h3>
            <p>
              Issue and return books safely with due dates, automatic overdue fine calculation, and full borrowing history.
            </p>
          </div>

          <div className="feature-card">
            <div className="feature-tag">Reports &amp; Notices</div>
            <h3>Live Insights &amp; Alerts</h3>
            <p>
              Generate category inventory and circulation reports with CSV export, plus instant member notifications.
            </p>
          </div>
        </section>

        <section className="landing-demo-strip" aria-label="Demo credentials">
          <strong>Demo Login Credentials:</strong>
          <span>Librarian: <code>admin</code> / <code>@123</code></span>
          <span>Member: <code>member</code> / <code>@123</code></span>
        </section>
      </main>
    </div>
  );
}
