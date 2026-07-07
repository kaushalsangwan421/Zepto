import React, { useCallback, useMemo, useState } from "react";
import { CartProvider, useCart } from "./context/CartContext";
import NearbyStores from "./components/NearbyStores";
import ProductList from "./components/ProductList";
import Cart from "./components/Cart";
import Checkout from "./components/Checkout";

const DEMO_USER_ID = 1;
const DEMO_LOCATION = { x: 77.209, y: 28.6139 };

function AppInner() {
  const [darkStoreId, setDarkStoreId] = useState(null);
  const [selectedStore, setSelectedStore] = useState(null);
  const [products, setProducts] = useState([]);
  const { cart } = useCart();
  const itemCount = Object.values(cart.skuToQty || {}).reduce((a, b) => a + b, 0);
  const productsBySku = useMemo(
    () => Object.fromEntries(products.map((product) => [String(product.sku), product])),
    [products]
  );

  const handleStoreSelect = useCallback((store) => {
    setSelectedStore(store);
    setDarkStoreId(store?.id || null);
  }, []);

  const scrollToCart = () => {
    document.getElementById("cart-panel")?.scrollIntoView({ behavior: "smooth", block: "start" });
  };

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="brand-lockup">
          <div className="brand-mark">Z</div>
          <div>
            <h1>Zepto</h1>
            <span>10 min delivery from your nearest dark store</span>
          </div>
        </div>
        <div className="location-pill">
          <span className="dot"></span>
          Delhi NCR
        </div>
        <button className="cart-pill" type="button" onClick={scrollToCart}>
          Cart <strong>{itemCount}</strong>
        </button>
      </header>

      <main className="container">
        <section className="hero-band">
          <div>
            <p className="eyebrow">Fresh drops near you</p>
            <h2>Groceries, snacks, daily essentials and more.</h2>
            <p>Live stock checks, low-stock badges, fast checkout, delivery partner assignment and replenishment-ready inventory.</p>
          </div>
          <div className="hero-metrics" aria-label="service highlights">
            <div><strong>10</strong><span>min ETA</span></div>
            <div><strong>60+</strong><span>SKUs</span></div>
            <div><strong>6</strong><span>dark stores</span></div>
          </div>
        </section>

        <section className="ops-strip" aria-label="Shopping controls">
          <div>
            <strong>Freshness promise</strong>
            <span>Cold-chain and expiry-aware picks for dairy, meat and frozen items.</span>
          </div>
          <div>
            <strong>Payment sandbox</strong>
            <span>UPI, card, wallet and COD flows are available for demo checkout.</span>
          </div>
          <div>
            <strong>Live fallback</strong>
            <span>Frontend stays usable with demo catalog when services are offline.</span>
          </div>
        </section>

        <NearbyStores
          ux={DEMO_LOCATION.x}
          uy={DEMO_LOCATION.y}
          onSelect={handleStoreSelect}
          selectedId={darkStoreId}
        />

        {darkStoreId && (
          <div className="commerce-layout">
            <ProductList darkStoreId={darkStoreId} onProductsLoaded={setProducts} />
            <aside className="side-panel">
              <Cart productsBySku={productsBySku} />
              <Checkout userId={DEMO_USER_ID} darkStoreId={darkStoreId} store={selectedStore} productsBySku={productsBySku} />
            </aside>
          </div>
        )}
      </main>
    </div>
  );
}

export default function App() {
  return (
    <CartProvider userId={DEMO_USER_ID}>
      <AppInner />
    </CartProvider>
  );
}
