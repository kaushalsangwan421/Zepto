import React, { useEffect, useMemo, useState } from "react";
import api from "../api/api";
import { useCart } from "../context/CartContext";
import { demoProducts, demoStock } from "../data/demoCatalog";

const fallbackImages = {
  dairy: "https://images.unsplash.com/photo-1550583724-b2692b85b150?auto=format&fit=crop&w=500&q=80",
  bakery: "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=500&q=80",
  produce: "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=500&q=80",
  eggs_meat: "https://images.unsplash.com/photo-1587593810167-a84920ea0781?auto=format&fit=crop&w=500&q=80",
  snacks: "https://images.unsplash.com/photo-1621939514649-280e2ee25f60?auto=format&fit=crop&w=500&q=80",
  beverages: "https://images.unsplash.com/photo-1544145945-f90425340c7e?auto=format&fit=crop&w=500&q=80",
  household: "https://images.unsplash.com/photo-1585421514284-efb74c2b69ba?auto=format&fit=crop&w=500&q=80",
  personal_care: "https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=500&q=80",
  baby_care: "https://images.unsplash.com/photo-1519689680058-324335c77eba?auto=format&fit=crop&w=500&q=80",
  pet_care: "https://images.unsplash.com/photo-1583337130417-3346a1be7dee?auto=format&fit=crop&w=500&q=80",
  breakfast: "https://images.unsplash.com/photo-1495214783159-3503fd1b572d?auto=format&fit=crop&w=500&q=80",
  frozen: "https://images.unsplash.com/photo-1505576399279-565b52d4ac71?auto=format&fit=crop&w=500&q=80",
  instant_food: "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=500&q=80",
};

function titleCase(value = "") {
  return value.replaceAll("_", " ").replace(/\b\w/g, (char) => char.toUpperCase());
}

function normalizeStock(stock) {
  if (typeof stock === "number") return stock;
  if (typeof stock === "string" && stock.trim() !== "") return Number(stock);
  if (stock && typeof stock === "object") {
    const value = stock.quantity ?? stock.stock ?? stock.available ?? stock.count;
    return value === undefined ? null : Number(value);
  }
  return null;
}

export default function ProductList({ darkStoreId, onProductsLoaded }) {
  const [products, setProducts] = useState([]);
  const [stocks, setStocks] = useState({});
  const [selectedCategory, setSelectedCategory] = useState("all");
  const [query, setQuery] = useState("");
  const [sort, setSort] = useState("popular");
  const [loading, setLoading] = useState(true);
  const [offline, setOffline] = useState(false);
  const [quickViewProduct, setQuickViewProduct] = useState(null);
  const [favorites, setFavorites] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("zepto:favorites")) || [];
    } catch {
      return [];
    }
  });
  const { addItem } = useCart();

  useEffect(() => {
    localStorage.setItem("zepto:favorites", JSON.stringify(favorites));
  }, [favorites]);

  useEffect(() => {
    if (!darkStoreId) return;
    let ignore = false;
    setLoading(true);

    api.getProducts(darkStoreId)
      .then(async (items) => {
        if (ignore) return;
        const catalogItems = Array.isArray(items) && items.length > 0 ? items : demoProducts;
        const usingDemoCatalog = catalogItems === demoProducts;

        setProducts(catalogItems);
        onProductsLoaded?.(catalogItems);

        const stockPairs = await Promise.all(
          catalogItems.map((item) =>
            api.getProductStock(darkStoreId, item.sku)
              .then((stock) => [item.sku, normalizeStock(stock)])
              .catch(() => [item.sku, demoStock[item.sku] ?? null])
          )
        );
        const syncedStocks = Object.fromEntries(stockPairs);
        const numericStocks = Object.values(syncedStocks).filter((stock) => Number.isFinite(stock));
        const stockLooksUnseeded = numericStocks.length > 0 && numericStocks.every((stock) => stock <= 0);

        if (!ignore) setStocks(stockLooksUnseeded ? demoStock : syncedStocks);
        setOffline(usingDemoCatalog || stockLooksUnseeded);
      })
      .catch(() => {
        if (ignore) return;
        setProducts(demoProducts);
        onProductsLoaded?.(demoProducts);
        setStocks(demoStock);
        setOffline(true);
      })
      .finally(() => {
        if (!ignore) setLoading(false);
      });

    return () => {
      ignore = true;
    };
  }, [darkStoreId, onProductsLoaded]);

  const categories = useMemo(
    () => ["all", ...Array.from(new Set(products.map((product) => product.category).filter(Boolean)))],
    [products]
  );

  const visibleProducts = useMemo(() => {
    return products
      .filter((product) => selectedCategory === "all" || product.category === selectedCategory)
      .filter((product) => product.name.toLowerCase().includes(query.toLowerCase()))
      .sort((a, b) => {
        if (sort === "price-low") return a.price - b.price;
        if (sort === "price-high") return b.price - a.price;
        if (sort === "stock") return (stocks[b.sku] || 0) - (stocks[a.sku] || 0);
        if (sort === "favorites") return Number(favorites.includes(b.sku)) - Number(favorites.includes(a.sku));
        return a.sku - b.sku;
      });
  }, [favorites, products, query, selectedCategory, sort, stocks]);

  const toggleFavorite = (sku) => {
    setFavorites((current) =>
      current.includes(sku) ? current.filter((item) => item !== sku) : [...current, sku]
    );
  };

  if (loading) {
    return (
      <section className="catalog-section">
        <div className="skeleton-toolbar"></div>
        <div className="product-grid">
          {Array.from({ length: 8 }).map((_, index) => <div className="product-card skeleton-card" key={index}></div>)}
        </div>
      </section>
    );
  }
  if (products.length === 0) return <p className="empty-state">No products available at this dark store right now.</p>;

  return (
    <section className="catalog-section">
      <div className="catalog-toolbar">
        <div>
          <p className="eyebrow">Live catalog</p>
          <h3>Buy again, discover more</h3>
          {offline && <p className="offline-copy">Using interactive demo catalog because live products are unavailable.</p>}
        </div>
        <input
          className="search-input"
          placeholder="Search milk, chips, fruits..."
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <select className="select-input" value={sort} onChange={(event) => setSort(event.target.value)}>
          <option value="popular">Popular</option>
          <option value="favorites">Favorites first</option>
          <option value="price-low">Price: Low to high</option>
          <option value="price-high">Price: High to low</option>
          <option value="stock">Highest stock</option>
        </select>
      </div>

      <div className="category-rail">
        {categories.map((category) => (
          <button
            type="button"
            key={category}
            className={selectedCategory === category ? "is-active" : ""}
            onClick={() => setSelectedCategory(category)}
          >
            {category === "all" ? "All" : titleCase(category)}
          </button>
        ))}
      </div>

      <div className="product-grid">
        {visibleProducts.map((product) => {
          const stock = stocks[product.sku];
          const isLowStock = stock !== null && stock !== undefined && stock <= 12;
          const isOut = stock === 0;
          const discount = product.sku % 3 === 0 ? 12 : product.sku % 5 === 0 ? 8 : 0;
          const isFavorite = favorites.includes(product.sku);

          return (
            <article className="product-card" key={product.sku}>
              <div className="product-image-wrap">
                <img src={product.imageUrl || fallbackImages[product.category] || fallbackImages.snacks} alt={product.name} />
                <button
                  className={`favorite-btn ${isFavorite ? "is-favorite" : ""}`}
                  type="button"
                  onClick={() => toggleFavorite(product.sku)}
                  aria-label={isFavorite ? "Remove from favorites" : "Add to favorites"}
                >
                  {isFavorite ? "Saved" : "Save"}
                </button>
                <span className={`stock-chip ${isLowStock ? "low" : ""}`}>
                  {stock === null || stock === undefined ? "Stock sync" : isLowStock ? `${stock} left` : "In stock"}
                </span>
                {discount > 0 && <span className="deal-chip">{discount}% off</span>}
              </div>
              <div className="product-copy">
                <span>{titleCase(product.category)}</span>
                <h4>{product.name}</h4>
                <p>{stock === 0 ? "Restocking soon" : "Delivered in 8-12 min"}</p>
              </div>
              <div className="product-actions">
                <strong>Rs {product.price.toFixed(0)}</strong>
                <div className="product-button-group">
                  <button className="ghost-action" type="button" onClick={() => setQuickViewProduct(product)}>View</button>
                  <button className="add-btn" disabled={isOut} onClick={() => addItem(product.sku, 1)}>
                    {isOut ? "Out" : "ADD"}
                  </button>
                </div>
              </div>
            </article>
          );
        })}
      </div>

      {visibleProducts.length === 0 && (
        <p className="empty-state small">No matching products. Try another category or search term.</p>
      )}

      {quickViewProduct && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label={`${quickViewProduct.name} details`}>
          <div className="quick-view">
            <button className="close-btn" type="button" onClick={() => setQuickViewProduct(null)} aria-label="Close">x</button>
            <img
              src={quickViewProduct.imageUrl || fallbackImages[quickViewProduct.category] || fallbackImages.snacks}
              alt={quickViewProduct.name}
            />
            <div>
              <p className="eyebrow">{titleCase(quickViewProduct.category)}</p>
              <h3>{quickViewProduct.name}</h3>
              <p className="store-note">Freshly picked from the selected dark store with temperature-aware dispatch where applicable.</p>
              <div className="info-grid">
                <span><strong>ETA</strong> 8-12 min</span>
                <span><strong>Stock</strong> {stocks[quickViewProduct.sku] ?? "Syncing"}</span>
                <span><strong>SKU</strong> {quickViewProduct.sku}</span>
              </div>
              <button className="primary-action" type="button" onClick={() => addItem(quickViewProduct.sku, 1)}>
                Add for Rs {quickViewProduct.price.toFixed(0)}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
