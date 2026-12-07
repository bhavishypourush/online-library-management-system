import { FormEvent, useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { ApiError } from '../api/client';
import { Role } from '../types';

export function LoginPage({ role }: { role: Role }) {
  const { user, loginAdmin, loginMember } = useAuth();
  const navigate = useNavigate();

  const isAdmin = role === 'ADMIN';
  const [username, setUsername] = useState(isAdmin ? 'admin' : 'member');
  const [password, setPassword] = useState('@123');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setUsername(isAdmin ? 'admin' : 'member');
    setPassword('@123');
    setError(null);
  }, [isAdmin]);

  if (user) {
    return <Navigate to={user.role === 'ADMIN' ? '/admin/books' : '/member/catalog'} replace />;
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!username.trim() || !password) {
      setError('Username and password are required.');
      return;
    }

    setSubmitting(true);
    try {
      const loggedIn = isAdmin
        ? await loginAdmin(username.trim(), password)
        : await loginMember(username.trim(), password);
      navigate(loggedIn.role === 'ADMIN' ? '/admin/books' : '/member/catalog', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to sign in. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-split">
      <section className="login-brand-panel">
        <div className="login-eyebrow">LIBRARY</div>
        <h1 className="login-brand-title">Library Management System</h1>
        <p className="login-brand-desc">
          Manage books, members, borrowing, and returns in one organized university library workspace.
        </p>
        <div className="login-tagline">Secure • Simple • Organized</div>
      </section>

      <section className="login-form-panel">
        <div className="login-card">
          <div className="portal-switch">
            <button
              type="button"
              className={`btn ${isAdmin ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => navigate('/login/admin')}
            >
              Librarian Portal
            </button>
            <button
              type="button"
              className={`btn ${!isAdmin ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => navigate('/login/member')}
            >
              Member Portal
            </button>
          </div>

          <h2 style={{ fontSize: '1.35rem', marginBottom: '0.25rem' }}>Welcome back</h2>
          <p style={{ color: '#64748b', fontSize: '0.88rem', marginBottom: '1.15rem' }}>
            {isAdmin
              ? 'Sign in to continue to the Librarian dashboard'
              : 'Sign in to continue to the Member dashboard'}
          </p>

          {error && <div className="error-banner" role="alert">{error}</div>}

          <form onSubmit={handleSubmit} noValidate>
            <div className="field">
              <label htmlFor="username">Username</label>
              <input
                id="username"
                type="text"
                className="input"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                autoComplete="username"
                required
              />
            </div>

            <div className="field">
              <label htmlFor="password">Password</label>
              <div className="password-wrap">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  className="input"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  autoComplete="current-password"
                  required
                />
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => setShowPassword((v) => !v)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>

            <button type="submit" className="btn btn-primary btn-full" disabled={submitting}>
              {submitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <div className="demo-box">
            <div className="demo-box-title">Demo Login Credentials</div>
            <div><strong>Librarian:</strong> Username: <code>admin</code> &nbsp;|&nbsp; Password: <code>@123</code></div>
            <div style={{ marginTop: '0.25rem' }}><strong>Member:</strong> Username: <code>member</code> &nbsp;|&nbsp; Password: <code>@123</code></div>
          </div>
        </div>
      </section>
    </div>
  );
}
