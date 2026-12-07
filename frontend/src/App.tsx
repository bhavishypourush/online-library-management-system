import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { LandingPage } from './pages/LandingPage';
import { LoginPage } from './pages/LoginPage';
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';
import { AdminBooksPage } from './pages/admin/AdminBooksPage';
import { AdminMembersPage } from './pages/admin/AdminMembersPage';
import { AdminTransactionsPage } from './pages/admin/AdminTransactionsPage';
import { AdminNotificationsPage } from './pages/admin/AdminNotificationsPage';
import { AdminReportsPage } from './pages/admin/AdminReportsPage';
import { MemberDashboardPage } from './pages/member/MemberDashboardPage';
import { MemberCatalogPage } from './pages/member/MemberCatalogPage';
import { MemberBorrowReturnPage } from './pages/member/MemberBorrowReturnPage';
import { MemberBorrowingsPage } from './pages/member/MemberBorrowingsPage';
import { MemberNotificationsPage } from './pages/member/MemberNotificationsPage';
import { MemberProfilePage } from './pages/member/MemberProfilePage';

export default function App() {
  return (
    <ToastProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/login/admin" element={<LoginPage role="ADMIN" />} />
            <Route path="/login/member" element={<LoginPage role="MEMBER" />} />

            <Route path="/admin/dashboard" element={<ProtectedRoute role="ADMIN"><AdminDashboardPage /></ProtectedRoute>} />
            <Route path="/admin/books" element={<ProtectedRoute role="ADMIN"><AdminBooksPage /></ProtectedRoute>} />
            <Route path="/admin/members" element={<ProtectedRoute role="ADMIN"><AdminMembersPage /></ProtectedRoute>} />
            <Route path="/admin/transactions" element={<ProtectedRoute role="ADMIN"><AdminTransactionsPage /></ProtectedRoute>} />
            <Route path="/admin/notifications" element={<ProtectedRoute role="ADMIN"><AdminNotificationsPage /></ProtectedRoute>} />
            <Route path="/admin/reports" element={<ProtectedRoute role="ADMIN"><AdminReportsPage /></ProtectedRoute>} />

            <Route path="/member/dashboard" element={<ProtectedRoute role="MEMBER"><MemberDashboardPage /></ProtectedRoute>} />
            <Route path="/member/catalog" element={<ProtectedRoute role="MEMBER"><MemberCatalogPage /></ProtectedRoute>} />
            <Route path="/member/borrow-return" element={<ProtectedRoute role="MEMBER"><MemberBorrowReturnPage /></ProtectedRoute>} />
            <Route path="/member/borrowings" element={<ProtectedRoute role="MEMBER"><MemberBorrowingsPage /></ProtectedRoute>} />
            <Route path="/member/notifications" element={<ProtectedRoute role="MEMBER"><MemberNotificationsPage /></ProtectedRoute>} />
            <Route path="/member/profile" element={<ProtectedRoute role="MEMBER"><MemberProfilePage /></ProtectedRoute>} />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
  );
}
