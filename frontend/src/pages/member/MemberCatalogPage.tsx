import { useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { bookApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { Book } from '../../types';

export function MemberCatalogPage() {
  const { showToast } = useToast();
  const [books, setBooks] = useState<Book[]>([]);
  const [categories, setCategories] = useState<string[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [q, setQ] = useState('');
  const [category, setCategory] = useState('ALL');
  const [loading, setLoading] = useState(true);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const data = await bookApi.listMember({ q, category, page: targetPage, size: 12 });
      setBooks(data.items);
      setTotal(data.total);
      if (data.categories) setCategories(data.categories);
    } catch (err: any) {
      showToast(err.message || 'Failed to load catalog', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(page);
  }, [page, category]);

  return (
    <Layout title="Browse Library Catalog">
      <div className="card">
        <form className="toolbar" onSubmit={(e) => { e.preventDefault(); setPage(1); load(1); }}>
          <input className="input" placeholder="Search by title, author, ISBN, or category..." value={q} onChange={(e) => setQ(e.target.value)} style={{ minWidth: '260px', flex: 1 }} />
          <select className="select" value={category} onChange={(e) => { setCategory(e.target.value); setPage(1); }}>
            <option value="ALL">All Categories</option>
            {categories.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
          <button type="submit" className="btn btn-primary">Search</button>
        </form>

        {loading ? (
          <div className="page-loader"><div className="spinner" /></div>
        ) : books.length === 0 ? (
          <div className="empty-state">No books found matching your search.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Title & Author</th>
                  <th>ISBN</th>
                  <th>Category</th>
                  <th>Shelf Location</th>
                  <th>Availability</th>
                </tr>
              </thead>
              <tbody>
                {books.map((b) => (
                  <tr key={b.id}>
                    <td>
                      <strong>{b.title}</strong>
                      <div style={{ fontSize: '0.82rem', color: '#64748b' }}>
                        {b.author}{b.publisher ? ` • ${b.publisher}` : ''}{b.publishYear ? ` (${b.publishYear})` : ''}
                      </div>
                    </td>
                    <td>{b.isbn}</td>
                    <td>{b.category}</td>
                    <td>{b.shelfLocation || '—'}</td>
                    <td>
                      <span className={`badge ${b.availableCopies > 0 ? 'badge-success' : 'badge-warning'}`}>
                        {b.availableCopies} / {b.totalCopies} available
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="pagination">
          <span>Showing {books.length} of {total} books</span>
          <div className="action-group">
            <button type="button" className="btn btn-secondary btn-sm" disabled={page <= 1} onClick={() => setPage((p) => p - 1)}>Previous</button>
            <button type="button" className="btn btn-secondary btn-sm" disabled={page * 12 >= total} onClick={() => setPage((p) => p + 1)}>Next</button>
          </div>
        </div>
      </div>
    </Layout>
  );
}
