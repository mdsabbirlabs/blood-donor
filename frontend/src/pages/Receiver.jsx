import { useState } from 'react';
import { api } from '../api.js';
import { bn, bnDate } from '../bn.js';
import { Field, BloodSelect, AreaField, Msg } from '../components.jsx';

export const urgencyText = { NORMAL: 'সাধারণ', URGENT: 'জরুরি', CRITICAL: 'অতি জরুরি' };

const empty = { name: '', age: '', bloodGroup: '', hospital: '', area: '', reason: '', neededDate: '' };

export default function Receiver({ user }) {
  const [f, setF] = useState({ ...empty, hospital: user?.orgName || '' });
  const [loc, setLoc] = useState({ lat: null, lng: null, division: '' });
  const [requestId, setRequestId] = useState('');
  const [ai, setAi] = useState(null);
  const [medical, setMedical] = useState(null);
  const [paste, setPaste] = useState('');
  const [parsing, setParsing] = useState(false);
  const [parseMsg, setParseMsg] = useState({});
  const [sos, setSos] = useState(null);
  const [sosBusy, setSosBusy] = useState(false);
  const [result, setResult] = useState(null);
  const [sent, setSent] = useState({});
  const [error, setError] = useState('');

  const submit = async (e) => {
  e.preventDefault(); setError('');
  if (medical && medical.size > 5 * 1024 * 1024)
  return setError('Medical report সর্বোচ্চ ৫ MB হতে পারবে। ছোট ছবি বা PDF দিন।');
  const fd = new FormData();
  Object.entries(f).forEach(([k, v]) => { if (v !== '' && v != null) fd.append(k, v); });
  if (loc.lat != null) { fd.append('lat', loc.lat); fd.append('lng', loc.lng); }
  if (medical) fd.append('medical', medical);
  try {
    const r = await api.upload('/receiver', fd);
    setRequestId(r.id); setAi(r.aiUrgency ? r : null); setResult(null); setSos(null);
  } catch (err) { setError(err.message); }
};
  const find = async () => {
    setError('');
    try { setResult(await api.get(`/receiver/${requestId}/matches`)); } catch (err) { setError(err.message); }
  };
  const parse = async () => {
    setParsing(true); setParseMsg({});
    try {
      const r = await api.post('/ai/parse-request', { text: paste });
      setF((p) => ({ ...p, ...r }));
      setParseMsg({ ok: 'AI ফর্ম পূরণ করেছে। নিচের তথ্য একবার দেখে নিন।' });
    } catch (err) { setParseMsg({ error: err.message }); }
    setParsing(false);
  };
  const sendSos = async () => {
    setError(''); setSosBusy(true);
    try { setSos(await api.post(`/receiver/${requestId}/sos`)); } catch (err) { setError(err.message); }
    setSosBusy(false);
  };
  const contact = async (id) => {
    try { await api.post('/contact', { donorId: id, requestId }); setSent({ ...sent, [id]: 'অনুরোধ পাঠানো হয়েছে' }); }
    catch (err) { setSent({ ...sent, [id]: err.message }); }
  };

  return (
    <section>
      <div className="card">
        <h2>রক্তের অনুরোধ</h2>
        <div className="paste">
          <Field label="✨ WhatsApp / Facebook-এর মেসেজ paste করুন, AI ফর্ম পূরণ করে দেবে">
            <textarea rows={3} maxLength={1000} value={paste} onChange={(e) => setPaste(e.target.value)}
              placeholder="যেমন: জরুরি! A+ রক্ত লাগবে, ঢাকা মেডিকেল, কাল সকালে। রোগী করিম, বয়স ৪৫" />
          </Field>
          <button type="button" className="btn ghost small" onClick={parse} disabled={parsing || !paste.trim()}>{parsing ? 'পড়ছে...' : '✨ AI দিয়ে পূরণ করুন'}</button>
          <Msg error={parseMsg.error} ok={parseMsg.ok} />
        </div>
        <form onSubmit={submit} className="form-grid">
          <Field label="রোগীর নাম"><input value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} required /></Field>
          <Field label="বয়স"><input type="number" min="0" max="120" value={f.age} onChange={(e) => setF({ ...f, age: e.target.value })} required /></Field>
          <Field label="কোন গ্রুপের রক্ত লাগবে"><BloodSelect value={f.bloodGroup} onChange={(v) => setF({ ...f, bloodGroup: v })} /></Field>
          <Field label="কবে লাগবে"><input type="date" value={f.neededDate} onChange={(e) => setF({ ...f, neededDate: e.target.value })} required /></Field>
          <div className="full">
  <Field label="রোগীর Medical report (ছবি বা PDF, সর্বোচ্চ ৫ MB) — আবশ্যক">
    <input type="file" accept="image/*,.pdf" onChange={(e) => setMedical(e.target.files[0])} required />
  </Field>
  <small>🔒 এই report শুধু যে donor-দের কাছে আপনার অনুরোধ যাবে (contact request বা SOS), তারা দেখতে পাবে। Public-এ দেখা যাবে না।</small>
</div>
          <Field label="হাসপাতালের নাম"><input value={f.hospital} onChange={(e) => setF({ ...f, hospital: e.target.value })} required /></Field>
          <AreaField label="এলাকা" value={f.area}
  onChange={(a) => setF((p) => ({ ...p, area: a }))}
  onCoords={(c) => setLoc((p) => ({ ...p, ...c }))} />
          <div className="full"><Field label="কারণ / রোগীর অবস্থা (সংক্ষেপে)"><input value={f.reason} onChange={(e) => setF({ ...f, reason: e.target.value })} required /></Field></div>
          
          <div className="full"><Msg error={error} /><button className="btn">অনুরোধ জমা দিন</button></div>
        </form>
        {ai && (
          <p className={'msg ai ' + ai.aiUrgency}>
            🤖 AI যাচাই: <b>{urgencyText[ai.aiUrgency]}</b>{ai.aiSpamRisk !== 'LOW' && ' • সন্দেহজনক হতে পারে, কারণটি স্পষ্ট করে লিখুন'}
            {ai.aiNote && <small>{ai.aiNote}</small>}
          </p>
        )}
        {requestId && (
          <>
            <button className="btn big" onClick={find}>🔍 Find Donor</button>
            <button className="btn big danger" onClick={sendSos} disabled={sosBusy || (sos && sos.level >= sos.maxLevel)}>
              🚨 SOS পাঠান — কাছের donor-দের এখনই alert
            </button>
            {sos && (
              <p className="msg ok">
                🚨 {sos.radiusKm} কিমির মধ্যে নতুন {bn(sos.newlyAlerted)} জন donor-কে alert দেওয়া হয়েছে (মোট {bn(sos.totalAlerted)} জন alert পেয়েছেন)।{' '}
                {sos.level < sos.maxLevel ? '১০ মিনিটে কেউ রাজি না হলে system নিজে দূরত্ব বাড়াবে।' : 'সর্বোচ্চ দূরত্ব পর্যন্ত পাঠানো হয়েছে।'}
              </p>
            )}
          </>
        )}
      </div>

      {result && (
        <>
          {result.nearby.length + result.far.length + result.unavailable.length === 0 && (
            <p className="msg error">
              এই গ্রুপের জন্য মানানসই কোনো approved donor পাওয়া যায়নি (মোট approved donor: {bn(result.approvedDonors)})।
              Donor আসতে হলে তাকে আলাদা রক্তদাতা অ্যাকাউন্ট খুলে profile জমা দিতে হবে এবং Admin approve করতে হবে।
            </p>
          )}
          <Section title="🟢 কাছের donor" list={result.nearby} sent={sent} contact={contact} />
          <Section title="🟡 দূরের donor" list={result.far} sent={sent} contact={contact} />
          <Section title="⚪ এখন available নন" list={result.unavailable} sent={sent} contact={contact} disabled />
        </>
      )}
    </section>
  );
}

function Section({ title, list, sent, contact, disabled }) {
  return (
    <div className="card">
      <h3>{title} ({bn(list.length)})</h3>
      {list.length === 0 && <p className="muted">কেউ নেই</p>}
      <div className="grid">
        {list.map((d, i) => (
          <div key={d.id} className="donor" style={{ animationDelay: `${i * 0.05}s` }}>
            <span className="group">{d.bloodGroup}</span>
            <div>
              <b>{d.name}</b>
              <small>{d.area} • {bn(d.distanceKm)} কিমি</small>
              {d.availableFrom && <small>আবার দিতে পারবেন: {bnDate(d.availableFrom)}</small>}
              {disabled && !d.availableFrom && <small>donor এখন বন্ধ রেখেছেন</small>}
            </div>
            {!disabled && (sent[d.id]
              ? <small className="muted">{sent[d.id]}</small>
              : <button className="btn small" onClick={() => contact(d.id)}>Contact Request</button>)}
          </div>
        ))}
      </div>
    </div>
  );
}
