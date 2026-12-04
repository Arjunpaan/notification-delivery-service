# Notification Delivery Service

Accepts email and SMS requests through a REST API and sends them in the background.
The email/SMS provider is a mock; nothing is really sent.

Java 21, Spring Boot, Kafka, PostgreSQL, Docker, GitHub Actions.

## How it works

```
Client -> REST API -> PostgreSQL (notifications + outbox, one transaction)
                          |
                    outbox publisher -> Kafka -> consumer -> mock provider
                                                    | fails
                                             retry topics (1s, 2s, 4s) -> dead-letter topic
```

| Problem | Solution |
|---|---|
| Kafka is down when a request arrives | Request is saved in the outbox table and published later |
| Provider fails | Up to 4 attempts with increasing delay, then dead-letter topic and status `FAILED` |
| Same message arrives twice | Row is locked; a notification already `SENT` is skipped |

## Run

Needs Docker.

```bash
docker compose up --build
```

```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"channel":"EMAIL","recipient":"user@example.com","message":"hello"}'

curl http://localhost:8080/api/notifications/<id>
```

Mock provider rules: a recipient containing `flaky` fails twice then succeeds; `fail` always fails.

## Test

```bash
mvn verify                    # unit and integration tests (needs Java 21, Maven and Docker)
./scripts/demo.sh             # success, retry and failure cases (app must be running)
./scripts/outage-test.sh 100  # Kafka outage check (app must be running)
```

## CI/CD

GitHub Actions runs the tests on every push and pull request.
On `main`, if tests pass, it publishes a Docker image to GitHub Container Registry.

## Limitations

- Delivery is at-least-once. If the app crashes after the provider accepts a message but
  before the database commit, that message can be sent again.
- A database transaction stays open during the provider call. With a slow real provider,
  this should be redesigned.
- Single Kafka broker and no API authentication: meant for learning, not production.
