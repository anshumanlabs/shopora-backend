# card-validation-service

**Shopora independent microservice** — Non-persistent card input validation starter. Never logs or stores card numbers or CVV; production checkout should prefer gateway tokenization/hosted fields.

## Stack
- Java 21 / Spring Boot 3.5.7 / Maven
- Port: `8083`

## Run locally
Prerequisite: Java 21 and Maven 3.9+.

```bash
mvn clean spring-boot:run
```

Build JAR:
```bash
mvn clean package
java -jar target/card-validation-service-0.0.1-SNAPSHOT.jar
```

Health endpoint: `http://localhost:8083/actuator/health`

## Docker
```bash
mvn clean package
docker build -t shopora-card-validation-service .
docker run --rm -p 8083:8083 shopora-card-validation-service
```

## Notes
This is an independently runnable starter, not a production-complete implementation. Add business rules, authorization, observability, persistence where applicable, integration tests, and deployment secrets before production.
