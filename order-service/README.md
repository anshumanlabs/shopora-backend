# order-service

**Shopora independent microservice** — Order creation, status tracking, and customer notification workflow after verified successful payment.

## Stack
- Java 21 / Spring Boot 3.5.7 / Maven
- Port: `8085`

## Run locally
Prerequisite: Java 21 and Maven 3.9+.

```bash
mvn clean spring-boot:run
```

Build JAR:
```bash
mvn clean package
java -jar target/order-service-0.0.1-SNAPSHOT.jar
```

Health endpoint: `http://localhost:8085/actuator/health`

## Docker
```bash
mvn clean package
docker build -t shopora-order-service .
docker run --rm -p 8085:8085 shopora-order-service
```

## Notes
This is an independently runnable starter, not a production-complete implementation. Add business rules, authorization, observability, persistence where applicable, integration tests, and deployment secrets before production.
