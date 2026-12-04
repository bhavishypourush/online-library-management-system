import { useEffect, useState } from 'react';
import { Layout } from '../../components/Layout';
import { notificationApi } from '../../api/libraryApi';
import { useToast } from '../../context/ToastContext';
import { NotificationItem } from '../../types';

export function AdminNotificationsPage() {
  const { showToast } = useToast();
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const data = await notificationApi.listAdmin();
      setItems(data.items);
      setUnreadCount(data.unreadCount);
    } catch (err: any) {
      showToast(err.message || 'Failed to load notifications', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const markRead = async (id: number) => {
    try {
      await notificationApi.markReadAdmin(id);
      load();
    } catch (err: any) {
      showToast(err.message || 'Failed to update notification', 'error');
    }
  };

  const markAll = async () => {
    try {
      await notificationApi.markAllReadAdmin();
      showToast('All notifications marked as read');
      load();
    } catch (err: any) {
      showToast(err.message || 'Failed to update notifications', 'error');
    }
  };

  return (
    <Layout title="System Notifications">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Notifications ({unreadCount} unread)</h2>
          <button type="button" className="btn btn-secondary btn-sm" disabled={unreadCount === 0} onClick={markAll}>
            Mark All as Read
          </button>
        </div>

        {loading ? (
          <div className="page-loader"><div className="spinner" /></div>
        ) : items.length === 0 ? (
          <div className="empty-state">No notifications yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Type</th><th>Title</th><th>Message</th><th>Date</th><th>Action</th></tr>
              </thead>
              <tbody>
                {items.map((n) => (
                  <tr key={n.id} style={{ background: n.read ? undefined : '#eff6ff' }}>
                    <td><span className="badge badge-neutral">{n.type}</span></td>
                    <td><strong>{n.title}</strong></td>
                    <td>{n.message}</td>
                    <td style={{ fontSize: '0.82rem', color: '#64748b' }}>{new Date(n.createdAt).toLocaleString()}</td>
                    <td>
                      {!n.read ? (
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => markRead(n.id)}>Mark Read</button>
                      ) : (
                        <span style={{ color: '#64748b', fontSize: '0.82rem' }}>Read</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </Layout>
  );
}
