# Product Service

Product Service owns the catalog and the Oracle data in the `PRODUCT_SERVICE`
schema. This document defines the v1 scope and proposed implementation
sequence, aligned with the current database design.

## V1 Scope

- Create, retrieve, update, and deactivate products.
- Retrieve a paginated catalog of active products.
- Manage product and category information and image metadata.
- Maintain one current price and currency per product.
- Validate requests and return consistent HTTP errors.
- Persist data using Spring Data JPA and Oracle.
- Prevent lost updates when multiple requests modify the same product
  concurrently.

### Out of Scope for V1

- Price history, price lists, promotions, or multiple prices per product.
- Image/file upload or download. Metadata and URLs will be stored; serving
  large files requires a later storage decision.
- Bulk product import/export. Before implementation, define the format, file
  limits, atomicity, and per-record error reporting.
- Redis caching, Kafka events, asynchronous processing, or calls to other
  services. Product Service will have no outbound dependencies in this phase.
- Authentication implementation. Administrative endpoints are for local use
  only while Auth Service is unavailable; they must be protected before being
  exposed outside the local environment.

## Data Model

The Liquibase migrations in `migrations/oracle` define these entities. The
`PRODUCTS` `VERSION` column is defined in the table-creation changeset, and the
seeds initialize it to `0`:

| Entity | Responsibility and relevant fields |
| --- | --- |
| `Product` | `id`, unique `sku`, name, description, category, price, currency, status, version, and timestamps |
| `Category` | `id`, unique `slug`, name, description, active indicator, and timestamps |
| `ProductImage` | `id`, product, image URL, alternative text, order, and primary-image flag |

Use Oracle numeric identity IDs and foreign keys only within the schema. Other
services will reference products by ID; they will not query or join these
tables directly.

Keep the current price in `Product` as a decimal (`BigDecimal` in Java). Do not
create a `Price` entity unless requirements emerge for history, multiple
currencies/prices, or scheduled prices. Validate nonnegative prices,
three-character currencies, and known statuses (`DRAFT`, `ACTIVE`, `INACTIVE`).
Verify that the category exists and is active when creating, reclassifying, or
activating a product. The public catalog will display active products only.

### Deletion Policy

`DELETE /api/v1/products/{id}` will deactivate the product (`INACTIVE`) instead
of physically deleting the row. This preserves the audit history and identity
referenced by future carts and orders. Administrative queries may still
retrieve inactive products; they will not appear in the public catalog.

## Proposed API

Use JSON and versioned endpoints. Never expose JPA entities directly.

| Operation | Endpoint | Result |
| --- | --- | --- |
| Create product | `POST /api/v1/products` | `201 Created`, response, and `Location` header |
| Retrieve/administer product | `GET /api/v1/products/{id}` | Product details |
| List/administer products | `GET /api/v1/products` | Filterable, paginated summaries; includes requested statuses |
| Update product | `PUT /api/v1/products/{id}` | Updated representation |
| Deactivate product | `DELETE /api/v1/products/{id}?expectedVersion={version}` | Soft delete and `204 No Content` |
| Retrieve catalog | `GET /api/v1/catalog/products` | Active summaries with pagination |
| Retrieve categories | `GET /api/v1/categories` and `GET /api/v1/categories/{id}` | Paginated active categories or details |
| Manage image metadata | `/api/v1/products/{productId}/images` | List, add, update, or delete images by URL |

Listings accept filters such as `name`, `sku`, `categoryId`, `status`,
`minPrice`, and `maxPrice`, in addition to `page`, `size`, and `sort`. The
default page size is 20 products and the maximum is 100. Allowed sort fields
are sortable scalar product properties and `category.name`; sorting by the CLOB
description or image collection is not allowed. The public catalog always
filters by `ACTIVE`, although administrative queries may request draft or
inactive products.

Operations that modify images receive `expectedProductVersion` as a query
parameter and force the product version to increment to detect concurrent
updates to the aggregate. Image endpoints manage metadata and URLs only; they
do not transfer files.

Suggested initial DTOs: `CreateProductRequest`, `UpdateProductRequest`,
`ProductResponse`, `ProductSummaryResponse`, and category/image DTOs as
needed. Apply Jakarta Bean Validation at the HTTP boundary, validate business
rules in the service as well, and retain Oracle constraints as the final
integrity safeguard.

## Inter-Service Communication

In this phase, the frontend/API Gateway will consume the catalog API; Product
Service will not call Inventory, Cart, Order, or any other service. Later, Cart
or Order may query the catalog over HTTP, never by reading the Oracle schema
directly. Order must retain a snapshot of the name/SKU/price applied to the
purchase: a future catalog change must not rewrite a historical order.
Inter-service calls/events and their resilience will be designed when those
flows are implemented.

## Concurrency and Transactions

Updates require optimistic control in the database: multiple requests or
service instances cannot coordinate through in-memory locks.

1. Define `PRODUCTS.VERSION` as `NUMBER(10)`, non-null, and defaulting to `0`
   in the table-creation changeset; explicitly initialize it to `0` in the
   seeds. To apply this change to a disposable local database, run `dropall`
   followed by `update`; do not modify changesets already applied in persistent
   environments.
2. Map the column with `@Version` in the JPA `Product` entity.
3. Include the version in `ProductResponse` and require the expected version
   when updating. A stale version must produce `409 Conflict`.
4. Also translate JPA/database optimistic-locking failures to `409 Conflict`:
   two requests may read the same version before either completes its update.
5. Keep product and image changes in a service transaction. Changes to image
   metadata must also validate or increment the product version so concurrent
   changes to the aggregate are not silently overwritten.

Spring singleton services must be stateless. Do not use `synchronized`,
`ReentrantLock`, or `ConcurrentHashMap` to protect persisted data: these
mechanisms do not coordinate multiple instances. Pessimistic locks are not
justified for normal catalog administration; reconsider them only in response
to demonstrated contention or an invariant that optimistic control cannot
protect.

CRUD does not require `CompletableFuture` or a custom executor. HTTP pool and
Hikari connection-pool capacity will be evaluated separately once measurable
load exists; size connections with the Oracle limit and all instances in mind,
not just one replica. Apply timeouts/retries/circuit breakers when there is a
specific remote dependency, not for local database operations.

Use `@Transactional` for service operations that modify data. Keep transactions
short, do not call other services inside them, and do not rely on self-invocation
to activate Spring's transactional proxies. SKU and primary-image uniqueness
will continue to be enforced by Oracle constraints.

## Responsibilities by Layer

Keep the initial implementation simple:

- `controller`: REST endpoints and HTTP DTOs.
- `service`: use cases, business rules, and transaction boundaries.
- `repository`: Spring Data repositories and paginated catalog queries.
- `entity`: JPA persistence model.
- `exception`: domain errors and centralized translation to HTTP.

Start with `Product`, `Category`, and `ProductImage` and their repositories.
Add specific queries for SKU, category/status, and the paginated catalog; do
not load complete lists.

Return validation errors as `400 Bad Request`, missing resources as
`404 Not Found`, and duplicate SKUs or stale versions as `409 Conflict`. Use
`@RestControllerAdvice` and `ProblemDetail` responses; do not reveal SQL, stack
traces, or internal messages to the client.

## Implementation Sequence

1. **Prepare persistence:** verify `VERSION` in the table-creation changeset
   and seeds, configure the connection as the `PRODUCT_SERVICE` schema owner,
   and verify the change against local Oracle. Keep credentials out of the
   repository.
2. **Implement persistence:** create entities and repositories, mapping
   existing constraints and `@Version` behavior.
3. **Implement use cases:** create, retrieve, update, list the catalog, and
   deactivate products, with validation, short transactions, category checks,
   and expected-version control.
4. **Expose the API:** add controllers, DTOs, filters/pagination, and
   centralized error handling.
5. **Verify:** add unit, web, and Oracle integration tests; then run the
   service and test the endpoints locally.

## Initial Tests

- **Service unit tests:** successful creation; missing product/category;
  duplicate SKU; invalid price/status; exclusion of inactive products from the
  catalog; deactivation without physical deletion.
- **MockMvc web tests:** request validation, status/`Location`, pagination
  limits, and `400`/`404`/`409` error formats.
- **Oracle integration:** mappings and constraints, filters/pagination,
  transaction rollback, and JPA optimistic locking.
- **Concurrency test:** two independent transactions read the same version and
  attempt an update. One must commit and the stale one must receive a conflict.
  Do not coordinate the test with `Thread.sleep`.

Unit tests with mocks do not demonstrate Oracle locking behavior. Keep the
optimistic-locking test as an integration test against Oracle; add
Testcontainers only if a reproducible integration environment is needed in CI.

## Completion Criteria

- API contract and validation implemented without exposing entities.
- Products and categories persisted in the Oracle `PRODUCT_SERVICE` schema.
- Paginated catalog that returns active products only.
- Updates detect stale versions across concurrent requests.
- Deactivation preserves the row and audit history.
- Unit, web, and Oracle integration tests cover the scenarios above.
- No service accesses Product Service tables directly.
- Administrative routes are not exposed outside the local environment until
  integrated with the platform authentication/authorization flow.

Data ownership, migration conventions, and the approved schema are documented
in [Database Planning and Design](../../../../../../docs/Planificaci%C3%B3n%20y%20dise%C3%B1o%20de%20bases%20de%20datos.txt)
and the [Database Implementation Plan](../../../../../../docs/plan-implementacion-base-de-datos.md).

## Code Coverage (Jacoco)

JaCoCo generates bytecode coverage reports for this service.

Run tests and generate the report for this service only:

```bash
mvn -pl api-parent/services/product-service verify
```

Or generate only the report after tests have run:

```bash
mvn -pl api-parent/services/product-service jacoco:report
```

To generate reports for all modules in the project, run from the repository root:

```bash
mvn verify
```

Reports:

- HTML (this service): `api-parent/services/product-service/target/site/jacoco/index.html`
- XML / CI (this service): `api-parent/services/product-service/target/site/jacoco/jacoco.xml`
- HTML per module: `<module>/target/site/jacoco/index.html`

Coverage is report-only; no thresholds are currently enforced. See
[the central testing standards](../../../../../../docs/testing-standards/testing-standards.md)
for coverage evaluation guidance.
