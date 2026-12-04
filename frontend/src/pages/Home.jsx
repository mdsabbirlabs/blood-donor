export default function Home({ go, user, notice }) {
  const all = {
    donor: { icon: '🩸', title: 'রক্তদাতা', text: 'রক্ত দিতে চান? donor profile খুলুন।', to: 'donor' },
    receiver: { icon: '🏥', title: 'রক্তগ্রহীতা', text: 'রক্ত দরকার? কাছের donor খুঁজুন।', to: 'receiver' },
    info: { icon: '📖', title: 'রক্তদানের তথ্য', text: 'নিয়ম, সতর্কতা ও কে কাকে রক্ত দিতে পারে।', to: 'info' },
    afterCare: { icon: '🩹', title: 'রক্ত নেওয়ার পর', text: 'রক্ত নেওয়ার পর কী করা উচিত জেনে নিন।', to: 'aftercare' },
    stock: { icon: '🏥', title: 'রক্তের মজুদ', text: 'কোন হাসপাতালে কোন গ্রুপের রক্ত আছে দেখুন।', to: 'stock' },
    myStock: { icon: '📦', title: 'আমার মজুদ (Dashboard)', text: 'হাসপাতালের রক্তের মজুদ আপডেট করুন।', to: 'hospital-stock' },
  };

  // someone who is not logged in sees only these 3 options
  const guestCards = [
    { icon: '🩸', title: 'রক্তদাতা', text: 'রক্ত দিতে চান? Login করুন বা নতুন অ্যাকাউন্ট খুলুন।', to: 'login-donor' },
    { icon: '🧑', title: 'রক্তগ্রহীতা', text: 'রক্ত দরকার? Login করে কাছের donor খুঁজুন।', to: 'login-receiver' },
    { icon: '🏥', title: 'হাসপাতাল / ব্লাড ব্যাংক', text: 'জরুরি অনুরোধ ও রক্তের মজুদ ব্যবস্থাপনা।', to: 'login-hospital' },
  ];

  // each account type sees only its own options
  const type = user?.accountType;
    const heroContent = {
    DONOR: {
      title: 'আপনার রক্ত, কারও নতুন জীবন',
      text: 'আপনার স্বেচ্ছায় রক্তদান হতে পারে একজন মানুষের বেঁচে থাকার নতুন আশা।',
      quote: 'রক্ত দিন, মানবতার বন্ধন আরও শক্তিশালী করুন।',
    },
    RECEIVER: {
      title: 'আপনার প্রয়োজনে, আমরা পাশে আছি',
      text: 'প্রয়োজনীয় রক্ত খুঁজে পেতে সঠিক মানুষের সঙ্গে দ্রুত যোগাযোগ করুন।',
      quote: 'আশা হারাবেন না, সাহায্য হয়তো খুব কাছেই।',
    },
    HOSPITAL: {
      title: 'আপনার সেবায় বাঁচুক আরও প্রাণ',
      text: 'রক্তের মজুদ পরিচালনা করুন এবং জরুরি প্রয়োজনে দ্রুত সংযোগ তৈরি করুন।',
      quote: 'প্রস্তুত থাকুন, কারণ প্রতিটি মুহূর্ত গুরুত্বপূর্ণ।',
    },
    ADMIN: {
      title: 'আপনার দায়িত্বে এগিয়ে যাক মানবতার উদ্যোগ',
      text: 'একটি সুন্দর ব্যবস্থাপনা, অনেক জীবনের আশার কারণ হতে পারে।',
      quote: 'মানবতার সেবায় প্রতিটি দায়িত্বই গুরুত্বপূর্ণ।',
    },
  };

  const hero = heroContent[type] || {
    title: 'একফোঁটা রক্ত, একটি জীবন',
    text: 'রক্তদাতা ও রক্ত প্রয়োজন এমন মানুষকে এক জায়গায় আনার একটি সহজ উদ্যোগ।',
    quote: 'আপনার একটুখানি উদ্যোগ, কারও জীবনের সবচেয়ে বড় উপহার হতে পারে।',
  };
  const cards = type === 'DONOR' ? [all.donor, all.stock, all.info]
              : type === 'RECEIVER' ? [all.receiver, all.stock, all.afterCare]
              : type === 'HOSPITAL' ? [{ ...all.receiver, icon: '🏥', title: 'রক্তের অনুরোধ (হাসপাতাল)', text: 'জরুরি অনুরোধ দিন, SOS পাঠান ও donor খুঁজুন।' }, all.myStock, all.stock, all.info]
              : type === 'ADMIN' ? [all.stock, all.info]
              : guestCards;

  return (
    <section>
      {notice && <p className="msg ok">{notice}</p>}
      <div className="hero">
  <h1>{hero.title}</h1>
  <p>{hero.text}</p>
  <p className="hero-quote">❝ {hero.quote} ❞</p>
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