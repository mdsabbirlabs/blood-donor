import { useEffect, useState } from 'react';
import { api, openFile } from '../api.js';
import { Msg } from '../components.jsx';
import { bn } from '../bn.js';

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
  
  useEffect(() => { load(); }, []);

  const act = async (fn) => { setError(''); try { await fn(); await load(); } catch (e) { setError(e.message); } };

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
            <div>
              <b>{d.name}</b> • {d.bloodGroup} • বয়স {bn(d.age)} • {d.phone}
              <small>{d.area} — {d.address}</small>
            </div>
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
        <input placeholder="বাতিলের কারণ (আবশ্যক)" value={reasons[h.id] || ''}
          onChange={(e) => setReasons({ ...reasons, [h.id]: e.target.value })} />
        <button className="btn small danger"
          onClick={() => act(() => api.post(`/admin/hospitals/${h.id}/reject`, { reason: reasons[h.id] }))}>✖ Reject</button>
      </div>
    </div>
  ))}
</div>
        <h2>ব্যবহারকারী</h2>
        {users.map((u) => (
          <div key={u.id} className="row">
            <span><b>{u.username}</b> • {u.phone}
              {u.accountType === 'HOSPITAL' && <small>🏨 {u.orgName} {u.verified ? '✔ যাচাইকৃত' : '(যাচাই বাকি)'}</small>}
            </span>
            {u.accountType === 'HOSPITAL' && u.verified && (
  <button className="btn small ghost" onClick={() => act(() => api.post(`/admin/users/${u.id}/verify`, { verified: false }))}>
    Verify বাতিল
  </button>
)}
            <button className={'btn small' + (u.blocked ? '' : ' danger')} onClick={() => act(() => api.post(`/admin/users/${u.id}/block`, { blocked: !u.blocked }))}>
              {u.blocked ? 'Unblock' : 'Block'}
            </button>
          </div>
        ))}
      </div>
    </section>
  );
}
