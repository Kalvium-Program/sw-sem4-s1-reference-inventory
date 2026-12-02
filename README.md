# Inventory and Purchase Management API

A complete backend project for **Simulated Work, Semester 4, Sprint 1 (Backend Development)**. It is the reference solution that the sprint's learning units are written from. It shows what a finished, standard project looks like.

**Live demo:** https://sw-sem4-s1-reference-inventory.onrender.com  ·  **API docs (Swagger):** https://sw-sem4-s1-reference-inventory.onrender.com/swagger-ui.html

> The app runs on a free host. The first visit after a quiet spell can take up to a minute while it wakes up.

## What it does
Staff raise purchase requests for supplies. A manager approves or rejects them and receives the goods. Receiving goods updates the stock and records a stock movement, all in one transaction. Managers see what is running low. Three roles (STAFF, MANAGER, ADMIN) control who can do what. A small web screen is served by the same app so you can try everything in a browser.

![Dashboard](docs/images/dashboard.png)
![Products](docs/images/products.png)

Demo users (password for all: `Password@123`): `staff`, `priya` (STAFF), `manager` (MANAGER), `admin` (ADMIN).

### A shared demo
Many people use the live demo at the same time, so a few things are on purpose:
- The four demo accounts are shared, and their **roles are locked**. To try changing a role, sign up with your own username and ask an admin to change it.
- Other people's changes are visible to you. **The data is reset every night.** An admin can reset it at any time from the Users page.
- Login and sign-up are rate limited per client address, so one person cannot guess passwords or flood the demo.
- Approving or receiving the same request twice, even at the same moment, only works once. Stock changes use a database row lock, so two people adjusting the same product never lose an update.

## Tech stack
Java 21 · Spring Boot 4.1 · Spring Web · Spring Security (JWT) · Spring Data JPA · PostgreSQL · Flyway · Maven · JUnit 5 and MockMvc · springdoc-openapi (Swagger)

## Requirements
- JDK 21
- PostgreSQL 14 or newer
- Nothing else. Maven is included as `./mvnw`.

## Run it
```bash
# 1. Create the databases (one for the app, one for tests)
createdb inventory
createdb inventory_test

# 2. Set your settings (see .env.example). The JWT secret must be at least 32 characters.
export DATABASE_USER=$(whoami)          # your PostgreSQL user
export JWT_SECRET=$(openssl rand -hex 32)

# 3. Start the app. Flyway creates the tables and demo data on the first start.
./mvnw spring-boot:run
```
Open http://localhost:8080 for the demo screen and http://localhost:8080/swagger-ui.html for the API docs.

If your database needs a password or runs elsewhere, also set `DATABASE_PASSWORD` and `DATABASE_URL` (for example `jdbc:postgresql://host:5432/inventory`).

## Run the tests
```bash
export DATABASE_USER=$(whoami)
./mvnw test
```
The tests use the `inventory_test` database and reset it before every test, so each test starts from the same demo data. There are 71 tests: Mockito unit tests for the business rules, and API tests covering login, roles, validation, errors, paging, the approval workflow with its rollback, many users acting at the same time, login limits and the demo reset.

## Project structure
```
src/main/java/app/
  controller/   HTTP endpoints (thin)
  service/      business rules and transactions
  repository/   Spring Data JPA interfaces
  model/        JPA entities and enums
  dto/          request and response records
  security/     JWT, filter, security rules, 401/403 handlers
  exception/    custom exceptions and the one error format
  config/       OpenAPI settings
src/main/resources/
  db/migration/ Flyway scripts (V1 schema, V2 demo data)
  static/       the demo screen (HTML, CSS, JS)
src/test/java/app/   API and integration tests (MockMvc, real database)
src/test/java/app/unit/   unit tests (JUnit and Mockito, no database)
docs/           PROBLEM_STATEMENT, PRD, api, decisions
.github/        pull request template and CI workflow
```

## Documents
- [How each learning unit shows up in this project](docs/build-order.md)  ← start here if you are learning from this project
- [Problem statement](docs/PROBLEM_STATEMENT.md)
- [PRD](docs/PRD.md)
- [API reference](docs/api.md)
- [Decisions](docs/decisions.md)

## Configuration
| Variable | Meaning | Default |
|---|---|---|
| `DATABASE_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/inventory` |
| `DATABASE_USER`, `DATABASE_PASSWORD` | Database login | empty |
| `JWT_SECRET` | Signing secret, 32+ characters. **Required.** | none |
| `JWT_EXPIRY_SECONDS` | Token lifetime | `3600` |
| `CORS_ORIGINS` | Allowed browser origins | localhost ports |
| `PORT` | HTTP port | `8080` |

Secrets are only read from environment variables. Never commit a real `.env`.

## Beyond the course
A few parts exist only because this runs as a shared public demo: row locks, a login rate limit, locked demo accounts with a nightly reset, the health check, and the Docker and Render files. They are listed in [docs/build-order.md](docs/build-order.md#beyond-the-course-optional-reading). Your own sprint project does not need them.
