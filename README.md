# PigeonFlag

Self-hosted feature flag service. Define flags, target users, roll out
gradually, and call a tiny evaluation API from your apps.

- **Backend**: Spring Boot 3.5 (Java 21), PostgreSQL via JPA + Flyway,
  Spring Security with JWT for the admin API and an API-key filter for
  evaluations.
- **Frontend**: React 19 + TypeScript + Vite, with React Router, an admin
  dashboard, and an evaluate playground.
- **Docs & ops**: OpenAPI / Swagger UI, Docker Compose for one-command
  bootstrap, Testcontainers-backed integration tests, GitHub Actions CI.

## Architecture

```
   browser                              your apps / SDKs
      |                                       |
      |  Bearer JWT                           |  X-API-Key
      v                                       v
+-----------+  /api/v1/admin/**       /api/v1/evaluate
|  React    | --------------------> +--------------------+
|  admin UI |                       | Spring Boot API    |
+-----------+                       |  - JwtAuth filter  |
                                    |  - ApiKey filter   |
                                    |  - FlagEvaluator   |
                                    +---------+----------+
                                              |
                                              v
                                       PostgreSQL (Flyway)
```

The admin UI talks to the secured admin API. Integrations call the
evaluate endpoint with a per-environment API key. Both share the same
`feature_flags` table; we never expose admin entities to integrations.

## Run with Docker (recommended)

Requires Docker 24+ and Docker Compose v2.

```bash
cp .env.example .env       # then edit secrets
docker compose up --build
```

When everything is healthy:

| Service       | URL                                      |
|---------------|------------------------------------------|
| Admin UI      | http://localhost:8081                    |
| API           | http://localhost:8080                    |
| Swagger UI    | http://localhost:8080/swagger-ui.html    |
| OpenAPI JSON  | http://localhost:8080/v3/api-docs        |
| PostgreSQL    | localhost:5432 (`pigeongate_db`)         |

The frontend container proxies `/api`, `/v3/api-docs`, `/swagger-ui`, and
`/actuator/` to the backend, so you can keep using `localhost:8081` for
everything.

## Run locally without Docker

Backend (terminal 1):

```bash
cd pigeongate
DB_URL=jdbc:postgresql://localhost:5432/pigeongate_db \
DB_USER=pigeonuser DB_PASSWORD=changeme \
PIGEONFLAG_JWT_SECRET="change-me-please-this-must-be-at-least-32-bytes-long" \
./gradlew bootRun
```

You will need a PostgreSQL 16+ instance with a database named
`pigeongate_db`. The easiest way is `docker compose up postgres` and then
run the backend on the host.

Frontend (terminal 2):

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. Vite proxies `/api` to `http://localhost:8080`,
so requests work with no extra config.

## API at a glance

```bash
# 1. Sign up
curl -s http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"correct horse"}'
# => { "token": "...", "user": { ... } }

TOKEN=...   # paste the value above

# 2. Create a project (auto-creates dev/staging/production environments)
curl -s http://localhost:8080/api/v1/admin/projects \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Demo Shop"}'

# 3. Mint an API key for the development environment
curl -s http://localhost:8080/api/v1/admin/projects/1/environments/1/api-keys \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"server"}'
# => { "key": { "id": 1, "prefix": "pgnf_", "last4": "....", ... }, "token": "pgnf_..." }
# Save the token; the server only stores its hash.

# 4. Create a flag
curl -s http://localhost:8080/api/v1/admin/projects/1/environments/1/flags \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"flagKey":"checkout-v2","defaultEnabled":false,
        "rules":[{"type":"percentage","percentage":25}]}'

# 5. Evaluate from your app
curl -s http://localhost:8080/api/v1/evaluate \
  -H 'X-API-Key: pgnf_...' -H 'Content-Type: application/json' \
  -d '{"flagKey":"checkout-v2","userId":"alice"}'
# => { "flagKey":"checkout-v2", "enabled":true, "reason":"PERCENTAGE_ROLLOUT" }
```

## Targeting model

Flag rules are stored as JSON and evaluated **in order**; the first matching
rule wins. If nothing matches, the flag falls back to its `defaultEnabled`
value. Three rule types are supported today:

- `user_list` - explicit allow/deny list of user ids.
- `attribute` - exact match on a context attribute (e.g. `plan == "pro"`).
- `percentage` - stable percentage rollout. The bucket is
  `SHA-256(flagKey + ":" + userId) mod 100`, so the same user always lands
  in the same bucket for a given flag, and buckets are independent across
  flags.

Each evaluation response includes a `reason` enum (`USER_LIST_MATCH`,
`PERCENTAGE_ROLLOUT`, `DEFAULT`, ...) so integrators can debug rollouts
without guessing.

## Design decisions

- **JWT instead of sessions** - the admin UI is decoupled from the API and
  could be hosted separately; stateless tokens make CORS straightforward
  and the API trivially horizontally scalable.
- **API keys are stored as SHA-256 digests**, never plaintext. The raw
  token is shown exactly once on creation, mirroring how Stripe and GitHub
  do it. Lost keys must be rotated.
- **Flyway from day one** - schema lives in
  [`pigeongate/src/main/resources/db/migration`](pigeongate/src/main/resources/db/migration/),
  so the DB always matches the code. Hibernate runs in `validate` mode.
- **Stable percentage bucketing via SHA-256**. Choosing a real hash gives
  a uniform distribution and makes rollouts reproducible across processes.
- **JSONB for rules** keeps the schema small and lets the rule shape evolve
  without N migrations. Rules are still typed in Java via a sealed
  `FlagRule` interface, so the compiler covers every variant.
- **Reason codes in evaluate responses** turn the API into something you
  can debug live, not a black box.

## Tests

```bash
cd pigeongate && ./gradlew test
```

- [`FlagEvaluatorTest`](pigeongate/src/test/java/com/pigeongate/flag/FlagEvaluatorTest.java) -
  pure-Java unit tests for rule evaluation, including a 5,000-sample check
  that the percentage rollout splits the population to within +/-3%.
- [`AdminFlowIntegrationTest`](pigeongate/src/test/java/com/pigeongate/AdminFlowIntegrationTest.java) -
  end-to-end MockMvc test against a Testcontainers PostgreSQL: register,
  create project + flag + key, evaluate, and verify cross-tenant isolation.

The integration tests need Docker available locally.

## Roadmap

Planned in follow-ups:

- SSE / WebSocket live flag updates.
- Audit log + change history per flag.
- Multi-variate flags and A/B variants.
- Official client SDKs (npm + maven) building on the existing evaluate API.

## Project layout

```
pigeongate/        Spring Boot service
  src/main/java/com/pigeongate
    admin/         REST + service layer for projects, envs, keys, flags
    api/           Error handling, OpenAPI config, slug helper
    auth/          Register/login controller
    domain/        JPA entities and repositories
    evaluate/      Public evaluation endpoint
    flag/          FlagEvaluator + rule types
    security/      JWT/API-key filters, password hashing, security chain
  src/main/resources/db/migration/   Flyway SQL
frontend/          Vite + React 19 + TypeScript admin UI
  src/api/         typed fetch wrapper + endpoint definitions
  src/auth/        auth context + hook
  src/pages/       login, register, projects, environments, playground
  src/ui/          layout, modal, toast
docker-compose.yml One-command stack: postgres + backend + frontend
```
