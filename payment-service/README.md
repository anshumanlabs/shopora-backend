# payment-service

**Shopora independent microservice** — Payment orchestration starter with gateway-token based API. This scaffold uses a mock response and must be connected to a gateway sandbox before real payments.

## Stack
- Java 21 / Spring Boot 3.5.7 / Maven
- Port: `8084`

## Run locally
Prerequisite: Java 21 and Maven 3.9+.

```bash
mvn clean spring-boot:run
```

Build JAR:
```bash
mvn clean package
java -jar target/payment-service-0.0.1-SNAPSHOT.jar
```

Health endpoint: `http://localhost:8084/actuator/health`

## Docker
```bash
mvn clean package
docker build -t shopora-payment-service .
docker run --rm -p 8084:8084 shopora-payment-service
```

## Notes
This is an independently runnable starter, not a production-complete implementation. Add business rules, authorization, observability, persistence where applicable, integration tests, and deployment secrets before production.
