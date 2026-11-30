import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api } from './api.js';
import { useAuth } from './auth.jsx';

/** Себеттегі өнімдер саны — мәзірдегі белгі үшін (тек сатып алушыға) */
const CartContext = createContext({ count: 0, refreshCart: () => {} });

export function CartProvider({ children }) {
  const { user } = useAuth();
  const [count, setCount] = useState(0);

  const refreshCart = useCallback(() => {
    if (user?.role !== 'BUYER') {
      setCount(0);
      return;
    }
    api.cart().then((cart) => setCount(cart.lines.length)).catch(() => {});
  }, [user]);

  useEffect(() => { refreshCart(); }, [refreshCart]);

  return <CartContext.Provider value={{ count, refreshCart }}>{children}</CartContext.Provider>;
}

export function useCart() {
  return useContext(CartContext);
}
