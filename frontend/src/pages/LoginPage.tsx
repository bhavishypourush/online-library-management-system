import { FormEvent, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { ApiError } from '../api/client';
import { Role } from '../types';

export function LoginPage({ role }: { role: Role }) {
  const { user, loginAdmin, loginMember } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (user) {
    return <Navigate to={user.role === 'ADMIN' ? '/admin/dashboard' : '/member/dashboard'} replace />;
  }

  const isAdmin = role === 'ADMIN';

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!email.trim() || !password) {
      setError('Email and password are required.');
      return;
    }

    setSubmitting(true);
    try {
      const loggedIn = isAdmin
        ? await loginAdmin(email.trim(), password)
        : await loginMember(email.trim(), password);
      navigate(loggedIn.role === 'ADMIN' ? '/admin/dashboard' : '/member/dashboard', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to sign in. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div style={{ marginBottom: '1.25rem' }}>
          <Link to="/" style={{ fontSize: '0.85rem', color: '#1d4ed8', textDecoration: 'none' }}>
            ← Back to portal selection
          </Link>
          <h1 style={{ fontSize: '1.35rem', marginTop: '0.6rem', marginBottom: '0.25rem' }}>
            {isAdmin ? 'Administrator Sign In' : 'Member Sign In'}
          </h1>
          <p style={{ color: '#64748b', fontSize: '0.88rem', margin: 0 }}>
            {isAdmin
              ? 'Sign in with your library administrator account.'
              : 'Sign in with your registered student or faculty email.'}
          </p>
        </div>

        {error && <div className="error-banner" role="alert">{error}</div>}

        <form onSubmit={handleSubmit} noValidate>
          <div className="field">
            <label htmlFor="email">Email Address</label>
            <input
              id="email"
              type="email"
              className="input"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder={isAdmin ? 'admin@library.edu' : 'student@college.edu'}
              autoComplete="email"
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

          <button type="submit" className="btn btn-primary btn-full" disabled={submitting} style={{ marginTop: '0.5rem' }}>
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div style={{ marginTop: '1.25rem', textAlign: 'center', fontSize: '0.85rem', color: '#64748b' }}>
          {isAdmin ? (
            <>Not an administrator? <Link to="/login/member">Member Sign In</Link></>
          ) : (
            <>Library staff? <Link to="/login/admin">Administrator Sign In</Link></>
          )}
        </div>
      </div>
    </div>
  );
}
