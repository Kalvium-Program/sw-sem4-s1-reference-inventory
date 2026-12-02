# API reference

The full, always up to date reference is the Swagger page at `/swagger-ui.html` (raw JSON at `/v3/api-docs`).
This file shows the main flow with `curl`. Demo users: `admin`, `manager`, `staff`, `priya`. Password for all: `Password@123`.

## Log in
```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"manager","password":"Password@123"}'
```
Response (shortened):
```json
{ "token": "eyJ...", "tokenType": "Bearer", "expiresInSeconds": 3600,
  "username": "manager", "fullName": "Manoj Manager", "roles": ["MANAGER"] }
```
Send the token on every other call: `-H "Authorization: Bearer <token>"`.

## Raise, approve and receive a request
```bash
# STAFF raises a request
POST /api/purchase-requests         {"productId":4,"quantity":25,"reason":"Markers finished"}   -> 201

# MANAGER approves it (not their own request)
POST /api/purchase-requests/7/approve   {"note":"ok"}                                           -> 200 status APPROVED

# MANAGER receives the goods: stock goes up and a movement is saved, in one transaction
POST /api/purchase-requests/7/receive                                                           -> 200 status RECEIVED
```

## List products with paging, sorting and filters
```
GET /api/products?page=0&size=10&sortBy=price&direction=desc
GET /api/products?category=ELECTRONICS
GET /api/products?search=cable
```
```json
{ "content": [ { "id": 1, "sku": "STN-001", "name": "A4 Copier Paper (500 sheets)", "price": 289.00,
                 "stock": 180, "reorderLevel": 40, "lowStock": false, "supplierId": 1, "supplierName": "Sharma Stationers" } ],
  "page": 0, "size": 10, "total": 24, "totalPages": 3 }
```

## Errors
Every error has the same shape (Spring `ProblemDetail`). No stack traces are ever returned.
```json
{ "type": "about:blank", "title": "Validation failed", "status": 400,
  "detail": "One or more fields are invalid", "instance": "/api/products",
  "errors": { "price": "must be greater than 0", "name": "must not be blank" } }
```
| Status | When |
|---|---|
| 400 | Invalid or unreadable request |
| 401 | No token, a bad token or a wrong password |
| 403 | Your role is not allowed, or you tried to decide your own request |
| 404 | The record does not exist |
| 409 | The action conflicts with the current state (duplicate SKU, wrong status, stock below zero) |

## Permission table
| Action | STAFF | MANAGER | ADMIN |
|---|---|---|---|
| Read products, suppliers, stock history, low-stock list | Yes | Yes | Yes |
| Raise a purchase request, see own requests | Yes | Yes | Yes |
| See all requests | No | Yes | Yes |
| Approve, reject or receive (never your own) | No | Yes | Yes |
| Create or change products and suppliers, adjust stock | No | Yes | Yes |
| List users, change roles | No | No | Yes |
