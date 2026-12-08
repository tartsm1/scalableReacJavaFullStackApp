# Java Timetracking API

A time-tracking REST API built with [Quarkus](https://quarkus.io/). Tasks (date, project, hours, description) are stored per user in AWS DynamoDB, and requests are authenticated with AWS Cognito JWT tokens.

> Built on Quarkus (3.37.x, Java 25).

## Architecture

| Component | Role |
|---|---|
| `TaskResource` | JAX-RS endpoints under `/api` |
| `AuthenticationFilter` / `@Secured` | Request filter that authenticates endpoints marked with `@Secured` (optionally `@Secured(roles = "...")` for Cognito group checks) |
| `AuthMiddleware` | Auth logic: Cognito JWT validation, or a fixed `devuser` in dev mode |
| `CognitoAuthService` | Verifies JWTs against the Cognito JWKS endpoint (verifiers cached per key ID) |
| `TaskService` | DynamoDB persistence (`Tasks` table) |
| `DynamoDBClientProvider` | CDI producer for the DynamoDB client (region + optional endpoint override) |
| `GlobalExceptionMapper` | Maps unexpected failures to `500 {"error": message}` |

## API

All endpoints are prefixed with `/api`. Endpoints marked *auth* require an `Authorization: Bearer <Cognito JWT>` header (skipped in dev mode).

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/test` | no | Health check, returns `Ok` |
| GET | `/api/authtest` | yes | Returns the authenticated username |
| GET | `/api/tasks` | yes | List the current user's tasks |
| GET | `/api/tasks/{id}` | yes | Get one task (404 if missing, 403 if owned by another user) |
| POST | `/api/tasks` | yes | Create a task, returns 201 with the created task |
| PUT | `/api/tasks/{id}` | yes | Update a task, returns 204 |
| DELETE | `/api/tasks/{id}` | yes | Delete a task, returns 204 |

Example task JSON:

```json
{ "id": 1, "date": "2023-10-27", "project": "Project A", "hours": 8, "task": "Coding" }
```

## Configuration

Everything is configured through environment variables (see `src/main/resources/application.properties`):

| Variable | Required | Description |
|---|---|---|
| `port` | no (default `8888`) | HTTP port |
| `host` | no (default `0.0.0.0`) | Bind address |
| `dev` | no (default `false`) | `true` = dev mode: no Cognito validation, all requests run as `devuser` |
| `COGNITO_USER_POOL_ID` | yes, unless `dev=true` | Cognito user pool (format `region_poolid`) |
| `COGNITO_CLIENT_ID` | yes, unless `dev=true` | Cognito app client ID |
| `AWS_REGION` | yes, unless `dev=true` | AWS region (DynamoDB defaults to `eu-north-1` if unset) |
| `DYNAMODB_ENDPOINT` | no | Endpoint override, e.g. `http://localhost:8000` for DynamoDB Local |
| `CORS_ENABLED` | no | `true` turns on the CORS filter (default `false`); when on, requests from origins not in `ALLOWED_ORIGINS` get 403 |
| `ALLOWED_ORIGINS` | no | Comma-separated CORS origins, used only when `CORS_ENABLED=true` |

Missing Cognito configuration in non-dev mode fails at startup.

## Running locally

Requires Java 25. Against a local DynamoDB (e.g. DynamoDB Local on port 8000) with auth disabled:

```bash
dev=true DYNAMODB_ENDPOINT=http://localhost:8000 AWS_REGION=eu-north-1 \
AWS_ACCESS_KEY_ID=fake AWS_SECRET_ACCESS_KEY=fake \
./gradlew quarkusDev
```

`quarkusDev` gives live reload; the Dev UI is at <http://localhost:8888/q/dev/>.

To run the packaged app instead:

```bash
./gradlew build
dev=true DYNAMODB_ENDPOINT=http://localhost:8000 java -jar build/quarkus-app/quarkus-run.jar
```

The DynamoDB table is named `Tasks` with a numeric `id` partition key, plus a
global secondary index `username-index` (partition key `username`, type String)
that `listTasks` queries instead of scanning the table. Create the index once
per environment (append `--endpoint-url http://localhost:8000` for DynamoDB
Local):

```bash
aws dynamodb update-table --table-name Tasks \
  --attribute-definitions AttributeName=username,AttributeType=S \
  --global-secondary-index-updates '[{"Create":{"IndexName":"username-index","KeySchema":[{"AttributeName":"username","KeyType":"HASH"}],"Projection":{"ProjectionType":"ALL"},"ProvisionedThroughput":{"ReadCapacityUnits":5,"WriteCapacityUnits":5}}}]'
```

Drop the `ProvisionedThroughput` field if the table uses on-demand
(`PAY_PER_REQUEST`) billing; provisioned tables require it.

GSI queries are eventually consistent: a task created milliseconds earlier may
briefly be missing from the list — acceptable for this app.

## Tests

```bash
./gradlew test
```

HTTP-level tests (`TaskResourceTest`) run under the Quarkus test profile: dev auth mode against `http://localhost:8000` (a running DynamoDB Local is optional — error responses are accepted where it is down). The rest are plain JUnit/Mockito unit tests.

## Docker

```bash
docker build -t java_timetracking .
# production-like
docker run -p 8888:8888 \
  -e COGNITO_USER_POOL_ID=... -e COGNITO_CLIENT_ID=... -e AWS_REGION=eu-north-1 \
  java_timetracking
# development against DynamoDB Local on the host
docker run -p 8888:8888 -e dev=true \
  -e DYNAMODB_ENDPOINT=http://host.docker.internal:8000 \
  -e AWS_ACCESS_KEY_ID=fake -e AWS_SECRET_ACCESS_KEY=fake \
  java_timetracking
```

## Deployment

- `build.sh <tag>` — builds the Docker image and pushes it to ECR (edit the account/registry first)
- `run-server.sh` — runs the fast-jar (`quarkus-app/quarkus-run.jar`) directly on a server, e.g. EC2; deploy the whole `build/quarkus-app/` directory
