# Shopora E-Commerce Platform - Backend Services

ASCEND Case Study: Frontend (Angular/React) + Node/Java backend.
Implemented as **Spring Boot** microservices (one per bounded context) behind an API Gateway, wired to the React (`shopora`) frontend.

## Services & ports

| Service | Module | Port | Responsibility |
|---|---|---|---|
| `api-gateway` | API Gateway (Spring WebFlux reverse proxy) | 8080 | Proxies `/api/*` to downstream services |
| `product-catalog-service` | Product Catalog | 8081 | Products: list, get, create, update, delete (H2 seeded at startup) |
| `user-service` | User / Auth | 8082 | Register, login, JWT, profile and addresses (H2, Spring Security) |
| `order-service` | Order | 8083 | Orders: create, get, list by user; cart (H2) |
| `card-validation-service` | Card Validation | 8084 | Card validation |
| `payment-service` | Payment | 8085 | Payments: create, status polling, async PENDING→SUCCESS (H2) |

## Build & run

All services are Maven (Spring Boot 4.2.0, Java 25). The repository includes service-specific Maven wrappers:

```bash
# Windows
.\start-all-services.ps1

# Or run one service
cd user-service
.\mvnw.cmd spring-boot:run
```
The frontend must be started with `VITE_DATA_SOURCE=api` (see `shopora/.env.development`) to talk to the backend instead of localStorage.

## Password request encryption

The UI fetches `/api/v1/auth/public-key` and sends login, registration, and password-reset passwords as Base64-encoded RSA-OAEP (SHA-256) ciphertext. The user service decrypts them before BCrypt verification/storage. Email and other request fields are unchanged. HTTPS is still required in production to protect the public-key exchange from tampering.

The local profile generates an ephemeral key automatically. For production, activate the `prod` Spring profile and set `AUTH_PASSWORD_PRIVATE_KEY` to the Base64-encoded DER PKCS#8 RSA private key (at least 2048 bits) using your deployment secret manager. Do not commit the private key. All user-service instances must use the same key.

## Verified end-to-end flows (through gateway :8080)
- `GET /api/products` → 10 seeded products
- `POST /api/v1/auth/register` + `POST /api/v1/auth/login` → JWT
- `POST /api/cards/validate` → `{valid:true, brand:"VISA", ...}`
- `POST /api/orders` → order `PLACED` / payment `PENDING`
- `POST /api/payments` → payment `PENDING`, auto-completes to `SUCCESS` (~3s, async thread)
- `GET /api/payments/{id}` → polling returns `SUCCESS`

## Notes
- Databases are H2 in-memory (`create-drop`) so services are self-contained for the POC/demo.
- `product-catalog-service` seeds 10 products on startup via `ProductDataLoader`.
- Payment completion is simulated asynchronously to demonstrate the async/polling flow from the case study.
- The order service keeps fulfillment status separate from return status. Return tracking
  progresses through `INITIATED`, `APPROVED`, `PICKUP_SCHEDULED`, `PICKED_UP`, `RECEIVED`,
  and `REFUND_PROCESSED`. Configure
  `ORDER_TRACKING_AUTO_ADVANCE=false` to disable automation and
  `ORDER_TRACKING_STEP_DELAY_MS` to change the delay between status transitions
  (default `120000`, or two minutes). Demo refund statuses do not issue a real payment refund.
- The gateway is a Spring WebFlux reverse proxy that forwards requests and trace context to downstream services.
- H2 driver class is `org.h2.Driver` (not `org.h2.database.Driver`).
- Tests: JUnit + Spring MockMvc tests exist for `order-service` and `payment-service`. Maven `surefire-api` is not in the offline local repo, so `mvn test` cannot run here without network access; tests execute once the plugin is available.
