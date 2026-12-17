# Final Design Plan — Shopping Cart Platform

> Status: canonical design plan. Consolidates architecture and domain decisions
> derived from technical feedback and the approved data design.

## 1. Purpose and Sources

The platform is an incremental project for practicing the design, development,
testing, and operation of a distributed shopping flow. It must be functional,
while also providing opportunities to explain the technical decisions
identified in the feedback.

This plan consolidates:

- `../feedback/technical-interview-feedback.txt`: technical competencies and
  scenarios to practice.
- `../database-design-and-planning/Planificación y diseño de bases de datos.txt`
  and `../database-design-and-planning/plan-implementacion-base-de-datos.md`:
  data ownership, schemas, models, constraints, and approved migrations.
- `../testing-standards/testing-standards.md`: testing conventions, layers,
  Oracle Testcontainers, Liquibase, Mockito strict stubbing, and Maven execution.

This is the canonical plan for architecture, scope, and cross-service decisions.
The data documents remain the detailed specification for tables, fields,
constraints, and approved migrations; they are not alternative plans. This
document does not change that schema for the convenience of an interface.

## 2. Objectives and Limits

### Objectives

- Incrementally implement a store with authentication, catalog, inventory,
  cart, checkout, simulated payments, and notifications.
- Maintain clear domain boundaries and data ownership for each service.
- Practice validation, concurrency, idempotency, resilience, testing,
  performance, and safe large-file downloads.
- First build executable, verifiable increments; add infrastructure and
  abstractions when there is a use case for them.

### Limits

- Do not process real cards or financial transactions. Payment Service uses a
  simulated provider; an external provider in Sandbox will be evaluated
  separately.
- Do not create ACID transactions across services or directly access tables in
  another schema.
- Redis is a cache, never a source of truth.
- Do not store image blobs in Product Service; images are metadata and URLs
  until file storage is defined.
- Do not include a shared storage service or Kubernetes deployment in the first
  increment.

## 3. Target Architecture

```mermaid
flowchart LR
    UI[Angular / React] --> GW[API Gateway]
    GW --> AUTH[Auth Service]
    GW --> PROD[Product Service]
    GW --> INV[Inventory Service]
    GW --> CART[Cart Service]
    GW --> ORD[Order Service]
    GW --> PAY[Payment Service]
    ORD -->|REST: reserve / confirm / release| INV
    ORD -->|REST: request / query payment| PAY
    ORD -->|REST: read cart| CART
    PROD -. optional cache .-> REDIS[(Redis)]
    AUTH --> ADB[(Oracle AUTH_SERVICE)]
    PROD --> PDB[(Oracle PRODUCT_SERVICE)]
    INV --> IDB[(Oracle INVENTORY_SERVICE)]
    CART --> MDB[(MongoDB shopping_cart)]
    ORD --> ODB[(Oracle ORDER_SERVICE)]
    PAY --> PAYDB[(Oracle PAYMENT_SERVICE)]
    INV --> KAFKA[(Kafka)]
    ORD --> KAFKA
    PAY --> KAFKA
    KAFKA --> NOTIFY[Notification Service]
```

REST communication is reserved for responses required during the use case.
Kafka decouples business events and notifications. Order Service coordinates
checkout; Payment Service determines the payment outcome; Inventory Service
owns stock and reservations.

## 4. Responsibilities and Data Ownership

| Component | Responsibility | Persistence |
|---|---|---|
| API Gateway | Entry point, routes, initial JWT validation, and edge limits | None |
| Auth Service | Users, credentials, roles, permissions, and tokens | Oracle `AUTH_SERVICE` |
| Product Service | Categories, products, current prices, and image URLs | Oracle `PRODUCT_SERVICE` |
| Inventory Service | Stock, reservations, and idempotency; movements require explicit design | Oracle `INVENTORY_SERVICE` |
| Cart Service | Carts and their items | MongoDB `shopping_cart` |
| Order Service | Orders, commercial snapshots, and checkout coordination | Oracle `ORDER_SERVICE` |
| Payment Service | Payments and transactions with a simulated provider | Oracle `PAYMENT_SERVICE` |
| Notification Service | Event consumption and notification delivery | No database initially |

Each service is the exclusive owner of its data. There are no foreign keys, SQL
queries, or joins across service schemas. Cross-service references are logical
IDs validated through APIs/events when required by business rules. The legacy
`ecommerce` schema is not part of this application.

### Models Approved in the Data Design

- **Auth:** `USERS`, `ROLES`, `USER_ROLES`, `PERMISSIONS`,
  `ROLE_PERMISSIONS`, `REFRESH_TOKENS`.
- **Product:** `CATEGORIES`, `PRODUCTS`, `PRODUCT_IMAGES`.
- **Inventory:** `INVENTORY_STOCK`, `INVENTORY_RESERVATIONS`,
  `INVENTORY_RESERVATION_ITEMS`, `IDEMPOTENCY_KEYS`, `OUTBOX_EVENTS`,
  `INBOX_EVENTS`.
- **Cart:** `carts` collection, one active document per user, with embedded
  items.
- **Order:** `ORDERS`, `ORDER_ITEMS`, `ORDER_ADDRESSES`, `ORDER_HISTORY`,
  `IDEMPOTENCY_KEYS`, `OUTBOX_EVENTS`, `INBOX_EVENTS`.
- **Payment:** `PAYMENTS`, `PAYMENT_TRANSACTIONS`, `IDEMPOTENCY_KEYS`,
  `OUTBOX_EVENTS`, `INBOX_EVENTS`.
- **Notification/Gateway:** no business schema of their own in the first stage.

Oracle types, lengths, constraints, indexes, historical auditing, and seeds are
specified in the database design. Each subsequent change must use a new
migration; an applied changeset must not be edited.
The v1 design does not include a separate inventory-movement table; define and
approve one before promising a persisted movement history.

## 5. Security, Roles, and Catalog Visibility

- Auth Service authenticates users and issues JWTs. The Gateway and each
  protected service validate the token; authorization does not depend on the
  Gateway alone.
- `ADMIN` may administer and query authorized catalog statuses. `CUSTOMER` may
  query only `ACTIVE` products.
- The server applies visibility based on the authenticated identity/role. A
  customer cannot retrieve inactive products by sending `status=DRAFT` or
  `status=INACTIVE` as a parameter.
- `status` is a useful filter criterion for authorized administrative queries;
  there is no implicit default status when creating a product: the request
  declares the status.
- An inactive category cannot be assigned to a new product, used to
  reclassify a product, or used to activate a product.
- Credentials and keys are kept outside the repository. Passwords are stored
  as hashes; tokens and secrets are never written to logs.
- Test data must not enable real email delivery or real payments.

## 6. API, DTOs, and Validation

- Versioned JSON APIs under `/api/v1`; responses never expose JPA entities or
  internal documents.
- Controllers translate HTTP into use cases; services apply business rules and
  transactions. Request DTOs use Jakarta Bean Validation; errors are
  normalized by a central handler.
- Listings support typed filters, pagination, and bounded sorting. In Spring
  MVC, `@ModelAttribute` binds query parameters (`name`, `sku`, `categoryId`,
  `status`, `minPrice`, `maxPrice`) to `ProductFilter`; neither a `Map` nor an
  `ObjectMapper` is needed.
- Sort properties are allow-listed per resource. Arbitrary names supplied by
  the client are never used directly in a query. Page and size have defaults
  and a maximum size.
- Validation responses are `400`, missing resources `404`, and uniqueness or
  version conflicts `409`; SQL, stack traces, and internal details are not
  exposed.
- Product operations: create, retrieve, update, and deactivate (soft delete).
  `DELETE` changes the status to `INACTIVE`, preserves the row, and returns
  `204`. The expected version protects updates/deactivations from stale writes.
- Final catalog/admin routes will be established in the API contract; do not
  duplicate controllers for the same use case without a real difference in
  authorization or representation.

## 7. Concurrency, Transactions, and Queries

- Oracle uses short local transactions. `@Version` protects optimistic
  updates; the client receives a conflict for a stale version or concurrent
  locking.
- Images are part of the product aggregate: their changes validate the version
  and force `Product.VERSION` to increment. Oracle constraints guarantee at
  most one primary image.
- Inventory applies atomic updates that prevent negative stock; locks are
  chosen based on a measured invariant, not by default.
- Cart uses atomic Mongo operations with version/condition checks where
  appropriate.
- Critical retryable operations (checkout, reservations, payments) use
  persisted idempotency keys and replayable responses.
- Events: the business change and `OUTBOX_EVENTS` are committed together;
  consumers deduplicate with `INBOX_EVENTS`. At-least-once delivery is assumed.
- Checkout uses a Saga and compensations; payment timeouts are never blindly
  retried, and success/failure is never assumed without reconciling the state.
- JPA relationships remain `LAZY`; use `EntityGraph`, projections, or explicit
  queries for reads that need them. `EAGER` is not a general cure for N+1.
  `open-in-view` remains disabled.
- Spring singleton services are stateless. Do not protect persistent data with
  in-memory locks, `synchronized`, or concurrent maps.

## 7.b. Testing Architecture

See `../testing-standards/testing-standards.md` for the complete document.

### Testing Layers

| Layer | Responsibility | Database |
|------|-----------------|---------------|
| **Unit** | Pure logic, mappers, validators, utilities, specifications | No (mocks) |
| **Service** | Business rules, transactions, exceptions, optimistic locking | No (mocks) |
| **Controller** | HTTP contract, validation, status codes, security | No (MockMvc) |
| **Repository Integration** | Real JPA, constraints, indexes, Liquibase, Hibernate mapping, locking | Oracle Testcontainers |

### Key Decisions

- **Mockito strict stubbing** by default through `MockitoExtension`; `lenient()` is prohibited.
- **Real entities/DTOs** in tests; mocks only for external collaborators (repositories, mappers, external services).
- **Stubs per test**, not in `@BeforeEach` unless setup is genuinely shared.
- **`verifyNoInteractions()`** in negative tests to confirm downstream work is not performed after failure.
- **Oracle Testcontainers** with a pinned image (`gvenzl/oracle-free:23-slim-faststart`); never `latest`.
- **Real Liquibase** runs the master changelog with service contexts; Hibernate uses `ddl-auto: validate`.
- **No local Oracle fallback**: fail clearly if Docker is unavailable.
- **JaCoCo** runs in the `verify` phase; coverage is advisory, with no arbitrary thresholds.
- **Maven**: unit tests do not require Docker; integration tests do; `verify` runs all tests.

### Isolation

- Disposable Testcontainers database = primary isolation boundary.
- `@DataJpaTest` + transactional rollback per test.
- `saveAndFlush()` to force SQL execution and surface constraints in the test.
- Build test data within each test, with no shared state in `@BeforeEach`.

## 8. Product Import and Export

Efficient and secure downloads of large files are an explicit requirement from
the feedback. Import endpoints are considered a derived catalog-administration
capability and must share the same controls and limits.

### Export

- Administrative endpoint using `GET`, exporting authorized filter results to
  UTF-8 CSV; the final contract format remains subject to review.
- Stream the response progressively (`StreamingResponseBody` or an equivalent
  mechanism), without materializing the entire catalog in memory. Read in
  bounded batches, define a timeout, and close resources when complete or if
  the client cancels the download.
- The server generates the filename; send safe `Content-Type` and
  `Content-Disposition` headers. Do not accept client-supplied paths/filenames.
- Protect against CSV/formula injection when exporting values that begin with
  characters interpreted by spreadsheets.
- Export requires an administrative role; audit the actor, filters, and
  result without storing the entire file contents in logs.

### Import

- Administrative `POST multipart/form-data` endpoint; parse as a stream rather
  than loading the entire file into heap. Verify size, actual type/format,
  encoding, headers, columns, row count, and time limits.
- Validate each record using domain rules and Oracle constraints. Report the
  row/field and result without including secrets or internal details.
- The contract must decide whether import only creates or also updates by SKU,
  how categories are resolved (`slug` is recommended), and whether errors
  allow partial imports or roll back the batch.
- For bounded batches, use defined chunk processing and commits. For large
  volumes, use an asynchronous job with queryable status and shared/durable
  temporary storage; do not use local memory as staging between replicas.
- Limit concurrency and connections to avoid exhausting Hikari/Oracle; make
  the process idempotent or clearly return its result before retrying.
- Image-file uploads are out of scope: only URLs are imported.

Before implementing import, explicitly approve the format/columns, SKU policy,
categories, atomicity/errors, limits, and synchronous/asynchronous threshold.

## 9. Checkout and Distributed States

1. The authenticated user requests checkout; Order retrieves the cart and
   validates/recalculates the name, SKU, price, and currency snapshot.
2. Order creates a `PENDING` order with an idempotency key.
3. Inventory atomically reserves quantities; if it fails, Order cancels.
4. If the reservation succeeds, Order requests an idempotent payment from
   Payment.
5. A rejected payment releases the reservation and cancels the order.
6. An approved payment allows the reservation and order to be confirmed;
   subsequent failures are recovered/compensated, including a refund where
   applicable.
7. Events are published from the outbox; Notification consumes and deduplicates
   them.

Final states and transitions are documented alongside each service's
operations; a historical order is not modified when the catalog changes.

## 10. Technical Practice Derived from Feedback

The project must include verifiable exercises, not just dependencies:

- Java Core: ThreadLocal/cleanup, synchronization, atomics, executor,
  CompletableFuture, timeout, virtual threads according to the effective JDK,
  dumps, and profiling.
- Performance: Little's Law, latency/throughput, HTTP and Hikari pools,
  multi-instance deployments, and saturation diagnostics.
- Spring: proxy and transaction propagation, rollback/self-invocation,
  validation, security, N+1, and MockMvc/Oracle tests.
- MongoDB: atomic array updates, indexes, `explain`, aggregation, consistency,
  and transactions.
- Resilience: timeout, safe retry, circuit breaker, bulkhead, fallback,
  idempotency, Saga, and outbox.
- Angular: RxJS, lifecycle/unsubscriptions, OnPush/Signals, pagination and
  virtualization, security, and DevTools diagnostics. React remains a later
  frontend consuming the same contract.
- Operations: metrics/logs, Docker, CI/CD, probes, and Kubernetes once services
  are stable.

## 11. Decisions Requiring Approval Before Expanding Scope

1. CSV format and its schema/columns/versioning.
2. Create-only import versus upsert by SKU; handling of duplicate SKUs.
3. Atomicity, partial imports, and error-report format.
4. Size/row limits and when an import becomes an asynchronous job; shared
   staging technology.
5. Final HTTP route and authorization policies differentiated for
   administration and the CUSTOMER catalog.
6. Retention, access, and exposure of historical auditing, especially
   personal data.

Do not add real cards, image storage, Redis, Kafka, or asynchronous complexity
to local CRUD until the defined phase and use case require them.
