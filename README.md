# PayGuard API

[![CI](https://github.com/vishuuu09/payguard-api/actions/workflows/main.yml/badge.svg)](https://github.com/vishuuu09/payguard-api/actions/workflows/main.yml)

A payments-processing REST API built with **Java 17, Spring Boot 3, Spring Data JPA and PostgreSQL**.
It focuses on what real payment services need: idempotent requests, a small payment state machine,
input validation, API-key security, automated tests, CI and containerization. It also includes an
optional **Amazon Bedrock** integration for AI-generated payment summaries.

> The project source lives in the [`payguard-api/`](payguard-api) folder of this repository.

## Tech stack
- **Language and framework:** Java 17, Spring Boot 3.3, Spring Web, Spring Data JPA, Bean Validation
- **Database:** PostgreSQL (H2 for tests)
- **Testing:** JUnit 5, Mockito, MockMvc
- **DevOps:** Maven, Docker, Docker Compose, GitHub Actions
- **Cloud and AI (optional):** AWS SDK v2, Amazon Bedrock (Converse API)

## Features
- **Idempotent payment creation.** `POST /api/payments` requires an `Idempotency-Key` header. Retrying with the same key returns the original payment (HTTP 200) instead of creating a duplicate (HTTP 201 on first create). A unique database constraint also protects against concurrent duplicate requests.
- **Payment state machine.** Payments above 100,000 are held as `PENDING_REVIEW`; all others are `COMPLETED`. Only `COMPLETED` payments can be refunded; any other state returns HTTP 409.
- **Validation and error handling.** Bean validation with consistent JSON error responses (400, 404, 409).
- **Security.** Every `/api` request needs a valid `X-API-Key` header; `/actuator/health` stays open.
- **Optional AI summaries.** `GET /api/payments/{id}/summary` returns a short summary. With `AI_PROVIDER=bedrock` it calls Amazon Bedrock with a prompt grounded on the stored payment record and falls back to a rule-based summary if the call fails. This requires your own AWS credentials and Bedrock model access.

## API
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/payments` | Create a payment (header `Idempotency-Key` required) |
| GET | `/api/payments/{id}` | Get a payment |
| GET | `/api/payments?customerId=...` | List a customer's payments |
| POST | `/api/payments/{id}/refund` | Refund a completed payment |
| GET | `/api/payments/{id}/summary` | Short summary of a payment |
| GET | `/actuator/health` | Health check |

All `/api` calls need the header `X-API-Key: dev-secret-key` (default, see Configuration).

## Run it
You need Docker. From the repository root:
```bash
cd payguard-api
docker compose up --build
```
Create a payment:
```bash
curl -X POST localhost:8080/api/payments \
  -H "X-API-Key: dev-secret-key" -H "Idempotency-Key: demo-1" \
  -H "Content-Type: application/json" \
  -d '{"customerId":"C1","amount":250.00,"currency":"INR"}'
```
Run the same command again: you get the same payment back with HTTP 200 instead of a duplicate.

## Test
```bash
cd payguard-api
mvn verify
```
12 automated tests: 6 JUnit 5 + Mockito unit tests for the service layer (limits, idempotency, refund rules) and 6 MockMvc integration tests for the API (authentication, validation, idempotent replay, refund flow, 404). GitHub Actions runs the tests and builds the Docker image on every push.

## Configuration
| Variable | Default | Purpose |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | local Postgres | database connection |
| `API_KEY` | `dev-secret-key` | value required in `X-API-Key` (change it for any real deployment) |
| `AI_PROVIDER` | `rules` | `rules` or `bedrock` |
| `BEDROCK_MODEL_ID` | `anthropic.claude-3-haiku-20240307-v1:0` | Bedrock model to call |

## Project structure
```
payguard-api/
├── src/main/java/com/saivishal/payguard/
│   ├── web/        controller, API-key filter, exception handler
│   ├── service/    payment business rules (idempotency, state machine)
│   ├── repo/       Spring Data JPA repository
│   ├── model/      Payment entity and status enum
│   ├── dto/        request/response records
│   └── ai/         summary service (rule-based and Amazon Bedrock)
├── src/test/       unit and integration tests
├── Dockerfile, docker-compose.yml
└── docs/aws-deploy.md   optional AWS deployment steps
```

## Possible next steps
Flyway migrations, JWT instead of a static API key, deployment to AWS (ECR + App Runner/ECS, steps in `payguard-api/docs/aws-deploy.md`), and rate limiting.

