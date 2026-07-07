import axios from "axios";

const API_BASE = process.env.REACT_APP_API_BASE || "http://localhost:8080/api/v1";

const client = axios.create({ baseURL: API_BASE, timeout: 8000 });

export const api = {
  getNearbyStores: (x, y, maxDistanceKm = 5) =>
    client.get("/darkstores/nearby", { params: { x, y, maxDistanceKm } }).then(r => r.data),

  getProducts: (darkStoreId) =>
    client.get(`/darkstores/${darkStoreId}/products`).then(r => r.data),

  getProductStock: (darkStoreId, sku) =>
    client.get(`/darkstores/${darkStoreId}/products/${sku}/stock`).then(r => r.data),

  getCart: (userId) =>
    client.get(`/users/${userId}/cart`).then(r => r.data),

  addToCart: (userId, sku, qty = 1) =>
    client.post(`/users/${userId}/cart/items`, { sku, qty }).then(r => r.data),

  getCartTotal: (userId) =>
    client.get(`/users/${userId}/cart/total`).then(r => r.data),

  placeOrder: (userId, darkStoreId, idempotencyKey) =>
    client.post("/orders", { userId, darkStoreId, idempotencyKey }).then(r => r.data),
};

export default api;
