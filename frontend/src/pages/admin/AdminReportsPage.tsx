import { useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { reportApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { DashboardStats } from '../../types';

export function AdminReportsPage() {
  const { showToast } = useToast();
  const [from, setFrom] = useState(new Date(Date.now() - 30 * 86400000).toISOString().slice(0, 10));
  const [to, setTo] = useState(new Date().toISOString().slice(0, 10));
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [inventory, setInventory] = useState<Array<{ category: string; titleCount: number; totalCopies: number; availableCopies: number; issuedCopies: number }>>([]);
  const [mostBorrowed, setMostBorrowed] = useState<Array<{ bookId: number; isbn: string; title: string; author: string; category: string; borrowCount: number }>>([]);
  const [periodTx, setPeriodTx] = useState<Array<{ id: number; bookTitle: string; isbn: string; memberName: string; membershipCode?: string; issueDate: string; dueDate: string; returnDate?: string | null; status: string; fineAmount: number }>>([]);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const data = await reportApi.adminReports(from, to);
      setStats(data.stats);
      setInventory(data.inventoryByCategory);
      setMostBorrowed(data.mostBorrowedBooks);
      setPeriodTx(data.periodTransactions);
    } catch (err: any) {
      showToast(err.message || 'Failed to load reports', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const exportCsv = () => {
    const headers = ['ID', 'Book Title', 'ISBN', 'Member', 'Code', 'Issue Date', 'Due Date', 'Return Date', 'Status', 'Fine'];
    const rows = periodTx.map((r) => [
      r.id,
      `"${r.bookTitle.replace(/"/g, '""')}"`,
      r.isbn,
      `"${r.memberName.replace(/"/g, '""')}"`,
      r.membershipCode || '',
      r.issueDate,
      r.dueDate,
      r.returnDate || '',
      r.status,
      r.fineAmount,
    ]);
    const csv = [headers.join(','), ...rows.map((r) => r.join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `library-transactions-${from}-to-${to}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <Layout title="Reports & Inventory">
      {loading && <div className="page-loader"><div className="spinner" /></div>}

      {!loading && stats && (
        <>
          <div className="stats-grid">
            <div className="stat-card"><div className="stat-label">Available vs Issued</div><div className="stat-value">{stats.availableCopies} / {stats.totalCopies - stats.availableCopies}</div></div>
            <div className="stat-card"><div className="stat-label">Active Members</div><div className="stat-value">{stats.activeMembers}</div></div>
            <div className="stat-card"><div className="stat-label">Overdue Transactions</div><div className="stat-value">{stats.overdueTransactions}</div></div>
            <div className="stat-card"><div className="stat-label">Fine Collection</div><div className="stat-value">${Number(stats.totalFines).toFixed(2)}</div></div>
          </div>

          <div className="card">
            <div className="card-header"><h2 className="card-title">Inventory by Category</h2></div>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Category</th><th>Titles</th><th>Total Copies</th><th>Available</th><th>Issued</th></tr></thead>
                <tbody>
                  {inventory.map((c) => (
                    <tr key={c.category}>
                      <td><strong>{c.category}</strong></td><td>{c.titleCount}</td><td>{c.totalCopies}</td><td>{c.availableCopies}</td><td>{c.issuedCopies}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card">
            <div className="card-header"><h2 className="card-title">Most Borrowed Books</h2></div>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Title</th><th>Author</th><th>ISBN</th><th>Category</th><th>Total Borrows</th></tr></thead>
                <tbody>
                  {mostBorrowed.map((b) => (
                    <tr key={b.bookId}>
                      <td><strong>{b.title}</strong></td><td>{b.author}</td><td>{b.isbn}</td><td>{b.category}</td><td>{b.borrowCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Transactions in Period</h2>
              <div className="action-group">
                <input type="date" className="input" value={from} onChange={(e) => setFrom(e.target.value)} />
                <input type="date" className="input" value={to} onChange={(e) => setTo(e.target.value)} />
                <button type="button" className="btn btn-secondary btn-sm" onClick={load}>Apply</button>
                <button type="button" className="btn btn-primary btn-sm" onClick={exportCsv} disabled={periodTx.length === 0}>Export CSV</button>
              </div>
            </div>
            {periodTx.length === 0 ? (
              <div className="empty-state">No transactions in the selected date range.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Book</th><th>Member</th><th>Issue Date</th><th>Due Date</th><th>Return Date</th><th>Status</th><th>Fine</th></tr></thead>
                  <tbody>
                    {periodTx.map((t) => (
                      <tr key={t.id}>
                        <td>{t.bookTitle}</td>
                        <td>{t.memberName}</td>
                        <td>{t.issueDate}</td>
                        <td>{t.dueDate}</td>
                        <td>{t.returnDate || '—'}</td>
                        <td><span className={`badge ${t.status === 'RETURNED' ? 'badge-success' : t.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>{t.status}</span></td>
                        <td>${Number(t.fineAmount).toFixed(2)}</td>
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
