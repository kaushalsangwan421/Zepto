import React, { useEffect, useState } from "react";
import api from "../api/api";
import { demoStores } from "../data/demoCatalog";

function distanceKm(store, ux, uy) {
  const dx = (store.x - ux) * 111;
  const dy = (store.y - uy) * 111;
  return Math.sqrt(dx * dx + dy * dy);
}

function storesInsideRadius(stores, ux, uy, radius) {
  return stores
    .filter((store) => distanceKm(store, ux, uy) <= radius)
    .sort((a, b) => distanceKm(a, ux, uy) - distanceKm(b, ux, uy));
}

export default function NearbyStores({ ux, uy, onSelect, selectedId }) {
  const [stores, setStores] = useState([]);
  const [radius, setRadius] = useState(5);
  const [offline, setOffline] = useState(false);
  const [usingDemoData, setUsingDemoData] = useState(false);

  useEffect(() => {
    let ignore = false;
    api.getNearbyStores(ux, uy, radius)
      .then((items) => {
        if (ignore) return;
        if (Array.isArray(items) && items.length > 0) {
          setStores(storesInsideRadius(items, ux, uy, radius));
          setUsingDemoData(false);
        } else {
          setStores(storesInsideRadius(demoStores, ux, uy, radius));
          setUsingDemoData(true);
        }
        setOffline(false);
      })
      .catch(() => {
        if (ignore) return;
        setStores(storesInsideRadius(demoStores, ux, uy, radius));
        setOffline(true);
        setUsingDemoData(true);
      });
    return () => {
      ignore = true;
    };
  }, [ux, uy, radius]);

  useEffect(() => {
    const selectedStillVisible = stores.some((store) => store.id === selectedId);
    if (stores.length > 0 && (!selectedId || !selectedStillVisible)) {
      onSelect(stores[0]);
    }
    if (stores.length === 0 && selectedId) {
      onSelect(null);
    }
  }, [onSelect, selectedId, stores]);

  return (
    <section className="store-section">
      <div className="section-heading">
        <div>
          <p className="eyebrow">Choose fulfilment store</p>
          <h3>Dark stores near you</h3>
          {offline && <p className="offline-copy">Backend is offline, showing demo stores.</p>}
          {!offline && usingDemoData && <p className="offline-copy">No seeded stores returned, showing demo stores.</p>}
        </div>
        <label className="range-control">
          Radius {radius} km
          <input
            type="range"
            min="2"
            max="15"
            value={radius}
            onChange={(event) => setRadius(Number(event.target.value))}
          />
        </label>
      </div>
      {stores.length === 0 && <p className="empty-state small">No dark stores inside {radius} km. Increase the radius to continue.</p>}
      <div className="store-map">
        {stores.slice(0, 6).map((store, index) => (
          <span
            key={store.id}
            className={selectedId === store.id ? "is-selected" : ""}
            style={{ left: `${12 + index * 14}%`, top: `${28 + (index % 3) * 18}%` }}
            title={store.name}
          ></span>
        ))}
      </div>
      <div className="store-grid">
        {stores.map((store) => (
          <button
            key={store.id}
            className={`store-card ${selectedId === store.id ? "is-selected" : ""}`}
            onClick={() => onSelect(store)}
          >
            <span>{store.name}</span>
            <strong>{distanceKm(store, ux, uy).toFixed(1)} km</strong>
            <em>{Math.max(8, Math.round(distanceKm(store, ux, uy) * 5))} min ETA</em>
            <small>{store.replenishStrategyType?.toLowerCase()} replenishment</small>
          </button>
        ))}
      </div>
    </section>
  );
}
