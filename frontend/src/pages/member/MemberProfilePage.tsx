import { FormEvent, useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { memberApi } from '../../api/libraryApi';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { User } from '../../types';

export function MemberProfilePage() {
  const { refreshUser } = useAuth();
  const { showToast } = useToast();
  const [profile, setProfile] = useState<User | null>(null);
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [department, setDepartment] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    memberApi.getOwnProfile()
      .then((u) => {
        setProfile(u);
        setFullName(u.fullName);
        setPhone(u.phone || '');
        setDepartment(u.department || '');
      })
      .catch((err) => showToast(err.message || 'Failed to load profile', 'error'))
      .finally(() => setLoading(false));
  }, []);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const updated = await memberApi.updateOwnProfile({ fullName, phone, department });
      setProfile(updated);
      await refreshUser();
      showToast('Profile updated successfully');
    } catch (err: any) {
      showToast(err.message || 'Failed to update profile', 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Layout title="My Profile">
      {loading && <div className="page-loader"><div className="spinner" /></div>}
      {!loading && profile && (
        <div className="card" style={{ maxWidth: '640px' }}>
          <div className="card-header">
            <h2 className="card-title">Member Details</h2>
            <span className={`badge ${profile.status === 'ACTIVE' ? 'badge-success' : 'badge-danger'}`}>{profile.status}</span>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="form-grid">
              <div className="field"><label>Email (read-only)</label><input className="input" value={profile.email} disabled /></div>
              <div className="field"><label>Membership Code (read-only)</label><input className="input" value={profile.membershipCode || '—'} disabled /></div>
              <div className="field"><label>Full Name *</label><input className="input" required value={fullName} onChange={(e) => setFullName(e.target.value)} /></div>
              <div className="field"><label>Phone</label><input className="input" value={phone} onChange={(e) => setPhone(e.target.value)} /></div>
              <div className="field"><label>Department</label><input className="input" value={department} onChange={(e) => setDepartment(e.target.value)} /></div>
            </div>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </form>
        </div>
      )}
    </Layout>
  );
}
