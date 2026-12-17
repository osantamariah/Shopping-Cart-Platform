# Testing Standards — Shopping Cart Platform

> This document defines the testing conventions, architecture, and practices for the Shopping Cart Platform.
> It is the central reference for all testing activities across services.

---

## 1. Testing Layers

| Layer | Scope | Dependencies | Execution |
|-------|-------|--------------|-----------|
| **Unit Tests** | Individual classes, pure logic, mappers, validators, utilities | Mocked dependencies only (Mockito) | Fast, no Docker, no database |
| **Service Tests** | Service implementations with business rules | Mocked repositories, mappers, external services | Fast, no Docker, no database |
| **Controller Tests** | HTTP layer, request/response mapping, validation | MockMvc, mocked services | Fast, no Docker, no database |
| **Repository Integration Tests** | Real JPA repositories, queries, constraints, migrations | Oracle Testcontainers, real Liquibase migrations | Requires Docker, real Oracle |

### Responsibilities and Boundaries

- **Unit tests** verify isolated logic: mappers, specifications, validators, utility classes, domain calculations.
- **Service tests** verify business rules: transactions, validation, exception scenarios, optimistic locking, downstream interaction suppression on failure.
- **Controller tests** verify HTTP contract: status codes, request binding, response shape, validation errors, security.
- **Repository integration tests** verify persistence: actual SQL, constraints, indexes, Liquibase migrations, Hibernate mapping, pagination, locking behavior.

---

## 2. JUnit 5 and Mockito

### Core Conventions

- **JUnit 5** (`@Test`, `@BeforeEach`, `@AfterEach`, `@Nested`, `@ParameterizedTest`, `@DisplayName`).
- **Mockito** via `@ExtendWith(MockitoExtension.class)` — enables strict stubbing by default.
- **Assertions**: prefer `assertThrows`, `assertAll`, `assertEquals`, `assertTrue/False`, `assertNotNull` from `org.junit.jupiter.api.Assertions`.
- **Structure**: Arrange–Act–Assert (AAA) with clear separation.
- **Names**: `<method>_<scenario>_<expectedOutcome>` (e.g., `createProduct_withInactiveCategory_throwsConflictException`).

### Mockito Strict Stubbing (Mandatory)

- **Default strict stubbing is enabled** via `MockitoExtension`. Do not weaken it.
- **Never use `lenient()`** or `@MockitoSettings(strictness = Strictness.LENIENT)`.
- **Avoid unnecessary stubs**: every `when()` must be exercised by the test's execution path.
- **Test-specific stubbing**: declare stubs inside the test method, not in `@BeforeEach`, unless genuinely shared by all tests.
- **Real entities/DTOs**: use real instances for simple domain objects (Category, Product, DTOs) — they have public constructors and setters. Mock only external dependencies (repositories, mappers, external services).
- **Negative tests**: configure only the dependency behavior that triggers the exception. Do not stub downstream operations that should never execute.
- **Verify non-invocation**: use `verifyNoInteractions(mock)` or `verify(mock, never()).method()` to confirm downstream collaborators were not called after a failure.

### Interaction Verification

| Tool | When to Use |
|------|-------------|
| `verify(mock).method()` | Confirm a required interaction occurred (e.g., `repository.save()`, `mapper.toResponse()`). |
| `verify(mock, never()).method()` | Confirm a specific interaction did **not** occur (e.g., no `save()` after validation failure). |
| `verifyNoInteractions(mock)` | Confirm **zero** interactions with a collaborator (stronger, preferred for negative tests). |
| `verify(mock, times(n)).method()` | Only when exact call count is part of the contract under test. |

**Avoid**: `verifyNoMoreInteractions()` — it is brittle and rarely adds value over targeted `never()` or `verifyNoInteractions()`.

---

## 3. Mockito Generic Matchers — Avoiding Unchecked Warnings

Raw `any()` produces unchecked assignment warnings when used with generic types.

### Preferred Patterns

```java
// Specification<Product>
when(repository.findAll(ArgumentMatchers.<Specification<Product>>any(), any(Pageable.class)))
    .thenReturn(page);

// List<Product>
when(mapper.toSummaryList(ArgumentMatchers.<List<Product>>any()))
    .thenReturn(summaries);

// Optional<Product>
when(repository.findById(ArgumentMatchers.<Long>any()))
    .thenReturn(Optional.of(product));
```

### Rule

Always parameterize `any()`, `eq()`, `argThat()`, `isNull()`, `isNotNull()` with the exact generic type when the method signature is generic. This eliminates unchecked warnings and improves readability.

---

## 4. Service Unit Tests

### Required Scenarios

For each service method, cover:

| Scenario | Focus |
|----------|-------|
| **Success** | Happy path, all dependencies return expected results, verify downstream calls. |
| **Validation failure** | Invalid input, Jakarta Bean Validation or custom validation, `400` / `InvalidRequestException`. |
| **Not found** | Missing entity, `ResourceNotFoundException`, verify downstream **not** called. |
| **Conflict** | Optimistic lock (`@Version`), unique constraint, business rule conflict, `ConflictException`. |
| **Business exception** | Domain-specific rules (e.g., inactive category, duplicate SKU). |
| **Interaction suppression** | After exception, confirm `verifyNoInteractions(downstream)` for collaborators that must not execute. |

### Structure Example

```java
@Test
void updateProduct_withVersionConflict_throwsConflictException() {
    // Arrange
    Product existing = new Product();
    existing.setId(1L);
    existing.setVersion(5); // mismatched
    existing.setCategory(activeCategory);

    when(productRepository.findById(1L)).thenReturn(Optional.of(existing));

    // Act & Assert
    ConflictException ex = assertThrows(ConflictException.class,
            () -> productService.updateProduct(1L, updateRequest));

    assertTrue(ex.getMessage().contains("changed since it was retrieved"));

    // Verify only the necessary interaction
    verify(productRepository).findById(1L);
    verifyNoInteractions(categoryRepository, productMapper);
}
```

---

## 5. Repository Integration Tests

### Stack

- `@DataJpaTest` — configures Spring Data JPA, test `DataSource`, `EntityManager`.
- `@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)` — **disable** embedded database replacement.
- **Oracle Testcontainers** — provides real Oracle instance.
- **Liquibase** — executes the real master changelog against the container.
- **Hibernate `ddl-auto: validate`** — validates mappings match the migrated schema.

### Required Annotations

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(initializers = OracleContainerInitializer.class)
@Testcontainers
class CategoryRepositoryIntegrationTest {

    @Container
    static final OracleContainer oracle = new OracleContainer("gvenzl/oracle-free:23-slim-faststart")
            .withDatabaseName("FREEPDB1")
            .withUsername("PRODUCT_SERVICE")
            .withPassword("test");

    @DynamicPropertySource
    static void datasourceProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", oracle::getJdbcUrl);
        registry.add("spring.datasource.username", oracle::getUsername);
        registry.add("spring.datasource.password", oracle::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("spring.liquibase.change-log", () -> "classpath:db/changelog/changelog-master.xml");
        registry.add("spring.liquibase.contexts", () -> "product-service");
    }
}
```

### Oracle Testcontainers Principles

| Principle | Implementation |
|-----------|----------------|
| **Fixed image version** | `gvenzl/oracle-free:23-slim-faststart` (never `latest`). |
| **Dynamic config** | JDBC URL, username, password from container via `@DynamicPropertySource`. |
| **No silent fallback** | If Docker unavailable, tests fail with clear error (no local Oracle). |
| **Container reuse** | Share container across test class (`static @Container`). Do not enable global reuse by default. |
| **Real migrations** | Liquibase runs master changelog with service context (`product-service`). |

### Test Data and Isolation

- **Disposable database** is the primary isolation boundary — each test class gets a clean schema via Liquibase.
- **Transactional rollback**: `@DataJpaTest` rolls back after each test by default. Use `@Transactional(propagation = NOT_SUPPORTED)` only when testing explicit commit behavior.
- **`saveAndFlush()`**: call when test must force SQL execution to surface constraint violations, unique indexes, or trigger logic within the test.
- **Test data builders**: create entities via setters or builder methods inside test methods — avoid shared `@BeforeEach` entity state.

### Example Scenarios

- Find by slug (exists / not exists).
- Filter by active status.
- Pagination and sorting.
- Unique constraint violation (duplicate SKU, duplicate slug).
- Optimistic lock conflict (`@Version`).
- Foreign key constraint (product → category).

---

## 6. Controller Tests (MockMvc)

### Stack

- `@WebMvcTest` — loads only web layer, mocks services.
- `MockMvc` — performs requests, asserts responses.
- Use Spring's supported mock-bean annotation for the current Spring Boot version
  (normally `@MockitoBean` for Spring Framework 7 / Spring Boot 4).
- Mock only the service dependencies required by the controller under test.

### Conventions

- Test HTTP contract: status, content type, response body, headers.
- Test validation: `@Valid` request body, query params, path variables.
- Test security (when Auth integrated): `401`, `403`, role-based access.
- Do not test business logic here — that belongs in service tests.

---

## 7. Maven Test Execution

### Commands

| Goal | Command |
|------|---------|
| **Unit + service tests** (no Docker) | `mvn test -pl api-parent/services/product-service -Dtest=*ServiceImplTest,*ServiceTest` |
| **Controller tests** (no Docker) | `mvn test -pl api-parent/services/product-service -Dtest=*ControllerTest` |
| **Repository integration tests** (requires Docker) | `mvn test -pl api-parent/services/product-service -Dtest=*RepositoryIntegrationTest` |
| **Complete product-service tests** | `mvn verify -pl api-parent/services/product-service` |
| **Import-export library tests** | `mvn test -pl api-parent/libraries/import-export-lib` |
| **Coverage report** | `mvn verify -pl api-parent/services/product-service jacoco:report` |

### Profile Strategy (Optional)

If integration tests need explicit opt-in:

```xml
<profile>
    <id>integration-test</id>
    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <configuration>
                    <includes>
                        <include>*RepositoryIntegrationTest.java</include>
                    </includes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</profile>
```

Then: `mvn test -pl api-parent/services/product-service -Pintegration-test`

---

## 8. Coverage and Quality

- **JaCoCo** configured in parent POM (`prepare-agent` + `report` in `verify` phase).
- **No arbitrary thresholds** are currently enforced.
- Evaluate line coverage and branch coverage together, prioritizing meaningful
  business and exception paths rather than maximizing percentages.
- Add coverage thresholds only after reviewing module goals and existing
  implementation, and document every threshold in the relevant POM.
- Unit, service, controller, and repository integration tests can contribute
  to the module report according to the code executed during `verify`.

---

## 9. Test Naming Conventions

| Layer | Pattern |
|-------|---------|
| Unit / Service | `<method>_<condition>_<expected>` |
| Repository Integration | `<repositoryMethod>_<scenario>` |
| Controller | `<endpoint>_<httpMethod>_<condition>_<expectedStatus>` |

Examples:
- `createProduct_withValidRequest_returnsProductResponse`
- `findBySlug_existing_returnsCategory`
- `getProduct_GET_invalidId_returns404`

---

## 10. Anti-Patterns to Avoid

| Anti-Pattern | Correct Approach |
|--------------|------------------|
| `lenient()` to suppress unused stubs | Remove unused stubs; declare only what the test exercises. |
| Mocking simple entities/DTOs | Use real instances with setters/builders. |
| `@BeforeEach` stubbing for all tests | Move stubs into individual test methods. |
| `verifyNoMoreInteractions()` | Use `verifyNoInteractions(mock)` or `verify(mock, never()).method()`. |
| Raw `any()` with generics | Use `ArgumentMatchers.<Type>any()`. |
| H2 for repository tests | Use Oracle Testcontainers with real migrations. |
| Local Oracle fallback | Fail fast if Docker unavailable. |
| Duplicating Liquibase changesets | Reference the master changelog; use contexts. |
| Testing business logic in controller tests | Keep controllers thin; test logic in service tests. |

---

## 11. Adding Testcontainers to a Service

1. Add dependencies to service POM:
   ```xml
   <dependency>
       <groupId>org.testcontainers</groupId>
       <artifactId>testcontainers</artifactId>
       <version>2.0.5</version>
       <scope>test</scope>
   </dependency>
   <dependency>
       <groupId>org.testcontainers</groupId>
       <artifactId>testcontainers-oracle-free</artifactId>
       <version>2.0.5</version>
       <scope>test</scope>
   </dependency>
   <dependency>
       <groupId>org.testcontainers</groupId>
       <artifactId>testcontainers-junit-jupiter</artifactId>
       <version>2.0.5</version>
       <scope>test</scope>
   </dependency>
   ```
2. Create `OracleContainerInitializer` or use `@DynamicPropertySource` in the test class.
3. Annotate test class with `@Testcontainers`, `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)`.
4. Configure Liquibase context for the service.

---

## 12. References

- `docs/final-desing-plan/shopping-cart-platform-final-design-plan.md` — architectural decisions.
- `docs/final-implementation-plan/shopping-cart-platform-final-implementation-plan.md` — implementation roadmap.
- `migrations/oracle/src/main/resources/db/changelog/changelog-master.xml` — Liquibase master changelog.
- `api-parent/services/product-service/src/test/...` — reference implementations.