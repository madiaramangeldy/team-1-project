import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { ROLES } from '../format.js';

/** Әр рөлге өз мәзірі */
const MENU = {
  GUEST: [['/', 'Каталог']],
  BUYER: [['/', 'Каталог'], ['/orders', 'Тапсырыстарым']],
  FARMER: [['/', 'Каталог'], ['/farmer', 'Фермер кабинеті']],
  MODERATOR: [['/', 'Каталог'], ['/moderation', 'Модерация']],
  COURIER: [['/', 'Каталог'], ['/courier', 'Жеткізулер']],
};

/** Барлық беттерге ортақ: мәзір, себет пен хабарламалар белгісі, пайдаланушы. */
export default function Layout() {
  const { user, logout } = useAuth();
  const { count } = useCart();
  const navigate = useNavigate();
  const location = useLocation();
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
    if (!user) return;
    api.notifications()
      .then((list) => setUnread(list.filter((n) => !n.read).length))
      .catch(() => {});
  }, [user, location.pathname]);

  function exit() {
    logout();
    navigate('/');
  }

  return (
    <>
      <header className="header">
        <NavLink to="/" className="logo">🌾 Agro<span>Market</span></NavLink>
        <nav className="nav">
          {MENU[user?.role || 'GUEST'].map(([to, label]) => (
            <NavLink key={to} to={to} end={to === '/'}>{label}</NavLink>
          ))}
        </nav>

        {backendUp === false && <span className="badge badge-bad">Сервер қолжетімсіз</span>}

        {user ? (
          <div className="user">
            {user.role === 'BUYER' && (
              <NavLink to="/cart" className="icon-link" title="Себет">
                🧺{count > 0 && <span className="icon-count">{count}</span>}
              </NavLink>
            )}
            <NavLink to="/notifications" className="icon-link" title="Хабарламалар">
              🔔{unread > 0 && <span className="icon-count">{unread}</span>}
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

      <main className="container">
        <Outlet />
      </main>

      <footer className="footer">
        🌾 AgroMarket — фермерлерден тікелей · Team 1 · 2026
      </footer>
    </>
  );
}
