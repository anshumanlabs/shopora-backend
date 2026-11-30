# Shopora E-Commerce Platform - Backend Services

ASCEND Case Study: Frontend (Angular/React) + Node/Java backend.
Implemented as **Spring Boot** microservices (one per bounded context) behind an API Gateway, wired to the React (`shopora`) frontend.

## Services & ports

| Service | Module | Port | Responsibility |
|---|---|---|---|
| `api-gateway` | API Gateway (lightweight Spring MVC proxy) | 8080 | Proxies `/api/*` to downstream services via RestTemplate |
| `product-catalog-service` | Product Catalog | 8082 | Products: list, get, create, update, delete (H2 seeded at startup) |
| `user-service` | User / Auth | 8081 | Register, login, JWT, profile (H2, Spring Security) |
| `order-service` | Order | 8083 | Orders: create, get, list by user; cart (H2) |
| `payment-service` | Payment | 8084 | Payments: create, status polling, async PENDING→SUCCESS (H2) |
| `card-validation-service` | Card Validation | 8085 | Luhn + expiry + brand validation |

## Build & run

All services are Maven (Spring Boot 4.2.0, Java 21+). A local `~/.m2` repository is pre-populated, so builds work offline:

```bash
# Build a service (skip tests; surefire plugin is not cached offline)
mvn -o -Dmaven.test.skip=true -f <service>/pom.xml package

# Run a service
mvn -o spring-boot:run -f <service>/pom.xml
```

Run all six services (each on its own port), then start the frontend:

```bash
cd shopora
npm install
npm run dev   # :5173, proxies /api to :8080
```

The frontend must be started with `VITE_DATA_SOURCE=api` (see `shopora/.env.development`) to talk to the backend instead of localStorage.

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
- The gateway is a lightweight servlet-based reverse proxy (Spring MVC + RestTemplate) — Spring Cloud Gateway 4.3.0 is incompatible with Spring Boot 4.2.0 at runtime (missing `WebServerInitializedEvent`), so it was replaced.
- H2 driver class is `org.h2.Driver` (not `org.h2.database.Driver`).
- Tests: JUnit + Spring MockMvc tests exist for `order-service` and `payment-service`. Maven `surefire-api` is not in the offline local repo, so `mvn test` cannot run here without network access; tests execute once the plugin is available.
