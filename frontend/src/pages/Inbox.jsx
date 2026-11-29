import { useEffect, useState } from 'react';
import { api, openReport } from '../api.js';
import { urgencyText } from './Receiver.jsx';

const statusText = { PENDING: 'উত্তরের অপেক্ষায়', ACCEPTED: 'গ্রহণ করেছেন', DECLINED: 'বাতিল করেছেন', DONATED: 'রক্তদান সম্পন্ন ✔' };

export default function Inbox({ user }) {
  const isDonor = user.accountType === 'DONOR';   // donor gets requests, receiver sends them
  const [notes, setNotes] = useState([]);
  const [incoming, setIncoming] = useState([]);
  const [outgoing, setOutgoing] = useState([]);

  const load = async () => {
    setNotes(await api.get('/notifications'));
    if (isDonor) setIncoming(await api.get('/contact/incoming'));
    else setOutgoing(await api.get('/contact/outgoing'));
    api.post('/notifications/read');
  };
  useEffect(() => { load(); }, []);

  const respond = async (id, accept) => { await api.post(`/contact/${id}/respond`, { accept }); load(); };
  const received = async (id) => {
    if (!window.confirm('আপনি কি নিশ্চিত যে রক্ত পেয়েছেন? এতে donor-এর শেষ রক্তদানের তারিখ আপডেট হবে।')) return;
    await api.post(`/contact/${id}/received`); load();
  };

  return (
    <section>
      <div className="card">
        <h2>🔔 Notification</h2>
        {notes.length === 0 && <p className="muted">কোনো notification নেই</p>}
        {notes.map((n) => (
          <p key={n.id} className={'note' + (n.read ? '' : ' unread')}>{n.message}<small>{n.createdAt.replace('T', ' ').slice(0, 16)}</small></p>
        ))}
      </div>

      {isDonor && (
        <div className="card">
          <h2>📩 আমার কাছে আসা contact request</h2>
          {incoming.length === 0 && <p className="muted">কোনো অনুরোধ নেই</p>}
          {incoming.map((r) => (
            <div key={r.id} className="row">
              <span>
                {r.sos && <b className="sos-tag">🚨 SOS</b>} <b>{r.from}</b>
                {r.verifiedHospital && <span className="verified"> ✔ যাচাইকৃত হাসপাতাল</span>} যোগাযোগ করতে চান
                {r.hospital && <small>🏥 {r.hospital} • প্রয়োজন: {r.neededDate}</small>}
                {r.urgency && <small className={'tag ' + r.urgency}>🤖 {urgencyText[r.urgency]}{r.spamRisk && r.spamRisk !== 'LOW' ? ' • ⚠️ সন্দেহজনক হতে পারে, যাচাই করে নিন' : ''}</small>}
                {r.hasReport && (
  <button className="btn small ghost" onClick={() => openReport(r.id)}>📄 Medical report দেখুন</button>
)}
{r.hasReport && <small>Report ভালো করে দেখে তারপর গ্রহণ করুন।</small>}
              </span>
              {r.status === 'PENDING'
                ? <span><button className="btn small" onClick={() => respond(r.id, true)}>গ্রহণ</button>{' '}
                    <button className="btn small ghost" onClick={() => respond(r.id, false)}>বাতিল</button></span>
                : <small>{statusText[r.status]}</small>}
            </div>
          ))}
        </div>
      )}

      {!isDonor && (
        <div className="card">
          <h2>📤 আমার পাঠানো অনুরোধ</h2>
          {outgoing.length === 0 && <p className="muted">কোনো অনুরোধ পাঠাননি</p>}
          {outgoing.map((r) => (
            <div key={r.id} className="row">
              <span><b>{r.donorName}</b> ({r.bloodGroup})</span>
              {r.phone
                ? <span><a className="btn small" href={`tel:${r.phone}`}>📞 {r.phone}</a>{' '}
                    <button className="btn small ghost" onClick={() => received(r.id)}>✔ রক্ত পেয়েছি</button></span>
                : <small>{statusText[r.status]}</small>}
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
