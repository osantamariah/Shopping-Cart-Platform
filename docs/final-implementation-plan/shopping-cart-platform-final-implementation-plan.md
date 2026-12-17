# Final Implementation Plan — Shopping Cart Platform

> Status: consolidated roadmap for incrementally implementing the final design.
> Each phase must compile, pass tests, and produce an executable increment.

## 1. Purpose and Execution Rules

This plan turns the final design and technical feedback into small deliverables.
Priorities are functional correctness, a clear contract, data integrity,
testing, security, and then scalability. Do not implement all patterns or all
infrastructure at once.

**Testing standards**: see `../testing-standards/testing-standards.md` for
JUnit 5, Mockito (strict stubbing), test layers, Oracle Testcontainers,
Liquibase, Maven execution, and coverage conventions.

Rules:

- Before each increment, confirm scope and contract; do not invent fields or
  transitions while coding.
- Modify schemas only through versioned migrations. Never edit an applied
  changeset or bind `liquibase:update` to the normal build.
- Keep secrets out of Git and separate by service/schema.
- Build and test in small steps; verify success and negative cases.
- Do not make remote calls inside a database transaction.
- Do not use `@Async`, custom executors, in-memory locks, or generic retries
  without a defined use case, limits, and failure strategy.
- Keep the feedback and data-design documents as traceability inputs; reflect
  newly approved decisions in the two final plans before changing contracts.

## 2. Observed State and Repository Scope

At the time this plan was consolidated:

- The Maven backend is under `app/backend/shopping-cart-api` and uses Java
  release 27 and Spring Boot 4.2.0 according to the current POMs.
- Code exists for `product-service` and `api-gateway`; the Product module
  compiles. The other services are defined in the plan and/or Maven parent,
  but their implementation directories were not yet present in the inspected
  tree.
- `migrations/oracle` contains per-service changelogs, and
  `migrations/mongodb` contains the Cart runner; verify the actual state of
  each schema before applying changes.
- Product has entities, DTOs, mappers, filters, specification, and services in
  progress; the controller, import/export, integrated security, and acceptance
  tests must be completed/validated before it is considered finished.
- Angular/React frontend projects are planned in the repository; integration
  follows stabilization of backend contracts.

This state is a baseline, not a claim that all modules are ready. Revalidate it
at the start of each phase.

### Current Code Coverage of Feedback

The final plans include feedback as implementation and practice objectives,
but that does not mean the application already covers every topic. In the
reviewed repository state:

| Feedback topic | Code status |
|---|---|
| Product CRUD, validation, DTOs, filters, pagination, and Oracle persistence | Partial/in progress; module compiles, but acceptance tests and integrated authorization are missing |
| Optimistic concurrency | Partial in Product through `@Version`; real concurrent conflicts still need testing |
| Safe streaming of large files | Pending; export is not yet implemented |
| Product import | Pending and derived from the file requirement; contract approval is required |
| Authentication, JWT, and role-based authorization | Pending in services; required before exposing administrative routes |
| Redis and cache consistency | Pending |
| Advanced MongoDB and Cart Service | Pending |
| Inventory, Order/Checkout, and Payment | Pending |
| Kafka, Inbox/Outbox, and Notification | Pending |
| MockMvc, Testcontainers, WireMock, and load/concurrency tests | Pending verification/implementation for the feedback scenarios |
| Angular/RxJS, frontend security, and UI performance | Outside the inspected backend modules; validate in the frontend projects |
| Production diagnostics, profiling, Docker/CI/CD/Kubernetes | Pending |

Therefore, the current code does not yet cover all feedback. This matrix
prevents confusing documented coverage with implemented functionality and
must be updated with each phase, after inspecting code and running its tests.

## 3. Phase Sequence

### Phase 0 — Freeze the Design and Prepare the Environment

- Review the two final plans; record pending decisions as blockers before
  developing dependent functionality.
- Confirm the effective JDK/Maven, reactor modules, and build/test commands.
- Review migrations with `status`, `validate`, and generated SQL; do not run
  `dropAll` against persistent data.
- Confirm Oracle schema owners, Liquibase profiles, and local variables;
  separate administrative credentials from service credentials.
- Define API/error contracts, naming, OpenAPI if adopted, logging, and basic
  health/readiness.

**Exit criteria:** reproducible baseline build, documented local environments,
and reviewed models and schema changes.

### Phase 1 — Complete Product Service (Local Administration)

- Complete product CRUD, active category, image URLs, DTOs, validation,
  mapper, `name/sku/categoryId/status/minPrice/maxPrice` filters, Specification,
  and paginated responses.
- Ensure optimistic versions, soft delete, SKU uniqueness, active categories,
  and a single primary image.
- Validate the sort allow-list and pagination limits in the service; avoid N+1
  with specific EntityGraphs/projections.
- Keep administrative endpoints limited to the local environment while Auth
  is not integrated; do not expose them externally without protection.
- Define the import/export contract before coding: CSV/encoding, columns,
  create/upsert, categories, atomicity/errors, limits, asynchronous jobs, and
  staging. Do not invent behavior.
- Implement export only after approval: `GET`, admin authorization, consistent
  filters, batch streaming, bounded memory, safe filename, CSV injection
  protection, cancellation/timeouts, and large-file tests.
- Implement import only after approval: `POST multipart`, streaming parser,
  per-row validation, limits, batch commits or durable job according to the
  decision, idempotent result, and error report.

**Unit and service tests (see `../testing-standards/testing-standards.md`):**
- Service tests: create/read/update/deactivate, stale versions (optimistic lock),
  duplicate SKU, inactive category, sort/pagination validation, N+1.
- Mapper tests: toEntity, toResponse, toSummary, updateEntity.
- Specification/Filter tests: combined filters, pagination, sorting.
- Utility tests: SortValidationUtils (existing), ResponseUtils.
- Controller tests (MockMvc): CRUD endpoints, validation, error codes.
- No `lenient()`; stubs per test; real entities; `verifyNoInteractions` in negative tests.

**Repository integration tests (Oracle Testcontainers):**
- CategoryRepository: findBySlug, findByActive, pagination, unique slug constraint.
- ProductRepository: findBySku, findByCategory, Specification queries, unique SKU, optimistic lock.
- ProductImageRepository: findByProductIdAndIsPrimary, primary image constraint.
- Liquibase: master changelog with `product-service` context; Hibernate `validate`.

**Exit criteria:** stable product contract traceable to the Oracle model.

### Phase 2 — Auth Service and Catalog Authorization

- Implement users/roles/permissions, secure hashing, access/refresh tokens,
  expiration, renewal, and revocation according to the approved model.
- Protect routes with JWT and authorities. Implement `ADMIN` and `CUSTOMER`;
  the Gateway does not replace service authorization.
- Integrate authorization with Product Service: administrators may query
  permitted statuses; CUSTOMER may query only `ACTIVE`, even when attempting
  to change the query.
- Test login, invalid/expired tokens, renewal/revocation, allowed/denied access,
  and persistence.
- Never log passwords/hashes/tokens; limit audit fields.

**Exit criteria:** identity usable to protect endpoints and test role-based
visibility. Do not make payments or invoke Auth on every protected request.

### Phase 3 — Inventory Service

- Create/update stock and query availability.
- Design reservation, confirmation, and release using atomic operations that
  prevent negative inventory.
- Apply optimistic locking or database-backed conditional locking, including
  real concurrency from separate transactions.
- Implement idempotency keys and inbox/outbox. Do not add a movement table
  until its model and rules are approved.
- Ensure logical product references are resolved through APIs/contracts; do
  not query `PRODUCT_SERVICE`.

**Tests:** two buyers competing for the last units, duplicate reservation,
retry, release/confirmation, and failure midway through an operation.

### Phase 4 — Cart Service (MongoDB)

- Implement one active cart per user, item retrieval/update, quantities, and
  subtotal using the approved model.
- Use `$set`, `$inc`, atomic array operations, positional filters, and
  appropriate indexes; avoid reading and rewriting the entire document when
  unnecessary.
- Measure queries with `explain()`/`executionStats`; define item limits and
  price rules (the authoritative price is validated at checkout).
- Test duplicates, concurrent operations, conditional concurrency, and
  idempotency according to the contract.

### Phase 5 — Order Service and Checkout

- Create idempotent orders with SKU/name/price/currency and address snapshots;
  do not rely on the catalog to rewrite history.
- Coordinate the Saga: cart -> PENDING order -> reservation -> payment ->
  confirmation; persist states that allow resumption/reconciliation.
- Implement compensations: a rejected payment releases inventory and cancels;
  an approved payment followed by a later failure requires recovery/refund.
- Use `IDEMPOTENCY_KEYS`, `INBOX_EVENTS`, and `OUTBOX_EVENTS` transactionally.
- Timeouts do not automatically mean failure: check status before repeating an
  action.

**Exit criteria:** reproducible checkout flow verifiable at every failure
point, without distributed ACID transactions.

### Phase 6 — Payment Service

- Implement payment request/query, transactions, and states in Oracle.
- Simulated provider with approval, rejection, insufficient funds, timeout,
  and technical-error outcomes; do not use real PAN/card data.
- Protect charges from repetition with persistent idempotency and request
  hashing; account for unknown outcomes and reconciliation.
- Implement outbox/inbox/events and define refunds as compensation.

### Phase 7 — Events and Notification Service

- Define versioned event contracts, partition keys, topics, consumer groups,
  offsets, and retention policy.
- Publish only from Outbox; make consumers idempotent with Inbox where
  persistent deduplication is required.
- Configure bounded retries, backoff, and a Dead Letter Topic; do not block an
  HTTP transaction while waiting for notifications.
- Implement notifications only for approved events; do not send real emails in
  tests; control duplication and message buildup.

### Phase 8 — API Gateway and Frontends

- Consolidate public/protected routes, limits, and local JWT validation; keep
  domain authorization in each service.
- Angular consumes stable contracts: auth, catalog, cart, checkout, orders,
  and payment results. Use pagination/virtualization for large tables, search
  cancellation, and safe token handling.
- Test RxJS (`switchMap`, `concatMap`, etc.) according to semantics, lifecycle,
  `AsyncPipe`/`takeUntilDestroyed`, OnPush/Signals, XSS/CSRF/CORS, and interceptors.
- React is a later client of the same contract, not another backend.

### Phase 9 — Redis and Measured Performance

- First establish a baseline for latency, throughput, queries, and pool usage.
- Add Redis for justified reads (initially catalog/products) with TTL, key
  design, and invalidation on product/price/status changes.
- Define behavior when Redis is unavailable and consistency across instances.
  The database remains the source of truth.
- Test stale values, invalidation, cache stampedes, and recovery.

### Phase 10 — Observability, CI/CD, and Deployment

- Add structured logs with correlation/trace IDs, metrics, and traces without
  PII, tokens, or sensitive data.
- Measure HTTP/SQL times, Hikari pool, threads/heap/GC usage, Kafka consumption,
  and Outbox/Inbox lag; prepare HTTP 500 diagnostics, thread/heap dumps, and
  profiling.
- Size HTTP executors and Hikari using concurrency, latency, throughput,
  Little's Law, Oracle limits, and total replica count; do not indiscriminately
  increase pools.
- Add Dockerfiles and a CI pipeline; then Compose for local environments and
  Kubernetes/Helm, Secrets/ConfigMaps, readiness/liveness, and `kubectl`
  diagnostics.

## 4. Cross-Cutting Testing Strategy

See `../testing-standards/testing-standards.md` for the complete conventions
document. Per-service summary:

1. Unit tests for relevant domain rules and mappers.
2. Repository tests against the real engine when dialect, transactions,
   constraints, or locking matter (Oracle Testcontainers, real Liquibase).
3. MockMvc web tests: contract, validation, roles, status codes, errors, and
   pagination.
4. Remote client integration using WireMock or a simulated server.
5. Concurrency tests with independent transactions and without `sleep` as a
   synchronization mechanism.
6. Failure, retry, duplicate, timeout, rollback, and recovery tests.
7. Incremental build/test of the affected module before expanding to the whole
   reactor.

Key points (see standards for details):
- Mockito strict stubbing by default; no `lenient()`.
- Real entities and DTOs in tests; mocks only for external dependencies.
- `verifyNoInteractions()` in negative tests to confirm downstream suppression.
- Oracle Testcontainers with pinned image (`gvenzl/oracle-free:23-slim-faststart`).
- Liquibase runs the real master changelog with service contexts.
- No local Oracle fallback; fail clearly if Docker is unavailable.
- JaCoCo in the `verify` phase; coverage is advisory, with no arbitrary thresholds.

A test with mocks is not evidence of Oracle locking or MongoDB atomicity.

## 5. Global Definition of Done

- Every endpoint has a documented contract, authorization, DTO, validation,
  and error behavior.
- Persistence respects the schema and migrations owned by the service.
- Listings are paginated; large queries and downloads use bounded memory.
- Concurrency/idempotency are demonstrated with appropriate tests.
- No service reads/writes another service's database.
- Relevant builds and tests pass; pre-existing failures are distinguished
  from those introduced by the phase.
- Critical operations are observable and recoverable without exposing
  sensitive data.
- The increment runs locally and its instructions are kept up to date.

## 6. Feedback Traceability

| Feedback | Practice/deliverable |
|---|---|
| Java Core, concurrency, ThreadLocal, and async | Exercises with lifecycle, contention, timeouts, and diagnostics; async only for tasks with a clear use case |
| Pools, Hikari, Little's Law, and performance | Measurement/load scenarios in Phases 9–10 |
| Circuit breaker, retry, bulkhead, timeout | Remote clients in Order/Inventory/Payment with idempotent retry |
| Idempotency, locking, Saga, and Outbox | Inventory, Order, Payment, and consumers |
| Safe streaming of large files | Product export; bounded memory, auth, headers, CSV injection, cancellation, and volume tests |
| Spring, transactions, N+1, tests | Each vertical slice and its test gates |
| MongoDB CRUD, updates, arrays, explain, aggregation | Cart phase |
| Redis caching and consistency | Phase 9, after the baseline |
| Angular/RxJS, performance, and security | Phase 8 |
| Docker, Jenkins/CI, Kubernetes | Phase 10 |
| Code challenge and autonomy | Read the contract, implement incrementally, compile, and test success/error scenarios in each phase |

## 7. Consolidated Sources

- `../feedback/technical-interview-feedback.txt`
- `../feedback/comparacion-cv-vs-linkedin.txt`
- `../database-design-and-planning/Planificación y diseño de bases de datos.txt`
- `../database-design-and-planning/plan-implementacion-base-de-datos.md`
- Code and POMs under `../../app/backend/shopping-cart-api/` (state as of this
  plan's review).
