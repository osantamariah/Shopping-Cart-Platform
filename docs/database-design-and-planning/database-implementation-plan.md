# Database Implementation Plan

## Goal

Implement and verify Oracle and MongoDB persistence in small, reviewable increments. This document describes the execution workflow; the approved entities, fields, constraints, and indexes remain in [Database Planning and Design.txt](./Planificaci%C3%B3n%20y%20dise%C3%B1o%20de%20bases%20de%20datos.txt).

Docker Compose is out of scope for this stage. The current Oracle and MongoDB containers are sufficient. Kafka and Redis are not required to run database migrations.

## Ownership and migration tools

### Oracle

- Keep the Maven module `migrations/oracle` as the Liquibase project for Oracle, separate from MongoDB migrations.
- Keep the Oracle changelogs in that module, organized by service.
- Assign each Oracle service its own user/schema: `AUTH_SERVICE`, `PRODUCT_SERVICE`, `INVENTORY_SERVICE`, `ORDER_SERVICE`, and `PAYMENT_SERVICE`.
- Maintain a single `changelog-master.xml` that directly includes the table changelogs for all five services.
- Tag each changeset with its service context.
- Do not create changesets without a context: Liquibase executes them even when a service context is selected.
- Run the same master as the owner of the selected schema. A single master does not imply a single database user or a single Liquibase history.
- Select the user and context with one of the Maven profiles: `auth-service`, `product-service`, `inventory-service`, `order-service`, or `payment-service`.
- Read the password from the `DB_PASSWORD` environment variable; do not store credentials in the POM.
- Do not bind database updates to the normal Maven build lifecycle. Migrations require an explicit Liquibase execution.

### MongoDB

- Cart Service owns its MongoDB database and migration history.
- Keep `migrate-mongo`, its configuration, and versioned JavaScript migrations in `migrations/mongodb/`, separate from the Oracle module and the future Cart Service application.
- Explicitly run migrations from `migrations/mongodb/`; do not run them automatically when the application starts.
- Liquibase will not manage MongoDB.

## Oracle provisioning and migration sequence

1. Connect to the local `FREEPDB1` service with an administrative account and run `migrations/oracle/scripts/create_schemas.sql` locally. This file contains development credentials and is excluded from the repository.
2. The script creates each service user. In Oracle, creating the user also creates a schema with the same name.
3. Keep the bootstrap account separate from the Liquibase account. Use `SYSTEM` only to provision users/schemas; Liquibase connects as the owner of the single schema it will migrate.
4. Run the single master changelog through the service profile. The profile selects the owning account and context to filter changesets. Maintain a separate Liquibase history in each schema.
5. Before applying changes, review the pending changes and generated SQL. Apply and verify migrations against the local Oracle container.
6. Set `DB_PASSWORD` in the local session before using the plugin. The POM has no default passwords. Never use `SYSTEM` as the migration account.

Liquibase maintains its own control tables, such as `DATABASECHANGELOG`, in each schema it migrates. These are normal migration-history metadata, not business tables; do not delete them while that history is in use. An initial run of `liquibase:validate` may initialize this metadata, but it does not apply business changesets.

Standard table, key, and index changes will use native Liquibase XML elements. Reserve `<sql>` for operations that the Liquibase XSD cannot adequately represent: explicitly named `CHECK` constraints and the expression-based unique index on `PRODUCT_IMAGES`.

PowerShell example to check Product Service status (does not apply changes):

```powershell
$env:DB_PASSWORD = "PRODUCT_SERVICE"
mvn liquibase:status -Pproduct-service
Remove-Item Env:DB_PASSWORD
```

Run the commands from `app/backend/shopping-cart-api/migrations/oracle`. For another schema, use its user password and the corresponding profile.

The five service users can be provisioned together, but each service's tables and changesets will be implemented incrementally after its v1 model is reviewed. No cross-schema foreign keys or permissions are needed.

## MongoDB migration sequence

1. Keep the MongoDB runner separate from the Oracle project and the future Cart Service Spring Boot application, under `app/backend/shopping-cart-api/migrations/mongodb`.
2. Install `migrate-mongo` in that directory and configure the local MongoDB URI in `migrate-mongo-config.js`. Keep credentials or URIs for other environments out of the repository.
3. Add an initial migration for the `carts` collection in the `shopping_cart` database and its approved indexes, including the unique `userId` index that maintains one active cart per user.
4. Check migration status, apply migrations to the existing MongoDB container, and verify the collection, indexes, and migration history.
5. Keep future collection, index, and validation changes in new versioned migrations. Do not modify an already-applied migration to represent a new change.

Run the commands from `app/backend/shopping-cart-api/migrations/mongodb` and check status before applying changes:

```powershell
npm install
npm run migration:status
npm run migration:up
```

The configuration selects the `shopping_cart` database. `migration:status` only checks the history; `migration:up` applies pending changes. The initial migration creates the `carts` collection when it creates the unique `userId` index. Do not run a rollback without reviewing its effect.

## Initial scope and completion criteria

The initial scope includes the approved v1 models for the five Oracle schemas (`AUTH_SERVICE`, `PRODUCT_SERVICE`, `INVENTORY_SERVICE`, `ORDER_SERVICE`, and `PAYMENT_SERVICE`) and Cart Service's MongoDB `shopping_cart` database.

Implementation will proceed incrementally: the Oracle master changelog will run with each profile/owner to apply only changesets for its context; MongoDB migrations, logically owned by Cart Service, will run from `migrations/mongodb` with migrate-mongo. The complete scope does not imply a single connection or automatic execution during the build.

The database project will be ready for application development when:

- The Maven module `migrations/oracle` can run and verify Liquibase migrations for all five Oracle schemas, using the corresponding owner account for each.
- Oracle bootstrap and Liquibase migration responsibilities are documented and kept separate.
- The Cart Service `migrate-mongo` workflow from `migrations/mongodb` is documented, and the initial migrations for the `shopping_cart` database are verified against the local container.
- Oracle and MongoDB migrations have been tested against the local containers and support checking for pending changes.
- No real passwords or administrative credentials are versioned.
- Normal Maven builds do not unexpectedly connect to Oracle or modify a database.

The initial migrations will cover the approved structures for all persistent services without adding seeds or application behavior prematurely. Redis, Kafka event delivery, and Docker Compose will be introduced in their corresponding phases.
