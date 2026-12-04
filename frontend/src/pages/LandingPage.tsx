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
    return <Navigate to={user.role === 'ADMIN' ? '/admin/dashboard' : '/member/dashboard'} replace />;
  }

  return (
    <div className="auth-page">
      <div className="auth-card landing-card">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '0.75rem' }}>
          <div className="brand-mark">UL</div>
          <div>
            <h1 style={{ fontSize: '1.4rem', margin: 0 }}>University Library Management System</h1>
            <p style={{ color: '#64748b', margin: '0.2rem 0 0', fontSize: '0.92rem' }}>
              Select your portal to sign in
            </p>
          </div>
        </div>

        <div className="portal-choices">
          <div className="portal-box">
            <div>
              <span className="badge badge-neutral" style={{ marginBottom: '0.5rem' }}>Staff & Librarians</span>
              <h2 style={{ fontSize: '1.1rem', marginBottom: '0.4rem' }}>Administrator Portal</h2>
              <p style={{ color: '#64748b', fontSize: '0.88rem', margin: 0 }}>
                Manage book inventory, register members, issue & return books, and view circulation reports.
              </p>
            </div>
            <Link to="/login/admin" className="btn btn-primary btn-full">
              Admin Sign In
            </Link>
          </div>

          <div className="portal-box">
            <div>
              <span className="badge badge-success" style={{ marginBottom: '0.5rem' }}>Students & Faculty</span>
              <h2 style={{ fontSize: '1.1rem', marginBottom: '0.4rem' }}>Member Portal</h2>
              <p style={{ color: '#64748b', fontSize: '0.88rem', margin: 0 }}>
                Search the library catalog, check book availability, track due dates, and view notifications.
              </p>
            </div>
            <Link to="/login/member" className="btn btn-secondary btn-full">
              Member Sign In
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
