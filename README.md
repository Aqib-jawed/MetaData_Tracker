# Metadata Change Tracker

Metadata Change Tracker is a Spring Boot 3 backend for versioning structured JSON metadata, inspired by DevSecOps workflows where Salesforce org configuration must be tracked, diffed, audited, and safely rolled back. It behaves like a focused "Git for JSON configs": every change creates an immutable version, diffs are cached, and rollback creates new history instead of rewriting it.

## Architecture

The application is organized into three layers:

1. **API layer**: `AuthController` and `MetadataController` validate DTOs, document endpoints with Swagger, and delegate to services.
2. **Service layer**: metadata versioning, checksum canonicalization, diff computation, rollback creation, authentication, and transaction boundaries.
3. **Persistence layer**: Spring Data JPA repositories backed by PostgreSQL 15, Flyway migrations, JSONB payload storage, and a diff cache table.

## Tech Stack

| Area | Technology |
| --- | --- |
| Runtime | Java 21, Spring Boot 3.2.x |
| API | Spring MVC, Bean Validation, Springdoc OpenAPI 2.x |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL 15 JSONB |
| Security | Spring Security 6, JWT with jjwt 0.12.x, BCrypt |
| Migrations | Flyway |
| Testing | JUnit 5, Mockito, MockMvc, H2 |
| Build/DevOps | Maven, Docker, docker-compose, GitHub Actions |

## Local Setup

Start PostgreSQL and the application:

```bash
docker-compose up --build
```

Swagger UI is available at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).

Seed users:

| Username | Password |
| --- | --- |
| `admin` | `admin123` |
| `user` | `user1234` |

## Authentication

Register:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"dev","email":"dev@example.com","password":"devpass123"}'
```

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

Use the returned token:

```bash
export TOKEN="paste-jwt-here"
```

## Metadata API

Create metadata:

```bash
curl -X POST http://localhost:8080/api/metadata \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "namespace":"salesforce",
    "type":"FieldDefinition",
    "name":"Renewal_Risk__c",
    "description":"Renewal risk score",
    "changeSummary":"Initial field",
    "payload":{"apiName":"Renewal_Risk__c","type":"Picklist","values":["Low","Medium","High"]}
  }'
```

List metadata:

```bash
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/metadata?namespace=salesforce&page=0&size=10"
```

Get latest payload:

```bash
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account_Health_Score__c
```

Update metadata:

```bash
curl -X PUT http://localhost:8080/api/metadata/salesforce/FieldDefinition/Renewal_Risk__c \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"changeSummary":"Add Critical value","payload":{"apiName":"Renewal_Risk__c","type":"Picklist","values":["Low","Medium","High","Critical"]}}'
```

Soft delete metadata:

```bash
curl -X DELETE -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/metadata/salesforce/FieldDefinition/Renewal_Risk__c
```

Version history:

```bash
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account_Health_Score__c/history?page=0&size=20"
```

Specific version:

```bash
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account_Health_Score__c/versions/2
```

Diff versions:

```bash
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account_Health_Score__c/diff?from=2&to=5"
```

Rollback:

```bash
curl -X POST http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account_Health_Score__c/rollback \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"targetVersion":2,"reason":"Revert bad deploy"}'
```

## Diff Engine

The diff engine recursively traverses two Jackson `JsonNode` trees in parallel. Object fields are compared by sorted key, nested objects recurse by dot-path, arrays are compared element by element by index, and primitive or null value changes are reported as `ADDED`, `REMOVED`, or `MODIFIED`. The first request for an object/version pair writes the result to `diff_cache`; later requests return the cached JSONB result.

## Rollback Model

Rollback never deletes or mutates history. The service loads the target version payload, creates a new latest version with `isRollback=true`, records `rollbackFrom`, and stores a summary like `Rollback to version 2: Revert bad deploy`. This keeps the audit trail complete while restoring a known-good payload.

## Tests

```bash
./mvnw test
```

## Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/metatrack_db` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | dev-only default | HMAC signing secret |
| `PORT` | `8080` | Application port |

## Deployment

[Live Demo](https://...)
