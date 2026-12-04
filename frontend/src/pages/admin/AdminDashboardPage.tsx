import { useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { reportApi } from '../../api/libraryApi';
import { BorrowTransaction, DashboardStats } from '../../types';

export function AdminDashboardPage() {
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [categories, setCategories] = useState<Array<{ category: string; titleCount: number; totalCopies: number; availableCopies: number; issuedCopies: number }>>([]);
  const [recent, setRecent] = useState<BorrowTransaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    reportApi.adminDashboard()
      .then((data) => {
        setStats(data.stats);
        setCategories(data.categories);
        setRecent(data.recentTransactions);
      })
      .catch((err) => setError(err.message || 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <Layout title="Administrator Dashboard">
      {loading && <div className="page-loader"><div className="spinner" /><p>Loading dashboard...</p></div>}
      {error && <div className="error-banner">{error}</div>}

      {!loading && stats && (
        <>
          <div className="stats-grid">
            <div className="stat-card"><div className="stat-label">Total Book Titles</div><div className="stat-value">{stats.totalBooks}</div></div>
            <div className="stat-card"><div className="stat-label">Available Copies</div><div className="stat-value">{stats.availableCopies} / {stats.totalCopies}</div></div>
            <div className="stat-card"><div className="stat-label">Registered Members</div><div className="stat-value">{stats.activeMembers} / {stats.totalMembers}</div></div>
            <div className="stat-card"><div className="stat-label">Currently Issued</div><div className="stat-value">{stats.currentlyIssued}</div></div>
            <div className="stat-card"><div className="stat-label">Overdue</div><div className="stat-value" style={{ color: stats.overdueTransactions > 0 ? '#dc2626' : undefined }}>{stats.overdueTransactions}</div></div>
            <div className="stat-card"><div className="stat-label">Total Fines</div><div className="stat-value">${Number(stats.totalFines).toFixed(2)}</div></div>
          </div>

          <div className="card">
            <div className="card-header"><h2 className="card-title">Category Inventory Summary</h2></div>
            {categories.length === 0 ? (
              <div className="empty-state">No books in catalog yet.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Category</th>
                      <th>Titles</th>
                      <th>Total Copies</th>
                      <th>Available</th>
                      <th>Issued</th>
                    </tr>
                  </thead>
                  <tbody>
                    {categories.map((c) => (
                      <tr key={c.category}>
                        <td><strong>{c.category}</strong></td>
                        <td>{c.titleCount}</td>
                        <td>{c.totalCopies}</td>
                        <td>{c.availableCopies}</td>
                        <td>{c.issuedCopies}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="card">
            <div className="card-header"><h2 className="card-title">Recent Borrowing Activity</h2></div>
            {recent.length === 0 ? (
              <div className="empty-state">No borrowing transactions recorded yet.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Book</th>
                      <th>Member</th>
                      <th>Issue Date</th>
                      <th>Due Date</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {recent.map((tx) => (
                      <tr key={tx.id}>
                        <td>{tx.bookTitle}</td>
                        <td>{tx.memberName}</td>
                        <td>{tx.issueDate}</td>
                        <td>{tx.dueDate}</td>
                        <td>
                          <span className={`badge ${tx.status === 'RETURNED' ? 'badge-success' : tx.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>
                            {tx.status}
                          </span>
                        </td>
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
