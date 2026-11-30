import { Route, Routes } from 'react-router-dom';
import { RequireRole } from './auth.jsx';
import Layout from './components/Layout.jsx';
import HomePage from './pages/HomePage.jsx';
import CartPage from './pages/CartPage.jsx';
import CatalogPage from './pages/CatalogPage.jsx';
import CourierPage from './pages/CourierPage.jsx';
import FarmerPage from './pages/FarmerPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import ModerationPage from './pages/ModerationPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import NotificationsPage from './pages/NotificationsPage.jsx';
import OrdersPage from './pages/OrdersPage.jsx';
import ProductPage from './pages/ProductPage.jsx';
import ProfilePage from './pages/ProfilePage.jsx';
import RegisterPage from './pages/RegisterPage.jsx';

const ANY_USER = ['BUYER', 'FARMER', 'COURIER', 'MODERATOR'];

/**
 * Беттер (маршруттар). RequireRole — бетті тек сол рөлге ашады,
 * бірақ нақты қорғаныс backend-те (SecurityConfig): фронт тек ыңғайлылық үшін жасырады.
 */
export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/products" element={<CatalogPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/products/:id" element={<ProductPage />} />
        <Route path="/profile" element={<RequireRole roles={ANY_USER}><ProfilePage /></RequireRole>} />
        <Route path="/cart" element={<RequireRole roles={['BUYER']}><CartPage /></RequireRole>} />
        <Route path="/orders" element={<RequireRole roles={['BUYER']}><OrdersPage /></RequireRole>} />
        <Route path="/farmer" element={<RequireRole roles={['FARMER']}><FarmerPage /></RequireRole>} />
        <Route path="/moderation" element={<RequireRole roles={['MODERATOR']}><ModerationPage /></RequireRole>} />
        <Route path="/courier" element={<RequireRole roles={['COURIER']}><CourierPage /></RequireRole>} />
        <Route path="/notifications" element={<RequireRole roles={ANY_USER}><NotificationsPage /></RequireRole>} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
