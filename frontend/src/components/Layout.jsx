import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { ROLES } from '../format.js';

/** Әр рөлге өз мәзірі */
const MENU = {
  GUEST: [['/', 'Басты бет'], ['/products', 'Каталог']],
  BUYER: [['/', 'Басты бет'], ['/products', 'Каталог'], ['/orders', 'Тапсырыстарым']],
  FARMER: [['/', 'Басты бет'], ['/products', 'Каталог'], ['/farmer', 'Фермер кабинеті']],
  MODERATOR: [['/', 'Басты бет'], ['/products', 'Каталог'], ['/moderation', 'Модерация']],
  COURIER: [['/', 'Басты бет'], ['/products', 'Каталог'], ['/courier', 'Жеткізулер']],
};

/** Барлық беттерге ортақ: мәзір, себет пен хабарламалар белгісі, пайдаланушы. */
export default function Layout() {
  const { user, logout } = useAuth();
  const { count } = useCart();
  const navigate = useNavigate();
  const location = useLocation();
  const [query,setQuery]=useState('');
  const [unread, setUnread] = useState(0);
  const [backendUp, setBackendUp] = useState(null);

  useEffect(() => {
    const check = () => api.health().then(() => setBackendUp(true)).catch(() => setBackendUp(false));
    check();
    const timer = setInterval(check, 15000);
    return () => clearInterval(timer);
  }, []);

  // Бет ауысқан сайын оқылмаған хабарламалар санын жаңартамыз
  useEffect(() => {
    if (!user) { setUnread(0); return; }
    let active = true;
    api.notifications()
      .then((list) => { if (active) setUnread(list.filter((n) => !n.read).length); })
      .catch(() => {});
    return () => { active = false; };
  }, [user, location.pathname]);

  function exit() {
    logout();
    navigate('/');
  }

  return (
    <>
      <div className="nova-top">Қазақстан фермерлерінен тікелей · Жеткізу шарттары себетте есептеледі</div><header className="header">
        <NavLink to="/" className="logo"><img src="/logo.svg" alt="" width="42" height="42" /><span className="brand-word">AGRO<b>MARKET</b></span></NavLink>
        <form className="nova-search" onSubmit={e=>{e.preventDefault();navigate(`/products?q=${encodeURIComponent(query)}`)}}><input aria-label="Өнім іздеу" placeholder="Картоп, бал, ет…" value={query} onChange={e=>setQuery(e.target.value)}/><button type="submit">Іздеу</button></form><nav className="nav" aria-label="Негізгі мәзір">
          {(MENU[user?.role] || MENU.GUEST).map(([to, label]) => (
            <NavLink key={to} to={to} end={to === '/'}>{label}</NavLink>
          ))}
        </nav>

        {backendUp === false && <span className="badge badge-bad">Сервер қолжетімсіз</span>}

        {user ? (
          <div className="user">
            {user.role === 'BUYER' && (
              <NavLink to="/cart" className="icon-link" title="Себет">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true"><path d="M3 4h2l3 12h11l2-8H6"/><circle cx="9" cy="20" r="1"/><circle cx="18" cy="20" r="1"/></svg>{count > 0 && <span className="icon-count">{count}</span>}
              </NavLink>
            )}
            <NavLink to="/notifications" className="icon-link" title="Хабарламалар">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true"><path d="M5 17h14l-2-3V9a5 5 0 0 0-10 0v5zM10 20h4"/></svg>{unread > 0 && <span className="icon-count">{unread}</span>}
            </NavLink>
            <NavLink to="/profile" className="user-chip" title="Профиль">
              {user.name}
              <small>{ROLES[user.role]}</small>
            </NavLink>
            <button className="link-button" onClick={exit}>Шығу</button>
          </div>
        ) : (
          <div className="user">
            <NavLink to="/login">Кіру</NavLink>
            <NavLink to="/register" className="button-small">Тіркелу</NavLink>
          </div>
        )}
      </header>

      <main className="container" id="main-content">
        <Outlet />
      </main>

      <footer className="footer">
        🌾 AgroMarket — фермерлерден тікелей · Team 1 · 2026
      </footer>
    </>
  );
}
