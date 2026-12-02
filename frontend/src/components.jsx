import { useEffect, useRef, useState } from 'react';
import { api, getLocation, reverseGeocode, DIVISIONS, GROUPS } from './api.js';
import { bn } from './bn.js';
export const Field = ({ label, children }) => (
  <label className="field"><span>{label}</span>{children}</label>
);

export const BloodSelect = ({ value, onChange }) => (
  <select value={value} onChange={(e) => onChange(e.target.value)} required>
    <option value="">-- রক্তের গ্রুপ --</option>
    {GROUPS.map((g) => <option key={g}>{g}</option>)}
  </select>
);

export const Msg = ({ error, ok }) =>
  error ? <p className="msg error">{error}</p> : ok ? <p className="msg ok">{ok}</p> : null;

/** Real-time GPS, with manual division fallback. value = { lat, lng, division } */
export function LocationPicker({ value, onChange, onArea }) {
  const [note, setNote] = useState('');
  const detect = async () => {
    setNote('লোকেশন খোঁজা হচ্ছে...');
    const pos = await getLocation();
    if (pos) {
      onChange({ lat: pos.lat, lng: pos.lng, division: '' });
      setNote('✔ আপনার অবস্থান পাওয়া গেছে');
      if (onArea) {   // Location API (OpenStreetMap) -> area name
        try { const r = await api.get(`/geo/reverse?lat=${pos.lat}&lng=${pos.lng}`); if (r.area) { onArea(r.area); setNote('✔ এলাকা: ' + r.area); } } catch { /* user can type it */ }
      }
    }
    else setNote('অনুমতি পাওয়া যায়নি। নিচ থেকে বিভাগ বেছে নিন।');
  };
  return (
    <div className="location">
      <button type="button" className="btn ghost" onClick={detect}>📍 আমার অবস্থান নিন</button>
      <select value={value.division} onChange={(e) => onChange({ lat: null, lng: null, division: e.target.value })}>
        <option value="">-- অথবা বিভাগ বেছে নিন --</option>
        {DIVISIONS.map((d) => <option key={d}>{d}</option>)}
      </select>
      {note && <small>{note}</small>}
    </div>
  );
}

/** Animated success tick (draws itself + blood drops burst out). */
export const Success = ({ text, sub }) => (
  <div className="success">
    <div className="icon-wrap">
      <div className="burst">{Array.from({ length: 12 }, (_, i) => <i key={i} style={{ '--a': `${i * 30}deg` }} />)}</div>
      <svg viewBox="0 0 52 52" className="check"><circle cx="26" cy="26" r="24" /><path d="M14 27l8 8 16-17" /></svg>
    </div>
    <h3>{text}</h3>
    {sub && <p>{sub}</p>}
  </div>
);


/** Area field with a "📍 আমার অবস্থান" button. Detects GPS and fills the area name. */
export function AreaField({ label, value, onChange, onCoords }) {
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);

  const detect = async () => {
    setBusy(true); setNote('লোকেশন খোঁজা হচ্ছে...');
    const pos = await getLocation();
    if (!pos) {
      setBusy(false);
      return setNote('অবস্থান পাওয়া যায়নি (browser-এ location permission দিন)। এলাকার নাম নিজে লিখুন।');
    }
    onCoords({ lat: pos.lat, lng: pos.lng });
    setNote('📍 অবস্থান পাওয়া গেছে, এলাকার নাম খোঁজা হচ্ছে...');
    const name = await reverseGeocode(pos.lat, pos.lng);
    if (name) { onChange(name); setNote('✔ আপনার এলাকা পাওয়া গেছে। ভুল হলে নিজে বদলাতে পারেন।'); }
    else setNote('✔ অবস্থান পাওয়া গেছে, কিন্তু এলাকার নাম পাওয়া যায়নি। নিজে নাম লিখুন (আপনার GPS অবস্থান সেভ থাকবে)।');
    setBusy(false);
  };

  return (
    <div className="field">
      <span>{label}</span>
      <div className="area-row">
        {/* editing an existing name drops the GPS point (the typed area is used instead);
            typing into an empty box keeps the GPS point */}
        <input value={value} required
          onChange={(e) => { onChange(e.target.value); if (value) onCoords({ lat: null, lng: null }); }} />
        <button type="button" className="btn ghost small" onClick={detect} disabled={busy}>📍 আমার অবস্থান</button>
      </div>
      {note && <small>{note}</small>}
    </div>
  );
}

/** 6 separate OTP boxes: auto-jump, backspace, paste, and a small animation. */
export function OtpInput({ onChange, length = 6, error, compact = false, autoFocus = true }) {
  const [digits, setDigits] = useState(Array(length).fill(''));
  const refs = useRef([]);

  useEffect(() => { if (autoFocus) refs.current[0]?.focus(); }, []);

  const update = (next) => { setDigits(next); onChange(next.join('')); };

  const handleChange = (i, e) => {
    const v = e.target.value.replace(/\D/g, '');          // digits only
    const next = [...digits];
    next[i] = v ? v[v.length - 1] : '';                    // keep the newest digit
    update(next);
    if (v && i < length - 1) refs.current[i + 1]?.focus();
  };

  const handleKeyDown = (i, e) => {
    if (e.key === 'Backspace' && !digits[i] && i > 0) {
      const next = [...digits]; next[i - 1] = ''; update(next);
      refs.current[i - 1]?.focus();
    }
    if (e.key === 'ArrowLeft' && i > 0) refs.current[i - 1]?.focus();
    if (e.key === 'ArrowRight' && i < length - 1) refs.current[i + 1]?.focus();
  };

  const handlePaste = (e) => {
    const text = e.clipboardData.getData('text').replace(/\D/g, '').slice(0, length);
    if (!text) return;
    e.preventDefault();
    update(Array.from({ length }, (_, k) => text[k] || ''));
    refs.current[Math.min(text.length, length - 1)]?.focus();
  };

  return (
    <div className={'otp' + (compact ? ' compact' : '') + (error ? ' shake' : '')}>
      {digits.map((d, i) => (
        <input key={i} ref={(el) => (refs.current[i] = el)} className={d ? 'filled' : ''}
          style={{ animationDelay: `${i * 0.07}s` }}
          inputMode="numeric" maxLength={1} value={d} aria-label={`অঙ্ক ${i + 1}`}
          autoComplete={length === 6 && i === 0 ? 'one-time-code' : 'off'}
          onChange={(e) => handleChange(i, e)} onKeyDown={(e) => handleKeyDown(i, e)}
          onPaste={handlePaste} onFocus={(e) => e.target.select()} />
      ))}
    </div>
  );
}

/** OTP boxes + demo code + 2:00 countdown. When time is over, a new OTP is requested automatically. */
export function OtpBox({ initialOtp, resend, onChange, error, seconds = 120 }) {
  const [demo, setDemo] = useState(initialOtp);
  const [left, setLeft] = useState(seconds);
  const [round, setRound] = useState(0);      // changes the key, so the boxes are cleared
  const [notice, setNotice] = useState('');
  const resending = useRef(false);

  useEffect(() => {
    const t = setInterval(() => setLeft((s) => s - 1), 1000);
    return () => clearInterval(t);
  }, []);

  useEffect(() => {
    if (left > 0 || resending.current) return;
    resending.current = true;
    (async () => {
      try {
        setDemo(await resend());
        setNotice('আগের OTP-র মেয়াদ শেষ হয়েছে, নতুন OTP পাঠানো হয়েছে।');
      } catch (e) { setNotice(e.message); }
      setRound((r) => r + 1); onChange(''); setLeft(seconds);
      resending.current = false;
    })();
  }, [left]);

  const t = Math.max(left, 0);
  const mm = String(Math.floor(t / 60)).padStart(2, '0');
  const ss = String(t % 60).padStart(2, '0');

  return (
    <div>
      <p className="demo">Demo mode: আপনার OTP হলো <b>{demo}</b> (২ মিনিট বৈধ, একবারই ব্যবহার করা যাবে)</p>
      {notice && <p className="msg ok">{notice}</p>}
      <p className="otp-label">৬ digit OTP লিখুন</p>
      <OtpInput key={round} onChange={onChange} error={error} />
      <p className={'otp-timer' + (t <= 15 ? ' low' : '')}>⏳ {bn(mm)}:{bn(ss)} পর মেয়াদ শেষ হবে, তখন নতুন OTP নিজে থেকেই আসবে।</p>
    </div>
  );
}