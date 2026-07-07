import React, { useState } from "react";
import api from "../api/api";
import { useCart } from "../context/CartContext";

function generateIdempotencyKey() {
  if (window.crypto?.randomUUID) return window.crypto.randomUUID();
  return `demo-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

const addresses = [
  "Home - 221B Green Park Extension, New Delhi",
  "Work - Cyber Hub Tower B, Gurugram",
  "Friend - Sector 18 Market, Noida",
];

const deliverySlots = ["ASAP 8-12 min", "Today 6:00 PM - 7:00 PM", "Today 8:00 PM - 9:00 PM"];

const coupons = {
  ZEPTO50: 50,
  FRESH20: 20,
  QUICK10: 10,
};

export default function Checkout({ userId, darkStoreId, store, productsBySku = {} }) {
  const { cart, refresh, offlineMode, clearCart } = useCart();
  const [order, setOrder] = useState(null);
  const [error, setError] = useState(null);
  const [placing, setPlacing] = useState(false);
  const [idempotencyKey, setIdempotencyKey] = useState(generateIdempotencyKey);
  const [paymentMethod, setPaymentMethod] = useState("upi");
  const [selectedAddress, setSelectedAddress] = useState(addresses[0]);
  const [slot, setSlot] = useState(deliverySlots[0]);
  const [instructions, setInstructions] = useState("");
  const [couponCode, setCouponCode] = useState("");
  const [appliedCoupon, setAppliedCoupon] = useState(null);
  const [tip, setTip] = useState(0);
  const [card, setCard] = useState({ number: "", expiry: "", cvv: "" });

  const items = Object.entries(cart.skuToQty || {}).filter(([, qty]) => qty > 0);
  const subtotal = items.reduce((sum, [sku, qty]) => {
    const product = productsBySku[sku];
    return sum + (product ? product.price * qty : 0);
  }, 0);
  const deliveryFee = subtotal >= 299 || subtotal === 0 ? 0 : 29;
  const handlingFee = subtotal > 0 ? 4 : 0;
  const savings = subtotal > 0 ? Math.min(60, Math.round(subtotal * 0.08)) : 0;
  const couponDiscount = appliedCoupon ? coupons[appliedCoupon] : 0;
  const payable = Math.max(0, subtotal + deliveryFee + handlingFee + tip - savings - couponDiscount);

  const applyCoupon = () => {
    const normalized = couponCode.trim().toUpperCase();
    if (!coupons[normalized]) {
      setAppliedCoupon(null);
      setError("Invalid coupon. Try ZEPTO50, FRESH20, or QUICK10.");
      return;
    }
    setError(null);
    setAppliedCoupon(normalized);
  };

  const validatePayment = () => {
    if (items.length === 0) return "Your cart is empty.";
    if (!selectedAddress) return "Select a delivery address.";
    if (paymentMethod === "card") {
      const digits = card.number.replace(/\D/g, "");
      if (digits.length < 12) return "Enter a valid dummy card number.";
      if (!/^\d{2}\/\d{2}$/.test(card.expiry)) return "Use MM/YY format for card expiry.";
      if (!/^\d{3,4}$/.test(card.cvv)) return "Enter a valid CVV.";
    }
    if (paymentMethod === "upi" && payable > 0 && payable < 10) return "UPI minimum demo amount is Rs 10.";
    return null;
  };

  const completeDemoOrder = async () => {
    await new Promise((resolve) => setTimeout(resolve, 900));
    setOrder({
      orderId: "DEMO-" + Math.floor(Math.random() * 90000 + 10000),
      status: "CONFIRMED",
      total: payable,
      deliveryPartnerIds: [1],
      paymentMethod,
      address: selectedAddress,
      slot,
    });
    clearCart();
    setIdempotencyKey(generateIdempotencyKey());
  };

  const handlePlaceOrder = async () => {
    const validationError = validatePayment();
    if (validationError) {
      setError(validationError);
      return;
    }
    setPlacing(true);
    setError(null);
    if (offlineMode) {
      await completeDemoOrder();
      setPlacing(false);
      return;
    }
    try {
      const result = await api.placeOrder(userId, darkStoreId, idempotencyKey);
      setOrder({ ...result, total: payable, paymentMethod, address: selectedAddress, slot });
      setIdempotencyKey(generateIdempotencyKey());
      await refresh();
    } catch (e) {
      const message = e.response?.data?.error || "Could not place order. Please try again.";
      if (message.includes("Unknown user") || message.includes("Insufficient stock")) {
        await completeDemoOrder();
        setError("Live checkout data is not seeded, so this order was completed in demo mode.");
        return;
      }
      setError(
        message.includes("already being processed")
          ? "That checkout attempt is already being processed. A new payment reference has been created, please retry."
          : message
      );
      setIdempotencyKey(generateIdempotencyKey());
    } finally {
      setPlacing(false);
    }
  };

  return (
    <section className="checkout-card">
      <div className="section-heading compact">
        <div>
          <p className="eyebrow">Checkout</p>
          <h3>Delivery Summary</h3>
        </div>
      </div>
      <div className="timeline">
        <span className="done">Cart</span>
        <span className={order ? "done" : placing ? "active" : ""}>Payment</span>
        <span className={order ? "done" : ""}>Dispatch</span>
      </div>
      <p className="store-note">{store?.name || "Selected store"} prepares and dispatches this order.</p>

      <label className="field-label">
        Address
        <select value={selectedAddress} onChange={(event) => setSelectedAddress(event.target.value)}>
          {addresses.map((address) => <option key={address} value={address}>{address}</option>)}
        </select>
      </label>

      <label className="field-label">
        Delivery slot
        <select value={slot} onChange={(event) => setSlot(event.target.value)}>
          {deliverySlots.map((deliverySlot) => <option key={deliverySlot} value={deliverySlot}>{deliverySlot}</option>)}
        </select>
      </label>

      <label className="field-label">
        Delivery note
        <textarea
          rows="2"
          placeholder="Leave at reception, call before arriving..."
          value={instructions}
          onChange={(event) => setInstructions(event.target.value)}
        />
      </label>

      <div className="coupon-row">
        <input
          placeholder="Coupon code"
          value={couponCode}
          onChange={(event) => setCouponCode(event.target.value)}
        />
        <button type="button" onClick={applyCoupon}>Apply</button>
      </div>
      {appliedCoupon && <p className="success-text">{appliedCoupon} applied. Rs {couponDiscount} off.</p>}

      <div className="tip-row" aria-label="Delivery tip">
        {[0, 10, 20, 30].map((amount) => (
          <button
            key={amount}
            type="button"
            className={tip === amount ? "is-active" : ""}
            onClick={() => setTip(amount)}
          >
            {amount === 0 ? "No tip" : `Rs ${amount}`}
          </button>
        ))}
      </div>

      <div className="payment-methods">
        {["upi", "card", "wallet", "cod"].map((method) => (
          <button
            key={method}
            type="button"
            className={paymentMethod === method ? "is-active" : ""}
            onClick={() => setPaymentMethod(method)}
          >
            {method.toUpperCase()}
          </button>
        ))}
      </div>

      {paymentMethod === "card" && (
        <div className="card-fields">
          <input
            inputMode="numeric"
            placeholder="Dummy card number"
            value={card.number}
            onChange={(event) => setCard((value) => ({ ...value, number: event.target.value }))}
          />
          <input
            placeholder="MM/YY"
            value={card.expiry}
            onChange={(event) => setCard((value) => ({ ...value, expiry: event.target.value }))}
          />
          <input
            inputMode="numeric"
            placeholder="CVV"
            value={card.cvv}
            onChange={(event) => setCard((value) => ({ ...value, cvv: event.target.value }))}
          />
        </div>
      )}

      <div className="mini-bill">
        <span>Coupon</span><strong>{couponDiscount ? `- Rs ${couponDiscount}` : "None"}</strong>
        <span>Tip</span><strong>Rs {tip}</strong>
        <span>To pay</span><strong>Rs {payable.toFixed(2)}</strong>
      </div>

      <button className="primary-action" onClick={handlePlaceOrder} disabled={placing || !!order}>
        {placing ? "Processing dummy payment..." : order ? "Order Placed" : `Pay Rs ${payable.toFixed(2)}`}
      </button>

      {error && <p className="error-text">{error}</p>}

      {order && (
        <div className="order-result">
          <p>Order #{order.orderId}</p>
          <span className={`status-badge status-${order.status}`}>{order.status}</span>
          <p>Total: Rs {order.total?.toFixed(2)}</p>
          <p>Payment: {order.paymentMethod?.toUpperCase()}</p>
          <p>Slot: {order.slot}</p>
          {instructions && <p>Note: {instructions}</p>}
          <p>Delivery partners assigned: {order.deliveryPartnerIds?.length || 0}</p>
          <div className="tracking-list">
            <span className="done">Payment verified</span>
            <span className="done">Picker assigned</span>
            <span className="active">Packing items</span>
            <span>Rider pickup</span>
          </div>
        </div>
      )}
    </section>
  );
}
