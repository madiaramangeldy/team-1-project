import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import Badge from '../components/Badge.jsx';
import Message from '../components/Message.jsx';
import ProductVisual from '../components/ProductVisual.jsx';
import Stars from '../components/Stars.jsx';
import { date, kg, money, seasonalActive } from '../format.js';

/** Өнім беті: сипаттама, жеңілдік ережелері, фермер және оның пікірлері (US-03, US-13) */
export default function ProductPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { refreshCart } = useCart();
  const [product, setProduct] = useState(null);
  const [farmer, setFarmer] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [others, setOthers] = useState([]);
  const [quantity, setQuantity] = useState(10);
  const [message, setMessage] = useState({});

  useEffect(() => {
    api.product(id)
      .then((p) => {
        setProduct(p);
        api.farmer(p.farmerId).then(setFarmer).catch(() => {});
        api.farmerReviews(p.farmerId).then(setReviews).catch(() => {});
        api.products({ farmerId: p.farmerId, size: 4 })
          .then((page) => setOthers(page.items.filter((o) => o.id !== p.id)))
          .catch(() => {});
      })
      .catch((err) => setMessage({ error: err.message }));
  }, [id]);

  async function add() {
    try {
      await api.addToCart(product.id, quantity);
      refreshCart();
      setMessage({ success: `${kg(quantity)} себетке қосылды 🧺` });
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  if (!product) return <Message {...message} />;
  const p = product;

  return (
    <section>
      <Link to="/products" className="back">← Каталогқа</Link>
      <Message {...message} />

      <div className="product-page">
        <ProductVisual product={p} large />

        <div>
          <div className="tags">
            <Badge>{p.category}</Badge>
            {p.organic && <Badge tone="ok">🌿 Органик</Badge>}
          </div>
          <h1>{p.name}</h1>
          <p className="price">{money(p.pricePerKg)} <small>/ кг</small></p>
          <p className="muted">Қоймада: {kg(p.stockKg)} · Өңір: {p.region}</p>

          {(p.wholesaleDiscountPercent > 0 || seasonalActive(p)) && (
            <ul className="rules">
              {p.wholesaleDiscountPercent > 0 && <li>📦 50 кг-нан бастап алсаңыз — {p.wholesaleDiscountPercent}% көтерме жеңілдік</li>}
              {seasonalActive(p) && <li>🍂 Маусымдық жеңілдік {p.seasonalDiscountPercent}% — {p.seasonalTo} дейін</li>}
            </ul>
          )}

          {user?.role === 'BUYER' && (
            <div className="buy">
              <input type="number" min="1" max={p.stockKg} value={quantity}
                     onChange={(e) => setQuantity(Number(e.target.value))} />
              <span>кг</span>
              <button onClick={add} disabled={!(quantity > 0 && quantity <= p.stockKg)}>Себетке қосу</button>
            </div>
          )}
          {!user && <p className="notice">Тапсырыс беру үшін <Link to="/login">кіріңіз</Link>.</p>}

          <div className="farmer-card">
            <div className="avatar">{p.farmName.charAt(0)}</div>
            <div>
              <strong>{p.farmName}</strong>
              <div className="muted">{farmer?.region || p.region}</div>
              <Stars value={farmer?.rating ?? p.farmerRating} count={farmer?.reviewsCount} />
            </div>
          </div>
        </div>
      </div>

      <div className="two-columns" style={{ marginTop: 28 }}>
        <div className="card">
          <h2>Фермер туралы пікірлер</h2>
          {reviews.length === 0 && <p className="muted">Әзірге пікір жоқ. Тапсырыс жеткізілгеннен кейін пікір қалдыруға болады.</p>}
          {reviews.map((r) => (
            <div key={r.id} className="review">
              <Stars value={r.rating} /> <strong>{r.buyerName}</strong> <span className="muted">· {date(r.createdAt)}</span>
              {r.comment && <p>{r.comment}</p>}
            </div>
          ))}
        </div>
        <div className="card">
          <h2>Осы фермерден</h2>
          {others.length === 0 && <p className="muted">Басқа өнім жоқ.</p>}
          {others.map((o) => (
            <Link key={o.id} to={`/products/${o.id}`} className="row product-link">
              <span>{o.name}</span><strong>{money(o.pricePerKg)}</strong>
            </Link>
          ))}
        </div>
      </div>
    </section>
  );
}
