import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { Field, Msg } from '../components.jsx';

export default function HospitalVerification() {
  const [me, setMe] = useState(null);
  const [file, setFile] = useState(null);
  const [error, setError] = useState('');

  const load = () => api.get('/me').then(setMe);
  useEffect(() => { load(); }, []);
  if (!me) return null;

  const upload = async (e) => {
    e.preventDefault(); setError('');
    const fd = new FormData();
    fd.append('document', file);
    try { await api.upload('/hospital/document', fd); setFile(null); await load(); }
    catch (err) { setError(err.message); }
  };

  if (me.verified) return <p className="msg ok">✔ আপনার হাসপাতাল যাচাই হয়েছে</p>;
  if (me.verifyStatus === 'PENDING')
    return <p className="msg ok">⏳ আপনার document যাচাই হচ্ছে। Admin দেখে সিদ্ধান্ত জানাবে।</p>;

  return (
    <form onSubmit={upload} className="verify-box">
      <h3>🏥 হাসপাতাল যাচাই</h3>
      {me.verifyStatus === 'REJECTED' && (
        <p className="msg error">আগের document বাতিল হয়েছে। কারণ: {me.rejectReason}। ঠিক document দিয়ে আবার জমা দিন।</p>
      )}
      <p>হাসপাতাল / ব্লাড ব্যাংকের বৈধ document (যেমন: লাইসেন্স বা নিবন্ধন সনদ) ছবি বা PDF হিসেবে দিন।</p>
      <Field label="Document (ছবি বা PDF, সর্বোচ্চ ৫ MB)">
        <input type="file" accept="image/*,.pdf" onChange={(e) => setFile(e.target.files[0])} required />
      </Field>
      <Msg error={error} />
      <button className="btn" disabled={!file}>যাচাইয়ের জন্য জমা দিন</button>
    </form>
  );
}