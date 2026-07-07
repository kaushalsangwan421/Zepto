import React, { createContext, useContext, useState, useCallback } from "react";
import api from "../api/api";
import { demoTotalForCart } from "../data/demoCatalog";

const CartContext = createContext(null);

export function CartProvider({ children, userId }) {
  const [cart, setCart] = useState({ skuToQty: {} });
  const [total, setTotal] = useState(0);
  const [offlineMode, setOfflineMode] = useState(false);
  const [lastCartAction, setLastCartAction] = useState(null);

  const refresh = useCallback(async () => {
    try {
      const [c, t] = await Promise.all([api.getCart(userId), api.getCartTotal(userId)]);
      setCart(c);
      setTotal(t.total);
      setOfflineMode(false);
    } catch {
      setOfflineMode(true);
      setCart((currentCart) => {
        setTotal(demoTotalForCart(currentCart));
        return currentCart;
      });
    }
  }, [userId]);

  const addItem = useCallback(async (sku, qty = 1) => {
    try {
      await api.addToCart(userId, sku, qty);
      await refresh();
      setOfflineMode(false);
      setLastCartAction({ sku, qty, at: Date.now() });
    } catch {
      setOfflineMode(true);
      setCart((currentCart) => {
        const nextQty = (currentCart.skuToQty?.[sku] || 0) + qty;
        const nextSkuToQty = { ...(currentCart.skuToQty || {}) };
        if (nextQty <= 0) {
          delete nextSkuToQty[sku];
        } else {
          nextSkuToQty[sku] = nextQty;
        }
        const nextCart = { userId, skuToQty: nextSkuToQty };
        setTotal(demoTotalForCart(nextCart));
        return nextCart;
      });
      setLastCartAction({ sku, qty, at: Date.now() });
    }
  }, [userId, refresh]);

  const clearCart = useCallback(() => {
    setCart({ userId, skuToQty: {} });
    setTotal(0);
  }, [userId]);

  return (
    <CartContext.Provider value={{ cart, total, addItem, refresh, offlineMode, clearCart, lastCartAction }}>
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error("useCart must be used within CartProvider");
  return ctx;
}
