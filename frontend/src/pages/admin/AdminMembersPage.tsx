import { FormEvent, useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { memberApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { BorrowTransaction, User } from '../../types';

export function AdminMembersPage() {
  const { showToast } = useToast();
  const [members, setMembers] = useState<User[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('ALL');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<User | null>(null);
  const [form, setForm] = useState({ fullName: '', email: '', password: '', membershipCode: '', phone: '', department: '', status: 'ACTIVE' });
  const [saving, setSaving] = useState(false);

  const [historyMember, setHistoryMember] = useState<User | null>(null);
  const [historyItems, setHistoryItems] = useState<BorrowTransaction[]>([]);

  const loadMembers = async (targetPage = page) => {
    setLoading(true);
    try {
      const data = await memberApi.list({ q, status, page: targetPage, size: 10 });
      setMembers(data.items);
      setTotal(data.total);
    } catch (err: any) {
      showToast(err.message || 'Failed to load members', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMembers(page);
  }, [page, status]);

  const openAdd = () => {
    setEditing(null);
    setForm({ fullName: '', email: '', password: '', membershipCode: '', phone: '', department: '', status: 'ACTIVE' });
    setModalOpen(true);
  };

  const openEdit = (m: User) => {
    setEditing(m);
    setForm({
      fullName: m.fullName,
      email: m.email,
      password: '',
      membershipCode: m.membershipCode || '',
      phone: m.phone || '',
      department: m.department || '',
      status: m.status,
    });
    setModalOpen(true);
  };

  const openHistory = async (m: User) => {
    try {
      const data = await memberApi.getDetail(m.id);
      setHistoryMember(data.member);
      setHistoryItems(data.transactions);
    } catch (err: any) {
      showToast(err.message || 'Failed to load member history', 'error');
    }
  };

  const handleSave = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editing) {
        await memberApi.update(editing.id, {
          fullName: form.fullName,
          email: form.email,
          membershipCode: form.membershipCode,
          phone: form.phone,
          department: form.department,
          status: form.status,
        });
        showToast('Member updated successfully');
      } else {
        await memberApi.create({
          fullName: form.fullName,
          email: form.email,
          password: form.password,
          membershipCode: form.membershipCode,
          phone: form.phone,
          department: form.department,
        });
        showToast('Member registered successfully');
      }
      setModalOpen(false);
      loadMembers(page);
    } catch (err: any) {
      showToast(err.message || 'Failed to save member', 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Layout title="Member Management">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Registered Members ({total})</h2>
          <button type="button" className="btn btn-primary" onClick={openAdd}>+ Add Member</button>
        </div>

        <form className="toolbar" onSubmit={(e) => { e.preventDefault(); setPage(1); loadMembers(1); }}>
          <input className="input" placeholder="Search name, email, code, department..." value={q} onChange={(e) => setQ(e.target.value)} style={{ minWidth: '240px', flex: 1 }} />
          <select className="select" value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }}>
            <option value="ALL">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="SUSPENDED">Suspended</option>
          </select>
          <button type="submit" className="btn btn-secondary">Search</button>
        </form>

        {loading ? (
          <div className="page-loader"><div className="spinner" /></div>
        ) : members.length === 0 ? (
          <div className="empty-state">No members found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Code</th>
                  <th>Department</th>
                  <th>Phone</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {members.map((m) => (
                  <tr key={m.id}>
                    <td>
                      <strong>{m.fullName}</strong>
                      <div style={{ fontSize: '0.8rem', color: '#64748b' }}>{m.email}</div>
                    </td>
                    <td>{m.membershipCode || '—'}</td>
                    <td>{m.department || '—'}</td>
                    <td>{m.phone || '—'}</td>
                    <td>
                      <span className={`badge ${m.status === 'ACTIVE' ? 'badge-success' : 'badge-danger'}`}>{m.status}</span>
                    </td>
                    <td>
                      <div className="action-group">
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEdit(m)}>Edit</button>
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => openHistory(m)}>History</button>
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
              <h3>{editing ? 'Edit Member' : 'Register New Member'}</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <form onSubmit={handleSave}>
              <div className="form-grid">
                <div className="field"><label>Full Name *</label><input className="input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
                <div className="field"><label>Email *</label><input className="input" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
                <div className="field"><label>Membership Code *</label><input className="input" required value={form.membershipCode} onChange={(e) => setForm({ ...form, membershipCode: e.target.value })} placeholder="LIB-2026-001" /></div>
                <div className="field"><label>Department</label><input className="input" value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} /></div>
                <div className="field"><label>Phone</label><input className="input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
                {!editing ? (
                  <div className="field"><label>Initial Password *</label><input className="input" type="password" minLength={6} required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
                ) : (
                  <div className="field">
                    <label>Account Status</label>
                    <select className="select" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                    </select>
                  </div>
                )}
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Member'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {historyMember && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-card">
            <div className="modal-header">
              <h3>Borrowing History: {historyMember.fullName}</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setHistoryMember(null)}>×</button>
            </div>
            {historyItems.length === 0 ? (
              <div className="empty-state">No borrowing records for this member.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr><th>Book</th><th>Issued</th><th>Due</th><th>Status</th><th>Fine</th></tr>
                  </thead>
                  <tbody>
                    {historyItems.map((tx) => (
                      <tr key={tx.id}>
                        <td>{tx.bookTitle}</td>
                        <td>{tx.issueDate}</td>
                        <td>{tx.dueDate}</td>
                        <td><span className={`badge ${tx.status === 'RETURNED' ? 'badge-success' : tx.status === 'OVERDUE' ? 'badge-danger' : 'badge-warning'}`}>{tx.status}</span></td>
                        <td>${Number(tx.fineAmount).toFixed(2)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </Layout>
  );
}
