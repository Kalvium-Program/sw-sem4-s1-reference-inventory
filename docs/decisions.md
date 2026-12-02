# Decisions

Short notes on choices we made and why.

| # | Decision | Why |
|---|---|---|
| 1 | Flyway owns the database schema (`ddl-auto=validate`) | Every change is a versioned script anyone can run from scratch. Hibernate only checks that the entities match. |
| 2 | Stateless login with JWT, so CSRF protection is switched off | There are no cookie sessions, so CSRF does not apply. If cookies were used, CSRF would have to stay on. |
| 3 | One error format using Spring's `ProblemDetail` | Clients handle one shape for 400, 401, 403, 404 and 409. No stack traces are sent. |
| 4 | 401 and 403 come from the security layer, not `@RestControllerAdvice` | The request is stopped before it reaches a controller, so the controller advice never sees it. |
| 5 | DTOs (Java records) instead of returning entities | Avoids infinite recursion on two-way relationships and keeps the API stable if tables change. |
| 6 | A `PageResponse` DTO instead of the raw `Page` | A small, stable JSON shape: content, page, size, total, totalPages. |
| 7 | Receiving goods is one `@Transactional` method | The request status, product stock and movement record change together, or none of them do. |
| 8 | `@Transactional` is on the service, not the controller | The business rule belongs to the service. The controller only handles HTTP. |
| 9 | Unchecked custom exceptions | Unchecked exceptions roll a transaction back by default. Checked ones do not. |
| 10 | A user cannot decide their own request | Least privilege and separation of duties. Checked in the service, so it holds for every caller. |
| 11 | Public sign-up always creates STAFF | Only an ADMIN can give a higher role. |
| 12 | Stock changes and request decisions use a database row lock (`PESSIMISTIC_WRITE`) | When two people act on the same row at the same moment, the second waits and then sees the new state. Nothing is lost or done twice. |
| 13 | Products and suppliers are deactivated, not deleted | Old requests and stock history still point to them. |
| 14 | The demo screen is plain HTML, CSS and JavaScript served by the same app | One deployable. The point of the sprint is the backend, so there is no frontend build. |
| 15 | Demo accounts are locked and the data resets every night | Many people share them. This keeps the reference app usable for everyone. |
| 16 | In-memory rate limit on login and sign-up | Stops password guessing and sign-up floods. A production system would keep the counters in a shared store such as Redis. |
| 17 | A small database connection pool (8) | The free database allows few connections. |
