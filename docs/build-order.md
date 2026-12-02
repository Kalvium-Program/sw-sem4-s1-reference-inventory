# How each learning unit shows up in this project

This project is the finished reference for **Sprint 1: Backend Development**. Each row says where a unit's ideas live in the code, so you can open the real file and see the concept working in a complete app.

**Live app:** https://sw-sem4-s1-reference-inventory.onrender.com · **API docs:** `/swagger-ui.html` · Demo login: `manager` / `Password@123`

File paths are relative to `src/main/java/app/` unless they start with `src/` or `docs/`.

## Java foundations (units 2.2 to 2.5)
The app uses everyday Java. You do not need to read Spring code to see these ideas.

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.2 Java basics | Types, conditions, methods | `service/ProductService.java`, `issueStock` | An `if` checks a business rule before anything changes. |
| 2.3 OOP | Classes, encapsulation, constructors | `model/Product.java` | Private fields, a constructor and methods such as `addStock`. No public setters, so the object controls its own changes. |
| 2.3 OOP | Interfaces | `repository/ProductRepository.java` | An interface with no code. Spring writes the class for you. |
| 2.3 OOP | Inheritance | `exception/NotFoundException.java` | Extends `RuntimeException`. |
| 2.4 Collections, lambdas | `List`, `Map`, lambdas | `exception/GlobalExceptionHandler.java`, `invalid` | Builds a `Map` of field errors with a lambda. |
| 2.4 Collections | Sorting with a lambda | `service/ProductService.java`, `lowStock` | `sorted((a, b) -> ...)` puts the biggest shortage first. |
| 2.5 Streams | `filter`, `map`, `toList` | `service/ProductService.java`, `lowStock` | A stream turns products into a low-stock list. |
| 2.5 Optional | Safe lookups | `service/ProductService.java`, `find` | `findById(id).orElseThrow(...)`. No `null` checks. |
| 2.5 Exceptions | Custom unchecked exception | `exception/InsufficientStockException.java` | Thrown in `issueStock` when stock is too low. Unchecked, so it also rolls a transaction back (see 2.17). |
| 2.2 to 2.5 | Records | `dto/ProductResponse.java` | A Java record: a short, read-only data class. |
| 2.2 to 2.5 | `BigDecimal` for money | `model/Product.java`, `price` | Never `double` for money. |

## HTTP, Spring Boot and Maven (units 2.6 to 2.8)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.6 HTTP and REST | Methods, paths, status codes | `docs/api.md` and the Swagger page | `GET` reads, `POST` creates (201), `PUT` updates, `DELETE` removes (204). Nouns in paths: `/api/products/{id}`. |
| 2.6 HTTP | Actions that are not CRUD | `controller/PurchaseRequestController.java` | `POST /api/purchase-requests/{id}/approve`. A state change is a `POST` on a sub-resource. |
| 2.7 Spring Boot project | Generated structure | `pom.xml`, `InventoryApiApplication.java` | Spring Boot 4.1.3, Java 21, one starter per feature. |
| 2.7 Maven | Build and run | `README.md`, "Run it" | `./mvnw spring-boot:run` and `./mvnw test`. The wrapper means nobody installs Maven. |
| 2.8 Beans and DI | Constructor injection | `service/PurchaseRequestService.java`, constructor | Dependencies come in through the constructor. No `new`, no field `@Autowired`. |
| 2.8 Beans | Defining a bean | `security/SecurityConfig.java`, `passwordEncoder` | A `@Bean` method creates one shared object. |
| 2.8 Configuration | Properties and env variables | `src/main/resources/application.properties` | `${DATABASE_URL:...}`: the environment value wins, the default is for local use. Secrets have no default. |
| 2.8 Configuration | Typed settings | `security/JwtProperties.java` | `@ConfigurationProperties` reads `app.jwt.*` into a record. |
| 2.8 Profiles | A test profile | `src/test/resources/application-test.properties` | Tests run with the `test` profile and their own database. |

## Controllers, services and DTOs (units 2.9 and 2.10)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.9 Controllers | GET, POST, PUT, DELETE | `controller/ProductController.java` | Every verb, with `@PathVariable`, `@RequestParam` and `@RequestBody`. |
| 2.9 Status codes | 201 with a location, 204 | `ProductController.create`, `delete` | `ResponseEntity.created(...)` and `noContent()`. |
| 2.10 Layers | Thin controller, logic in service | `ProductController` vs `ProductService` | The controller only handles HTTP. Rules live in the service. |
| 2.10 DTOs | Request and response objects | `dto/ProductRequest.java`, `dto/ProductResponse.java` | Entities never leave the API. `ProductResponse.of(product)` converts. |
| 2.10 DTOs | Why not return entities | `model/Supplier.java` (`products` list) | The supplier and product point at each other. Returning the entity would loop forever. DTOs avoid it. |

## SQL and table design (units 2.11 and 2.12)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.11 SQL | Tables, data types | `src/main/resources/db/migration/V1__create_schema.sql` | `BIGSERIAL` ids, `NUMERIC(10, 2)` for money, `TIMESTAMPTZ` for dates. |
| 2.11 SQL | Inserting data | `.../V2__seed_data.sql` | `INSERT ... SELECT` with a `JOIN` to find each supplier's id. |
| 2.12 Keys | Primary and foreign keys | `V1__create_schema.sql`, `products` | `supplier_id BIGINT NOT NULL REFERENCES suppliers (id)`. |
| 2.12 Constraints | `NOT NULL`, `UNIQUE`, `CHECK` | `V1__create_schema.sql` | `CHECK (stock >= 0)` stops negative stock even if the code has a bug. |
| 2.12 Relationships | One-to-many and many-to-many | `V1__create_schema.sql` | One supplier has many products. Users and roles are many-to-many through `user_roles`. |

Try these on the database (they all run on the demo data):
```sql
-- Products at or below their reorder level, biggest shortage first
SELECT sku, name, stock, reorder_level FROM products
WHERE stock <= reorder_level ORDER BY reorder_level - stock DESC;

-- Stock value per category
SELECT category, COUNT(*) AS products, SUM(price * stock) AS stock_value
FROM products GROUP BY category ORDER BY stock_value DESC;

-- Requests with their product and requester
SELECT r.id, p.name AS product, u.username AS requested_by, r.status
FROM purchase_requests r
JOIN products p ON p.id = r.product_id
JOIN users u ON u.id = r.requested_by ORDER BY r.id;
```

## JPA, queries and paging (units 2.13 and 2.14)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.13 Entities | `@Entity`, `@Id`, `@Column` | `model/Product.java` | Each field maps to a column. `price` is `BigDecimal`. |
| 2.13 Repository | `JpaRepository` | `repository/ProductRepository.java` | `save`, `findById` and `findAll` come for free. |
| 2.13 Datasource | Connecting to PostgreSQL | `application.properties` | `ddl-auto=validate`: Hibernate checks the tables but never changes them. |
| 2.14 Relationships | `@ManyToOne` and `@OneToMany` | `model/Product.java` (`supplier`), `model/Supplier.java` (`products`) | The foreign key column is on the "many" side. `mappedBy` marks the other side. |
| 2.14 Relationships | Using the `@OneToMany` side | `service/SupplierService.java`, `deactivate` | A supplier with active products cannot be removed. |
| 2.14 Derived queries | Queries from method names | `repository/ProductRepository.java` | `findByActiveTrueAndCategoryIgnoreCase`, `findByActiveTrueAndNameContainingIgnoreCase`, `findByActiveTrueAndStockLessThan`. Try `GET /api/products?stockBelow=10`. |
| 2.14 Paging and sorting | `Pageable`, `Page` | `ProductController.list` | `?page=0&size=10&sortBy=price&direction=desc`. Page size is capped at 50. |
| 2.14 Page DTO | Not returning the raw `Page` | `dto/PageResponse.java` | A small, stable shape: content, page, size, total, totalPages. |

## Flyway (unit 2.15)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.15 Migrations | Versioned scripts | `src/main/resources/db/migration/` | `V1` creates tables, `V2` loads data, `V3` and `V4` change the schema later. Old files are never edited. |
| 2.15 Adding a change | A new migration | `V4__allow_issue_movements.sql` | A new movement type needed a new `CHECK`. It was added as V4, not by editing V1. |
| 2.15 History | `flyway_schema_history` | The database | Run `SELECT version, description FROM flyway_schema_history;`. |
| 2.15 Who owns the schema | Flyway, not Hibernate | `application.properties` | `ddl-auto=validate` and `spring.flyway.enabled=true`. |

## Validation, errors and logging (unit 2.16)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.16 Validation | Bean Validation on DTOs | `dto/ProductRequest.java` | `@NotBlank`, `@Positive`, `@Size`, `@Min`, `@Pattern`. `@Valid` in the controller turns them on. |
| 2.16 One error format | `ProblemDetail` | `exception/GlobalExceptionHandler.java` | Every error has `status`, `title`, `detail`, and `errors` for fields. No stack traces. |
| 2.16 Mapping errors | 400, 404, 405, 409, 415 | `GlobalExceptionHandler` | One method per exception type. Try `POST /api/products` with an empty body. |
| 2.16 Logging | SLF4J, levels | `service/PurchaseRequestService.java` | `log.info` for business events. `GlobalExceptionHandler` logs unexpected errors with `log.error`. |
| 2.16 Safe logging | No secrets in logs | `security/JwtAuthFilter.java` | The comment "never log the token itself". Passwords are never logged. |

## Transactions (unit 2.17)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.17 `@Transactional` | All or nothing | `service/PurchaseRequestService.java`, `receive` | Request status, stock and the movement record change together. |
| 2.17 Reducing stock | The same rule the other way | `service/ProductService.java`, `issueStock` | Stock goes down and an `ISSUE` movement is saved, or neither happens. |
| 2.17 Rollback rules | Unchecked exceptions roll back | `exception/InsufficientStockException.java` | It extends `RuntimeException`, so `@Transactional` rolls back by default. |
| 2.17 Where it goes | On the service, not the controller | `PurchaseRequestService`, `ProductService` | Controllers have no `@Transactional`. |
| 2.17 Proof | Forcing a failure halfway | `src/test/java/app/ApprovalWorkflowTest.java`, `receiveIsAllOrNothing`; `ProductApiTest`, `issueStockRollsBackWhenTheMovementCannotBeSaved` | The test breaks the movement insert. Stock and status stay unchanged. |
| 2.17 Read-only | `readOnly = true` | `ProductService.list` | Read methods say so. |

## Security (units 2.18 to 2.20)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.18 Spring Security | The filter chain | `security/SecurityConfig.java` | Public paths, then rules per role, then `anyRequest().denyAll()`. |
| 2.18 Password hashing | BCrypt | `SecurityConfig.passwordEncoder`, `service/UserService.java`, `register` | `encoder.encode(password)` before saving. The database holds only hashes (see `V2__seed_data.sql`). |
| 2.18 Registration | Public sign-up | `controller/AuthController.java`, `register` | New users always get STAFF. Usernames are not case sensitive. |
| 2.18 CSRF | Why it is off here | `SecurityConfig`, comment above `.csrf(...)` | A stateless token API has no cookie session, so CSRF does not apply. |
| 2.19 JWT | Creating and checking tokens | `security/JwtService.java` | Username, roles and an expiry, signed with a secret from configuration. Uses the JJWT library. |
| 2.19 Login | Returning a token | `AuthController.login` | Checks the password with `encoder.matches`, then returns the token and roles. |
| 2.19 Filter | Reading `Authorization: Bearer` | `security/JwtAuthFilter.java` | Validates the token and sets the logged-in user. A bad token simply leaves the user logged out. |
| 2.20 Roles | Rules per role | `SecurityConfig.filterChain` | `hasRole` and `hasAnyRole` per path and method. `hasRole("ADMIN")` checks the authority `ROLE_ADMIN`. |
| 2.20 Roles in the token | `ROLE_` prefix | `JwtAuthFilter` | Roles from the token become `ROLE_STAFF` and so on. |
| 2.20 401 and 403 | Security handlers | `security/ProblemAuthHandlers.java` | 401 (no login) and 403 (wrong role) come from here, in the same error format. Not from `@RestControllerAdvice`. |
| 2.20 Business rules | Rules that roles cannot express | `PurchaseRequestService.decidable` | A manager cannot approve their own request. Checked in the service. |
| 2.20 CORS | Letting a browser app call the API | `SecurityConfig.corsConfigurationSource` | Allowed origins come from `CORS_ORIGINS`. |
| 2.20 Permission table | Who can do what | `docs/api.md` | Compare it with `SecurityConfig`. |

## Testing and documentation (units 2.21 and 2.22)

| Unit | Concept | Where to look | What to notice |
|---|---|---|---|
| 2.21 JUnit | `@Test`, `assertEquals`, `assertThrows` | `src/test/java/app/unit/ProductServiceTest.java` | Clear names such as `issueStock_throws_whenStockTooLow`. Arrange, act, assert. |
| 2.21 Mockito | `@Mock`, stubbing, `verify` | `unit/ProductServiceTest.java`, `unit/PurchaseRequestServiceTest.java` | Repositories are mocks. No Spring and no database, so they run in milliseconds. |
| 2.21 Failure paths | Testing what must not happen | `ProductServiceTest.issueStock_throws_whenStockTooLow` | Checks the exception, that stock is unchanged and that nothing was saved (`never()`). |
| 2.22 API tests | MockMvc | `src/test/java/app/ProductApiTest.java` | A valid create (201), an invalid one (400) and a missing item (404). |
| 2.22 Security tests | 401 and 403 | `src/test/java/app/AccessControlTest.java` | No token, a tampered token and the wrong role. |
| 2.22 Test setup | Test profile and database | `src/test/java/app/TestBase.java` | Every test starts from the same data (Flyway clean and migrate). |
| 2.22 OpenAPI | springdoc | `config/OpenApiConfig.java`, `@Operation` on controllers | The Swagger page is built from the code. Its paths are allowed in `SecurityConfig`. |
| 2.22 README | Setup steps | `README.md` | Requirements, database setup, run and test commands. |

## The capstone (unit 2.23)

| Step | Where to look | What to notice |
|---|---|---|
| The workflow | `model/RequestStatus.java` | PENDING, then APPROVED or REJECTED, then RECEIVED. A PENDING request can also be CANCELLED. |
| Raise | `PurchaseRequestService.create` | Saved with the requester (`requested_by`). |
| Approve or reject | `PurchaseRequestService.approve`, `reject`, `decidable` | Manager only, never your own request, only from PENDING (409 otherwise). |
| Receive | `PurchaseRequestService.receive` | One transaction: stock up, status RECEIVED, one RECEIPT movement. |
| Tests | `src/test/java/app/ApprovalWorkflowTest.java`, `unit/PurchaseRequestServiceTest.java` | The full flow, the rules and the rollback. |
| Try it | Live app as `staff`, then `manager` | Raise a request for a low-stock item, approve it, receive it, then check Stock history. |

## Project documents (unit 2.24 and the Good Project Guidelines)

| What | Where |
|---|---|
| Problem statement | `docs/PROBLEM_STATEMENT.md` |
| PRD (all 14 sections, including endpoints, roles and tables) | `docs/PRD.md` |
| API reference and permission table | `docs/api.md` |
| Why we made each choice | `docs/decisions.md` |
| Pull request template | `.github/pull_request_template.md` |
| CI: build and test on every push | `.github/workflows/ci.yml` |

## Beyond the course (optional reading)
These are in the project because it runs as a shared public demo. They are **not taught** in this sprint, and your own project does not need them.

| Extra | Where | Why it is here |
|---|---|---|
| Row locks (`@Lock(PESSIMISTIC_WRITE)`) | `ProductRepository`, `PurchaseRequestRepository`, `findByIdForUpdate` | Many people may approve or receive the same request at the same moment. The lock makes the second one wait. |
| `@Query` with `join fetch` | `PurchaseRequestRepository` | Loads requests with their product and user in one query instead of many. |
| Login and sign-up rate limit | `security/RateLimitFilter.java` | Stops password guessing on the public demo. |
| Locked demo accounts, nightly reset | `service/DemoDataService.java`, `controller/AdminController.java`, `V3__demo_accounts_and_cleanup.sql` | Keeps the shared demo usable. |
| Health check | Spring Boot Actuator, `/actuator/health` | The host uses it to know the app is up. |
| Dockerfile, `render.yaml`, `keepalive.yml` | Repository root and `.github/workflows/` | Only for hosting. The course does not use Docker. |
| Demo screen | `src/main/resources/static/` | Plain HTML, CSS and JavaScript, so the API can be tried in a browser. Frontend is out of scope for this sprint. |
| Concurrency and robustness tests | `ConcurrencyTest.java`, `RobustnessTest.java`, `RateLimitTest.java`, `DemoDataTest.java` | Prove the demo holds up when many people use it at once. |
