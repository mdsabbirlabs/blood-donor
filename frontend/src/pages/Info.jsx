import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { bn } from '../bn.js';

export default function Info() {
  const [info, setInfo] = useState(null);
  useEffect(() => { api.get('/info').then(setInfo); }, []);

  return (
    <section>
      <h1 className="page-title">📖 রক্তদানের তথ্য</h1>
      <div className="card">
        <h2>রক্তদানের নিয়ম ও সতর্কতা</h2>
        <ul>
          <li>রক্তদাতার বয়স {bn(info?.minAge ?? 18)} থেকে {bn(info?.maxAge ?? 60)} বছরের মধ্যে হতে হবে এবং শরীরের ওজন নির্ধারিত সীমার নিচে হওয়া যাবে না।</li>
          <li>রক্ত দেওয়ার দিন সুস্থ থাকতে হবে; জ্বর, সর্দি বা অন্য অসুস্থতা থাকলে রক্ত দেওয়া যাবে না।</li>
          <li>দুইবার রক্তদানের মধ্যে কমপক্ষে <b>{bn(info?.gapDays ?? 120)} দিন</b> বিরতি দিতে হবে।</li>
          <li>রক্তদানের পর বিশ্রাম নিন এবং প্রচুর পানি ও তরল খাবার খান।</li>
        </ul>
        <p className="muted">⚠️ চূড়ান্ত জমার আগে নিয়মগুলো শিক্ষক বা সরকারি/চিকিৎসা উৎস থেকে মিলিয়ে নিন এবং উৎসের নাম এখানে লিখুন।</p>
      </div>

      <div className="card">
        <h2>কে কাকে রক্ত দিতে পারে</h2>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Donor গ্রুপ</th><th>যাদের দিতে পারে</th></tr></thead>
            <tbody>
              {info && Object.entries(info.canDonateTo).map(([g, to]) => (
                <tr key={g}><td><b>{g}</b></td><td>{to.length === 8 ? 'সব গ্রুপ' : to.join(', ')}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}
