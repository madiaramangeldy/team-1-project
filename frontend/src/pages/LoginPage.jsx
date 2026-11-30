import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { homeFor, useAuth } from '../auth.jsx';

const DEMO = [
  ['cafe@mail.kz', 'Сатып алушы'],
  ['aidar@farm.kz', 'Фермер'],
  ['admin@agromarket.kz', 'Модератор'],
  ['courier@agromarket.kz', 'Курьер'],
];

/** US-01: жүйеге кіру. Сәтті кірсе, backend JWT токен қайтарады, ал біз рөлге сай бетке өтеміз. */
export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      const user = await login(email, password);
      navigate(homeFor(user.role));
    } catch (err) {
      setError(err.message);
    } finally { setBusy(false); }
  }

  return (
    <section className="form-page auth-premium">
      <div className="auth-eyebrow">AGROMARKET · ҚОШ КЕЛДІҢІЗ</div>
      <h1>Кіру</h1>
      <form onSubmit={submit} className="form card">
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </label>
        <label>
          Құпиясөз
          <input type={showPassword ? "text" : "password"} value={password} onChange={(e) => setPassword(e.target.value)} required />
        </label>
        <label className="checkbox"><input type="checkbox" checked={showPassword} onChange={e => setShowPassword(e.target.checked)} /> Құпиясөзді көрсету</label>
        {error && <p role="alert" className="error">{error}</p>}
        <button type="submit" disabled={busy}>{busy ? "Күтіңіз…" : "Кіру"}</button>
        <p className="muted">Аккаунт жоқ па? <Link to="/register">Тіркелу</Link></p>
      </form>

      <div className="demo">
        <p className="muted">Демо аккаунттар (құпиясөз: secret123):</p>
        {DEMO.map(([demoEmail, role]) => (
          <button key={demoEmail} type="button" className="chip"
                  onClick={() => { setEmail(demoEmail); setPassword('secret123'); }}>
            {role}
          </button>
        ))}
      </div>
    </section>
  );
}
