import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import Badge from '../components/Badge.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Message from '../components/Message.jsx';
import ProductVisual from '../components/ProductVisual.jsx';
import Stars from '../components/Stars.jsx';
import { CATEGORY_LOOK, kg, money, seasonalActive } from '../format.js';

const PAGE_SIZE = 12;
const EMPTY_FILTER = { q: '', category: '', region: '', organic: false, minPrice: '', maxPrice: '' };

/** US-04: басты бет — фермер өнімдерінің каталогы, іздеу, санаттар, сүзгілер және беттер. */
export default function CatalogPage() {
  const { user } = useAuth();
  const { refreshCart } = useCart();
  const [filter, setFilter] = useState(EMPTY_FILTER);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(1);
  const [result, setResult] = useState({ items: [], total: 0, totalPages: 0 });
  const [options, setOptions] = useState({ regions: [], categories: [] });
  const [message, setMessage] = useState({});
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    Promise.all([api.regions(), api.categories()])
      .then(([regions, categories]) => setOptions({ regions, categories }))
      .catch(() => {});
  }, [retry]);

  // Іздеу жолына жазғанда әр әріпке сұрау жібермейміз — 350 мс күтеміз
  useEffect(() => {
    if (search === filter.q) return undefined;
    const timer = setTimeout(() => update({ q: search }), 350);
    return () => clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    let active = true;
    setLoading(true); setFailed(false); setMessage({});
    api.products({ ...filter, page, size: PAGE_SIZE })
      .then(data => { if (active) setResult(data); })
      .catch(err => { if (active) { setFailed(true); setResult({ items: [], total: 0, totalPages: 0 }); setMessage({ error: err.message }); } })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [filter, page, retry]);

  function update(patch) {
    setPage(1);
    setFilter((current) => ({ ...current, ...patch }));
  }

  const change = (field) => (e) => update({ [field]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  async function addToCart(product, quantityKg) {
    try {
      await api.addToCart(product.id, quantityKg);
      refreshCart();
      setMessage({ success: `«${product.name}» — ${kg(quantityKg)} себетке қосылды 🧺` });
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  return (
    <section>
      {(!user || user.role === 'BUYER') && <Hero loggedIn={Boolean(user)} />}

      <div className="page-head" id="catalog">
        <h1>Фермер өнімдері</h1>
        <span className="muted">{loading ? "Жүктелуде…" : failed ? "Деректер қолжетімсіз" : `${result.total} өнім`}</span>
      </div>

      <div className="categories">
        <button className={`chip ${filter.category === '' ? 'active' : ''}`} onClick={() => update({ category: '' })}>
          Барлығы
        </button>
        {options.categories.map((c) => (
          <button key={c.id} className={`chip ${filter.category === c.name ? 'active' : ''}`}
                  onClick={() => update({ category: filter.category === c.name ? '' : c.name })}>
            {CATEGORY_LOOK[c.name]?.[0]} {c.name}
          </button>
        ))}
      </div>

      <div className="toolbar">
        <input className="search" placeholder="🔍 Өнім іздеу: қызанақ, бал..." value={search}
               onChange={(e) => setSearch(e.target.value)} />
        <select value={filter.region} onChange={change('region')}>
          <option value="">Барлық өңірлер</option>
          {options.regions.map((r) => <option key={r.id}>{r.name}</option>)}
        </select>
        <input type="number" min="0" placeholder="Баға, бастап" value={filter.minPrice} onChange={change('minPrice')} />
        <input type="number" min="0" placeholder="Баға, дейін" value={filter.maxPrice} onChange={change('maxPrice')} />
        <label className="checkbox">
          <input type="checkbox" checked={filter.organic} onChange={change('organic')} /> 🌿 Органик
        </label>
        <button className="link-button" onClick={() => { setSearch(''); setFilter(EMPTY_FILTER); setPage(1); }}>
          Тазалау
        </button>
      </div>

      <Message {...message} />

      <div className="grid">
        {result.items.map((p) => (
          <ProductCard key={p.id} product={p} canBuy={user?.role === 'BUYER'} onAdd={addToCart} />
        ))}
      </div>
      {loading && <p role="status" className="notice">Өнімдер жүктелуде…</p>}
      {failed && !loading && <div className="card empty"><h3>Каталог уақытша қолжетімсіз</h3><p>Сервер қосылған соң қайта көріңіз.</p><button className="primary" onClick={() => setRetry(n => n + 1)}>Қайта жүктеу</button></div>}
      {!loading && !failed && result.items.length === 0 && (
        <EmptyState icon="🧺" title="Ештеңе табылмады">Сүзгіні өзгертіп көріңіз немесе «Тазалау» басыңыз.</EmptyState>
      )}

      {result.totalPages > 1 && (
        <div className="pager">
          <button className="secondary" disabled={page <= 1} onClick={() => setPage(page - 1)}>← Алдыңғы</button>
          <span>{page} / {result.totalPages}</span>
          <button className="secondary" disabled={page >= result.totalPages} onClick={() => setPage(page + 1)}>Келесі →</button>
        </div>
      )}
    </section>
  );
}

function Hero({ loggedIn }) {
  return (
    <div className="hero">
      <div className="hero-copy">
        <span className="hero-kicker">AGROMARKET / ҚАЗАҚСТАН</span>
        <h1>Даладан —<br /> дастарқанға.</h1>
        <p>Қазақстан фермерлерінің жаңа өнімдері делдалсыз. Кафелер мен дүкендерге — көтерме бағамен.</p>
        <div className="hero-actions"><a className="hero-cta" href="#catalog">Өнімдерді көру →</a>{!loggedIn && <Link className="hero-secondary" to="/register">Тіркелу</Link>}</div>
      </div>
      <ol className="steps">
        <li><b>1</b> Каталогтан өнімді таңдап, себетке салыңыз</li>
        <li><b>2</b> 50 кг-нан бастап көтерме жеңілдік өзі қосылады</li>
        <li><b>3</b> Төлеңіз — фермер дайындап, курьер жеткізеді</li>
      </ol>
    </div>
  );
}

function ProductCard({ product: p, canBuy, onAdd }) {
  const [quantity, setQuantity] = useState(10);
  const discount = (p.wholesaleDiscountPercent > 0) || seasonalActive(p);

  return (
    <article className="card product">
      <Link to={`/products/${p.id}`} className="product-link">
        <ProductVisual product={p}>
          {discount && <span className="badge badge-accent ribbon">Жеңілдік</span>}
        </ProductVisual>
      </Link>
      <div className="product-body">
        <Link to={`/products/${p.id}`} className="product-link"><h3>{p.name}</h3></Link>
        <div className="farm-line">
          <span>{p.farmName} · {p.region}</span>
        </div>
        <Stars value={p.farmerRating} />
        <div className="tags">
          {p.organic && <Badge tone="ok">🌿 Органик</Badge>}
          {p.wholesaleDiscountPercent > 0 && <Badge tone="warn">−{p.wholesaleDiscountPercent}% 50 кг-нан</Badge>}
          {seasonalActive(p) && <Badge tone="warn">Маусымдық −{p.seasonalDiscountPercent}%</Badge>}
        </div>
        <p className="price">{money(p.pricePerKg)} <small>/ кг · қоймада {kg(p.stockKg)}</small></p>

        {canBuy && (
          <div className="buy">
            <input type="number" min="1" max={p.stockKg} value={quantity}
                   onChange={(e) => setQuantity(Number(e.target.value))} />
            <span>кг</span>
            <button onClick={() => onAdd(p, quantity)} disabled={!(quantity > 0 && quantity <= p.stockKg)}>Себетке</button>
          </div>
        )}
      </div>
    </article>
  );
}
