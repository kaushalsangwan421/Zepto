# Zepto-style Quick Commerce — LLD → Production System

This document maps the whiteboard design 1:1 to the codebase, then explains
every scalability/concurrency decision that turns a "clean OOD" answer into a
"can this person actually run this at scale" answer — which is the gap that
matters at a ~2 Cr TC bar in India (Staff/Senior SDE2→SDE3 level at a
product company, or an SDE-3/Staff bar at Amazon/Flipkart/Swiggy-style orgs).

## 1. Whiteboard → code mapping

| Whiteboard class | Code location | Notes |
|---|---|---|
| `Product` (`<<model>>`) | `model/Product.java` | JPA entity, Postgres |
| `ProductFactory` | `factory/ProductFactory.java` | validates + builds Product |
| `InventoryStore` (`<<abstract>>`) | `inventory/InventoryStore.java` | interface |
| `DBInventoryStore` | `inventory/DBInventoryStore.java` | Postgres-backed impl, row-level locking |
| `InventoryManager` | `inventory/InventoryManager.java` | adds Redis cache-aside on reads |
| `ReplenishStrategy` (`<<abstract>>`) | `replenish/ReplenishStrategy.java` | Strategy pattern |
| `ThresholdRepStrat` / `WeeklyRepStrat` | `replenish/*.java` | reactive (Kafka) vs scheduled (cron) trigger |
| `DarkStore` | `model/DarkStore.java` + `darkstore/DarkStoreManager.java` | store row + geo-search service |
| `DarkStoreManager` (`<<Singleton>>`) | `darkstore/DarkStoreManager.java` | Spring `@Service` singleton bean; Redis GEO index |
| `User`, `DeliveryPartner` (`<<model>>`) | `model/*.java` | JPA entities |
| `Cart` | `dto/CartDto.java` + `service/CartService.java` | **Redis-backed, not JPA** — see §3 |
| `Order` | `model/Order.java`, `model/OrderItem.java` | JPA entities, idempotency key indexed unique |
| `OrderManager` (`<<Singleton>>`) | `service/OrderService.java` | Spring `@Service` singleton bean |

**Why Spring `@Service` satisfies "Singleton" better than a hand-rolled one:**
a manually-written `getInstance()` singleton fights dependency injection,
is awkward to mock in tests, and needs its own thread-safety handling for
lazy init. A Spring-managed bean is already exactly one instance per
application context, is constructor-injected everywhere, and is trivially
mockable — same guarantee, less risk.

## 2. Request flow: placing an order

```
React → POST /api/v1/orders {userId, darkStoreId, idempotencyKey}
  → OrderService.placeOrder()
      1. IdempotencyService: Redis SETNX on idempotencyKey (reject dup instantly)
      2. For each cart line item:
           InventoryService.deductStock(darkStoreId, sku, qty)
             a. Redisson distributed lock: lock:inventory:{darkStoreId}:{sku}
             b. DB transaction: SELECT ... FOR UPDATE + qty check + decrement (@Version)
             c. optimistic-lock retry (bounded, 3 attempts) as a fallback
             d. if resulting qty <= reorderThreshold → publish replenish.trigger
      3. Persist Order row (Postgres, ACID)
      4. Publish order.placed to Kafka (partitioned by darkStoreId)
      5. Clear cart (Redis)
  ← 200 OK { orderId, status: CONFIRMED, total }

Kafka consumers (separate consumer groups, scale independently):
  - order-fanout-group  → NotificationService (async, deduped) + DeliveryDispatchService (idempotent)
  - replenish-group     → ReplenishStrategyResolver → Threshold/WeeklyReplenishStrategy
```

## 3. Database choice — polyglot persistence, justified per access pattern

| Data | Store | Why |
|---|---|---|
| Products, Inventory, Orders, Users | **PostgreSQL** | Needs ACID: money and stock counts must never be lost or double-counted. Relational integrity (FK from OrderItem→Product) matters. Read-after-write consistency needed on checkout. |
| Cart | **Redis** (key `cart:{userId}`, TTL 24h) | Mutated on almost every product-page interaction; most carts are abandoned. Writing every add/remove to Postgres burns write IOPS on throwaway data. Redis gives O(1) ops and free expiry for abandoned carts. |
| Product catalog reads | **Redis (cache-aside)** in front of Postgres | Catalog browsing is the highest-QPS read path and tolerant of a few seconds' staleness; TTL 30s keeps it self-healing. |
| Dark-store proximity search | **Redis GEO** (`GEOADD`/`GEORADIUS`), mirrored from Postgres on write | Looping over every store computing Euclidean distance is O(n) per request and doesn't survive scale. Redis GEO turns "stores within 5km" into a sub-millisecond geohash range query. |
| Distributed lock | **Redis (Redisson)** | Needs to be visible across every service replica, not just one JVM. |
| Idempotency keys, notification dedup | **Redis SETNX** | Cheap atomic "have I seen this before," short-lived by nature. |

**This is the actual interview answer** to "what database would you use" —
not "Postgres" or "MongoDB" as a single blanket choice, but a justified
per-access-pattern decision. A senior candidate is expected to say *why*,
including the write-amplification argument for keeping Cart out of Postgres.

## 4. Concurrency — preventing overselling under real load

The whiteboard doesn't show this, but it's the single most-probed area at
this level: **"two users buy the last unit of milk from the same dark store
at the same millisecond — what happens?"**

Layered defense, cheapest-first:

1. **Redis distributed lock** (`Redisson`, key = `lock:inventory:{darkStoreId}:{sku}`)
   serializes concurrent checkouts for the same item at the same store,
   cluster-wide (not just within one JVM — this is why `synchronized` alone
   is wrong once you have >1 replica). Lock granularity is per (store, sku),
   *not* per store or global, so unrelated SKUs and unrelated stores never
   block each other — this is what keeps throughput high under load.
   Lease time (5s) auto-releases the lock if the holder crashes mid-transaction,
   preventing a deadlocked SKU.

2. **Optimistic locking** (`@Version` on `Inventory`) is the DB-level backstop:
   if the Redis lock lease expired early (long GC pause) or was bypassed
   (an ops script writing directly to the DB), two transactions racing on
   the same row will not both succeed — one gets
   `OptimisticLockingFailureException` and is retried with bounded backoff.

3. **`SELECT ... FOR UPDATE`** inside the transaction is a second, cheap
   layer under the lock — normally uncontended because the Redis lock has
   already serialized access, so it costs almost nothing in the common case.

4. **Idempotency keys** (Redis SETNX, unique DB index as final guarantee)
   stop a retried "Place Order" click or a redelivered Kafka message from
   creating two orders for one checkout.

5. **Bulkhead thread pools**: notification dispatch and delivery-partner
   fan-out run on a *separate* bounded executor (`AsyncConfig`), not on
   Tomcat's request-handling threads or the Kafka consumer thread — so a
   slow SMS provider can never starve order processing or stall partition
   consumption.

This is "multithreading" done correctly for a distributed system: the goal
isn't sprinkling `Thread` or `synchronized` everywhere, it's identifying
*which* resource is actually contended (inventory rows) and applying the
narrowest possible lock, while keeping unrelated work (notifications, delivery
assignment) on independent async paths so nothing serializes unnecessarily.

## 5. Kafka — why, and how it scales

- **Decoupling**: checkout latency shouldn't depend on how slow the SMS
  provider or the delivery-dispatch logic is. `order.placed` is published
  *after* the DB commit; consumers react asynchronously.
- **Partitioning**: topics are partitioned (6 by default) keyed by
  `darkStoreId` — all events for one store land on one partition (in-order
  processing per store), while different stores spread across partitions/
  consumers for parallelism. Add more backend replicas → more consumers in
  the same group → Kafka auto-rebalances partitions → more parallel
  throughput, no code change.
- **Producer idempotence** (`enable.idempotence: true`, `acks: all`) stops
  producer-side retries from duplicating messages on the wire; consumer-side
  idempotency (above) covers the remaining "redelivered after rebalance" case.
- **replenish.trigger** decouples "detected low stock" from "actually
  restocked" — a slow warehouse-side replenishment flow never adds latency
  to the checkout path that detected the threshold breach.

## 6. Horizontal scalability checklist (what's implemented vs. what's next)

Implemented in this project:
- Stateless backend (all session/cart state in Redis, not in-memory) → any
  replica can serve any request → `docker-compose.yml` runs 2 replicas
  behind an nginx load balancer as a working demo of this.
- Kafka consumer groups for parallel event processing.
- Redis GEO instead of O(n) distance scans.
- HikariCP connection pool sized per replica, not per-thread-unbounded.
- Cache-aside catalog reads to shed DB read load.
- `@Async` bulkhead pool to isolate slow I/O from request/consumer threads.

What you'd add next at real "millions of DAU" scale (say this explicitly in
an interview — showing you know the next three moves matters more than
pretending this one repo is infinite-scale already):
- **DB sharding** of `inventory`/`orders` by `darkStoreId` once a single
  Postgres primary's write throughput becomes the bottleneck; each
  region/city cluster of dark stores could live on its own shard.
- **Read replicas** for Postgres to take catalog/analytics reads off the
  primary entirely.
- **Kafka replication factor 3** across brokers (this repo runs replication
  factor 1 for a single-broker local demo — flagged in `application.yml`).
- **Redis Cluster** instead of single-node Redis, once lock/cache traffic
  outgrows one node.
- **Rate limiting / API gateway** (e.g. Bucket4j or a gateway like Kong) in
  front of the order-placement endpoint to protect against flash-sale-style
  traffic spikes.
- **Circuit breakers** (Resilience4j) around the Kafka publish and Redis
  calls so a downstream outage degrades gracefully instead of cascading.
- **CQRS-style separation** of the write path (order placement) from a
  denormalized read model (order history, dashboards) once reporting queries
  start competing with OLTP traffic.

## 7. What a ~2 Cr TC interview loop is actually testing

At this compensation band the bar isn't "did you draw the right boxes" —
it's whether you can defend every arrow with a trade-off. Concretely, be
ready to be pushed on:
- Why Redis lock *and* optimistic lock, not just one (answered in §4).
- What happens if Redis itself goes down mid-checkout (answer: the lock
  acquisition fails fast → `503` to the client with a retry hint, rather
  than silently allowing an unlocked race — see `LockAcquisitionException`
  handling in `GlobalExceptionHandler`).
- Back-of-envelope math: at 10K orders/sec peak, how many partitions,
  how many DB connections, how big should the Hikari pool be relative to
  Postgres's `max_connections` across N replicas (pool_size × replica_count
  must stay under Postgres's connection ceiling — this is a common trap).
- What "exactly-once" actually means here (it doesn't — this system is
  built for **at-least-once delivery + idempotent consumers**, which is the
  honest, correct answer; claiming true exactly-once semantics is a red flag
  to a strong interviewer).

## 8. Running it

```bash
docker compose up --build
# Backend load-balanced across 2 replicas: http://localhost:8090
# Frontend:                                http://localhost:3000
```

Seed a dark store and a product via the API, then use the UI to browse,
add to cart, and check out — inventory decrements go through the full
lock → transaction → optimistic-retry path described above.
