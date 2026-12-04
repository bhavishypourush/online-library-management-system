import { FormEvent, useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { bookApi, memberApi, transactionApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { Book, BorrowTransaction, User } from '../../types';

export function AdminTransactionsPage() {
  const { showToast } = useToast();
  const [transactions, setTransactions] = useState<BorrowTransaction[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('ALL');
  const [loading, setLoading] = useState(true);

  const [books, setBooks] = useState<Book[]>([]);
  const [members, setMembers] = useState<User[]>([]);
  const [issueOpen, setIssueOpen] = useState(false);
  const [issueForm, setIssueForm] = useState({
    bookId: '',
    memberId: '',
    issueDate: new Date().toISOString().slice(0, 10),
    dueDate: new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10),
    remarks: '',
  });
  const [submitting, setSubmitting] = useState(false);
  const [returnTarget, setReturnTarget] = useState<BorrowTransaction | null>(null);

  const loadTransactions = async (targetPage = page) => {
    setLoading(true);
    try {
      const data = await transactionApi.listAdmin({ q, status, page: targetPage, size: 12 });
      setTransactions(data.items);
      setTotal(data.total);
    } catch (err: any) {
      showToast(err.message || 'Failed to load transactions', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTransactions(page);
  }, [page, status]);

  const openIssueModal = async () => {
    try {
      const [bData, mData] = await Promise.all([
        bookApi.listAdmin({ availability: 'AVAILABLE', page: 1, size: 100 }),
        memberApi.list({ status: 'ACTIVE', page: 1, size: 100 }),
      ]);
      setBooks(bData.items);
      setMembers(mData.items);
      setIssueOpen(true);
    } catch (err: any) {
      showToast(err.message || 'Failed to load books or members', 'error');
    }
  };

  const handleIssue = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await transactionApi.issue({
        bookId: Number(issueForm.bookId),
        memberId: Number(issueForm.memberId),
        issueDate: issueForm.issueDate,
        dueDate: issueForm.dueDate,
        remarks: issueForm.remarks.trim() || undefined,
      });
      showToast('Book issued successfully');
      setIssueOpen(false);
      loadTransactions(1);
    } catch (err: any) {
      showToast(err.message || 'Failed to issue book', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleReturn = async () => {
    if (!returnTarget) return;
    try {
      const updated = await transactionApi.returnBook(returnTarget.id, {});
      showToast(
        updated.fineAmount > 0
          ? `Book returned. Overdue fine: $${Number(updated.fineAmount).toFixed(2)}`
          : 'Book returned successfully'
      );
      setReturnTarget(null);
      loadTransactions(page);
    } catch (err: any) {
      showToast(err.message || 'Failed to return book', 'error');
      setReturnTarget(null);
    }
  };

  return (
    <Layout title="Borrow & Return Management">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Transactions ({total})</h2>
          <button type="button" className="btn btn-primary" onClick={openIssueModal}>+ Issue Book</button>
        </div>

        <form className="toolbar" onSubmit={(e) => { e.preventDefault(); setPage(1); loadTransactions(1); }}>
          <input className="input" placeholder="Search book title, ISBN, member..." value={q} onChange={(e) => setQ(e.target.value)} style={{ minWidth: '240px', flex: 1 }} />
          <select className="select" value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }}>
            <option value="ALL">All Statuses</option>
            <option value="ISSUED">Issued</option>
            <option value="OVERDUE">Overdue</option>
            <option value="RETURNED">Returned</option>
          </select>
          <button type="submit" className="btn btn-secondary">Filter</button>
        </form>

        {loading ? (
          <div className="page-loader"><div className="spinner" /></div>
        ) : transactions.length === 0 ? (
          <div className="empty-state">No transactions found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Book</th>
                  <th>Member</th>
                  <th>Issue Date</th>
                  <th>Due Date</th>
                  <th>Return Date</th>
                  <th>Status</th>
                  <th>Fine</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {transactions.map((tx) => (
                  <tr key={tx.id}>
                    <td>
                      <strong>{tx.bookTitle}</strong>
                      <div style={{ fontSize: '0.8rem', color: '#64748b' }}>{tx.bookIsbn}</div>
                    </td>
                    <td>
                      {tx.memberName}
                      <div style={{ fontSize: '0.8rem', color: '#64748b' }}>{tx.membershipCode || tx.memberEmail}</div>
                    </td>
                    <td>{tx.issueDate}</td>
                    <td>{tx.dueDate}</td>
                    <td>{tx.returnDate || '—'}</td>
                    <td>
                      <span className={`badge ${tx.status === 'RETURNED' ? 'badge-success' : tx.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>
                        {tx.status}
                      </span>
                    </td>
                    <td>${Number(tx.fineAmount).toFixed(2)}</td>
                    <td>
                      {tx.status !== 'RETURNED' ? (
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => setReturnTarget(tx)}>
                          Mark Returned
                        </button>
                      ) : (
                        <span style={{ color: '#64748b', fontSize: '0.82rem' }}>Completed</span>
                      )}
                    </td>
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

      {issueOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-card">
            <div className="modal-header">
              <h3>Issue Book</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setIssueOpen(false)}>×</button>
            </div>
            <form onSubmit={handleIssue}>
              <div className="field">
                <label>Select Member *</label>
                <select className="select" required value={issueForm.memberId} onChange={(e) => setIssueForm({ ...issueForm, memberId: e.target.value })}>
                  <option value="">-- Choose active member --</option>
                  {members.map((m) => (
                    <option key={m.id} value={m.id}>{m.fullName} ({m.membershipCode})</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Select Available Book *</label>
                <select className="select" required value={issueForm.bookId} onChange={(e) => setIssueForm({ ...issueForm, bookId: e.target.value })}>
                  <option value="">-- Choose available book --</option>
                  {books.map((b) => (
                    <option key={b.id} value={b.id}>{b.title} — {b.availableCopies} avail</option>
                  ))}
                </select>
              </div>
              <div className="form-grid">
                <div className="field"><label>Issue Date *</label><input className="input" type="date" required value={issueForm.issueDate} onChange={(e) => setIssueForm({ ...issueForm, issueDate: e.target.value })} /></div>
                <div className="field"><label>Due Date *</label><input className="input" type="date" required value={issueForm.dueDate} onChange={(e) => setIssueForm({ ...issueForm, dueDate: e.target.value })} /></div>
              </div>
              <div className="field"><label>Remarks</label><input className="input" value={issueForm.remarks} onChange={(e) => setIssueForm({ ...issueForm, remarks: e.target.value })} /></div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setIssueOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>{submitting ? 'Issuing...' : 'Issue Book'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(returnTarget)}
        title="Confirm Book Return"
        message={`Process return for "${returnTarget?.bookTitle}" borrowed by ${returnTarget?.memberName}? Any overdue fine ($5/day) will be calculated automatically.`}
        confirmLabel="Confirm Return"
        onConfirm={handleReturn}
        onCancel={() => setReturnTarget(null)}
      />
    </Layout>
  );
}
