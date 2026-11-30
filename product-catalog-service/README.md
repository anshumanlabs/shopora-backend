# product-catalog-service

**Shopora independent microservice** — Product details, categories, prices, product availability and inventory-facing catalog APIs.

## Stack
- Java 21 / Spring Boot 3.5.7 / Maven
- Port: `8082`

## Run locally
Prerequisite: Java 21 and Maven 3.9+.

```bash
mvn clean spring-boot:run
```

Build JAR:
```bash
mvn clean package
java -jar target/product-catalog-service-0.0.1-SNAPSHOT.jar
```

Health endpoint: `http://localhost:8082/actuator/health`

## Docker
```bash
mvn clean package
docker build -t shopora-product-catalog-service .
docker run --rm -p 8082:8082 shopora-product-catalog-service
```

## Notes
This is an independently runnable starter, not a production-complete implementation. Add business rules, authorization, observability, persistence where applicable, integration tests, and deployment secrets before production.
