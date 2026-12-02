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
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 }
    );
  });

export const GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
export const DIVISIONS = ['ঢাকা', 'চট্টগ্রাম', 'রাজশাহী', 'খুলনা', 'বরিশাল', 'সিলেট', 'রংপুর', 'ময়মনসিংহ'];

// ---- Coordinates -> area name. Tried from the browser (the user's own connection), with backups. ----
const timedFetch = async (url, ms = 6000) => {
  const ctrl = new AbortController();
  const t = setTimeout(() => ctrl.abort(), ms);
  try { return await fetch(url, { signal: ctrl.signal }); } finally { clearTimeout(t); }
};
const first = (obj, keys) => keys.map((k) => obj[k]).find(Boolean);
const unique = (list) => list.filter(Boolean).filter((v, i, a) => a.indexOf(v) === i);

export async function reverseGeocode(lat, lng) {
  const providers = [
    // 1) OpenStreetMap
    async () => {
      const r = await timedFetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=16&accept-language=bn&lat=${lat}&lon=${lng}`);
      if (!r.ok) return '';
      const a = (await r.json()).address || {};
      return unique([
        first(a, ['neighbourhood', 'suburb', 'quarter', 'city_district', 'hamlet', 'village', 'town']),
        first(a, ['county', 'city', 'state_district', 'state']),
      ]).join(', ');
    },
    // 2) BigDataCloud (free, made for use from the browser)
    async () => {
      const r = await timedFetch(`https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lng}&localityLanguage=bn`);
      if (!r.ok) return '';
      const d = await r.json();
      return unique([d.locality, d.city || d.principalSubdivision]).join(', ');
    },
    // 3) our own backend
    async () => (await api.get(`/geo/reverse?lat=${lat}&lng=${lng}`)).area || '',
  ];
  for (const ask of providers) {
    try { const name = await ask(); if (name) return name; } catch { /* try the next one */ }
  }
  return '';
}