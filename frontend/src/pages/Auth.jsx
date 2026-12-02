import { useState } from 'react';
import { api } from '../api.js';
import { Field, Msg, Success, OtpInput, OtpBox } from '../components.jsx';

export default function Auth({ onLogin, notice, role }) {
  const [tab, setTab] = useState('login');   // login | signup | forgot
  const info = {
    DONOR: ['🩸', 'রক্তদাতা'],
    RECEIVER: ['🧑', 'রক্তগ্রহীতা'],
    HOSPITAL: ['🏥', 'হাসপাতাল / ব্লাড ব্যাংক'],
    ADMIN: ['🔐', 'Admin'],
  }[role];
  // admin cannot create an account, only log in
  const tabs = role === 'ADMIN'
    ? [['login', 'Login']]
    : [['login', 'Login'], ['signup', 'নতুন অ্যাকাউন্ট'], ['forgot', 'ভুলে গেছি']];

  return (
    <section className="card narrow">
      {info && <h2 className="role-title">{info[0]} {info[1]}</h2>}
      <div className="tabs">
        {tabs.map(([k, t]) => (
          <button key={k} className={tab === k ? 'active' : ''} onClick={() => setTab(k)}>{t}</button>
        ))}
      </div>
      {notice && <p className="msg ok">{notice}</p>}
      {tab === 'login' && <Login onLogin={onLogin} role={role} />}
      {tab === 'signup' && <Signup onLogin={onLogin} role={role} />}
      {tab === 'forgot' && <Forgot goSignup={() => setTab('signup')} />}
    </section>
  );
}

function Login({ onLogin, role }) {
  const [f, setF] = useState({ username: '', password: '' });
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault(); setError('');
    try { onLogin(await api.post('/auth/login', { ...f, type: role })); }   // backend checks the account type
    catch (err) { setError(err.message); }
  };

  return (
    <form onSubmit={submit}>
      <Field label="Username"><input value={f.username} onChange={(e) => setF({ ...f, username: e.target.value })} required /></Field>
      <Field label="Password"><input type="password" value={f.password} onChange={(e) => setF({ ...f, password: e.target.value })} required /></Field>
      <Msg error={error} />
      <button className="btn">Login</button>
    </form>
  );
}

function Signup({ onLogin, role }) {
  const [f, setF] = useState({ type: role || '', orgName: '', username: '', phone: '', password: '' });
  const [step, setStep] = useState(1);
  const [done, setDone] = useState(false);
  const [otp, setOtp] = useState('');
  const [demoOtp, setDemoOtp] = useState('');
  const [error, setError] = useState('');

  const start = async (e) => {
    e.preventDefault(); setError('');
    if (!f.type) return setError('আগে আপনি কে — রক্তদাতা, রক্তগ্রহীতা না হাসপাতাল — তা বেছে নিন');
    if (f.type === 'HOSPITAL' && f.orgName.trim().length < 3) return setError('হাসপাতাল / ব্লাড ব্যাংকের নাম দিন');
    if (!/^01\d{9}$/.test(f.phone)) return setError('ফোন নম্বর ১১ digit এর হতে হবে এবং 01 দিয়ে শুরু হতে হবে');
    try { setDemoOtp((await api.post('/auth/signup', f)).demoOtp); setStep(2); }
    catch (err) { setError(err.message); }
  };

  const verify = async (e) => {
    e.preventDefault(); setError('');
    try {
      const data = await api.post('/auth/signup/verify', { phone: f.phone, otp });
      setDone(true);                                   // show the animation first
      setTimeout(() => onLogin(data), 2600);
    } catch (err) { setError(err.message); }
  };

  if (done) return <Success text="অ্যাকাউন্ট তৈরি হয়েছে!" sub="আপনার ফোন নম্বর যাচাই সম্পন্ন। ভেতরে নেওয়া হচ্ছে..." />;

  if (step === 2) return (
    <form onSubmit={verify}>
      <OtpBox initialOtp={demoOtp} onChange={setOtp} error={!!error}
        resend={async () => (await api.post('/auth/signup/resend', { phone: f.phone })).demoOtp} />
      <Msg error={error} />
      <button className="btn" disabled={otp.length < 6}>নিশ্চিত করুন</button>
    </form>
  );

  return (
    <form onSubmit={start}>
      {/* only shown if the page was opened without a fixed role */}
      {!role && (
        <>
          <div className="roles">
            {[['DONOR', '🩸', 'আমি রক্তদাতা'], ['RECEIVER', '🧑', 'আমি রক্তগ্রহীতা'], ['HOSPITAL', '🏥', 'হাসপাতাল / ব্লাড ব্যাংক']].map(([k, icon, t]) => (
              <button type="button" key={k} className={'role' + (f.type === k ? ' on' : '')} onClick={() => setF({ ...f, type: k })}>
                <span className="emoji">{icon}</span>{t}
              </button>
            ))}
          </div>
          <small>একটি অ্যাকাউন্টে শুধু একটি ভূমিকা থাকবে (পরে বদলানো যাবে না)।</small>
        </>
      )}
      {f.type === 'HOSPITAL' && (
        <Field label="হাসপাতাল / ব্লাড ব্যাংকের নাম">
          <input value={f.orgName} onChange={(e) => setF({ ...f, orgName: e.target.value })} required />
        </Field>
      )}
      <Field label="Username (ইংরেজিতে, unique)">
        <input value={f.username} onChange={(e) => setF({ ...f, username: e.target.value })} required />
      </Field>
      <div className="field">
        <span>ফোন নম্বর (১১ digit, 01 দিয়ে শুরু)</span>
        <OtpInput length={11} compact autoFocus={false} onChange={(v) => setF((p) => ({ ...p, phone: v }))} />
      </div>
      <Field label="Password (কমপক্ষে ৮ অক্ষর)">
        <input type="password" value={f.password} onChange={(e) => setF({ ...f, password: e.target.value })} required />
      </Field>
      <Msg error={error} />
      <button className="btn">Continue</button>
    </form>
  );
}

function Forgot({ goSignup }) {
  const [mode, setMode] = useState('password');   // password | username
  const [phone, setPhone] = useState('');
  const [username, setUsername] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [demoOtp, setDemoOtp] = useState('');
  const [error, setError] = useState('');
  const [notFound, setNotFound] = useState(false);
  const [result, setResult] = useState('');

  const sendOtp = async (e) => {
    e.preventDefault(); setError(''); setNotFound(false);
    try { setDemoOtp((await api.post('/auth/forgot/otp', { phone })).demoOtp); }
    catch (err) { setError(err.message); setNotFound(err.status === 404); }
  };

  const finish = async (e) => {
    e.preventDefault(); setError('');
    try {
      if (mode === 'username') {
        const r = await api.post('/auth/forgot/username', { phone, otp });
        setResult(`আপনার অ্যাকাউন্ট: ${r.username}`);
      } else {
        await api.post('/auth/forgot/password', { phone, username, otp, newPassword });
        setResult('Password বদলানো হয়েছে। এখন login করুন।');
      }
    } catch (err) { setError(err.message); }
  };

  if (result) return <Success text="যাচাই সম্পন্ন!" sub={result} />;

  return (
    <div>
      <div className="tabs small">
        <button className={mode === 'password' ? 'active' : ''} onClick={() => setMode('password')}>Password ভুলে গেছি</button>
        <button className={mode === 'username' ? 'active' : ''} onClick={() => setMode('username')}>Username ভুলে গেছি</button>
      </div>

      <form onSubmit={sendOtp}>
        <div className="field">
          <span>নিবন্ধিত ফোন নম্বর (১১ digit)</span>
          <OtpInput length={11} compact autoFocus={false} onChange={setPhone} />
        </div>
        <button className="btn ghost" disabled={phone.length < 11}>OTP পাঠান</button>
      </form>
      {notFound && <button className="btn small" onClick={goSignup}>নতুন অ্যাকাউন্ট খুলুন</button>}

      {demoOtp && (
        <form onSubmit={finish}>
          <OtpBox key={demoOtp} initialOtp={demoOtp} onChange={setOtp} error={!!error}
            resend={async () => (await api.post('/auth/forgot/otp', { phone })).demoOtp} />
          {mode === 'password' && (
            <>
              <Field label="কোন Username-এর password বদলাবেন?">
                <input value={username} onChange={(e) => setUsername(e.target.value)} required />
              </Field>
              <Field label="নতুন Password">
                <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
              </Field>
            </>
          )}
          <button className="btn" disabled={otp.length < 6}>
            {mode === 'password' ? 'Password বদলান' : 'Username দেখুন'}
          </button>
        </form>
      )}
      <Msg error={error} />
    </div>
  );
}