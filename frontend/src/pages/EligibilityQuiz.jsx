import { bn } from '../bn.js';
const blocking = (q, v) => {
  if (!v) return false;
  if (q.type === 'NUMBER') return Number(v) < q.min;
  return v === q.blockIf;
};

/** List of reasons that stop the donor (empty = all fine). */
export const eligibilityProblems = (questions, answers) =>
  questions.filter((q) => blocking(q, answers[q.id])).map((q) => q.reason);

export default function EligibilityQuiz({ questions, answers, onChange }) {
  const set = (id, v) => onChange({ ...answers, [id]: v });
  if (questions.length === 0) return null;

  return (
    <div className="quiz">
      <h3>🩺 স্বাস্থ্য-সংক্রান্ত প্রশ্ন</h3>
      <small>
        সঠিক উত্তর দিন। আপনার উত্তর সেভ করা হয় না, শুধু যোগ্যতা যাচাই হয়। চূড়ান্ত সিদ্ধান্ত Admin-এর যাচাই ও চিকিৎসকের।
      </small>
      {questions.map((q, i) => (
        <div key={q.id} className="q">
          <p><b>{bn(i + 1)}.</b> {q.text}</p>
          {q.type === 'NUMBER' ? (
            <input type="number" min="30" max="250" placeholder="কেজি" value={answers[q.id] || ''}
              onChange={(e) => set(q.id, e.target.value)} />
          ) : (
            <div className="yn">
              {[['YES', 'হ্যাঁ'], ['NO', 'না']].map(([v, t]) => (
                <button type="button" key={v} className={'yn-btn' + (answers[q.id] === v ? ' on' : '')}
                  onClick={() => set(q.id, v)}>{t}</button>
              ))}
            </div>
          )}
          {blocking(q, answers[q.id]) && <p className="msg error">{q.reason}</p>}
        </div>
      ))}
    </div>
  );
}