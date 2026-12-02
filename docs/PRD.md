# Inventory and Purchase Management API  -  PRD

## 1. Document info
Team: Reference project  Sprint: 1  Stack: Backend Development (Java, Spring Boot, PostgreSQL)
Author: Kalvium Curriculum Design Team  Mentor: n/a
Version: v1.0  Status: Approved  Date: 2 December 2026

## 2. Overview and background
**Problem:** A small office tracks stock in a spreadsheet and asks for supplies over chat. Stock numbers are wrong, nobody can see who asked for what, and shortages are found too late.

**Why it matters:** Wrong stock leads to emergency buying and lost working time. Approval over chat leaves no record.

**What exists today / what is new:** Today there is a spreadsheet and chat messages. This project adds one API that holds the data, enforces approvals and roles, records every stock change and reports what is low.

## 3. Target users
- **Staff:** ask for supplies. Today they message the manager and wait. They struggle to know whether a request was seen.
- **Manager:** approves spending and receives goods. Today they decide from chat messages with no history. They struggle to know what is running low.
- **Admin:** keeps the system and its users in order. Today there are no accounts or roles. They struggle to control who can change what.

## 4. Goals and success measures
- **G1:** Every purchase request follows a clear approval path. Measure: share of requests with a recorded decision. Target: 100%.
- **G2:** Stock numbers stay correct. Measure: stock equals the sum of recorded movements. Target: always.
- **G3:** The manager sees shortages early. Measure: time to open the low-stock list. Target: one request.
- **G4:** Only allowed roles can do each action. Measure: permission tests passing. Target: all pass.

## 5. Features and requirements
| ID | Feature | Description | Priority |
|----|---------|-------------|----------|
| F1 | Login and roles | Log in with a username and password, get a token, three roles (STAFF, MANAGER, ADMIN) | Must |
| F2 | Product catalogue | Create, view, update and remove products with a supplier and a reorder level | Must |
| F3 | Supplier records | Create, view, update and remove suppliers | Must |
| F4 | Purchase requests | Staff raise a request for a product and quantity with a reason | Must |
| F5 | Approval | A manager approves or rejects a pending request. Nobody decides their own request | Must |
| F6 | Goods receipt | A manager receives an approved request. Stock and the movement record update together | Must |
| F7 | Stock history | Every change to stock is recorded and can be listed | Must |
| F8 | Low-stock report | List products at or below their reorder level, biggest shortage first | Must |
| F9 | Search, sort and paging | Filter products by category or name, sort, and page through results | Should |
| F10 | Stock adjustment | A manager can add or remove stock with a reason | Should |
| F11 | User management | An admin can list users and change roles. Sign-up creates STAFF | Should |
| F12 | Demo screen | A simple web page that uses the API | Could |

## 6. User stories and acceptance criteria
**F1:** As a user, I want to log in, so that I can use the system safely.
- [ ] Correct username and password return a token and the roles.
- [ ] A wrong password returns 401.
- [ ] Passwords are stored hashed, never as plain text.

**F2:** As a manager, I want to manage products, so that the catalogue is correct.
- [ ] A valid product is created (201). An invalid one returns 400 with field errors.
- [ ] A duplicate SKU returns 409. A missing product returns 404.
- [ ] Staff cannot create or change products (403).

**F3:** As a manager, I want to manage suppliers, so that each product has a source.
- [ ] A supplier with active products cannot be removed (409).

**F4:** As a staff member, I want to raise a request, so that the manager knows what I need.
- [ ] A quantity below 1 returns 400.
- [ ] Staff see only their own requests. Managers see all.

**F5:** As a manager, I want to approve or reject a request, so that spending is controlled.
- [ ] A manager cannot decide their own request (403).
- [ ] A request that is not PENDING cannot be decided again (409).
- [ ] Staff cannot approve (403).

**F6:** As a manager, I want to receive approved goods, so that stock is correct.
- [ ] Only an APPROVED request can be received (409 otherwise).
- [ ] Stock goes up by the quantity and one RECEIPT movement is saved.
- [ ] If any step fails, nothing changes.

**F7:** As a manager, I want a stock history, so that I can trace any change.
- [ ] Movements are listed newest first, with the balance after each change.

**F8:** As a manager, I want a low-stock list, so that I reorder in time.
- [ ] Only products at or below their reorder level appear, biggest shortage first.

**F9:** As a user, I want to find products quickly.
- [ ] Filter by category, search by name, sort, and page with a page size limit.

**F10:** As a manager, I want to correct stock, so that damaged or lost items are recorded.
- [ ] Stock cannot go below zero (409). Each adjustment saves a movement.

**F11:** As an admin, I want to manage roles, so that people have the right access.
- [ ] Only an admin can list users or change roles.

**F12:** As a user, I want a simple screen, so that I can try the system without a tool.
- [ ] I can log in, see products, raise and decide requests, and read the low-stock list.

## 7. Non-functional requirements
Performance: list calls respond in under one second on the demo data.  Security: passwords hashed with BCrypt, tokens signed and expiring, secrets only in environment variables.  Reliability: multi-step changes run in one transaction.  Usability: every error has the same JSON shape with a clear message and no stack trace.

## 8. Scope
**In scope:** API, database with migrations, login and roles, validation, transactions, tests, API documentation, demo screen.
**Out of scope (non-goals):** payments (no real money moves), email or SMS (needs outside services), barcode scanning (needs hardware), multi-warehouse stock (adds a lot of complexity).

## 9. User flow and design
Main journey: 1. Staff log in. 2. Staff raise a request for a low-stock product. 3. A manager logs in and approves it. 4. Goods arrive and the manager receives them. 5. Stock goes up and the movement appears in the history. 6. The product leaves the low-stock list.

## 10. Tech stack and architecture
Stack: Java 21, Spring Boot 4, Spring Security, Spring Data JPA, PostgreSQL, Flyway, Maven, JUnit, springdoc-openapi.

Architecture: Client -> Controller -> Service -> Repository -> PostgreSQL. Security runs before the controllers.

**API endpoints**
| Method | Path | Purpose | Who |
|---|---|---|---|
| POST | /api/auth/login | Log in and get a token | Public |
| POST | /api/auth/register | Create a STAFF account | Public |
| GET | /api/auth/me | The logged-in user | Any user |
| GET | /api/products | List, filter, sort, page | Any user |
| GET | /api/products/{id} | One product | Any user |
| POST | /api/products | Create a product | Manager, Admin |
| PUT | /api/products/{id} | Update a product | Manager, Admin |
| DELETE | /api/products/{id} | Deactivate a product | Manager, Admin |
| POST | /api/products/{id}/adjust-stock | Add or remove stock | Manager, Admin |
| GET | /api/stock-movements | Stock history | Any user |
| GET | /api/reports/low-stock | Low-stock list | Any user |
| GET, POST, PUT, DELETE | /api/suppliers | Suppliers (read: any user) | Manager, Admin to change |
| GET | /api/purchase-requests | List (staff see own) | Any user |
| POST | /api/purchase-requests | Raise a request | Any user |
| POST | /api/purchase-requests/{id}/approve | Approve | Manager, Admin |
| POST | /api/purchase-requests/{id}/reject | Reject | Manager, Admin |
| POST | /api/purchase-requests/{id}/cancel | Cancel own pending request | Owner |
| POST | /api/purchase-requests/{id}/receive | Receive goods | Manager, Admin |
| GET | /api/users | List users | Admin |
| PUT | /api/users/{id}/role | Change a role | Admin |

**Roles:** STAFF can read and raise requests. MANAGER can also manage products and suppliers, decide requests and receive goods. ADMIN can do everything, including managing users.

**Main tables:** users, roles, user_roles, suppliers, products, purchase_requests, stock_movements.

## 11. Real-world exposure plan
Route: real users.  Who: two office administrators and one shop owner who track stock today.  By week: week 4.

## 12. Milestones and weekly plan
| Week | Deliverables (feature IDs) |
|------|----------------------------|
| 1-2  | Learning, problem statement, PRD |
| 3    | F1, F2, F3 (login, products, suppliers) |
| 4    | F4, F5, F6, F7 (requests, approval, receipt, history) |
| 5    | F8, F9, F10, F11, F12, tests and docs. Showcase Day |

## 13. Risks, assumptions and open questions
- Risk: two people change stock at the same time.  Plan: a version field on products and transactions.
- Risk: the approval rules are easy to bypass if checked only in the controller.  Plan: check them in the service and test them.
- Risk: a secret is committed by mistake.  Plan: `.env.example` with names only and a `.gitignore` entry for `.env`.
- Assumption: one warehouse and one currency (rupees).
- Open question: should rejected requests be reopened? For now a new request is raised instead.

## 14. Change log
| Version | Date | What changed | Why |
|---------|------|--------------|-----|
| v1.0    | 2 Dec 2026 | First version | - |
