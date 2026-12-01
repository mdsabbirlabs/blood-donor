import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { Field, BloodSelect, AreaField, Msg } from '../components.jsx';
import DonorDashboard from './DonorDashboard.jsx';
import EligibilityQuiz, { eligibilityProblems } from './EligibilityQuiz.jsx';

const empty = { name: '', age: '', bloodGroup: '', address: '', area: '', lastDonation: '' };

export default function DonorForm() {
  const [mine, setMine] = useState(null);       // null = loading, {} = no profile
  const [f, setF] = useState(empty);
  const [loc, setLoc] = useState({ lat: null, lng: null, division: '' });
  const [nid, setNid] = useState(null);
  const [medical, setMedical] = useState(null);
  const [error, setError] = useState('');
  const [questions, setQuestions] = useState([]);
  const [answers, setAnswers] = useState({});

  const load = () => api.get('/donor/mine').then(setMine);
  useEffect(() => { load(); }, []);
  useEffect(() => { api.get('/eligibility').then(setQuestions).catch(() => {}); }, []);

  const submit = async (e) => {
    e.preventDefault(); setError('');
    if ([nid, medical].some((f) => f && f.size > 5 * 1024 * 1024))
  return setError('প্রতিটি ফাইল সর্বোচ্চ ৫ MB হতে পারবে। ছোট ছবি বা PDF দিন।');
    if (questions.some((q) => !answers[q.id])) return setError('স্বাস্থ্য-সংক্রান্ত সব প্রশ্নের উত্তর দিন');
const problems = eligibilityProblems(questions, answers);
if (problems.length) return setError('এখন আপনি রক্তদাতা হিসেবে নিবন্ধন করতে পারবেন না। ' + problems.join(' '));
    const fd = new FormData();
    Object.entries(f).forEach(([k, v]) => v && fd.append(k, v));
    if (loc.lat != null) { fd.append('lat', loc.lat); fd.append('lng', loc.lng); }
    if (loc.division) fd.append('division', loc.division);
    if (nid) fd.append('nid', nid);
    if (medical) fd.append('medical', medical);
    questions.forEach((q) => fd.append('q_' + q.id, answers[q.id]));
    try { await api.upload('/donor', fd); await load(); } catch (err) { setError(err.message); }
  };

  const toggle = async (available) => { await api.post('/donor/availability', { available }); load(); };

  if (mine === null) return <div className="loading">লোড হচ্ছে...</div>;

  if (mine.status === 'PENDING') return <section className="card narrow"><h2>⏳ যাচাই চলছে</h2><p>Admin আপনার NID ও medical report দেখছেন। অনুমোদন হলে notification পাবেন।</p></section>;

  if (mine.status === 'APPROVED') return <DonorDashboard />;

  return (
    <section className="card">
      <h2>রক্তদাতা হিসেবে নিবন্ধন</h2>
      {mine.status === 'REJECTED' && <p className="msg error">আগের profile বাতিল হয়েছে। কারণ: {mine.rejectReason}। ঠিক করে আবার জমা দিন।</p>}
      <form onSubmit={submit} className="form-grid">
        <Field label="নাম"><input value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} required /></Field>
        <Field label="বয়স"><input type="number" min="18" max="60" value={f.age} onChange={(e) => setF({ ...f, age: e.target.value })} required /></Field>
        <Field label="রক্তের গ্রুপ"><BloodSelect value={f.bloodGroup} onChange={(v) => setF({ ...f, bloodGroup: v })} /></Field>
        <AreaField label="এলাকা (search-এ দেখা যাবে, যেমন: মিরপুর, ঢাকা)" value={f.area}
  onChange={(a) => setF((p) => ({ ...p, area: a }))}
  onCoords={(c) => setLoc((p) => ({ ...p, ...c }))} />
        <Field label="পূর্ণ ঠিকানা (গোপন থাকবে)"><input value={f.address} onChange={(e) => setF({ ...f, address: e.target.value })} required /></Field>
        <Field label="শেষ রক্তদানের তারিখ ও সময় (প্রথমবার হলে ফাঁকা)"><input type="datetime-local" value={f.lastDonation} onChange={(e) => setF({ ...f, lastDonation: e.target.value })} /></Field>
        <Field label="NID / জন্মনিবন্ধনের ছবি"><input type="file" accept="image/*,.pdf" onChange={(e) => setNid(e.target.files[0])} required /></Field>
        <Field label="Medical report (ছবি বা PDF)"><input type="file" accept="image/*,.pdf" onChange={(e) => setMedical(e.target.files[0])} required /></Field>
        <div className="full"><EligibilityQuiz questions={questions} answers={answers} onChange={setAnswers} /></div>
        
        <div className="full"><Msg error={error} /><button className="btn">জমা দিন</button></div>
      </form>
    </section>
  );
}
