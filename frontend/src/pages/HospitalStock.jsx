import { useEffect, useState } from 'react';
import { api, GROUPS } from '../api.js';
import { bn } from '../bn.js';
import { AreaField, Msg } from '../components.jsx';

const levelText = { OK: 'ভালো', LOW: 'কম', OUT: 'শেষ' };

export default function HospitalStock() {
  const [d, setD] = useState(null);
  const [stock, setStock] = useState({});
  const [area, setArea] = useState('');
  const [coords, setCoords] = useState({ lat: null, lng: null });
  const [msg, setMsg] = useState({});

  const load = async () => {
    const r = await api.get('/hospital/stock');
    setD(r); setStock(r.stock); setArea(r.area || '');
  };
  useEffect(() => { load(); }, []);

  const saveLocation = async () => {
    setMsg({});
    try { await api.post('/hospital/location', { area, ...coords }); setMsg({ ok: 'অবস্থান সেভ হয়েছে।' }); await load(); }
    catch (e) { setMsg({ error: e.message }); }
  };

  const saveStock = async () => {
    setMsg({});
    const body = {};
    GROUPS.forEach((g) => { body[g] = parseInt(stock[g], 10) || 0; });
    try {
      const r = await api.post('/hospital/stock', body);
      const sent = Object.entries(r.alerted || {}).map(([g, n]) => `${g}: ${n} জন`).join(', ');
      setMsg({ ok: 'মজুদ সেভ হয়েছে।' + (sent ? ` কম মজুদের alert গেছে → ${sent} donor-কে।` : '') });
      await load();
    } catch (e) { setMsg({ error: e.message }); }
  };

  if (!d) return <div className="loading">লোড হচ্ছে...</div>;

  return (
    <section>
      <h1 className="page-title">📦 {d.orgName} — রক্তের মজুদ</h1>
      {!d.verified && <p className="msg error">আপনার হাসপাতাল এখনো যাচাই হয়নি। যাচাইয়ের পর আপনার মজুদ সবার জন্য দেখা যাবে এবং কম মজুদের alert চালু হবে (Account পাতায় document দিন)।</p>}

      <div className="card">
        <h2>📍 হাসপাতালের অবস্থান</h2>
        <AreaField label="এলাকা (যেমন: শাহবাগ, ঢাকা)" value={area} onChange={setArea} onCoords={setCoords} />
        <button className="btn small" onClick={saveLocation} disabled={!area.trim()}>অবস্থান সেভ করুন</button>
        {!d.area && <small>অবস্থান না দিলে কম মজুদের alert কাছের donor-দের কাছে যাবে না।</small>}
      </div>

      <div className="card">
        <h2>🩸 মজুদ (ব্যাগের সংখ্যা)</h2>
        <div className="stock-edit">
          {GROUPS.map((g) => (
            <label key={g} className={'chip ' + d.levels[g]}>
              <b>{g}</b>
              <input type="number" min="0" max="999" value={stock[g] ?? 0}
                onChange={(e) => setStock({ ...stock, [g]: e.target.value })} />
              <small>{levelText[d.levels[g]]}</small>
            </label>
          ))}
        </div>
        <small>
          {bn(d.low)} ব্যাগ বা কম হলে "কম", ০ হলে "শেষ"। কোনো গ্রুপ "ভালো" থেকে "কম"-এ নামলে ২০ কিমির মধ্যে available donor-দের (সর্বোচ্চ ৩০ জন) alert যায়, এক গ্রুপের জন্য দিনে একবার।
          আপনার অ্যাকাউন্টের ফোন নম্বর "রক্তের মজুদ" পাতায় দেখা যাবে।
        </small>
        <Msg error={msg.error} ok={msg.ok} />
        <button className="btn" onClick={saveStock}>মজুদ সেভ করুন</button>
        {d.updatedAt && <small> শেষ আপডেট: {bn(d.updatedAt)}</small>}
      </div>
    </section>
  );
}