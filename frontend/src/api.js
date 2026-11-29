// On your PC the Vite proxy handles /api. On Vercel, VITE_API_BASE_URL points to the Render backend.
const BASE = (import.meta.env.VITE_API_BASE_URL || '') + '/api';
let token = localStorage.getItem('token') || '';

export const setToken = (t) => {
  token = t || '';
  t ? localStorage.setItem('token', t) : localStorage.removeItem('token');
};

async function call(path, { method = 'GET', body, form } = {}) {
  const headers = { 'X-Token': token };
  let payload;
  if (form) payload = form;
  else if (body) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body); }

  const res = await fetch(BASE + path, { method, headers, body: payload });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(data.error || 'কিছু একটা সমস্যা হয়েছে');
    err.status = res.status;
    throw err;
  }
  return data;
}

export const api = {
  get: (p) => call(p),
  post: (p, body = {}) => call(p, { method: 'POST', body }),
  upload: (p, form) => call(p, { method: 'POST', form }),
  del: (p, body) => call(p, { method: 'DELETE', body }),
};

// Admin: open an uploaded NID / medical file (needs the token header, so fetch -> blob)
export async function openFile(name) {
  const r = await fetch(`${BASE}/admin/files/${name}`, { headers: { 'X-Token': token } });
  if (r.ok) window.open(URL.createObjectURL(await r.blob()), '_blank');
}

// Donor / receiver: open the medical report of a contact request in a new tab
export async function openReport(contactId) {
  const w = window.open('', '_blank');   // open first, so the pop-up blocker allows it
  const r = await fetch(`${BASE}/contact/${contactId}/report`, { headers: { 'X-Token': token } });
  if (!r.ok) { w?.close(); alert('Report খোলা যায়নি'); return; }
  const blob = await r.blob();
  if (w) w.location.href = URL.createObjectURL(blob);
}

// Browser Geolocation API; resolves null if refused or unsupported
export const getLocation = () =>
  new Promise((resolve) => {
    if (!navigator.geolocation) return resolve(null);
    navigator.geolocation.getCurrentPosition(
      (p) => resolve({ lat: p.coords.latitude, lng: p.coords.longitude }),
      () => resolve(null),
      { timeout: 10000 }
    );
  });

export const GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
export const DIVISIONS = ['ঢাকা', 'চট্টগ্রাম', 'রাজশাহী', 'খুলনা', 'বরিশাল', 'সিলেট', 'রংপুর', 'ময়মনসিংহ'];