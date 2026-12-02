import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import { api, getToken, setToken, setUnauthorizedHandler } from './api.js';

/**
 * Кім жүйеге кірген — бүкіл қосымшаға ортақ күй (React Context).
 * Кез келген бет useAuth() арқылы user-ді (id, name, role, verificationStatus) алады.
 */
const AuthContext = createContext(null);
const USER_KEY = 'agromarket_user';

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (getToken() ? readUser() : null));

  const saveUser = useCallback((next) => {
    setUser(next);
    if (next) localStorage.setItem(USER_KEY, JSON.stringify(next));
    else localStorage.removeItem(USER_KEY);
  }, []);

  const logout = useCallback(() => {
    setToken(null);
    saveUser(null);
  }, [saveUser]);

  const login = useCallback(async (email, password) => {
    const result = await api.login(email, password);
    setToken(result.token);
    saveUser(result.user);
    return result.user;
  }, [saveUser]);

  /** Мәліметтерді серверден жаңарту (мысалы, модератор фермерді растағаннан кейін) */
  const refresh = useCallback(async () => {
    if (!getToken()) return;
    saveUser(await api.me());
  }, [saveUser]);

  useEffect(() => {
    setUnauthorizedHandler(logout); // токен мерзімі өтсе — автоматты түрде шығару
    refresh().catch(() => {});
  }, [logout, refresh]);

  return (
    <AuthContext.Provider value={{ user, login, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}

/** Бетті тек белгілі рөлдерге ашу: <RequireRole roles={['FARMER']}>...</RequireRole> */
export function RequireRole({ roles, children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (!roles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

/** Кіргеннен кейін рөлге сай бастапқы бет */
export function homeFor(role) {
  return { FARMER: '/farmer', MODERATOR: '/moderation', COURIER: '/courier' }[role] || '/products';
}
