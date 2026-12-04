import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Role } from '../types';

export function ProtectedRoute({ role, children }: { role: Role; children: JSX.Element }) {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <div className="page-loader">
        <div className="spinner" />
        <p>Verifying session...</p>
      </div>
    );
  }

  if (!user) {
    return <Navigate to={role === 'ADMIN' ? '/login/admin' : '/login/member'} replace />;
  }

  if (user.role !== role) {
    return <Navigate to={user.role === 'ADMIN' ? '/admin/dashboard' : '/member/dashboard'} replace />;
  }

  return children;
}
