import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Badge from '../components/Badge.jsx';
import DeliveryTimeline from '../components/DeliveryTimeline.jsx';
import EmptyState from '../components/EmptyState.jsx';
import WeatherCard from '../components/WeatherCard.jsx';
import Message from '../components/Message.jsx';
import { DELIVERY_METHODS, ORDER_STATUS, VERIFICATION, date, kg, lookOf, money } from '../format.js';

const TABS = [['products', 'Өнімдерім'], ['orders', 'Тапсырыстар'], ['stats', 'Статистика'], ['profile', 'Верификация']];

/** Фермер кабинеті: US-01 (құжат), US-03 (өнімдер), US-11 (тапсырыстар), US-12 (статистика) */
export default function FarmerPage() {
  const { user } = useAuth();
  const verified = user.verificationStatus === 'APPROVED';
  const [tab, setTab] = useState(verified ? 'products' : 'profile');
  const status = VERIFICATION[user.verificationStatus] || VERIFICATION.PENDING;

  return (
    <section className="farmer-studio">
      <div className="dashboard-eyebrow">AGROMARKET / БАСҚАРУ ПАНЕЛІ</div>
      <div className="page-head">
        <h1>Фермер кабинеті</h1>
        <Badge tone={status.tone}>{status.text}</Badge>
      </div>
      {user.region && <WeatherCard region={user.region} />}
      <div className="tabs">
        {TABS.map(([key, label]) => (
          <button key={key} className={tab === key ? 'active' : ''} onClick={() => setTab(key)}>{label}</button>
        ))}
      </div>
      {tab === 'products' && <ProductsTab verified={verified} />}
      {tab === 'orders' && <OrdersTab />}
      {tab === 'stats' && <StatsTab />}
      {tab === 'profile' && <ProfileTab />}
    </section>
  );
}

// ---------- Верификация (US-01, US-02) ----------

function ProfileTab() {
  const { user, refresh } = useAuth();
  const [file, setFile] = useState(null);
  const [message, setMessage] = useState({});
  const status = VERIFICATION[user.verificationStatus] || VERIFICATION.PENDING;

  async function upload(e) {
    e.preventDefault();
    try {
      await api.uploadDocument(file);
      await refresh();
      setMessage({ success: 'Құжат жүктелді. Модератор тексергенше күтіңіз — нәтиже хабарламада келеді.' });
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  const s = user.verificationStatus;
  const hasDocument = s === 'APPROVED' || user.documentUploaded;
  return (
    <div className="card narrow">
      <h2>Верификация</h2>
      <div className="progress">
        <span className="done">1. Тіркелдіңіз ✓</span>
        <span className={hasDocument ? 'done' : 'now'}>2. Құжат жүктеу{hasDocument ? ' ✓' : ''}</span>
        <span className={s === 'APPROVED' ? 'done' : hasDocument ? 'now' : ''}>3. Модератор растайды{s === 'APPROVED' ? ' ✓' : ''}</span>
      </div>
      <p>Мәртебе: <Badge tone={status.tone}>{status.text}</Badge></p>
      {s === 'REJECTED' && user.rejectReason && <p className="alert alert-bad">Бас тарту себебі: {user.rejectReason}. Түзетілген құжатты қайта жүктеңіз.</p>}
      {user.verificationStatus === 'APPROVED'
        ? <p className="muted">Сіз расталған фермерсіз — өнімдеріңіз каталогта көрінеді.</p>
        : <p className="muted">Өнім қосу үшін фермер екеніңізді растайтын құжат жүктеңіз (PDF немесе JPG, 5 МБ-қа дейін).</p>}
      <form onSubmit={upload} className="form">
        <input type="file" accept=".pdf,.jpg,.jpeg" onChange={(e) => setFile(e.target.files[0])} required />
        <button type="submit" disabled={!file}>Құжатты жүктеу</button>
      </form>
      <Message {...message} />
    </div>
  );
}

// ---------- Өнімдер (US-03) ----------

const EMPTY = {
  name: '', categoryId: '', regionId: '', pricePerKg: '', stockKg: '', organic: false,
  wholesaleDiscountPercent: '', seasonalDiscountPercent: '', seasonalFrom: '', seasonalTo: '',
};

function ProductsTab({ verified }) {
  const [products, setProducts] = useState([]);
  const [options, setOptions] = useState({ regions: [], categories: [] });
  const [editing, setEditing] = useState(null); // null — форма жабық, {} — жаңа өнім, {id...} — өзгерту
  const [message, setMessage] = useState({});

  const load = () => api.myProducts().then(setProducts).catch((err) => setMessage({ error: err.message }));
  useEffect(() => {
    load();
    Promise.all([api.regions(), api.categories()])
      .then(([regions, categories]) => setOptions({ regions, categories }))
      .catch(() => {});
  }, []);

  async function save(form) {
    const body = {
      ...form,
      categoryId: Number(form.categoryId),
      regionId: form.regionId ? Number(form.regionId) : null,
      pricePerKg: Number(form.pricePerKg),
      stockKg: Number(form.stockKg),
      wholesaleDiscountPercent: form.wholesaleDiscountPercent === '' ? null : Number(form.wholesaleDiscountPercent),
      seasonalDiscountPercent: form.seasonalDiscountPercent === '' ? null : Number(form.seasonalDiscountPercent),
      seasonalFrom: form.seasonalFrom || null,
      seasonalTo: form.seasonalTo || null,
    };
    try {
      if (form.id) await api.updateProduct(form.id, body);
      else await api.createProduct(body);
      setEditing(null);
      setMessage({ success: 'Өнім сақталды' });
      load();
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  async function remove(product) {
    if (!window.confirm(`«${product.name}» өнімін жоясыз ба?`)) return;
    try {
      await api.deleteProduct(product.id);
      load();
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  async function uploadPhoto(product, file) {
    try {
      await api.uploadPhoto(product.id, file);
      setMessage({ success: 'Фото жүктелді' });
      load();
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  if (!verified) {
    return (
      <EmptyState icon="📄" title="Алдымен верификациядан өтіңіз">
        «Верификация» бөлімінде құжат жүктеңіз — модератор растаған соң өнім қоса аласыз.
      </EmptyState>
    );
  }

  return (
    <>
      <Message {...message} />
      {editing ? (
        <ProductForm initial={editing} options={options} onSave={save} onCancel={() => setEditing(null)} />
      ) : (
        <button className="primary" onClick={() => setEditing(EMPTY)}>+ Жаңа өнім</button>
      )}

      <table className="table">
        <thead>
          <tr><th>Фото</th><th>Атауы</th><th>Баға</th><th>Қалдық</th><th>Жеңілдіктер</th><th /></tr>
        </thead>
        <tbody>
          {products.map((p) => (
            <tr key={p.id}>
              <td>
                <label className={`photo-small ${lookOf(p.category, p.name)[1]}`} title="Фото жүктеу (JPG/PNG) — басыңыз">
                  {p.photoUrl ? <img src={p.photoUrl} alt="" /> : '📷'}
                  <input type="file" accept=".jpg,.jpeg,.png" hidden
                         onChange={(e) => e.target.files[0] && uploadPhoto(p, e.target.files[0])} />
                </label>
              </td>
              <td>{p.name}<br /><small className="muted">{p.category} · {p.region}</small></td>
              <td>{money(p.pricePerKg)}</td>
              <td>{kg(p.stockKg)}</td>
              <td>
                {p.wholesaleDiscountPercent > 0 && <Badge tone="warn">көтерме {p.wholesaleDiscountPercent}%</Badge>}
                {p.seasonalDiscountPercent > 0 && <Badge tone="warn">маусым {p.seasonalDiscountPercent}%</Badge>}
              </td>
              <td className="actions">
                <button className="link-button" onClick={() => setEditing(toForm(p))}>Өзгерту</button>
                <button className="link-button danger" onClick={() => remove(p)}>Жою</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {products.length === 0 && <EmptyState icon="🥕" title="Әзірге өнім жоқ">«+ Жаңа өнім» батырмасын басыңыз.</EmptyState>}
      {products.length > 0 && <p className="hint">📷 Фото жүктеу үшін кестедегі суретті басыңыз.</p>}
    </>
  );
}

function toForm(p) {
  return {
    id: p.id, name: p.name, categoryId: p.categoryId, regionId: p.regionId,
    pricePerKg: p.pricePerKg, stockKg: p.stockKg, organic: p.organic,
    wholesaleDiscountPercent: p.wholesaleDiscountPercent ?? '', seasonalDiscountPercent: p.seasonalDiscountPercent ?? '',
    seasonalFrom: p.seasonalFrom ?? '', seasonalTo: p.seasonalTo ?? '',
  };
}

function ProductForm({ initial, options, onSave, onCancel }) {
  const [form, setForm] = useState(initial);
  const change = (field) => (e) =>
    setForm({ ...form, [field]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  return (
    <form className="card form grid-form" onSubmit={(e) => { e.preventDefault(); onSave(form); }}>
      <h3>{form.id ? 'Өнімді өзгерту' : 'Жаңа өнім'}</h3>
      <label>Атауы<input value={form.name} onChange={change('name')} required /></label>
      <label>
        Санат
        <select value={form.categoryId} onChange={change('categoryId')} required>
          <option value="">Таңдаңыз</option>
          {options.categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </label>
      <label>
        Өңір
        <select value={form.regionId ?? ''} onChange={change('regionId')}>
          <option value="">Менің өңірім</option>
          {options.regions.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}
        </select>
      </label>
      <label>1 кг бағасы, ₸<input type="number" min="1" step="0.01" value={form.pricePerKg} onChange={change('pricePerKg')} required /></label>
      <label>Қалдық, кг<input type="number" min="0" step="0.01" value={form.stockKg} onChange={change('stockKg')} required /></label>
      <label className="checkbox"><input type="checkbox" checked={form.organic} onChange={change('organic')} /> Органик</label>
      <label>Көтерме жеңілдік (50 кг-нан), %<input type="number" min="0" max="100" value={form.wholesaleDiscountPercent} onChange={change('wholesaleDiscountPercent')} /></label>
      <label>Маусымдық жеңілдік, %<input type="number" min="0" max="100" value={form.seasonalDiscountPercent} onChange={change('seasonalDiscountPercent')} /></label>
      <label>Маусым басы<input type="date" value={form.seasonalFrom} onChange={change('seasonalFrom')} /></label>
      <label>Маусым соңы<input type="date" value={form.seasonalTo} onChange={change('seasonalTo')} /></label>
      <div className="row start">
        <button type="submit" className="primary">Сақтау</button>
        <button type="button" className="link-button" onClick={onCancel}>Болдырмау</button>
      </div>
    </form>
  );
}

// ---------- Тапсырыстар (US-11) ----------

function OrdersTab() {
  const [orders, setOrders] = useState([]);
  const [message, setMessage] = useState({});
  const load = () => api.farmerOrders().then(setOrders).catch((err) => setMessage({ error: err.message }));
  useEffect(() => { load(); }, []);

  async function handOver(o) {
    try {
      await api.handOver(o.subOrderId);
      setMessage({ success: `№${o.orderId} сатып алушыға берілді` });
      load();
    } catch (err) {
      setMessage({ error: err.message });
    }
  }

  return (
    <>
      <Message {...message} />
      {orders.length === 0 && <EmptyState icon="📦" title="Әзірге тапсырыс жоқ">Төленген тапсырыстар осында пайда болады — хабарлама да келеді.</EmptyState>}
      {orders.map((o) => (
        <article key={o.subOrderId} className="card order">
          <div className="order-head">
            <h3>Тапсырыс №{o.orderId}</h3>
            <Badge tone={ORDER_STATUS[o.orderStatus].tone}>{ORDER_STATUS[o.orderStatus].text}</Badge>
            <span className="muted">{date(o.createdAt)}</span>
            <strong className="order-total">{money(o.total)}</strong>
          </div>
          <p className="muted">{DELIVERY_METHODS[o.deliveryMethod]} · {o.deliveryRegion}</p>
          {o.items.map((i) => (
            <div key={i.productId} className="row"><span>{i.productName}</span><span>{kg(i.quantityKg)} · {money(i.total)}</span></div>
          ))}
          <DeliveryTimeline status={o.deliveryStatus} pickup={o.deliveryMethod === 'PICKUP'} />
          {o.deliveryMethod === 'PICKUP' && o.deliveryStatus === 'NEW' && (
            <button className="primary" onClick={() => handOver(o)}>Сатып алушыға бердім</button>
          )}
          {o.deliveryMethod !== 'PICKUP' && o.deliveryStatus === 'NEW' && <p className="hint">Өнімді дайындаңыз — курьер жақында алып кетеді.</p>}
        </article>
      ))}
    </>
  );
}

// ---------- Статистика (US-12) ----------

function StatsTab() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api.farmerStats().then(setStats).catch((err) => setError(err.message)); }, []);

  if (!stats) return <Message error={error} />;
  const max = Math.max(1, ...stats.products.map((p) => p.revenue));
  const weekMax = Math.max(1, ...stats.lastWeek.map((d) => d.revenue));
  const dayName = (iso) => new Date(iso).toLocaleDateString('ru-RU', { day: '2-digit', month: '2-digit' });

  return (
    <>
      <div className="stats">
        <div className="card stat"><span>Түсім</span><strong>{money(stats.revenue)}</strong></div>
        <div className="card stat"><span>Сатылды</span><strong>{kg(stats.soldKg)}</strong></div>
        <div className="card stat"><span>Төленген тапсырыс</span><strong>{stats.paidOrders}</strong></div>
      </div>
      <div className="card">
        <h3>Соңғы 7 күн</h3>
        <div className="week">
          {stats.lastWeek.map((d) => (
            <div key={d.day} className="col" title={money(d.revenue)}>
              {d.revenue > 0 && <span>{Math.round(d.revenue / 1000)}k</span>}
              <div className="bar-v" style={{ height: `${(d.revenue / weekMax) * 80}%` }} />
              <span>{dayName(d.day)}</span>
            </div>
          ))}
        </div>
      </div>
      <div className="card">
        <h3>Өнімдер бойынша түсім</h3>
        {stats.products.length === 0 && <p className="muted">Әзірге сату жоқ.</p>}
        {stats.products.map((p) => (
          <div key={p.productName} className="bar-row">
            <span>{p.productName}</span>
            <div className="bar"><div style={{ width: `${(p.revenue / max) * 100}%` }} /></div>
            <span>{money(p.revenue)} · {kg(p.soldKg)}</span>
          </div>
        ))}
      </div>
    </>
  );
}
