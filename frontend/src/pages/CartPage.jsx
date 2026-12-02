import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useCart } from '../cart.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ProductVisual from '../components/ProductVisual.jsx';
import Message from '../components/Message.jsx';
import { DELIVERY_METHODS, PAYMENT_METHODS, kg, money } from '../format.js';

const START = { deliveryRegion: 'Алматы', deliveryMethod: 'CITY_COURIER', distanceKm: 0, paymentMethod: 'CARD', promoCode: '' };

/**
 * US-05 – US-09: себет және тапсырыс рәсімдеу.
 * Әр өзгерісте backend-тен алдын ала есеп (preview) сұраймыз — сондықтан сатып алушы
 * жеңілдіктерді (Decorator), жеткізу құнын (Strategy) және тексеру қателерін (Chain) бірден көреді.
 */
export default function CartPage() {
  const navigate = useNavigate();
  const { refreshCart } = useCart();
  const [cart, setCart] = useState(null);
  const [regions, setRegions] = useState([]);
  const [checkout, setCheckout] = useState(START);
  const [preview, setPreview] = useState(null);
  const [previewError, setPreviewError] = useState('');
  const [message, setMessage] = useState({});
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api.cart().then(setCart).catch((err) => setMessage({ error: err.message }));
    api.regions().then(setRegions).catch(() => {});
  }, []);

  // Себет немесе рәсімдеу параметрлері өзгерсе — 400 мс күтіп, қайта есептейміз
  useEffect(() => {
    if (!cart || cart.lines.length === 0) return undefined;
    const timer = setTimeout(() => {
      api.previewOrder(normalize(checkout))
        .then((result) => { setPreview(result); setPreviewError(''); })
        .catch((err) => { setPreview(null); setPreviewError(err.message); });
    }, 400);
    return () => clearTimeout(timer);
  }, [cart, checkout]);

  async function update(action) {
    try {
      setCart(await action());
      refreshCart();
      setMessage({});
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  async function placeOrder() {
    setBusy(true);
    try {
      const order = await api.placeOrder(normalize(checkout));
      refreshCart();
      navigate('/orders', { state: { created: order.id } });
    } catch (err) {
      setMessage({ error: err.message });
    } finally {
      setBusy(false);
    }
  }

  const change = (field) => (e) => setCheckout({ ...checkout, [field]: e.target.value });

  if (!cart) return <Message {...message} />;
  if (cart.lines.length === 0) {
    return (
      <section>
        <h1>Себет</h1>
        <EmptyState icon="🧺" title="Себет әзірге бос">
          <Link to="/products">Каталогтан</Link> өнім таңдап, «Себетке» батырмасын басыңыз.
        </EmptyState>
      </section>
    );
  }

  return (
    <section>
      <h1>Себет</h1>
      <Message {...message} />

      <div className="two-columns">
        <div>
          {cart.lines.map((line) => (
            <article key={line.productId} className="card cart-line">
              <ProductVisual product={{ name: line.productName, category: line.category, photoUrl: line.photoUrl }} />
              <div className="cart-info">
                <Link to={`/products/${line.productId}`} className="product-link"><h3>{line.productName}</h3></Link>
                <p className="muted">{line.farmName} · {money(line.pricePerKg)} / кг</p>
                <Discounts base={line.basePrice} discounts={line.discounts} />
              </div>
              <div className="cart-actions">
                <input type="number" min="1" defaultValue={line.quantityKg}
                       onBlur={(e) => update(() => api.setCartQuantity(line.productId, Number(e.target.value)))} />
                <span>кг</span>
                <strong>{money(line.total)}</strong>
                <button className="link-button danger" onClick={() => update(() => api.removeFromCart(line.productId))}>
                  Өшіру
                </button>
              </div>
            </article>
          ))}
          <p className="muted">Жалпы салмақ: {kg(cart.totalWeightKg)} · Себет сомасы: {money(cart.total)}</p>
        </div>

        <aside className="card checkout">
          <h2>Рәсімдеу</h2>
          <div className="form">
            <label>
              Жеткізу тәсілі
              <select value={checkout.deliveryMethod} onChange={change('deliveryMethod')}>
                {Object.entries(DELIVERY_METHODS).map(([value, text]) => <option key={value} value={value}>{text}</option>)}
              </select>
            </label>
            <label>
              Жеткізу өңірі
              <select value={checkout.deliveryRegion} onChange={change('deliveryRegion')}>
                {regions.map((r) => <option key={r.id}>{r.name}</option>)}
              </select>
            </label>
            {checkout.deliveryMethod === 'INTERCITY' && (
              <label>
                Қашықтық, км
                <input type="number" min="0" value={checkout.distanceKm} onChange={change('distanceKm')} />
              </label>
            )}
            <label>
              Төлем
              <select value={checkout.paymentMethod} onChange={change('paymentMethod')}>
                {Object.entries(PAYMENT_METHODS).map(([value, text]) => <option key={value} value={value}>{text}</option>)}
              </select>
            </label>
            <label>
              Промокод
              <input value={checkout.promoCode} onChange={change('promoCode')} placeholder="AGRO10" />
            </label>
          </div>

          {previewError && <p className="alert alert-bad">⚠️ {previewError}</p>}
          <p className="hint">Минималды тапсырыс — 5 кг. Жеткізу: Алматы, Алматы облысы, Астана.</p>
          {preview && (
            <dl className="summary">
              <dt>Өнімдер</dt><dd>{money(preview.itemsTotal)}</dd>
              <dt>{preview.deliveryTitle}</dt><dd>{money(preview.deliveryCost)}</dd>
              <dt className="total">Барлығы</dt><dd className="total">{money(preview.total)}</dd>
            </dl>
          )}
          <button className="primary" disabled={!preview || busy} onClick={placeOrder}>
            Тапсырысты рәсімдеу
          </button>
        </aside>
      </div>
    </section>
  );
}

/** Decorator нәтижесі: базалық баға және әр жеңілдік бөлек жолмен */
export function Discounts({ base, discounts }) {
  if (!discounts || discounts.length === 0) return null;
  return (
    <ul className="discounts">
      <li><span>Базалық баға</span><s>{money(base)}</s></li>
      {discounts.map((d) => <li key={d.label}><span>{d.label}</span><span>−{money(d.amount)}</span></li>)}
    </ul>
  );
}

function normalize(checkout) {
  return {
    ...checkout,
    distanceKm: Number(checkout.distanceKm) || 0,
    promoCode: checkout.promoCode.trim() || null,
  };
}
