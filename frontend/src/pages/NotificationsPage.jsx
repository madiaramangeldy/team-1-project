import { useEffect, useState } from 'react';
import { api } from '../api.js';
import EmptyState from '../components/EmptyState.jsx';
import Message from '../components/Message.jsx';
import { date } from '../format.js';

/** Хабарламаның мәтініне қарап белгі таңдаймыз */
function iconOf(text) {
  if (text.includes('пікір')) return '⭐';
  if (text.includes('төленді') || text.includes('төленген')) return '💳';
  if (text.includes('курьер') || text.includes('жеткізілді') || text.includes('жолда')) return '🛵';
  if (text.includes('Құжат') || text.includes('Верификация')) return '📄';
  return '🔔';
}

/** US-11: хабарламалар — Observer тыңдаушылары жасайды */
export default function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState('');

  const load = () => api.notifications().then(setItems).catch((err) => setError(err.message));
  useEffect(() => { load(); }, []);

  async function readAll() {
    await Promise.all(items.filter((n) => !n.read).map((n) => api.markRead(n.id).catch(() => {})));
    load();
  }

  return (
    <section>
      <div className="page-head">
        <h1>Хабарламалар</h1>
        {items.some((n) => !n.read) && <button className="link-button" onClick={readAll}>Барлығын оқылды деу</button>}
      </div>
      <Message error={error} />
      {items.length === 0 && <EmptyState icon="🔔" title="Хабарлама жоқ">Тапсырыс, төлем және жеткізу туралы хабарлар осында келеді.</EmptyState>}
      {items.map((n) => (
        <article key={n.id} className={`card notification ${n.read ? 'read' : ''}`}>
          <span style={{ fontSize: 24 }}>{iconOf(n.text)}</span>
          <div style={{ flex: 1 }}>
            <p>{n.text}</p>
            <span className="muted">{date(n.createdAt)}</span>
          </div>
          {!n.read && <button className="link-button" onClick={() => api.markRead(n.id).then(load)}>Оқылды</button>}
        </article>
      ))}
    </section>
  );
}
