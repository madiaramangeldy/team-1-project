import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { homeFor, useAuth } from '../auth.jsx';

/** US-01: тіркелу. Фермерге өңір мен шаруашылық атауы қосымша сұралады. */
export default function RegisterPage() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const { login } = useAuth();
  const [form, setForm] = useState({ name: '', email: '', password: '', phone: '', role: params.get('role') === 'FARMER' ? 'FARMER' : 'BUYER', regionId: '', farmName: '' });
  const [regions, setRegions] = useState([]);
  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  useEffect(() => {
    api.regions().then(setRegions).catch(() => {});
  }, []);

  const change = (field) => (e) => setForm({ ...form, [field]: e.target.value });
  const isFarmer = form.role === 'FARMER';

  async function submit(e) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    setFieldErrors({});
    const body = {
      name: form.name,
      email: form.email,
      password: form.password,
      phone: form.phone || null,
      role: form.role,
      regionId: isFarmer ? Number(form.regionId) : null,
      farmName: isFarmer ? form.farmName : null,
    };
    try {
      await api.register(body);
      // Тіркелгеннен кейін бірден жүйеге кіреміз — құпиясөзді қайта енгізу керек емес
      const user = await login(body.email, body.password);
      navigate(homeFor(user.role));
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors);
    } finally { setBusy(false); }
  }

  return (
    <section className="form-page auth-premium">
      <div className="auth-eyebrow">AGROMARKET · ҚОШ КЕЛДІҢІЗ</div>
      <h1>Тіркелу</h1>
      <form onSubmit={submit} className="form card">
        <label>
          Мен кіммін
          <select value={form.role} onChange={change('role')}>
            <option value="BUYER">Сатып алушы (кафе, дүкен, жеке тұлға)</option>
            <option value="FARMER">Фермер</option>
            <option value="COURIER">Курьер</option>
          </select>
        </label>
        <label>
          Аты
          <input value={form.name} onChange={change('name')} required />
          {fieldErrors.name && <small className="error">{fieldErrors.name}</small>}
        </label>
        <label>
          Email
          <input type="email" value={form.email} onChange={change('email')} required />
          {fieldErrors.email && <small className="error">{fieldErrors.email}</small>}
        </label>
        <label>
          Телефон
          <input value={form.phone} onChange={change('phone')} placeholder="+7 7__ ___ __ __" />
        </label>
        <label>
          Құпиясөз (кемінде 8 таңба)
          <input type={showPassword ? "text" : "password"} minLength={8} value={form.password} onChange={change('password')} required />
          {fieldErrors.password && <small className="error">{fieldErrors.password}</small>}
        </label>

        {isFarmer && (
          <>
            <label>
              Өңір
              <select value={form.regionId} onChange={change('regionId')} required>
                <option value="">Таңдаңыз</option>
                {regions.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}
              </select>
            </label>
            <label>
              Шаруашылық атауы
              <input value={form.farmName} onChange={change('farmName')} placeholder="Мысалы: Айдар фермасы" />
            </label>
            <p className="hint">Келесі қадам: кабинетте құжат жүктейсіз → модератор растайды → өнім қосасыз.</p>
          </>
        )}

        <label className="checkbox"><input type="checkbox" checked={showPassword} onChange={e => setShowPassword(e.target.checked)} /> Құпиясөзді көрсету</label>
        {error && <p role="alert" className="error">{error}</p>}
        <button type="submit" disabled={busy}>{busy ? "Күтіңіз…" : "Тіркелу"}</button>
      </form>
    </section>
  );
}
