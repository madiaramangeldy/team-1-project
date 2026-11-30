import { useEffect, useState } from 'react';
import { api } from '../api.js';
import Badge from '../components/Badge.jsx';
import DeliveryTimeline from '../components/DeliveryTimeline.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Message from '../components/Message.jsx';
import { DELIVERY_METHODS, kg, money } from '../format.js';

/**
 * US-14: курьер — тапсырысты алады, фермерден алып, сатып алушыға жеткізеді.
 * Мәртебе тек ретімен ауысады (backend-тегі State паттерні), сондықтан әр кезеңде тек бір батырма бар.
 * US-10: қолма-қол төлемде ақшаны алғанын растайды.
 */
const NEXT_ACTION = {
  ASSIGNED: ['Фермерден алдым', (id) => api.pickUpDelivery(id)],
  PICKED_UP: ['Жеткіздім', (id) => api.deliverDelivery(id)],
};

export default function CourierPage() {
  const [tab, setTab] = useState('mine');
  const [available, setAvailable] = useState([]);
  const [mine, setMine] = useState([]);
  const [message, setMessage] = useState({});

  const load = () => {
    api.availableDeliveries().then(setAvailable).catch((err) => setMessage({ error: err.message }));
    api.myDeliveries().then(setMine).catch((err) => setMessage({ error: err.message }));
  };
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

  const active = mine.filter((d) => d.deliveryStatus !== 'DELIVERED' || d.cashToCollect);
  const done = mine.filter((d) => d.deliveryStatus === 'DELIVERED' && !d.cashToCollect);

  return (
    <section>
      <h1>Жеткізулер</h1>
      <div className="tabs">
        <button className={tab === 'mine' ? 'active' : ''} onClick={() => setTab('mine')}>
          Менің жеткізулерім {active.length > 0 && <span className="count">{active.length}</span>}
        </button>
        <button className={tab === 'available' ? 'active' : ''} onClick={() => setTab('available')}>
          Жаңа тапсырыстар {available.length > 0 && <span className="count">{available.length}</span>}
        </button>
        <button className={tab === 'done' ? 'active' : ''} onClick={() => setTab('done')}>Аяқталған</button>
      </div>
      <Message {...message} />

      {tab === 'available' && (
        <>
          {available.length === 0 && <EmptyState icon="🛵" title="Жаңа тапсырыс жоқ">Төленген тапсырыстар осында пайда болады.</EmptyState>}
          {available.map((d) => (
            <DeliveryCard key={d.subOrderId} d={d}>
              <button className="primary" onClick={() => act(() => api.takeDelivery(d.subOrderId), `№${d.orderId} сізге тағайындалды`)}>
                Тапсырысты алу
              </button>
            </DeliveryCard>
          ))}
        </>
      )}

      {tab === 'mine' && (
        <>
          {active.length === 0 && <EmptyState icon="📋" title="Белсенді жеткізу жоқ">«Жаңа тапсырыстар» бөлімінен тапсырыс алыңыз.</EmptyState>}
          {active.map((d) => {
            const next = NEXT_ACTION[d.deliveryStatus];
            return (
              <DeliveryCard key={d.subOrderId} d={d} showTimeline>
                {next && (
                  <button className="primary" onClick={() => act(() => next[1](d.subOrderId), `№${d.orderId}: ${next[0].toLowerCase()}`)}>
                    {next[0]}
                  </button>
                )}
                {d.cashToCollect && d.deliveryStatus === 'DELIVERED' && (
                  <button className="accent" onClick={() => act(() => api.confirmCash(d.orderId), `№${d.orderId}: ${money(d.cashToCollect)} қабылданды`)}>
                    {money(d.cashToCollect)} алдым
                  </button>
                )}
              </DeliveryCard>
            );
          })}
        </>
      )}

      {tab === 'done' && (
        <>
          {done.length === 0 && <EmptyState icon="✅" title="Әзірге аяқталған жеткізу жоқ" />}
          {done.map((d) => <DeliveryCard key={d.subOrderId} d={d} />)}
        </>
      )}
    </section>
  );
}

function DeliveryCard({ d, showTimeline, children }) {
  return (
    <article className="card order">
      <div className="order-head">
        <h3>Тапсырыс №{d.orderId}</h3>
        {d.cashToCollect && <span className="cash">💵 Қолма-қол: {money(d.cashToCollect)}</span>}
        {d.deliveryStatus === 'DELIVERED' && <Badge tone="ok">Жеткізілді</Badge>}
        <strong className="order-total">{kg(d.weightKg)}</strong>
      </div>
      <p>📍 <b>Қайдан:</b> {d.farmName}, {d.farmRegion} → <b>Қайда:</b> {d.buyerName}, {d.deliveryRegion}
        {d.buyerPhone && ` · ☎ ${d.buyerPhone}`}</p>
      <p className="muted">{DELIVERY_METHODS[d.deliveryMethod]} · {d.items.map((i) => `${i.productName} ${kg(i.quantityKg)}`).join(', ')}</p>
      {showTimeline && <DeliveryTimeline status={d.deliveryStatus} />}
      {children && <div className="row start">{children}</div>}
    </article>
  );
}
