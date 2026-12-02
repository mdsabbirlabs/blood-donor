const DIGITS = '০১২৩৪৫৬৭৮৯';

/** Latin digits -> Bangla digits, e.g. 120 -> ১২০ (works for numbers and for text like "2026-12-01 13:37"). */
export const bn = (x) => String(x ?? '').replace(/\d/g, (d) => DIGITS[Number(d)]);

/** "2027-03-31" -> "৩১ মার্চ, ২০২৭" */
export const bnDate = (iso) =>
  iso ? new Date(iso + 'T00:00:00').toLocaleDateString('bn-BD', { day: 'numeric', month: 'long', year: 'numeric' }) : '—';