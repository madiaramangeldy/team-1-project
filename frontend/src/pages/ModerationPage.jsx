import { useEffect, useState } from 'react';
import { api } from '../api.js';
import Message from '../components/Message.jsx';

/** US-02: модератор фермерлердің құжаттарын тексеріп, растайды немесе бас тартады */
export default function ModerationPage() {
  const [farmers, setFarmers] = useState([]);
  const [reasons, setReasons] = useState({});
  const [message, setMessage] = useState({});

  const load = () => api.pendingFarmers().then(setFarmers).catch((err) => setMessage({ error: err.message }));
  useEffect(() => { load(); }, []);

  async function act(action, success) {
    try {
      await action();
      setMessage({ success });
      load();
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  return (
    <section>
      <h1>Модерация</h1>
      <Message {...message} />
      {farmers.length === 0 && <p className="notice">Тексеруді күтіп тұрған фермер жоқ.</p>}

      {farmers.map((f) => (
        <article key={f.id} className="card">
          <div className="order-head">
            <h3>{f.farmName}</h3>
            <span className="muted">{f.name} · {f.email} · {f.region}</span>
          </div>
          {f.documentUrl
            ? <button className="link-button" onClick={() => act(() => api.openFarmerDocument(f.id), 'Құжат жаңа бетте ашылды')}>📄 Құжатты ашу</button>
            : <p className="muted">Құжат әлі жүктелмеген — растауға болмайды.</p>}
          <div className="row start">
            <button className="primary" disabled={!f.documentUrl}
                    onClick={() => act(() => api.approveFarmer(f.id), `${f.farmName} расталды`)}>Растау</button>
            <input placeholder="Бас тарту себебі" value={reasons[f.id] || ''}
                   onChange={(e) => setReasons({ ...reasons, [f.id]: e.target.value })} />
            <button className="danger-button" disabled={!reasons[f.id]}
                    onClick={() => act(() => api.rejectFarmer(f.id, reasons[f.id]), `${f.farmName}: бас тартылды`)}>Бас тарту</button>
          </div>
        </article>
      ))}
    </section>
  );
}
