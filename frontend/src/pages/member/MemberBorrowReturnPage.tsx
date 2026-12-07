import { useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { bookApi, transactionApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { Book, BorrowTransaction } from '../../types';

export function MemberBorrowReturnPage() {
  const { showToast } = useToast();
  const [availableBooks, setAvailableBooks] = useState<Book[]>([]);
  const [activeTx, setActiveTx] = useState<BorrowTransaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<number | null>(null);

  const load = async () => {
    setLoading(true);
    try {
      const [booksRes, txRes] = await Promise.all([
        bookApi.listMember({ availability: 'AVAILABLE', page: 1, size: 50 }),
        transactionApi.listMember({ status: 'ISSUED', page: 1, size: 50 }),
      ]);
      setAvailableBooks(booksRes.items);
      setActiveTx(txRes.items);
    } catch (err: any) {
      showToast(err.message || 'Failed to load borrow/return data', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const handleBorrow = async (bookId: number) => {
    setBusyId(bookId);
    try {
      await transactionApi.memberBorrow(bookId);
      showToast('Book borrowed successfully');
      load();
    } catch (err: any) {
      showToast(err.message || 'Unable to borrow book', 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleReturn = async (txId: number) => {
    setBusyId(txId);
    try {
      const updated = await transactionApi.memberReturn(txId);
      showToast(
        updated.fineAmount > 0
          ? `Book returned. Overdue fine: $${Number(updated.fineAmount).toFixed(2)}`
          : 'Book returned successfully'
      );
      load();
    } catch (err: any) {
      showToast(err.message || 'Unable to return book', 'error');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <Layout title="Borrow / Return">
      {loading ? (
        <div className="page-loader"><div className="spinner" /></div>
      ) : (
        <>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Currently Borrowed Books ({activeTx.length})</h3>
            </div>
            {activeTx.length === 0 ? (
              <div className="empty-state">You have no books currently checked out.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr><th>Book</th><th>ISBN</th><th>Issue Date</th><th>Due Date</th><th>Status</th><th>Action</th></tr>
                  </thead>
                  <tbody>
                    {activeTx.map((tx) => (
                      <tr key={tx.id}>
                        <td><strong>{tx.bookTitle}</strong></td>
                        <td>{tx.bookIsbn}</td>
                        <td>{tx.issueDate}</td>
                        <td>{tx.dueDate}</td>
                        <td><span className={`badge ${tx.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>{tx.status}</span></td>
                        <td>
                          <button type="button" className="btn btn-primary btn-sm" disabled={busyId === tx.id} onClick={() => handleReturn(tx.id)}>
                            {busyId === tx.id ? 'Returning...' : 'Return Book'}
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Available Books to Borrow ({availableBooks.length})</h3>
            </div>
            {availableBooks.length === 0 ? (
              <div className="empty-state">No available books at the moment.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr><th>Title</th><th>Author</th><th>Category</th><th>Available</th><th>Action</th></tr>
                  </thead>
                  <tbody>
                    {availableBooks.map((b) => (
                      <tr key={b.id}>
                        <td><strong>{b.title}</strong></td>
                        <td>{b.author}</td>
                        <td>{b.category}</td>
                        <td>{b.availableCopies} / {b.totalCopies}</td>
                        <td>
                          <button type="button" className="btn btn-primary btn-sm" disabled={busyId === b.id} onClick={() => handleBorrow(b.id)}>
                            {busyId === b.id ? 'Borrowing...' : 'Borrow'}
                          </button>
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
