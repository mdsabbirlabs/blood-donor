export default function Home({ go, user }) {
  const all = {
    donor: { icon: '🩸', title: 'রক্তদাতা', text: 'রক্ত দিতে চান? donor profile খুলুন।', to: 'donor' },
    receiver: { icon: '🏥', title: 'রক্তগ্রহীতা', text: 'রক্ত দরকার? কাছের donor খুঁজুন।', to: 'receiver' },
    info: { icon: '📖', title: 'রক্তদানের তথ্য', text: 'নিয়ম, সতর্কতা ও কে কাকে রক্ত দিতে পারে।', to: 'info' },
  };
  // Each account type sees only its own option. Guests see everything.
  const type = user?.accountType;
  const cards = type === 'DONOR' ? [all.donor, all.info]
              : type === 'RECEIVER' ? [all.receiver, all.info]
              : type === 'HOSPITAL' ? [{ ...all.receiver, icon: '🏥', title: 'রক্তের অনুরোধ (হাসপাতাল)', text: 'জরুরি অনুরোধ দিন, SOS পাঠান ও donor খুঁজুন।' }, all.info]
              : type === 'ADMIN' ? [all.info]
              : [all.donor, all.receiver, all.info];
  return (
    <section>
      <div className="hero">
        <h1>একফোঁটা রক্ত, একটি জীবন</h1>
        <p>রক্তদাতা ও রক্ত প্রয়োজন এমন মানুষকে এক জায়গায় আনার একটি সহজ উদ্যোগ।</p>
      </div>
      <div className="grid">
        {cards.map((c, i) => (
          <button key={c.to} className="card option" style={{ animationDelay: `${i * 0.1}s` }} onClick={() => go(c.to)}>
            <span className="emoji">{c.icon}</span>
            <h3>{c.title}</h3>
            <p>{c.text}</p>
          </button>
        ))}
      </div>
    </section>
  );
}
