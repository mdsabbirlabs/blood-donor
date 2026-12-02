import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { bn } from '../bn.js';

/** Notifications only (newest first, the server sorts them). Opening this marks them as read. */
export default function Notifications() {
  const [notes, setNotes] = useState(null);

  useEffect(() => {
    api.get('/notifications')
      .then((list) => { setNotes(list); return api.post('/notifications/read'); })
      .catch(() => setNotes((n) => n || []));
  }, []);

  if (!notes) return <div className="loading">লোড হচ্ছে...</div>;
  return (
    <section>
      <div className="card">
        {notes.length === 0 && <p className="muted">কোনো notification নেই</p>}
        {notes.map((n) => (
          <p key={n.id} className={'note' + (n.read ? '' : ' unread')}>
            {n.message}
            <small>🕒 {bn(n.createdAt.replace('T', ' ').slice(0, 16))}</small>
          </p>
        ))}
      </div>
    </section>
  );
}