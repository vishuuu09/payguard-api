# PayGuard API

A payments-processing REST API built with **Java 17, Spring Boot 3, Spring Data JPA and PostgreSQL**.
It focuses on what real payment services need: idempotent requests, a small payment state machine,
input validation, API-key security, automated tests, CI and containerization, plus an optional
**Amazon Bedrock** integration for AI-generated payment summaries.

## Features
- `POST /api/payments` creates a payment. The `Idempotency-Key` header makes retries safe: the same key returns the original payment (HTTP 200) instead of creating a duplicate (HTTP 201 on first create). A unique database constraint also protects against concurrent duplicates.
- Payments above 100,000 are held as `PENDING_REVIEW`; others are `COMPLETED`.
- `POST /api/payments/{id}/refund` moves `COMPLETED` payments to `REFUNDED`; any other state returns HTTP 409.
- `GET /api/payments/{id}` and `GET /api/payments?customerId=...`
- `GET /api/payments/{id}/summary` returns a short summary of the payment. With `AI_PROVIDER=bedrock` it calls Amazon Bedrock (Converse API) with a prompt grounded on the stored record, and falls back to a rule-based summary if the call fails.
- Bean validation with consistent JSON errors, `X-API-Key` authentication, and `/actuator/health`.

## Run it
```bash
docker compose up --build
```
Then:
```bash
curl -X POST localhost:8080/api/payments \
  -H "X-API-Key: dev-secret-key" -H "Idempotency-Key: demo-1" \
  -H "Content-Type: application/json" \
  -d '{"customerId":"C1","amount":250.00,"currency":"INR"}'
```
Run the same command again: you get the same payment back with HTTP 200.

## Test
```bash
mvn verify
```
JUnit 5 + Mockito unit tests for the service layer, and MockMvc integration tests (H2) for the API.
GitHub Actions (`.github/workflows/ci.yml`) runs the tests and builds the Docker image on every push.

## Configuration
| Variable | Default | Purpose |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | local Postgres | database connection |
| `API_KEY` | `dev-secret-key` | value required in `X-API-Key` |
| `AI_PROVIDER` | `rules` | `rules` or `bedrock` |
| `BEDROCK_MODEL_ID` | `anthropic.claude-3-haiku-20240307-v1:0` | Bedrock model to call |

AWS deployment steps (ECR + App Runner/ECS) are in [docs/aws-deploy.md](docs/aws-deploy.md).
