import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { api } from '../api.js';
import Badge from '../components/Badge.jsx';
import DeliveryTimeline from '../components/DeliveryTimeline.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Message from '../components/Message.jsx';
import Stars from '../components/Stars.jsx';
import { DELIVERY_METHODS, ORDER_STATUS, PAYMENT_METHODS, date, kg, money } from '../format.js';

/** US-09, US-10, US-13, US-14: тапсырыстар, төлем, жеткізу кезеңдері және пікір */
export default function OrdersPage() {
  const location = useLocation();
  const created = location.state?.created;
  const [orders, setOrders] = useState(null);
  const [message, setMessage] = useState(created
    ? { success: `Тапсырыс №${created} жасалды. Келесі қадам — «Төлеу» батырмасы.` } : {});

  const load = () => api.myOrders().then(setOrders).catch((err) => setMessage({ error: err.message }));
  useEffect(() => { load(); }, []);

  async function pay(order) {
    try {
      const paid = await api.payOrder(order.id);
      setMessage(paid.status === 'PAID'
        ? { success: `№${order.id} төленді ✓ Фермер өнімді дайындайды, курьер жеткізеді.` }
        : paid.status === 'AWAITING_CASH'
          ? { success: `№${order.id}: ақшаны курьерге қолма-қол бересіз.` }
          : { error: `№${order.id}: төлем өтпеді, қайталап көріңіз.` });
      load();
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  if (!orders) return <Message {...message} />;

  return (
    <section>
      <h1>Тапсырыстарым</h1>
      <Message {...message} />
      {orders.length === 0 && (
        <EmptyState icon="📦" title="Әзірге тапсырыс жоқ"><Link to="/products">Каталогтан</Link> өнім таңдаңыз.</EmptyState>
      )}

      {orders.map((o) => {
        const status = ORDER_STATUS[o.status];
        const canPay = o.status === 'CREATED' || o.status === 'PAYMENT_FAILED';
        const pickup = o.deliveryMethod === 'PICKUP';
        return (
          <article key={o.id} className="card order">
            <div className="order-head">
              <h3>Тапсырыс №{o.id}</h3>
              <Badge tone={status.tone}>{status.text}</Badge>
              <span className="muted">{date(o.createdAt)}</span>
              <strong className="order-total">{money(o.total)}</strong>
            </div>
            <p className="muted">
              {DELIVERY_METHODS[o.deliveryMethod]} · {o.deliveryRegion} · {PAYMENT_METHODS[o.paymentMethod]}
              {o.promoCode && ` · промокод ${o.promoCode}`}
            </p>

            {o.subOrders.map((s) => (
              <div key={s.id} className="sub-order">
                <div className="row" style={{ marginTop: 0 }}>
                  <strong>🧑‍🌾 {s.farmName}</strong>
                  {s.courierName && <span className="muted">Курьер: {s.courierName}</span>}
                </div>
                {s.items.map((i) => (
                  <div key={i.productId} className="row">
                    <span>{i.productName} — {kg(i.quantityKg)}</span>
                    <span>{i.total < i.basePrice && <s className="muted">{money(i.basePrice)}</s>} {money(i.total)}</span>
                  </div>
                ))}
                {(o.status === 'PAID' || o.status === 'AWAITING_CASH') && (
                  <DeliveryTimeline status={s.deliveryStatus} pickup={pickup} />
                )}
                {s.deliveryStatus === 'DELIVERED' && (
                  s.myRating
                    ? <p className="muted">Сіздің бағаңыз: <Stars value={s.myRating} /></p>
                    : <ReviewForm subOrder={s} onDone={(text) => { setMessage({ success: text }); load(); }} />
                )}
              </div>
            ))}

            <div className="row muted">
              <span>Өнімдер {money(o.itemsTotal)} + жеткізу {money(o.deliveryCost)}</span>
              {canPay && <button className="primary" onClick={() => pay(o)}>Төлеу {money(o.total)}</button>}
            </div>
          </article>
        );
      })}
    </section>
  );
}

/** US-13: жеткізілген тапсырысқа баға мен пікір */
function ReviewForm({ subOrder, onDone }) {
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');

  async function submit() {
    try {
      await api.review(subOrder.id, rating, comment);
      onDone(`Рахмет! «${subOrder.farmName}» туралы пікіріңіз сақталды.`);
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="review-form">
      <strong>«{subOrder.farmName}» туралы пікір қалдырыңыз</strong>
      <div className="star-input">
        {[1, 2, 3, 4, 5].map((n) => (
          <button key={n} className={n <= rating ? 'on' : ''} onClick={() => setRating(n)} title={`${n}`}>★</button>
        ))}
      </div>
      <textarea placeholder="Өнім сапасы, жеткізу туралы бірер сөз (міндетті емес)" value={comment}
                onChange={(e) => setComment(e.target.value)} />
      {error && <p className="error">{error}</p>}
      <button className="accent" onClick={submit}>Пікір жіберу</button>
    </div>
  );
}
