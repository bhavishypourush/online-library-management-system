import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Layout } from '../../components/Layout';
import { reportApi } from '../../api/libraryApi';
import { BorrowTransaction, NotificationItem, User } from '../../types';

export function MemberDashboardPage() {
  const [profile, setProfile] = useState<User | null>(null);
  const [active, setActive] = useState<BorrowTransaction[]>([]);
  const [overdue, setOverdue] = useState<BorrowTransaction[]>([]);
  const [historyCount, setHistoryCount] = useState(0);
  const [unread, setUnread] = useState(0);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    reportApi.memberDashboard()
      .then((data) => {
        setProfile(data.profile);
        setActive(data.activeTransactions);
        setOverdue(data.overdueTransactions);
        setHistoryCount(data.totalHistoryCount);
        setUnread(data.notifications.unreadCount);
        setNotifications(data.notifications.items.slice(0, 5));
      })
      .catch((err) => setError(err.message || 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <Layout title="Member Dashboard">
      {loading && <div className="page-loader"><div className="spinner" /></div>}
      {error && <div className="error-banner">{error}</div>}

      {!loading && profile && (
        <>
          <div className="stats-grid">
            <div className="stat-card"><div className="stat-label">Membership Code</div><div className="stat-value" style={{ fontSize: '1.25rem' }}>{profile.membershipCode || '—'}</div></div>
            <div className="stat-card"><div className="stat-label">Currently Borrowed</div><div className="stat-value">{active.length}</div></div>
            <div className="stat-card"><div className="stat-label">Overdue Books</div><div className="stat-value" style={{ color: overdue.length > 0 ? '#dc2626' : undefined }}>{overdue.length}</div></div>
            <div className="stat-card"><div className="stat-label">Total Borrowings</div><div className="stat-value">{historyCount}</div></div>
            <div className="stat-card"><div className="stat-label">Unread Notifications</div><div className="stat-value">{unread}</div></div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Currently Borrowed & Upcoming Due Dates</h2>
              <Link to="/member/borrowings" className="btn btn-secondary btn-sm">View All History</Link>
            </div>
            {active.length === 0 && overdue.length === 0 ? (
              <div className="empty-state">You have no books currently checked out. <Link to="/member/catalog">Browse catalog</Link></div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Book</th><th>Issue Date</th><th>Due Date</th><th>Status</th></tr></thead>
                  <tbody>
                    {[...overdue, ...active].map((tx) => (
                      <tr key={tx.id}>
                        <td><strong>{tx.bookTitle}</strong></td>
                        <td>{tx.issueDate}</td>
                        <td>{tx.dueDate}</td>
                        <td><span className={`badge ${tx.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>{tx.status}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Recent Notifications</h2>
              <Link to="/member/notifications" className="btn btn-secondary btn-sm">View All</Link>
            </div>
            {notifications.length === 0 ? (
              <div className="empty-state">No notifications yet.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Title</th><th>Message</th><th>Date</th></tr></thead>
                  <tbody>
                    {notifications.map((n) => (
                      <tr key={n.id}>
                        <td><strong>{n.title}</strong></td>
                        <td>{n.message}</td>
                        <td style={{ fontSize: '0.82rem', color: '#64748b' }}>{new Date(n.createdAt).toLocaleDateString()}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </Layout>
  );
}
