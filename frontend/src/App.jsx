import { useEffect, useState } from 'react';
import { api, setToken } from './api.js';
import Home from './pages/Home.jsx';
import Auth from './pages/Auth.jsx';
import DonorForm from './pages/DonorForm.jsx';
import Receiver from './pages/Receiver.jsx';
import Inbox from './pages/Inbox.jsx';
import Info from './pages/Info.jsx';
import Admin from './pages/Admin.jsx';
import Account from './pages/Account.jsx';
import Chat from './pages/Chat.jsx';
import AfterCare from './pages/AfterCare.jsx';
import StockBoard from './pages/StockBoard.jsx';
import HospitalStock from './pages/HospitalStock.jsx';

const usePage = () => {
  const read = () => location.hash.replace('#/', '') || 'home';
  const [page, setPage] = useState(read());
  // close the inbox with the Esc key
useEffect(() => {
  const onKey = (e) => { if (e.key === 'Escape') setInboxOpen(false); };
  window.addEventListener('keydown', onKey);
  return () => window.removeEventListener('keydown', onKey);
}, []);

// close it when the page changes or the user logs out
useEffect(() => { setInboxOpen(false); }, [page, user]);
  useEffect(() => {
    const h = () => { setPage(read()); window.scrollTo({ top: 0, behavior: 'smooth' }); };
    window.addEventListener('hashchange', h);
    return () => window.removeEventListener('hashchange', h);
  }, []);
  return page;
};

export default function App() {
  const page = usePage();
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);
  
  const [inboxOpen, setInboxOpen] = useState(false);
  const [dark, setDark] = useState(localStorage.getItem('theme') === 'dark');

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? 'dark' : 'light';
    localStorage.setItem('theme', dark ? 'dark' : 'light');
  }, [dark]);

  useEffect(() => {
    api.get('/me').then(setUser).catch(() => setToken('')).finally(() => setReady(true));
  }, []);

  useEffect(() => {
    if (!user) return setUnread(0);
    api.get('/notifications').then((l) => setUnread(l.filter((n) => !n.read).length)).catch(() => {});
  }, [user, page, inboxOpen]);

  const go = (p) => { location.hash = '/' + p; };
  const login = (data) => {
  setToken(data.token); setUser(data.user);
  const u = data.user;
  go(u.role === 'ADMIN' ? 'admin' : u.accountType === 'DONOR' ? 'donor' : 'home');
};
  const gone = () => { setToken(''); setUser(null); go('home'); };   // after account delete
  const logout = async () => { await api.post('/auth/logout').catch(() => {}); setToken(''); setUser(null); go('home'); };
  

  if (!ready) return <div className="loading">লোড হচ্ছে...</div>;

  // pages that need login
  const needLogin = ['donor', 'receiver', 'inbox', 'admin', 'account', 'stock', 'hospital-stock', 'info', 'aftercare'];
  let view;
  if (needLogin.includes(page) && !user) view = <Auth onLogin={login} notice="এই পাতা দেখতে আগে login করুন" />;
  else if (page === 'login') view = <Auth onLogin={login} />;
  else if (page === 'donor') view = user.accountType === 'DONOR' ? <DonorForm /> : <p className="msg error">এই পাতা শুধু রক্তদাতাদের জন্য</p>;
  else if (page === 'receiver') view = ['RECEIVER', 'HOSPITAL'].includes(user.accountType) ? <Receiver user={user} /> : <p className="msg error">এই পাতা শুধু রক্তগ্রহীতা ও হাসপাতালের জন্য</p>;
  else if (page === 'inbox') view = user.role === 'ADMIN' ? <p className="msg error">Admin-এর Inbox নেই</p> : <Inbox user={user} />;
else if (page === 'account') view = <Account user={user} onLogout={logout} onDeleted={gone} />;
  else if (page === 'info') view = ['DONOR', 'HOSPITAL', 'ADMIN'].includes(user.accountType)
  ? <Info /> : <p className="msg error">এই পাতা শুধু রক্তদাতা ও হাসপাতালের জন্য</p>;
else if (page === 'aftercare') view = user.accountType === 'RECEIVER'
  ? <AfterCare /> : <p className="msg error">এই পাতা শুধু রক্তগ্রহীতাদের জন্য</p>;
  else if (page === 'stock') view = <StockBoard />;
else if (page === 'hospital-stock') view = user.accountType === 'HOSPITAL' ? <HospitalStock /> : <p className="msg error">এই পাতা শুধু হাসপাতালের জন্য</p>;
  else if (page === 'admin') view = user.role === 'ADMIN' ? <Admin /> : <p className="msg error">শুধু admin এই পাতা দেখতে পারবেন</p>;
  else view = <Home go={go} user={user} />;

  return (
    <>
      <header className="nav">
        <a className="brand" href="#/home" aria-label="Home">
           <img src="/logo.png" alt="রক্তদাতা" className="logo" />
        </a>
        <nav>
          
          {user && user.role !== 'ADMIN' && (
  <button className={'navbtn' + (inboxOpen ? ' on' : '')} onClick={() => setInboxOpen((o) => !o)} aria-expanded={inboxOpen}>
    📥 Inbox{unread > 0 && <b className="badge">{unread}</b>}
  </button>
)}
         
          {user?.role === 'ADMIN' && <a href="#/admin">Admin</a>}
          <button className="icon" onClick={() => setDark(!dark)} aria-label="Day / Night">{dark ? '☀️' : '🌙'}</button>
          {user ? <a className="btn small" href="#/account">Account</a>
      : <a className="btn small" href="#/login">Login</a>}
        </nav>
      </header>
      {inboxOpen && user && user.role !== 'ADMIN' && (
  <>
    <div className="inbox-backdrop" onClick={() => setInboxOpen(false)} />
    <aside className="inbox-panel" role="dialog" aria-label="Inbox">
      <div className="inbox-head">
        <b>📥 Inbox</b>
        <button className="icon" onClick={() => setInboxOpen(false)} aria-label="বন্ধ করুন">✕</button>
      </div>
      <Inbox user={user} />
    </aside>
  </>
)}
      <main key={page} className="page">{view}</main>
      <footer className="foot">Blood Donor • Connecting Donors, Saving Lives</footer>
      <Chat />
    </>
  );
}
