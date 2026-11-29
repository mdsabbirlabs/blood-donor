import { useEffect, useState } from 'react';
import { api, openReport } from '../api.js';

const fmt = (d) =>
  d ? new Date(d + 'T00:00:00').toLocaleDateString('bn-BD', { day: 'numeric', month: 'long', year: 'numeric' }) : '—';

export default function DonorDashboard() {
  const [p, setP] = useState(null);       // profile
  const [h, setH] = useState(null);       // history page
  const [page, setPage] = useState(0);

  const loadProfile = () => api.get('/donor/profile').then(setP);
  useEffect(() => { loadProfile(); }, []);
  useEffect(() => { api.get(`/donor/history?page=${page}&size=5`).then(setH); }, [page]);

  const toggle = async (available) => { await api.post('/donor/availability', { available }); loadProfile(); };

  if (!p || !h) return <div className="loading">লোড হচ্ছে...</div>;

  const next = p.canDonateNow
    ? 'আপনি এখনই রক্ত দিতে পারবেন ✅'
    : `আরও ${p.daysLeft} দিন পরে রক্ত দিতে পারবেন (${fmt(p.nextDonationDate)})`;

  return (
    <div className="dash">
      {/* ---------- left: profile ---------- */}
      <aside className="card profile-card">
        <div className="avatar">{p.bloodGroup}</div>
        <h3>{p.name}</h3>
        <small>@{p.username}</small>

        <div className="info-row"><small>📍 ঠিকানা</small><b>{p.address}</b></div>
        <div className="info-row"><small>🩸 রক্তের গ্রুপ</small><b>{p.bloodGroup}</b></div>
        <div className="info-row"><small>📅 শেষ রক্তদান</small><b>{p.lastDonation ? fmt(p.lastDonation) : 'এখনো দেননি'}</b></div>
        <div className="info-row"><small>🔢 মোট রক্তদান (নিশ্চিত)</small><b>{p.donationCount} বার</b></div>
        <p className={'next' + (p.canDonateNow ? ' ok' : '')}>{next}</p>

        <label className="switch">
          <input type="checkbox" checked={p.available} onChange={(e) => toggle(e.target.checked)} />
          <span>{p.available ? 'আমি রক্ত দিতে available' : 'আমি এখন available নই'}</span>
        </label>
      </aside>

      {/* ---------- right: donation history ---------- */}
      <section className="card">
        <h2>🩸 রক্তদানের ইতিহাস</h2>
        {h.items.length === 0 && (
          <p className="muted">এখনো কোনো রক্তদান নিশ্চিত হয়নি। রক্তগ্রহীতা "রক্ত পেয়েছি" চাপলে এখানে যুক্ত হবে।</p>
        )}

        {h.items.map((i) => (
          <div key={i.contactId} className="hist">
            <span className="group">{i.bloodGroup || '🩸'}</span>
            <div>
              <b>{i.patient}</b>
              <small>🏥 {i.hospital}{i.area ? ` • ${i.area}` : ''}</small>
              <small>📅 {fmt(i.date)}</small>
            </div>
            {i.hasReport && (
              <button className="btn small ghost" onClick={() => openReport(i.contactId)}>📄 Medical report</button>
            )}
          </div>
        ))}

        {h.total > 0 && (
          <div className="pager">
            <button className="btn small ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>← আগের</button>
            <small>পাতা {h.page + 1} / {h.totalPages} (মোট {h.total}টি)</small>
            <button className="btn small" disabled={page >= h.totalPages - 1} onClick={() => setPage(page + 1)}>পরের →</button>
          </div>
        )}
      </section>
    </div>
  );
}