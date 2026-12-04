import { FormEvent, useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { bookApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { Book } from '../../types';

const EMPTY_FORM = {
  isbn: '',
  title: '',
  author: '',
  category: '',
  publisher: '',
  publishYear: '',
  shelfLocation: '',
  totalCopies: '1',
  availableCopies: '1',
};

export function AdminBooksPage() {
  const { showToast } = useToast();
  const [books, setBooks] = useState<Book[]>([]);
  const [categories, setCategories] = useState<string[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [q, setQ] = useState('');
  const [category, setCategory] = useState('ALL');
  const [availability, setAvailability] = useState('ALL');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Book | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Book | null>(null);

  const loadBooks = async (targetPage = page) => {
    setLoading(true);
    try {
      const data = await bookApi.listAdmin({ q, category, availability, includeInactive: true, page: targetPage, size: 10 });
      setBooks(data.items);
      setTotal(data.total);
      if (data.categories) setCategories(data.categories);
    } catch (err: any) {
      showToast(err.message || 'Failed to load books', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadBooks(page);
  }, [page, category, availability]);

  const openAdd = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setModalOpen(true);
  };

  const openEdit = (book: Book) => {
    setEditing(book);
    setForm({
      isbn: book.isbn,
      title: book.title,
      author: book.author,
      category: book.category,
      publisher: book.publisher || '',
      publishYear: book.publishYear ? String(book.publishYear) : '',
      shelfLocation: book.shelfLocation || '',
      totalCopies: String(book.totalCopies),
      availableCopies: String(book.availableCopies),
    });
    setModalOpen(true);
  };

  const handleSave = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        isbn: form.isbn.trim(),
        title: form.title.trim(),
        author: form.author.trim(),
        category: form.category.trim(),
        publisher: form.publisher.trim() || undefined,
        publishYear: form.publishYear ? Number(form.publishYear) : null,
        shelfLocation: form.shelfLocation.trim() || undefined,
        totalCopies: Number(form.totalCopies),
        availableCopies: editing ? editing.availableCopies : Number(form.availableCopies),
        active: editing ? editing.active : true,
      };
      if (editing) {
        await bookApi.update(editing.id, payload);
        showToast('Book updated successfully');
      } else {
        await bookApi.create(payload);
        showToast('Book added successfully');
      }
      setModalOpen(false);
      loadBooks(page);
    } catch (err: any) {
      showToast(err.message || 'Failed to save book', 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    try {
      const res = await bookApi.remove(deleteTarget.id);
      showToast(res.message);
      setDeleteTarget(null);
      loadBooks(page);
    } catch (err: any) {
      showToast(err.message || 'Failed to delete book', 'error');
      setDeleteTarget(null);
    }
  };

  return (
    <Layout title="Book Management">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Catalog ({total})</h2>
          <button type="button" className="btn btn-primary" onClick={openAdd}>+ Add Book</button>
        </div>

        <form className="toolbar" onSubmit={(e) => { e.preventDefault(); setPage(1); loadBooks(1); }}>
          <input className="input" placeholder="Search title, author, ISBN..." value={q} onChange={(e) => setQ(e.target.value)} style={{ minWidth: '240px', flex: 1 }} />
          <select className="select" value={category} onChange={(e) => { setCategory(e.target.value); setPage(1); }}>
            <option value="ALL">All Categories</option>
            {categories.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
          <select className="select" value={availability} onChange={(e) => { setAvailability(e.target.value); setPage(1); }}>
            <option value="ALL">All Availability</option>
            <option value="AVAILABLE">Available</option>
            <option value="UNAVAILABLE">Out of Stock</option>
          </select>
          <button type="submit" className="btn btn-secondary">Search</button>
        </form>

        {loading ? (
          <div className="page-loader"><div className="spinner" /></div>
        ) : books.length === 0 ? (
          <div className="empty-state">No books match your search criteria.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Title / Author</th>
                  <th>ISBN</th>
                  <th>Category</th>
                  <th>Shelf</th>
                  <th>Copies (Avail / Total)</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {books.map((b) => (
                  <tr key={b.id}>
                    <td>
                      <strong>{b.title}</strong>
                      <div style={{ fontSize: '0.8rem', color: '#64748b' }}>{b.author}{b.publisher ? ` • ${b.publisher}` : ''}</div>
                    </td>
                    <td>{b.isbn}</td>
                    <td>{b.category}</td>
                    <td>{b.shelfLocation || '—'}</td>
                    <td>{b.availableCopies} / {b.totalCopies}</td>
                    <td>
                      <span className={`badge ${!b.active ? 'badge-neutral' : b.availableCopies > 0 ? 'badge-success' : 'badge-warning'}`}>
                        {!b.active ? 'Inactive' : b.availableCopies > 0 ? 'Available' : 'Issued Out'}
                      </span>
                    </td>
                    <td>
                      <div className="action-group">
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEdit(b)}>Edit</button>
                        <button type="button" className="btn btn-danger btn-sm" onClick={() => setDeleteTarget(b)}>Delete</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="pagination">
          <span>Page {page} of {Math.max(1, Math.ceil(total / 10))}</span>
          <div className="action-group">
            <button type="button" className="btn btn-secondary btn-sm" disabled={page <= 1} onClick={() => setPage((p) => p - 1)}>Previous</button>
            <button type="button" className="btn btn-secondary btn-sm" disabled={page * 10 >= total} onClick={() => setPage((p) => p + 1)}>Next</button>
          </div>
        </div>
      </div>

      {modalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-card">
            <div className="modal-header">
              <h3>{editing ? 'Edit Book' : 'Add New Book'}</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <form onSubmit={handleSave}>
              <div className="form-grid">
                <div className="field"><label>ISBN *</label><input className="input" required value={form.isbn} onChange={(e) => setForm({ ...form, isbn: e.target.value })} /></div>
                <div className="field"><label>Title *</label><input className="input" required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} /></div>
                <div className="field"><label>Author *</label><input className="input" required value={form.author} onChange={(e) => setForm({ ...form, author: e.target.value })} /></div>
                <div className="field"><label>Category *</label><input className="input" required value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} /></div>
                <div className="field"><label>Publisher</label><input className="input" value={form.publisher} onChange={(e) => setForm({ ...form, publisher: e.target.value })} /></div>
                <div className="field"><label>Publish Year</label><input className="input" type="number" value={form.publishYear} onChange={(e) => setForm({ ...form, publishYear: e.target.value })} /></div>
                <div className="field"><label>Shelf Location</label><input className="input" value={form.shelfLocation} onChange={(e) => setForm({ ...form, shelfLocation: e.target.value })} /></div>
                <div className="field"><label>Total Copies *</label><input className="input" type="number" min={0} required value={form.totalCopies} onChange={(e) => setForm({ ...form, totalCopies: e.target.value })} /></div>
                {!editing && (
                  <div className="field"><label>Available Copies *</label><input className="input" type="number" min={0} required value={form.availableCopies} onChange={(e) => setForm({ ...form, availableCopies: e.target.value })} /></div>
                )}
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Book'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete or Deactivate Book"
        message={`Are you sure you want to remove "${deleteTarget?.title}"? Books with borrowing history will be safely deactivated.`}
        confirmLabel="Remove"
        danger
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Layout>
  );
}
