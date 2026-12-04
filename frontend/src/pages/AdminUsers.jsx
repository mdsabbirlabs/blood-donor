import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { Msg } from '../components.jsx';
import { bn } from '../bn.js';

const categories = {
  donor: { title: 'রক্তদাতা', type: 'DONOR' },
    recipient: { title: 'রক্তগ্রহীতা', type: 'RECEIVER' },
  hospital: { title: 'হাসপাতাল / ব্লাড ব্যাংক', type: 'HOSPITAL' },

};

export default function AdminUsers({ category }) {
  const config = categories[category] || { title: 'অজানা account category', type: '__INVALID__' };
  const [users, setUsers] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setError('');
    try {
      const all = await api.get('/admin/users');
      setUsers(all.filter((u) => u.accountType === config.type));
    } catch (e) { setError(e.message); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, [category]);

  const act = async (fn) => {
    setError('');
    try { await fn(); await load(); } catch (e) { setError(e.message); }
  };

  const sendReminder = async (userId) => {
  setError('');
  setSuccess('');

  try {
    await api.post(`/admin/users/${userId}/verification-reminder`);
    setSuccess('Verification reminder sent successfully!');
  } catch (e) {
    setError(e.message);
  }
};

  if (!categories[category]) return <section className="card"><p>এই account category পাওয়া যায়নি।</p><a className="btn small ghost" href="#/admin">Admin Dashboard</a></section>;

  return (
    <section>
      <div className="card">
        <a href="#/admin" className="btn small ghost" style={{ display: 'inline-block', marginBottom: '1rem' }}>← Admin Dashboard</a>
        <h2 style={{ marginTop: 0 }}>{config.title}</h2>
        <p className="muted">মোট account: {bn(users.length)}</p>
        <Msg error={error} />
        {success && <p className="muted">✅ {success}</p>}
        {success && <p className="muted">✅ {success}</p>}
        {loading && <p className="muted">লোড হচ্ছে...</p>}
        {!loading && users.length === 0 && <p className="muted">এই category-তে কোনো account নেই।</p>}
        {users.map((u) => (
          <div key={u.id} className="row">
            <span>
              <b>{u.username}</b> • {u.phone}
              {config.type === 'HOSPITAL' && <small>🏥 {u.orgName || 'প্রতিষ্ঠানের নাম নেই'} {u.verified ? '✔ যাচাইকৃত' : '(যাচাই বাকি)'}</small>}
              {config.type === 'DONOR' && (
  <>
    <small>
      {u.donorStatus === 'APPROVED' && '✅ Approved'}
      {u.donorStatus === 'PENDING' && '⏳ Pending - NID ও Medical Report যাচাই বাকি'}
      {u.donorStatus === 'REJECTED' && '❌ Rejected - Documents আবার জমা দিতে হবে'}
      {u.donorStatus === 'NOT_SUBMITTED' && '⚠️ Donor profile এখনো submit করা হয়নি'}
    </small>

    {(u.donorStatus === 'PENDING' ||
      u.donorStatus === 'REJECTED' ||
      u.donorStatus === 'NOT_SUBMITTED') && (
      <small>
        NID: {u.nidSubmitted ? 'Submitted' : 'Not submitted'} |
        Medical Report: {u.medicalSubmitted ? 'Submitted' : 'Not submitted'}
      </small>
    )}

    {u.donorStatus !== 'APPROVED' && (
      <button
        className="btn small ghost"
        onClick={() => sendReminder(u.id)}
      >
        Send Verification Notification
      </button>
    )}
  </>
)}
              <small>{u.blocked ? '⛔ Blocked' : '🟢 Active'}</small>
            </span>
            <div className="actions">
              {config.type === 'HOSPITAL' && u.verified && (
                <button className="btn small ghost" onClick={() => act(() => api.post(`/admin/users/${u.id}/verify`, { verified: false }))}>Verify বাতিল</button>
              )}
              <button className={'btn small' + (u.blocked ? '' : ' danger')} onClick={() => act(() => api.post(`/admin/users/${u.id}/block`, { blocked: !u.blocked }))}>
                {u.blocked ? 'Unblock' : 'Block'}
              </button>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
}
