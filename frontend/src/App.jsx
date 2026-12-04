import { useEffect, useState } from 'react';
import { api, setToken } from './api.js';
import { bn } from './bn.js';
import Home from './pages/Home.jsx';
import Auth from './pages/Auth.jsx';
import DonorForm from './pages/DonorForm.jsx';
import Receiver from './pages/Receiver.jsx';
import Inbox from './pages/Inbox.jsx';
import Notifications from './pages/Notifications.jsx';
import Info from './pages/Info.jsx';
import Admin from './pages/Admin.jsx';
import AdminUsers from './pages/AdminUsers.jsx';
import Account from './pages/Account.jsx';
import Chat from './pages/Chat.jsx';
import AfterCare from './pages/AfterCare.jsx';
import StockBoard from './pages/StockBoard.jsx';
import HospitalStock from './pages/HospitalStock.jsx';

const usePage = () => {
  const read = () => location.hash.replace('#/', '') || 'home';
  const [page, setPage] = useState(read());
  useEffect(() => {
    const h = () => { setPage(read()); window.scrollTo({ top: 0, behavior: 'smooth' }); };
    window.addEventListener('hashchange', h);
    return () => window.removeEventListener('hashchange', h);
  }, []);
  return page;
};

/** Shows a message if the server (Render free plan) takes more than 3 seconds to answer. */
function WakeUp() {
  const [slow, setSlow] = useState(false);
  useEffect(() => {
    const t = setTimeout(() => setSlow(true), 3000);
    api.get('/info').catch(() => {}).finally(() => { clearTimeout(t); setSlow(false); });
    return () => clearTimeout(t);
  }, []);
  return slow ? (
    <div className="wake">⏳ Server ঘুম থেকে উঠছে, ১ মিনিট পর্যন্ত লাগতে পারে। অনুগ্রহ করে অপেক্ষা করুন, refresh করবেন না।</div>
  ) : null;
}

export default function App() {
  const page = usePage();
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);
  const [unread, setUnread] = useState(0);
  const [panel, setPanel] = useState('');          // '' | 'notif' | 'inbox'
  const [dark, setDark] = useState(localStorage.getItem('theme') === 'dark');

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? 'dark' : 'light';
    localStorage.setItem('theme', dark ? 'dark' : 'light');
  }, [dark]);

  // who is logged in?
  useEffect(() => {
    if (!localStorage.getItem('token')) { setReady(true); return; }   // guest: show the site at once
    api.get('/me')
      .then(setUser)
      .catch((err) => { if (err.status === 401) setToken(''); })
      .finally(() => setReady(true));
  }, []);

  // safety net: never stay on "লোড হচ্ছে" for more than 8 seconds
  useEffect(() => {
    const t = setTimeout(() => setReady(true), 8000);
    return () => clearTimeout(t);
  }, []);

  // unread notification count
  useEffect(() => {
    if (!user) return setUnread(0);
    api.get('/notifications').then((l) => setUnread(l.filter((n) => !n.read).length)).catch(() => {});
  }, [user, page, panel]);

  // close the panel with the Esc key
  useEffect(() => {
    const onKey = (e) => { if (e.key === 'Escape') setPanel(''); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  // close it when the page changes or the user logs out
  useEffect(() => { setPanel(''); }, [page, user]);

  const go = (p) => { location.hash = '/' + p; };
  const login = (data) => {
    setToken(data.token); setUser(data.user);
    const u = data.user;
    go(u.role === 'ADMIN' ? 'admin' : u.accountType === 'DONOR' ? 'donor' : 'home');
  };
  const gone = () => { setToken(''); setUser(null); go('home'); };   // after account delete
  const logout = async () => { await api.post('/auth/logout').catch(() => {}); setToken(''); setUser(null); go('home'); };

  if (!ready) return (<><WakeUp /><div className="loading">লোড হচ্ছে...</div></>);

  // pages that need login
  const needLogin = ['donor', 'receiver', 'inbox', 'admin', 'account', 'stock', 'hospital-stock', 'info', 'aftercare', 'admin-users-donor', 'admin-users-hospital', 'admin-users-recipient'];
  let view;
  if (needLogin.includes(page) && !user)
    view = <Home go={go} user={null} notice="এই পাতা দেখতে আগে নিচ থেকে আপনার ধরন বেছে login করুন।" />;
  else if (page === 'login')                                   // admin only (footer link)
    view = user ? <Home go={go} user={user} /> : <Auth onLogin={login} role="ADMIN" />;
  else if (page.startsWith('login-'))                          // login-donor, login-receiver, login-hospital
    view = user ? <Home go={go} user={user} /> : <Auth onLogin={login} role={page.slice(6).toUpperCase()} />;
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
  else if (page.startsWith('admin-users-')) {
  const category = page.slice('admin-users-'.length);
  view = user.role === 'ADMIN' && ['donor', 'hospital', 'recipient'].includes(category)
    ? <AdminUsers category={category} />
    : <p className="msg error">শুধু admin এই পাতা দেখতে পারবেন</p>;
}
  else view = <Home go={go} user={user} />;

  const toggle = (name) => setPanel(panel === name ? '' : name);
  const showInbox = user && user.role !== 'ADMIN';

  return (
    <>
      <WakeUp />
      <header className="nav">
        <a className="brand" href="#/home" aria-label="Home">
          <img src="/logo.png" alt="রক্তদাতা" className="logo" />
        </a>
        <nav>
          {user && (
            <button className={'navbtn' + (panel === 'notif' ? ' on' : '')} onClick={() => toggle('notif')} aria-expanded={panel === 'notif'}>
              🔔 Notification{unread > 0 && <b className="badge">{bn(unread)}</b>}
            </button>
          )}
          {showInbox && (
            <button className={'navbtn' + (panel === 'inbox' ? ' on' : '')} onClick={() => toggle('inbox')} aria-expanded={panel === 'inbox'}>
              📥 Inbox
            </button>
          )}
          {user?.role === 'ADMIN' && <a href="#/admin">Admin</a>}
          <button className="icon" onClick={() => setDark(!dark)} aria-label="Day / Night">{dark ? '☀️' : '🌙'}</button>
          {user ? <a className="btn small" href="#/account">Account</a>
      : <a className="btn small ghost" href="#/login">🔐 Admin Login</a>}
        </nav>
      </header>

      {panel && user && (panel === 'notif' || showInbox) && (
        <>
          <div className="inbox-backdrop" onClick={() => setPanel('')} />
          <aside className="inbox-panel" role="dialog" aria-label={panel === 'notif' ? 'Notification' : 'Inbox'}>
            <div className="inbox-head">
              <b>{panel === 'notif' ? '🔔 Notification' : '📥 Inbox'}</b>
              <button className="icon" onClick={() => setPanel('')} aria-label="বন্ধ করুন">✕</button>
            </div>
            {panel === 'notif' ? <Notifications /> : <Inbox user={user} />}
          </aside>
        </>
      )}

      <main key={page} className="page">{view}</main>
      <footer className="foot">Blood Donor • Connecting Donors, Saving Lives</footer>
      <Chat />
    </>
  );
}

