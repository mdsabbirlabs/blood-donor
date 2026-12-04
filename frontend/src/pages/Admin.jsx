import { useEffect, useState } from 'react';
import { api, openFile } from '../api.js';
import { Msg } from '../components.jsx';
import { bn } from '../bn.js';

const userGroups = [
  { key: 'donor', title: 'রক্তদাতা', subtitle: 'Blood Donor', type: 'DONOR', icon: '🩸', href: '#/admin-users-donor' },
  { key: 'hospital', title: 'হাসপাতাল / ব্লাড ব্যাংক', subtitle: 'Hospital / Blood Bank', type: 'HOSPITAL', icon: '🏥', href: '#/admin-users-hospital' },
  { key: 'recipient', title: 'রক্তগ্রহীতা', subtitle: 'Blood Recipient', type: 'RECEIVER', icon: '🧑‍🤝‍🧑', href: '#/admin-users-recipient' },
];

export default function Admin() {
  const [stats, setStats] = useState({});
  const [pending, setPending] = useState([]);
  const [users, setUsers] = useState([]);
  const [hospitals, setHospitals] = useState([]);
  const [reasons, setReasons] = useState({});
  const [error, setError] = useState('');

  const load = async () => {
    setStats(await api.get('/admin/stats'));
    setPending(await api.get('/admin/donors?status=PENDING'));
    setUsers(await api.get('/admin/users'));
    setHospitals(await api.get('/admin/hospitals/pending'));
  };

  useEffect(() => { load().catch((e) => setError(e.message)); }, []);
  const act = async (fn) => {
    setError('');
    try { await fn(); await load(); } catch (e) { setError(e.message); }
  };

  const labels = [['total', 'মোট donor'], ['pending', 'Pending'], ['approved', 'Approved'], ['rejected', 'Rejected']];

  return (
    <section>
      <div className="grid stats">
        {labels.map(([k, t]) => <div key={k} className="card stat"><b>{bn(stats[k] ?? 0)}</b><span>{t}</span></div>)}
      </div>
      <Msg error={error} />

      <div className="card">
        <h2>যাচাইয়ের অপেক্ষায় (Pending)</h2>
        {pending.length === 0 && <p className="muted">কোনো pending profile নেই</p>}
        {pending.map((d) => (
          <div key={d.id} className="pending">
            <div><b>{d.name}</b> • {d.bloodGroup} • বয়স {bn(d.age)} • {d.phone}<small>{d.area} — {d.address}</small></div>
            <div className="actions">
              <button className="btn small ghost" onClick={() => openFile(d.nidFile)}>NID দেখুন</button>
              <button className="btn small ghost" onClick={() => openFile(d.medicalFile)}>Medical দেখুন</button>
              <button className="btn small" onClick={() => act(() => api.post(`/admin/donors/${d.id}/approve`))}>✔ Approve</button>
            </div>
            <div className="actions">
              <input placeholder="বাতিলের কারণ (আবশ্যক)" value={reasons[d.id] || ''} onChange={(e) => setReasons({ ...reasons, [d.id]: e.target.value })} />
              <button className="btn small danger" onClick={() => act(() => api.post(`/admin/donors/${d.id}/reject`, { reason: reasons[d.id] }))}>✖ Reject</button>
            </div>
          </div>
        ))}
      </div>

      <div className="card">
        <h2>হাসপাতাল যাচাই (Pending)</h2>
        {hospitals.length === 0 && <p className="muted">কোনো pending হাসপাতাল নেই</p>}
        {hospitals.map((h) => (
          <div key={h.id} className="pending">
            <div><b>{h.orgName}</b> • {h.username} • {h.phone}</div>
            <div className="actions">
              <button className="btn small ghost" onClick={() => openFile(h.file)}>📄 Document দেখুন</button>
              <button className="btn small" onClick={() => act(() => api.post(`/admin/hospitals/${h.id}/approve`))}>✔ Approve</button>
            </div>
            <div className="actions">
              <input placeholder="বাতিলের কারণ (আবশ্যক)" value={reasons[h.id] || ''} onChange={(e) => setReasons({ ...reasons, [h.id]: e.target.value })} />
              <button className="btn small danger" onClick={() => act(() => api.post(`/admin/hospitals/${h.id}/reject`, { reason: reasons[h.id] }))}>✖ Reject</button>
            </div>
          </div>
        ))}
      </div>

      <div className="card">
        <h2>ব্যবহারকারী</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', gap: '1rem', alignItems: 'stretch' }} className="admin-user-cards">
          {userGroups.map((group) => {
            const count = users.filter((u) => u.accountType === group.type).length;
            return (
              <div key={group.key} className="card" style={{ margin: 0, display: 'flex', flexDirection: 'column', gap: '.65rem', minWidth: 0 }}>
                <div style={{ fontSize: '1.8rem' }}>{group.icon}</div>
                <h3 style={{ margin: 0, fontSize: '1.05rem' }}>{group.title}</h3>
                <b style={{ fontSize: '1.8rem', lineHeight: 1.2 }}>{bn(count)}</b>
                <span className="muted" style={{ fontSize: '.85rem' }}>{group.subtitle} accounts</span>
                <a className="btn small ghost" href={group.href} target="_blank" rel="noopener noreferrer" style={{ textAlign: 'center', marginTop: 'auto' }}>View all</a>
              </div>
            );
          })}
        </div>
        <style>{`@media (max-width: 700px) { .admin-user-cards { grid-template-columns: 1fr !important; } } @media (min-width: 701px) and (max-width: 950px) { .admin-user-cards { grid-template-columns: repeat(2, minmax(0, 1fr)) !important; } }`}</style>
      </div>
    </section>
  );
}
