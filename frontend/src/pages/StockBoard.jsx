import { useEffect, useState } from 'react';
import { api, GROUPS } from '../api.js';
import { bn } from '../bn.js';

export default function StockBoard() {
  const [list, setList] = useState(null);
  const [group, setGroup] = useState('');
  useEffect(() => { api.get('/stock').then(setList); }, []);
  if (!list) return <div className="loading">লোড হচ্ছে...</div>;

  // with a group chosen: only hospitals that have it, most bags first
  const rows = list
    .map((h) => ({ ...h, units: group ? (h.stock.find((s) => s.group === group)?.units ?? 0) : 0 }))
    .filter((h) => !group || h.units > 0)
    .sort((a, b) => (group ? b.units - a.units : 0));

  return (
    <section>
      <h1 className="page-title">🏥 রক্তের মজুদ</h1>
      <div className="card">
        <label className="field">
          <span>কোন গ্রুপের রক্ত খুঁজছেন?</span>
          <select value={group} onChange={(e) => setGroup(e.target.value)}>
            <option value="">সব গ্রুপ দেখান</option>
            {GROUPS.map((g) => <option key={g}>{g}</option>)}
          </select>
        </label>
        <small>⚠️ সংখ্যা হাসপাতাল নিজে আপডেট করে, তাই যাওয়ার আগে ফোন করে নিশ্চিত হয়ে নিন।</small>
      </div>

      {rows.length === 0 && <p className="muted">{group ? `${group} রক্তের মজুদ আছে এমন কোনো যাচাইকৃত হাসপাতাল পাওয়া যায়নি।` : 'এখনো কোনো যাচাইকৃত হাসপাতাল মজুদ দেয়নি।'}</p>}

      {rows.map((h) => (
        <div key={h.id} className="card">
          <h3>🏥 {h.orgName} <span className="verified">✔ যাচাইকৃত</span></h3>
          <small>📍 {h.area || 'এলাকা দেওয়া হয়নি'} •  আপডেট: {h.updatedAt ? bn(h.updatedAt) : '—'}</small>
          <div className="stock-grid">
            {h.stock.map((s) => (
              <div key={s.group} className={'chip ' + s.level + (s.group === group ? ' pick' : '')}>
                <b>{s.group}</b><span>{bn(s.units)}</span>
              </div>
            ))}
          </div>
          <p><a className="btn small" href={`tel:${h.phone}`}>📞 {h.phone}</a></p>
        </div>
      ))}
    </section>
  );
}