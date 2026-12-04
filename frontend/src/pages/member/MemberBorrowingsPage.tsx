import { useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { transactionApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { BorrowTransaction } from '../../types';

export function MemberBorrowingsPage() {
  const { showToast } = useToast();
  const [items, setItems] = useState<BorrowTransaction[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [status, setStatus] = useState('ALL');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    transactionApi.listMember({ status, page, size: 12 })
      .then((data) => {
        setItems(data.items);
        setTotal(data.total);
      })
      .catch((err) => showToast(err.message || 'Failed to load borrowing history', 'error'))
      .finally(() => setLoading(false));
  }, [page, status]);

  return (
    <Layout title="My Borrowings & History">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Borrowing Records ({total})</h2>
          <select className="select" value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }}>
            <option value="ALL">All Records</option>
            <option value="ISSUED">Currently Issued</option>
            <option value="OVERDUE">Overdue</option>
            <option value="RETURNED">Returned</option>
          </select>
        </div>

        {loading ? (
          <div className="page-loader"><div className="spinner" /></div>
        ) : items.length === 0 ? (
          <div className="empty-state">No borrowing records found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Book</th><th>ISBN</th><th>Issue Date</th><th>Due Date</th><th>Return Date</th><th>Status</th><th>Fine</th></tr>
              </thead>
              <tbody>
                {items.map((tx) => (
                  <tr key={tx.id}>
                    <td><strong>{tx.bookTitle}</strong></td>
                    <td>{tx.bookIsbn}</td>
                    <td>{tx.issueDate}</td>
                    <td>{tx.dueDate}</td>
                    <td>{tx.returnDate || '—'}</td>
                    <td>
                      <span className={`badge ${tx.status === 'RETURNED' ? 'badge-success' : tx.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>
                        {tx.status}
                      </span>
                    </td>
                    <td>${Number(tx.fineAmount).toFixed(2)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="pagination">
          <span>Page {page} of {Math.max(1, Math.ceil(total / 12))}</span>
          <div className="action-group">
            <button type="button" className="btn btn-secondary btn-sm" disabled={page <= 1} onClick={() => setPage((p) => p - 1)}>Previous</button>
            <button type="button" className="btn btn-secondary btn-sm" disabled={page * 12 >= total} onClick={() => setPage((p) => p + 1)}>Next</button>
          </div>
        </div>
      </div>
    </Layout>
  );
}
