# Zepto-style Quick Commerce

A production-shaped implementation of the dark-store quick-commerce LLD
(Product / InventoryStore / InventoryManager / DarkStore / DarkStoreManager /
ReplenishStrategy / Order / OrderManager, etc.) — see **DESIGN.md** for the
full architecture writeup, whiteboard-to-code mapping, concurrency model,
and database choices.

## Stack
- **Backend**: Spring Boot 3 (Java 17), PostgreSQL, Redis (cache + cart +
  distributed locks + geo search), Redisson, Kafka
- **Frontend**: React (Cart context, product browsing, checkout)
- **Infra**: Docker Compose (2 backend replicas behind nginx, Kafka +
  Zookeeper, Postgres, Redis)

## Quickstart

```bash
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend (load-balanced): http://localhost:8090
- Backend replica 1 direct: http://localhost:8080
- Backend replica 2 direct: http://localhost:8081



## Key API endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/darkstores/nearby?x=&y=&maxDistanceKm=` | Redis GEO nearby search |
| GET | `/api/v1/darkstores/{id}/products` | Catalog (Redis cache-aside) |
| GET | `/api/v1/darkstores/{id}/products/{sku}/stock` | Live stock check |
| GET/POST | `/api/v1/users/{id}/cart` / `/cart/items` | Redis-backed cart |
| POST | `/api/v1/orders` | Place order (idempotent, lock-protected) |

## Project layout

```
backend/   Spring Boot service (see DESIGN.md §1 for class-by-class mapping)
frontend/  React app
docker-compose.yml
nginx-lb.conf
DESIGN.md  Full architecture + interview-framing writeup
```
