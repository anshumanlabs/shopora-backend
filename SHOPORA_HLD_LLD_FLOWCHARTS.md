# Shopora — System Design & User Flows

> **Implementation guide** · Updated 14 Dec 2026  
> Describes the current React + Spring Boot application. The source code is authoritative; production-only ideas are labelled **Roadmap**.

## Contents

- [1. System at a glance](#1-system-at-a-glance)
- [2. Architecture](#2-architecture)
- [3. Gateway and API map](#3-gateway-and-api-map)
- [4. Security and authentication](#4-security-and-authentication)
- [5. Frontend behavior](#5-frontend-behavior)
- [6. Order and payment flows](#6-order-and-payment-flows)
- [7. Data model](#7-data-model)
- [8. Configuration and local run](#8-configuration-and-local-run)
- [9. Error handling and operational boundaries](#9-error-handling-and-operational-boundaries)
- [10. Validation](#10-validation)
- [11. Source-code map](#11-source-code-map)

---

## 1. System at a glance

Shopora is a React storefront backed by a Spring WebFlux API gateway and five Spring services. The browser owns the interactive cart state; checkout submits the selected items to the Order Service, which obtains authoritative prices and stock from the Catalog Service.

| Layer | Current implementation |
|---|---|
| Storefront | React, TypeScript, Vite; local-data and API modes |
| Gateway | Spring WebFlux reverse proxy on port `8080` |
| Services | User, Catalog, Order, Payment, Card Validation |
| Persistence | H2 in-memory database per stateful service by default |
| Payment | Demo/mock provider; no real card processing |
| Production deployment | HTTPS and deployment-specific hosting are required; Kubernetes/PostgreSQL are roadmap, not current defaults |

### Service ports

| Service | Default port | Main responsibility | Default persistence |
|---|---:|---|---|
| API Gateway | `8080` | Route requests, validate access tokens, propagate trace context | None |
| Product Catalog | `8081` | Products, stock, sellers, product comments | H2 |
| User Service | `8082` | Login, profiles, addresses, JWT and refresh-token lifecycle | H2 |
| Order Service | `8083` | Orders, cart API, wishlist API, order/return status | H2 |
| Card Validation | `8084` | Card-number format, brand, Luhn and expiry validation | None |
| Payment Service | `8085` | Demo payment lifecycle and order notification | H2 |

---

## 2. Architecture

### 2.1 Runtime topology

```mermaid
flowchart LR
    Browser["React storefront<br/>Vite :5173"] -->|"REST / JSON<br/>HTTPS in production"| Gateway["API Gateway<br/>WebFlux :8080"]

    Gateway --> User["User Service<br/>:8082"]
    Gateway --> Catalog["Product Catalog<br/>:8081"]
    Gateway --> Order["Order Service<br/>:8083"]
    Gateway --> Payment["Payment Service<br/>:8085"]
    Gateway --> Cards["Card Validation<br/>:8084"]

    User --> UserDB[("H2<br/>users, addresses,<br/>refresh tokens")]
    Catalog --> CatalogDB[("H2<br/>products, sellers,<br/>comments")]
    Order --> OrderDB[("H2<br/>orders, order items")]
    Payment --> PaymentDB[("H2<br/>payments")]

    Order -->|"price / stock operations"| Catalog
    Payment -->|"payment details / result"| Order
```

### 2.2 Service boundaries

| Service | Owns | Important behavior |
|---|---|---|
| **API Gateway** | Routing and request policy | Public auth and product-read routes are forwarded directly. Other routes require a valid Bearer token. Product mutations require the `ADMIN` role. |
| **User Service** | Identity and user data | Passwords arrive encrypted at the API boundary, are decrypted in memory, and are BCrypt-hashed for storage. Refresh tokens are stored as hashes and rotated. |
| **Product Catalog** | Product and stock data | Supplies product details/pricing and reserves or restores stock for orders. |
| **Order Service** | Order and return records | Recalculates prices and totals from Catalog data; does not trust browser-supplied prices. |
| **Payment Service** | Demo payment records | Creates `PENDING` payments, simulates completion when enabled, and retries order notifications. |
| **Card Validation** | Card input validation | Validates format, brand, expiry and Luhn checksum; it is not a payment processor. |

### 2.3 Request path

```mermaid
flowchart TD
    Start["Browser request"] --> Options{"OPTIONS preflight?"}
    Options -->|Yes| Forward["Forward to matching service"]
    Options -->|No| PublicAuth{"Public auth route?"}
    PublicAuth -->|Yes| Forward
    PublicAuth -->|No| PublicRead{"Public product GET?"}
    PublicRead -->|Yes| Forward
    PublicRead -->|No| HasToken{"Bearer token present?"}
    HasToken -->|No| Unauthorized["401"]
    HasToken -->|Yes| Validate["Validate token with User Service"]
    Validate -->|Invalid| Unauthorized
    Validate -->|Valid| AdminChange{"Product mutation?"}
    AdminChange -->|Yes, not ADMIN| Forbidden["403"]
    AdminChange -->|No or ADMIN| Forward
    Forward --> Route["Route by API path"]
    Route --> Response["Return downstream response"]
```

---

## 3. Gateway and API map

### 3.1 Route groups

| Gateway path | Destination |
|---|---|
| `/api/v1/auth/**`, `/api/users/**`, `/api/addresses/**` | User Service |
| `/api/products/**` | Product Catalog |
| `/api/orders/**`, `/api/cart/**`, `/api/wishlist/**` | Order Service |
| `/api/payments/**` | Payment Service |
| `/api/cards/**` | Card Validation |

The gateway keeps the original path and query string when proxying. It also forwards trace context and adds validated user identity headers for downstream services.

### 3.2 Public and authenticated routes

| Area | Representative endpoints | Access |
|---|---|---|
| Auth | `GET /api/v1/auth/public-key`; `POST /register`, `/login`, `/validate`, `/refresh`, `/reset-password` | Public |
| Profile | `/api/users/profile` (`GET`, `PUT`) | Bearer token |
| Addresses | `/api/addresses` (`GET`, `POST`); `/api/addresses/{id}` (`PUT`, `DELETE`) | Bearer token |
| Products | `GET /api/products`, `GET /api/products/{id}` | Public reads |
| Product stock | `/api/products/{id}/reserve`, `/restore` | Authenticated/internal workflow |
| Product comments | `/api/products/{id}/comments/**` | Route-specific authorization |
| Orders | `/api/orders` (`POST`, `GET`); `/api/orders/{id}` (`GET`, `DELETE`); `POST /api/orders/{id}/return` | Bearer token |
| Cart API | `/api/cart` (`GET`, `PUT`, `DELETE`) | Bearer token |
| Wishlist | `/api/wishlist/**` | Bearer token |
| Payments | `/api/payments` (`POST`, `GET`); `/api/payments/{id}` (`GET`) | Bearer token |
| Card validation | `POST /api/cards/validate` | Gateway route |

> **Note:** Route groups summarize the current controllers. The gateway may apply additional authorization rules to individual routes.

---

## 4. Security and authentication

### 4.1 Password encryption and verification

The UI obtains the User Service public key for each password-bearing API request. It encrypts only the password using RSA-OAEP with SHA-256 and sends the Base64 ciphertext in the existing `password` field. Email and other request fields are unchanged.

```mermaid
sequenceDiagram
    participant Browser
    participant Gateway
    participant User as User Service
    participant Auth as AuthService
    participant DB as User database

    Browser->>Gateway: GET /api/v1/auth/public-key
    Gateway->>User: Forward
    User-->>Browser: Base64 SPKI public key (no-store)
    Browser->>Browser: RSA-OAEP encrypt password
    Browser->>Gateway: POST /api/v1/auth/login<br/>email + ciphertext + rememberMe
    Gateway->>User: Forward encrypted JSON
    User->>Auth: LoginRequest
    Auth->>Auth: Decrypt password in memory
    Auth->>DB: Load user by email
    Auth->>Auth: BCrypt matches plaintext password
    Auth-->>Browser: Auth response and secure token cookies
```

Example request shape:

```json
{
  "email": "customer@example.com",
  "password": "<Base64 RSA-OAEP ciphertext>",
  "rememberMe": false
}
```

This same encryption flow is used for registration and password reset. Stored user passwords are BCrypt hashes, not reversibly encrypted values.

> **HTTPS is still mandatory in production.** Application-level encryption does not protect the public-key exchange from tampering. Browser DevTools may show the ciphertext request body; HTTPS protects bytes in transit.

### 4.2 Key management

| Environment | Key behavior |
|---|---|
| Local profile | Generates an ephemeral RSA key if no private key is configured. A restart rotates that key. |
| Production | Activate the `prod` profile and provide `AUTH_PASSWORD_PRIVATE_KEY` as Base64-encoded DER PKCS#8 RSA private key (minimum 2048 bits) through a secret manager. |
| Multiple User Service instances | Configure the same private key on every instance. Never commit the private key. |

### 4.3 Tokens and authorization

- Access tokens are JWTs. The default access-token lifetime is 10 minutes.
- Refresh-token lifetime is 1 day normally and 7 days when “Remember me” is selected.
- Refresh tokens are hashed in storage, rotated on refresh, and revoked on logout.
- Roles currently implemented are `CUSTOMER` and `ADMIN`.
- The gateway validates access tokens with the User Service before forwarding protected requests.
- Auth responses set `HttpOnly`, `Secure`, `SameSite=Strict` token cookies.

> **Password-recovery gap:** The UI and security configuration reference `forgot-password`, but the User Service currently has no matching controller handler. The public `reset-password` endpoint accepts an email and new password without a reset token. Do not treat account recovery as production-safe until it uses a verified, expiring, single-use reset token.

---

## 5. Frontend behavior

### 5.1 Main routes

| Route | Screen |
|---|---|
| `/` | Home |
| `/shop` | Product listing |
| `/products/:productId` | Product details |
| `/cart` | Shopping cart |
| `/checkout` | Address, card validation and payment |
| `/orders` | Customer order list |
| `/orders/:orderId` | Order details, tracking and returns |
| `/profile` | Profile and saved addresses |
| `/login`, `/signup`, `/forgot-password` | Account screens |

### 5.2 Cart quantity behavior

The current storefront cart is held by `ShopContext` and persisted in `localStorage` under `shopora-cart`. The cart page derives totals from each product’s current cart quantity.

```mermaid
flowchart TD
    Detail["Product details page"] --> InCart{"Product already in cart?"}
    InCart -->|No| Select["+ / − changes selected quantity"]
    Select --> Add["Add to Cart adds selected quantity"]
    Add --> Added["Button becomes disabled<br/>label: Added to Cart"]
    InCart -->|Yes| Sync["+ / − updates ShopContext cart quantity"]
    Sync --> Cart["Cart page reflects quantity and totals"]
    Added --> Sync
```

- Quantity is clamped between `1` and available stock on the product page.
- If the product is already in the cart, the product-page controls update the shared cart state immediately.
- Once added, the button is disabled to prevent an accidental second increment. Removing the product from the cart makes it available to add again.
- The Order Details item name and quantity link to `/products/:productId`.

The Order Service also exposes a per-user cart API, but the current storefront checkout flow reads cart state from `ShopContext` and submits it when creating an order.

### 5.3 Local-data and API modes

`VITE_DATA_SOURCE` selects `local` or `api`. Local mode uses the frontend’s local data/storage paths; API mode calls the gateway/backend. For a separate production frontend and API host, configure `VITE_AUTH_API_URL` to an HTTPS auth API base URL.

---

## 6. Order and payment flows

### 6.1 Checkout

```mermaid
sequenceDiagram
    participant Customer
    participant UI as Checkout UI
    participant GW as API Gateway
    participant Order as Order Service
    participant Catalog as Catalog Service
    participant Payment as Payment Service

    Customer->>UI: Choose address and submit checkout
    UI->>UI: Validate card fields locally
    alt API mode
        UI->>GW: POST /api/orders<br/>productId + quantity + address
        GW->>Order: Forward with authenticated user
        Order->>Catalog: Read active product price and stock
        Catalog-->>Order: Authoritative product data
        Order->>Order: Recalculate line prices, shipping and total
        Order->>Catalog: Reserve stock for each item
        Order->>Order: Persist PENDING_PAYMENT order
        Order-->>UI: Order response
    else Local mode
        UI->>UI: Create local demo order
    end
    UI->>GW: Create MOCK_GATEWAY payment
    GW->>Payment: Forward payment request
    Payment->>Order: Read trusted order payment details
    Order-->>Payment: Order amount
    Payment-->>UI: PENDING payment
    loop Until complete or polling limit
        UI->>GW: GET /api/payments/{paymentId}
        GW->>Payment: Read payment status
        Payment-->>UI: PENDING / SUCCESS / FAILED
    end
    Payment->>Order: Notify payment result (API mode)
    Order-->>Payment: Acknowledge
```

**Pricing and stock rules**

- In API mode, the Order Service groups repeated product IDs, fetches Catalog data and validates availability before saving.
- The browser does not set authoritative item prices, discount or shipping values.
- Demo discount is `0`. Shipping is free for subtotal `>= ₹999`; otherwise it is `₹49`.
- Stock is reserved before the order is persisted. If reservation or persistence fails, already-reserved quantities are restored where possible.
- The checkout UI polls every 2 seconds by default, for up to 15 attempts (configurable).
- The demo payment job defaults to auto-completing pending payments after 3 seconds. It retries notifying the Order Service until the notification succeeds.
- Card data is validated in the browser; the demo sends a mock payment token containing only the last four digits, not the card number or CVV. No real payment provider is integrated.

### 6.2 Order and return states

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: Order created
    PENDING_PAYMENT --> PROCESSING: Payment SUCCESS
    PENDING_PAYMENT --> PAYMENT_FAILED: Payment FAILED
    PROCESSING --> PACKED: Automated tracking
    PACKED --> SHIPPED
    SHIPPED --> OUT_FOR_DELIVERY
    OUT_FOR_DELIVERY --> DELIVERED
    PENDING_PAYMENT --> CANCELLED: Customer cancellation
    PAYMENT_FAILED --> CANCELLED: Customer cancellation
    CONFIRMED --> CANCELLED: Customer cancellation
    PROCESSING --> CANCELLED: Customer cancellation

    DELIVERED --> INITIATED: Return requested
    INITIATED --> APPROVED: Demo tracking
    APPROVED --> PICKUP_SCHEDULED
    PICKUP_SCHEDULED --> PICKED_UP
    PICKED_UP --> RECEIVED
    RECEIVED --> REFUND_PROCESSED
    INITIATED --> REJECTED: Return decision
```

Order and return tracking are demo automation. Defaults: order tracking advances every 120 seconds; the scheduler checks every 5 seconds. A demo refund status does not issue a real payment refund.

The `CONFIRMED` order status is also defined and is an eligible cancellation state, but the current payment callback moves successful orders directly to `PROCESSING`.

---

## 7. Data model

Each stateful service owns its own H2 database by default. In-memory data is lost when the service stops.

```mermaid
erDiagram
    USERS ||--o{ USER_ADDRESSES : owns
    USERS ||--o{ REFRESH_TOKENS : receives
    USERS ||--o{ TOKEN_BLACKLIST : has
    SELLERS ||--o{ PRODUCTS : lists
    PRODUCTS ||--o{ COMMENTS : receives
    ORDERS ||--|{ ORDER_ITEMS : contains
    PAYMENTS }o--|| ORDERS : pays_for
```

| Service | Persisted concepts |
|---|---|
| User | User profile and BCrypt password hash; addresses; refresh-token hashes, expiry/status and remember-me flag; blacklisted access-token IDs |
| Catalog | Product, seller and comment records; product availability and stock |
| Order | Order owner, order/payment/return statuses, authoritative totals, shipping address and order-item snapshots |
| Payment | Order/user IDs, amount, provider, payment status and notification timestamp |
| Card Validation | Stateless validation; no card record is stored by this service |

---

## 8. Configuration and local run

### 8.1 Run locally

From `shopora-backend`:

```powershell
.\start-all-services.ps1
```

Start the storefront from `shopra-ui`:

```powershell
npm run dev
```

Use `VITE_DATA_SOURCE=api` to exercise backend flows. The default local auth URL is `http://localhost:8080/api/v1`; local HTTP is for development only.

### 8.2 Important settings

| Setting | Purpose |
|---|---|
| `VITE_DATA_SOURCE` | `local` or `api` frontend mode |
| `VITE_AUTH_API_URL` | Auth API base URL; use HTTPS in production |
| `CORS_ALLOWED_ORIGINS` | Allowed browser origin(s); defaults to local Vite origin |
| `AUTH_PASSWORD_PRIVATE_KEY` | Base64 DER PKCS#8 RSA private key; required with the `prod` profile |
| `JWT_SECRET` | User Service signing key; configure a strong secret in production |
| `INTERNAL_SERVICE_SECRET` | Shared secret for trusted internal service calls; replace the demo default |
| `MOCK_PAYMENT_AUTO_COMPLETE` | Enables the demo payment completion job |
| `MOCK_PAYMENT_DELAY_SECONDS` | Delay before demo payment completion (default `3`) |
| `PAYMENT_POLL_INTERVAL_MS` | Payment-service job interval (default `1000`) |
| `VITE_PAYMENT_POLLING_INTERVAL` | Browser payment poll interval (default `2000`) |
| `VITE_PAYMENT_MAX_ATTEMPTS` | Browser payment poll limit (default `15`) |
| `ORDER_TRACKING_AUTO_ADVANCE` | Enables demo order/return status automation |
| `ORDER_TRACKING_STEP_DELAY_MS` | Delay between automated status steps (default `120000`) |
| `ORDER_TRACKING_POLL_INTERVAL_MS` | Scheduler interval (default `5000`) |

---

## 9. Error handling and operational boundaries

| Status | Typical meaning |
|---:|---|
| `400` | Invalid request, invalid encrypted password or validation failure |
| `401` | Missing/invalid token or invalid credentials |
| `403` | Valid identity without permission for the operation |
| `404` | Requested product, order or resource not found |
| `409` | Stock conflict or operation conflicts with current state |
| `422` | Product unavailable or request cannot be processed |
| `502` / `503` | Downstream service unavailable or gateway/service dependency failed |

### Current implementation vs. production roadmap

| Area | Current | Production consideration |
|---|---|---|
| Database | H2 in-memory defaults | Durable managed database and migrations |
| Payments | Mock status transitions | Real provider integration, signed webhooks and reconciliation |
| Messaging | Synchronous service calls and polling | Event-driven delivery if scale/availability requires it |
| Secrets | Environment-driven configuration; demo defaults exist | Secret manager, rotation and least privilege |
| Deployment | Local PowerShell/Maven and Vite | Container orchestration, health-based rollout and TLS termination |
| Observability | Structured application logs and trace-context propagation | Centralized metrics, tracing and alerting |
| Resilience | Explicit rollback and notification retry paths | Service-wide timeouts, circuit breakers and load testing |

---

## 10. Validation

Frontend:

```powershell
cd shopra-ui
npm run build
npm test
npm run lint
```

Backend auth and gateway:

```powershell
cd shopora-backend
.\user-service\mvnw.cmd -pl user-service,api-gateway -am test
```

Focused UI coverage includes encrypted auth payloads, Product Details quantity/cart synchronization, and Order Details product navigation.

---

## 11. Source-code map

| Concern | Source |
|---|---|
| Browser routes | [App.tsx](./shopra-ui/src/App.tsx) |
| Shared cart and local persistence | [ShopContext.tsx](./shopra-ui/src/context/ShopContext.tsx) |
| Product quantity and add-to-cart behavior | [ProductDetails.tsx](./shopra-ui/src/pages/ProductDetails.tsx) |
| Cart totals and checkout entry | [Cart.tsx](./shopra-ui/src/pages/Cart.tsx) |
| Order item product links and tracking | [OrderDetails.tsx](./shopra-ui/src/pages/OrderDetails.tsx) |
| Checkout and payment polling | [Checkout.tsx](./shopra-ui/src/pages/Checkout.tsx) |
| RSA password encryption in browser | [authService.ts](./shopra-ui/src/services/authService.ts) |
| Gateway routing and token checks | [GatewayController.java](./shopora-backend/api-gateway/src/main/java/com/shopora/gateway/controller/GatewayController.java) |
| Password decryption and key management | [PasswordEncryptionService.java](./shopora-backend/user-service/src/main/java/com/shopora/user/security/PasswordEncryptionService.java) |
| Authentication endpoints | [AuthController.java](./shopora-backend/user-service/src/main/java/com/shopora/user/controller/AuthController.java) |
| Order creation and server-side pricing | [OrderService.java](./shopora-backend/order-service/src/main/java/com/shopora/order/service/OrderService.java) |
| Demo payment completion | [PaymentService.java](./shopora-backend/payment-service/src/main/java/com/shopora/payment/service/PaymentService.java) |

---

*This document reflects the current repository implementation and should be updated alongside behavior-changing code.*
