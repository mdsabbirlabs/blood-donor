import { useEffect, useRef, useState } from 'react';
import { api } from '../api.js';

const GREETING = {
  role: 'assistant',
  content: `হ্যালো! 👋

Blood Donner AI Assistant-এ আপনাকে স্বাগতম। রক্তদান, রক্তদাতার যোগ্যতা কিংবা জরুরি রক্তের প্রয়োজন সম্পর্কে যেকোনো প্রশ্ন করতে পারেন। ❤️`
};
const FAQS = [
  'রক্তদানের আগে কী কী প্রস্তুতি নিতে হবে?',
  'A+ রক্তের গ্রুপ হলে কাদের রক্ত দিতে পারব?',
  'রক্ত দিতে হলে বয়স ও ওজন কত হতে হবে?'
];

const Logo = () => (
  <svg viewBox="0 0 40 40" width="34" height="34" aria-hidden="true">
    <path d="M20 4C20 4 8 18 8 25a12 12 0 0 0 24 0C32 18 20 4 20 4z" fill="#fff" />
    <text x="20" y="30" textAnchor="middle" fontSize="16" fontWeight="700" fill="#d32f2f">?</text>
  </svg>
);

const dismissed = () => { try { return sessionStorage.getItem('helpDismissed'); } catch { return null; } };

/** Floating help desk (Gemini via our backend): a logo at the bottom-right corner. */
export default function Chat() {
  const [open, setOpen] = useState(false);
  const [teaser, setTeaser] = useState(false);
  const [msgs, setMsgs] = useState([GREETING]);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [enabled, setEnabled] = useState(true);
  const box = useRef(null);

  useEffect(() => { api.get('/ai/status').then((s) => setEnabled(s.enabled)).catch(() => {}); }, []);
  useEffect(() => { box.current?.scrollTo({ top: box.current.scrollHeight, behavior: 'smooth' }); }, [msgs, open]);

  // Pop-up "কোনো সাহায্যের প্রয়োজন?" every now and then while the chat is closed
  useEffect(() => {
    if (open) return;
    let hide;
    const show = () => {
      if (dismissed()) return;
      setTeaser(true);
      hide = setTimeout(() => setTeaser(false), 6000);
    };
    const first = setTimeout(show, 4000);
    const again = setInterval(show, 30000);
    return () => { clearTimeout(first); clearInterval(again); clearTimeout(hide); setTeaser(false); };
  }, [open]);

  const dismiss = (e) => {
    e.stopPropagation();
    try { sessionStorage.setItem('helpDismissed', '1'); } catch { /* ignore */ }
    setTeaser(false);
  };

  const sendQuestion = async (question) => {
  if (busy || !enabled) return;

  const next = [...msgs, { role: 'user', content: question }];
  setMsgs(next);
  setBusy(true);

  try {
    const r = await api.post('/ai/chat', { messages: next });
    setMsgs([...next, { role: 'assistant', content: r.reply }]);
  } catch (err) {
    setMsgs([...next, {
      role: 'assistant',
      content: '⚠️ ' + err.message
    }]);
  }

  setBusy(false);
};

  const send = async (e) => {
    e.preventDefault();
    const q = text.trim();
    if (!q || busy) return;
    const next = [...msgs, { role: 'user', content: q }];
    setMsgs(next); setText(''); setBusy(true);
    try {
      const r = await api.post('/ai/chat', { messages: next });
      setMsgs([...next, { role: 'assistant', content: r.reply }]);
    } catch (err) {
      setMsgs([...next, { role: 'assistant', content: '⚠️ ' + err.message }]);
    }
    setBusy(false);
  };

  return (
    <>
      {open && (
        <div className="help-panel" role="dialog" aria-label="সাহায্য">
          <header>
            <span>🩸 সাহায্য (AI)</span>
            <button className="icon" onClick={() => setOpen(false)} aria-label="বন্ধ করুন">✕</button>
          </header>
          {!enabled && <p className="msg error">AI এখন বন্ধ আছে (server-এ API key দেওয়া হয়নি)।</p>}
          <div className="chat" ref={box}>
            {msgs.map((m, i) => <p key={i} className={'bubble ' + m.role}>{m.content}</p>)}
            {msgs.length === 1 && (
  <div className="chat-faq">
    <p>💡 সাধারণ কিছু প্রশ্ন</p>

    {FAQS.map((question, i) => (
      <button
        key={i}
        type="button"
        className="chat-faq-item"
        onClick={() => sendQuestion(question)}
        disabled={busy || !enabled}
      >
        {question} →
      </button>
    ))}
  </div>
)}
            {busy && <p className="bubble assistant">লিখছে...</p>}
          </div>
          <form className="chat-form" onSubmit={send}>
            <input value={text} maxLength={500} placeholder="যেমন: রক্ত দেওয়ার আগে কী খাওয়া উচিত?" onChange={(e) => setText(e.target.value)} />
            <button className="btn" disabled={busy || !enabled}>পাঠান</button>
          </form>
          <small>AI ভুল করতে পারে। গুরুত্বপূর্ণ বিষয়ে ডাক্তারের পরামর্শ নিন।</small>
        </div>
      )}

      {!open && teaser && (
        <div className="help-teaser" onClick={() => setOpen(true)}>
          কোনো সাহায্যের প্রয়োজন?
          <button className="x" onClick={dismiss} aria-label="আর দেখাবেন না">×</button>
        </div>
      )}

      <button className="help-fab" onClick={() => setOpen(!open)} aria-label="সাহায্য">
        {open ? '✕' : <Logo />}
      </button>
    </>
  );
}
