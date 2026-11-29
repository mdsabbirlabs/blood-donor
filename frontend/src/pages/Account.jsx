import { useState } from 'react';
import { api } from '../api.js';
import HospitalVerification from './HospitalVerification.jsx';
import { Field, Msg } from '../components.jsx';

export default function Account({ user, onLogout, onDeleted }) {
  const [open, setOpen] = useState(false);
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState('');
  const typeText = {
    DONOR: 'রক্তদাতা', RECEIVER: 'রক্তগ্রহীতা', HOSPITAL: 'হাসপাতাল / ব্লাড ব্যাংক', ADMIN: 'Admin',
  }[user.accountType];

  const remove = async (e) => {
    e.preventDefault(); setError('');
    try { await api.del('/me', { password }); onDeleted(); } catch (err) { setError(err.message); }
  };

  return (
    <section className="card narrow">
      <h2>👤 Account</h2>
      <p>Username: <b>{user.username}</b></p>
      <p>ফোন: <b>{user.phone}</b></p>
      <p>ধরন: <b>{typeText}</b></p>
      {user.orgName && (
        <p>প্রতিষ্ঠান: <b>{user.orgName}</b> {user.verified ? <span className="verified">✔ যাচাইকৃত</span> : <small>(Admin যাচাই বাকি)</small>}</p>
      )}
      {user.accountType === 'HOSPITAL' && <HospitalVerification />}
      <button className="btn" onClick={onLogout}>🚪 Logout</button>

      {/* Admin account cannot be deleted */}
      {user.role !== 'ADMIN' && (
        <div className="danger-zone">
          {!open ? (
            <button className="btn danger" onClick={() => setOpen(true)}>🗑 অ্যাকাউন্ট ডিলিট করুন</button>
          ) : (
            <form onSubmit={remove}>
              <p className="msg error">
                সতর্কতা: অ্যাকাউন্ট ডিলিট করলে আপনার profile, আপলোড করা ফাইল, অনুরোধ ও notification সব মুছে যাবে। এটি আর ফেরানো যাবে না।
              </p>
              <Field label={`নিশ্চিত করতে আপনার username (${user.username}) লিখুন`}>
                <input value={confirm} onChange={(e) => setConfirm(e.target.value)} required />
              </Field>
              <Field label="Password">
                <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
              </Field>
              <Msg error={error} />
              <button className="btn danger" disabled={confirm !== user.username}>চিরতরে ডিলিট করুন</button>{' '}
              <button type="button" className="btn ghost" onClick={() => setOpen(false)}>না, থাক</button>
            </form>
          )}
        </div>
      )}
    </section>
  );
}