import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Badge from '../components/Badge.jsx';
import Message from '../components/Message.jsx';
import { ROLES, VERIFICATION } from '../format.js';

/** Профиль: аты, телефон, (фермерге) шаруашылық атауы. Email мен рөл өзгермейді. */
export default function ProfilePage() {
  const { user, refresh } = useAuth();
  const [form, setForm] = useState({ name: user.name, phone: user.phone || '', farmName: user.farmName || '' });
  const [message, setMessage] = useState({});
  const isFarmer = user.role === 'FARMER';

  async function save(e) {
    e.preventDefault();
    try {
      await api.updateMe(form);
      await refresh();
      setMessage({ success: 'Профиль сақталды' });
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  const change = (field) => (e) => setForm({ ...form, [field]: e.target.value });
  const status = VERIFICATION[user.verificationStatus];

  return (
    <section className="form-page">
      <h1>Профиль</h1>
      <div className="card">
        <p className="muted">{user.email}</p>
        <p><Badge>{ROLES[user.role]}</Badge> {status && <Badge tone={status.tone}>{status.text}</Badge>}</p>
        {isFarmer && user.verificationStatus !== 'APPROVED' && (
          <p className="hint">Верификациядан өту үшін <Link to="/farmer">фермер кабинетіне</Link> құжат жүктеңіз.</p>
        )}
        <Message {...message} />
        <form className="form" onSubmit={save}>
          <label>Аты<input value={form.name} onChange={change('name')} required /></label>
          <label>Телефон (курьер хабарласады)<input value={form.phone} onChange={change('phone')} placeholder="+7 7__ ___ __ __" /></label>
          {isFarmer && <label>Шаруашылық атауы<input value={form.farmName} onChange={change('farmName')} /></label>}
          <button type="submit">Сақтау</button>
        </form>
      </div>
    </section>
  );
}
