import { createContext, useContext, useEffect, useState, ReactNode } from 'react';
import { authApi } from '../api/libraryApi';
import { setCsrfToken } from '../api/client';
import { User } from '../types';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  loginAdmin: (email: string, password: string) => Promise<User>;
  loginMember: (email: string, password: string) => Promise<User>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshUser = async () => {
    try {
      const data = await authApi.me();
      setUser(data.user);
      setCsrfToken(data.csrfToken);
    } catch {
      setUser(null);
      setCsrfToken(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    refreshUser();
  }, []);

  const loginAdmin = async (email: string, password: string) => {
    const data = await authApi.adminLogin(email, password);
    setCsrfToken(data.csrfToken);
    setUser(data.user);
    return data.user;
  };

  const loginMember = async (email: string, password: string) => {
    const data = await authApi.memberLogin(email, password);
    setCsrfToken(data.csrfToken);
    setUser(data.user);
    return data.user;
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
      setCsrfToken(null);
    }
  };

  return (
    <AuthContext.Provider value={{ user, loading, loginAdmin, loginMember, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
