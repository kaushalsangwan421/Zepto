import React, { useEffect } from "react";
import { useCart } from "../context/CartContext";

export default function Cart({ productsBySku = {} }) {
  const { cart, total, addItem, refresh, offlineMode, lastCartAction } = useCart();

  useEffect(() => { refresh(); }, [refresh]);

  const items = Object.entries(cart.skuToQty || {}).filter(([, qty]) => qty > 0);
  const subtotal = items.reduce((sum, [sku, qty]) => {
    const product = productsBySku[sku];
    return sum + (product ? product.price * qty : 0);
  }, 0) || total;
  const deliveryFee = subtotal >= 299 || subtotal === 0 ? 0 : 29;
  const handlingFee = subtotal > 0 ? 4 : 0;
  const savings = subtotal > 0 ? Math.min(60, Math.round(subtotal * 0.08)) : 0;
  const payable = Math.max(0, subtotal + deliveryFee + handlingFee - savings);
  const freeDeliveryGap = Math.max(0, 299 - subtotal);

  return (
    <section className="checkout-card" id="cart-panel">
      <div className="section-heading compact">
        <div>
          <p className="eyebrow">Basket</p>
          <h3>Your Cart</h3>
          {offlineMode && <p className="offline-copy">Demo cart mode</p>}
        </div>
        <strong>{items.length} lines</strong>
      </div>
      {lastCartAction && items.length > 0 && <p className="cart-toast">Cart updated just now.</p>}
      {items.length === 0 && <p className="empty-state small">Cart is empty. Add products to unlock checkout.</p>}
      {items.map(([sku, qty]) => (
        <div className="cart-row" key={sku}>
          <div>
            <strong>{productsBySku[sku]?.name || `SKU #${sku}`}</strong>
            <span>{productsBySku[sku]?.category?.replaceAll("_", " ") || "catalog item"}</span>
            <small>Rs {((productsBySku[sku]?.price || 0) * qty).toFixed(0)}</small>
          </div>
          <div className="qty-control">
            <button type="button" onClick={() => addItem(Number(sku), -1)} disabled={qty <= 0}>-</button>
            <span>{qty}</span>
            <button type="button" onClick={() => addItem(Number(sku), 1)}>+</button>
          </div>
          <button className="remove-line" type="button" onClick={() => addItem(Number(sku), -qty)}>Remove</button>
        </div>
      ))}
      {items.length > 0 && (
        <>
          <div className="delivery-progress">
            <div style={{ width: `${Math.min(100, (subtotal / 299) * 100)}%` }}></div>
          </div>
          <p className="free-delivery-copy">
            {freeDeliveryGap > 0 ? `Add Rs ${freeDeliveryGap.toFixed(0)} more for free delivery.` : "Free delivery unlocked."}
          </p>
        </>
      )}
      <div className="fee-row"><span>Item subtotal</span><strong>Rs {subtotal.toFixed(2)}</strong></div>
      <div className="fee-row"><span>Delivery fee</span><strong>{deliveryFee === 0 ? "Free" : `Rs ${deliveryFee}`}</strong></div>
      <div className="fee-row"><span>Handling fee</span><strong>Rs {handlingFee}</strong></div>
      <div className="fee-row savings"><span>Instant savings</span><strong>- Rs {savings}</strong></div>
      <div className="total-row"><span>Payable</span><strong>Rs {payable.toFixed(2)}</strong></div>
    </section>
  );
}
