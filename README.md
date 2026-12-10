# GRaCe-GRC-sandbox

Local development environment for GRaCe-GRC: one Docker Compose setup with the databases and the
services.

> **Status:** PostgreSQL, LocalStack (S3, SNS and SQS), the Regulatory API, the Control API, the Control Mapping API, the regulatory ingestion service, the admin console service and the admin console UI, with example data.

## Layout

| Path | Contents |
|---|---|
| `compose/compose.yaml` | Services of the environment |
| `compose/compose.build.yaml` | Override that runs locally built images instead of the published ones |
| `compose/.env.example` | Configuration defaults |
| `compose/postgres/init/` | Scripts that create the databases and users on first start |
| `compose/localstack/init/ready.d/` | Script that creates the bucket, topic and queues every time LocalStack starts |
| `compose/healthcheck/` | Probe used by the Java services' healthchecks |
| `compose/seed/` | Example data created on every start when it is missing |

## Prerequisites
- Docker with Docker Compose v2 (`docker compose version`)
- Ports `5432`, `4566`, `8080`, `8081`, `8082`, `8083`, `8084` and `4200` free, or other ports set in `compose/.env`

## Start and stop
Run every command from the `compose` folder:

```bash
cd compose
docker compose up -d --wait
docker compose ps
docker compose down
```

`--wait` returns once every service is healthy.

## Example data
The one-shot `seed` service runs `compose/seed/Seed.java` once the Regulatory API, the Control API and
the Control Mapping API are healthy. It calls their APIs (not the database), with `createdBy` and
`reviewedBy` set to `sandbox-seed`, and creates each example only when it is missing. It matches on
the authority name, framework name, file title, provision reference, group and control reference,
and the requirement and control pair, so restarting never duplicates anything and data entered by
hand is kept (an existing `AC` group or `AC-2` control is reused as it is).

| Example | Contents |
|---|---|
| U.S. Department of Health and Human Services | HIPAA Security Rule: administrative (164.308) and technical (164.312) safeguards |
| European Union | GDPR: Articles 5, 25 and 32 |
| Financial Conduct Authority | SYSC, a framework with no files yet |
| Control library | NIST SP 800-53 style groups `AC`, `AT`, `AU`, `IA`, `RA` and `SC`, controls such as `AC-2` with the enhancement `AC-2(1)` |
| Mappings | Between the requirements and controls, in every review state |

Some requirements, controls and mappings are `PENDING`, so the review queue has work, and one
control and one mapping are `REJECTED`. Coverage shows partly covered files (HIPAA 4 of 5, GDPR 1 of 3).
The files have no content: upload a PDF from the file page to try the intake.

Start without the examples, or run the seed again by hand:

```bash
docker compose up -d --wait --scale seed=0
docker compose run --rm seed
docker compose logs seed
```

## Services

| Service | Image | Port | Depends on |
|---|---|---|---|
| `postgres` | `postgres:18-alpine` | `5432` | |
| `localstack` | `localstack/localstack:4.14.0` | `4566` | S3, SNS and SQS ([ADR 0008](https://github.com/GRaCe-GRC/GRaCe-GRC-docs/blob/main/adr/0008-localstack-in-the-sandbox.md)) |
| `regulatory-api` | `ghcr.io/grace-grc/regulatory-api` | `8080` | `postgres` (healthy) |
| `control-api` | `ghcr.io/grace-grc/control-api` | `8083` | `postgres` (healthy); uses schema `controls` of the `controls` database |
| `control-mapping-api` | `ghcr.io/grace-grc/control-mapping-api` | `8084` | `postgres` (healthy); uses schema `control_mappings` of the `controls` database |
| `regulatory-ingestion-service` | `ghcr.io/grace-grc/regulatory-ingestion-service` | `8081` | `regulatory-api` (healthy), called at `http://regulatory-api:8080`; `localstack` (healthy), reached at `http://localstack:4566` |
| `admin-console-service` | `ghcr.io/grace-grc/admin-console-service` | `8082` | `regulatory-ingestion-service`, `regulatory-api`, `control-api` and `control-mapping-api` (healthy), called at `http://regulatory-ingestion-service:8080`, `http://regulatory-api:8080` (edits), `http://control-api:8080` and `http://control-mapping-api:8080` |
| `seed` | `eclipse-temurin:25-jdk` | | `regulatory-api`, `control-api` and `control-mapping-api` (healthy); exits after creating the example data |
| `admin-console-ui` | `ghcr.io/grace-grc/admin-console-ui` | `4200` | `admin-console-service` (healthy); nginx sends `/api` to `http://admin-console-service:8080` |

```bash
curl -i -H 'Content-Type: application/json' \
  -d '{"name":"European Banking Authority","jurisdiction":"EU","createdBy":"me"}' \
  http://localhost:8081/api/v1/authorities
curl http://localhost:8081/api/v1/authorities
curl http://localhost:8080/api/v1/authorities
```

The admin console service serves the dashboard API on port `8082`. `GET /api/dashboard` returns
everything the admin console shows in one call: the authorities with their frameworks, files,
requirement trees, mapped controls and coverage, and the control library. The service reads the
ingestion service, control-api and control-mapping-api in parallel to build it. Creates and deletes of
regulatory data go through the ingestion service; edits (`PUT`) go straight to the Regulatory API.

```bash
curl -i -H 'Content-Type: application/json' \
  -d '{"name":"Financial Conduct Authority","jurisdiction":"UK"}' \
  http://localhost:8082/api/dashboard/authorities
curl -i -X PUT -H 'Content-Type: application/json' \
  -d '{"name":"Financial Conduct Authority","jurisdiction":"UK","enabled":false}' \
  http://localhost:8082/api/dashboard/authorities/<authority id>
curl http://localhost:8082/api/dashboard
```

It sets `createdBy` to `admin-console` and creates the authority through the ingestion service.

The Control API serves control groups and controls on port `8083`:

```bash
curl -i -H 'Content-Type: application/json' \
  -d '{"groupRef":"AC","title":"Access Control","createdBy":"me"}' \
  http://localhost:8083/api/v1/control-groups
curl -i -H 'Content-Type: application/json' \
  -d '{"groupId":"<group id>","controlRef":"AC-2","title":"Account Management","createdBy":"me"}' \
  http://localhost:8083/api/v1/controls
curl 'http://localhost:8083/api/v1/controls?groupId=<group id>'
```

Use the id from the `Location` header of the first request as `<group id>`.

The Control Mapping API links requirements to controls on port `8084`. It stores both as ids and
does not check that they exist:

```bash
curl -i -H 'Content-Type: application/json' \
  -d '{"requirementId":"<requirement id>","controlId":"<control id>","createdBy":"me"}' \
  http://localhost:8084/api/v1/control-mappings
curl 'http://localhost:8084/api/v1/control-mappings?requirementId=<requirement id>'
```

## LocalStack (S3, SNS and SQS)
LocalStack emulates the AWS services of the file intake
([design note](https://github.com/GRaCe-GRC/GRaCe-GRC-docs/blob/main/systems/control-mapping/file-intake.md)).
It is pinned to `4.14.0`, the last community image that runs without an auth token, and makes no
outbound calls (`SKIP_SSL_CERT_DOWNLOAD=1`, `DISABLE_EVENTS=1`). On every start,
`compose/localstack/init/ready.d/01-regulatory-files.sh` creates:

| Resource | Name | Settings |
|---|---|---|
| S3 bucket | `grace-grc-regulatory-files` | Versioning enabled |
| SNS topic | `regulation-ingested` | `arn:aws:sns:us-east-1:000000000000:regulation-ingested` |
| SQS queue | `regulatory-engine-regulation-ingested` | Subscribed to the topic with raw message delivery; dead-letter queue after 5 receives |
| SQS queue | `regulatory-engine-regulation-ingested-dlq` | Dead-letter queue |

The healthcheck passes once the script has finished (`/_localstack/init/ready` reports
`"completed": true`), so services that depend on a healthy `localstack` start after the resources
exist.

The regulatory ingestion service gets these settings in `compose.yaml`:

| Variable | Value |
|---|---|
| `AWS_ENDPOINT_URL` | `http://localstack:4566` |
| `AWS_REGION` | `us-east-1` |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` | `test` (LocalStack accepts any; not secrets) |
| `REGULATORY_FILES_BUCKET` | `grace-grc-regulatory-files` |
| `REGULATION_INGESTED_TOPIC_ARN` | `arn:aws:sns:us-east-1:000000000000:regulation-ingested` |

`000000000000` is LocalStack's fixed local account.

Use the AWS CLI inside the container (`awslocal` points it at LocalStack):

```bash
docker compose exec localstack awslocal s3 ls
docker compose exec localstack awslocal s3 ls s3://grace-grc-regulatory-files --recursive
docker compose exec localstack awslocal s3api get-bucket-versioning --bucket grace-grc-regulatory-files
docker compose exec localstack awslocal sns list-subscriptions
docker compose exec localstack awslocal sqs list-queues
docker compose exec localstack awslocal sqs receive-message \
  --queue-url http://localhost:4566/000000000000/regulatory-engine-regulation-ingested \
  --wait-time-seconds 5 --message-attribute-names All
```

`receive-message` does not delete the message: it becomes visible again after the visibility timeout
and moves to the dead-letter queue after 5 receives. Delete it with `awslocal sqs delete-message`
and the `ReceiptHandle` from the output. To publish a test message:

```bash
docker compose exec localstack awslocal sns publish \
  --topic-arn arn:aws:sns:us-east-1:000000000000:regulation-ingested \
  --message '{"eventType":"RegulationIngested"}'
```

LocalStack keeps its state in memory: when the `localstack` container restarts, the bucket, topic and
queues are created again empty, while PostgreSQL still has the `files` rows. Reset both together
with `docker compose down -v`.

## Walkthrough

1. `docker compose up -d --wait` from `compose/`, and wait until every service is healthy.
2. Open http://localhost:4200. It redirects to the authorities dashboard and shows the table.
3. Fill in **Name** and **Jurisdiction** and create the authority. It appears in the table, created
   by `admin-console`.
4. Create it again with the same name: the form shows that the name already exists.
5. Check the database:

   ```bash
   docker compose exec postgres psql -U postgres -d regulatory -c 'select name, jurisdiction, enabled, created_by from authorities'
   ```

The first request creates an authority through the ingestion service (`201` with a `Location`
header); the other two read it through the ingestion service and directly from the Regulatory API.

Images use the `latest` tag by default. `docker compose up` does not download a newer `latest` on
its own, so update them first:

```bash
docker compose pull
docker compose up -d --wait
```

To run a specific release, set the tag in `compose/.env` (for example `REGULATORY_API_TAG=0.1.0` or
`CONTROL_API_TAG=0.1.0`, `CONTROL_MAPPING_API_TAG=0.1.0`, `REGULATORY_INGESTION_SERVICE_TAG=0.1.0`, `ADMIN_CONSOLE_SERVICE_TAG=0.1.0`, `ADMIN_CONSOLE_UI_TAG=0.1.0`).
The published Java images are `linux/amd64`; `compose.yaml` sets `platform: linux/amd64` on the Java
services so Docker pulls and runs them on Apple silicon too, under emulation (they start more slowly). The UI image is published for `linux/amd64` and `linux/arm64`.

### Healthchecks
The service images have no shell, `curl` or `wget`, and their Java runtime cannot run a `.java`
file directly. The one-shot `healthcheck-probe` service compiles `compose/healthcheck/HealthCheck.java`
with a JDK image into a shared volume, and each Java service runs it with its own Java runtime
against `/actuator/health`. `--wait` returns once every service is healthy.

### Running a local build
To try changes before they are released, build the image in the service repository and start the
sandbox with the override:

```bash
(cd ../../regulatory-api && ./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=regulatory-api:local)
(cd ../../control-api && ./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=control-api:local)
(cd ../../control-mapping-api && ./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=control-mapping-api:local)
(cd ../../regulatory-ingestion-service && ./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=regulatory-ingestion-service:local)
(cd ../../admin-console-service && ./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=admin-console-service:local)
docker compose -f compose.yaml -f compose.build.yaml up -d --wait
```

The override only changes the Java services to `regulatory-api:local`, `control-api:local`, `control-mapping-api:local`, `regulatory-ingestion-service:local`
and `admin-console-service:local` and never pulls them, so build them before using it. The UI is built
by Compose from `../../admin-console-ui` (its `Dockerfile`) as `admin-console-ui:local`:

```bash
docker compose -f compose.yaml -f compose.build.yaml up -d --wait --build admin-console-ui
```

## Configuration
The defaults work without any setup. To change them, copy the example file in `compose/` and edit it:

```bash
cp .env.example .env
```

| Variable | Default | Description |
|---|---|---|
| `POSTGRES_TAG` | `18-alpine` | PostgreSQL image tag |
| `POSTGRES_PORT` | `5432` | Port on your machine |
| `POSTGRES_USER` | `postgres` | Superuser |
| `POSTGRES_PASSWORD` | `postgres` | Superuser password |
| `REGULATORY_API_DB_PASSWORD` | `regulatory_api` | Password of the `regulatory_api` user |
| `CONTROL_API_DB_PASSWORD` | `control_api` | Password of the `control_api` user |
| `CONTROL_MAPPING_API_DB_PASSWORD` | `control_mapping_api` | Password of the `control_mapping_api` user |
| `LOCALSTACK_TAG` | `4.14.0` | LocalStack image tag (keep `4.14.0`: later tags need an auth token) |
| `LOCALSTACK_PORT` | `4566` | LocalStack port on your machine |
| `HEALTHCHECK_JDK_TAG` | `25-jdk` | `eclipse-temurin` image that compiles the healthcheck probe |
| `REGULATORY_API_IMAGE` | `ghcr.io/grace-grc/regulatory-api` | Regulatory API image |
| `REGULATORY_API_TAG` | `latest` | Regulatory API image tag |
| `REGULATORY_API_PORT` | `8080` | Regulatory API port on your machine |
| `REGULATORY_API_LOCAL_IMAGE` | `regulatory-api:local` | Image used by `compose.build.yaml` |
| `CONTROL_API_IMAGE` | `ghcr.io/grace-grc/control-api` | Control API image |
| `CONTROL_API_TAG` | `latest` | Control API image tag |
| `CONTROL_API_PORT` | `8083` | Control API port on your machine |
| `CONTROL_API_LOCAL_IMAGE` | `control-api:local` | Image used by `compose.build.yaml` |
| `CONTROL_MAPPING_API_IMAGE` | `ghcr.io/grace-grc/control-mapping-api` | Control Mapping API image |
| `CONTROL_MAPPING_API_TAG` | `latest` | Control Mapping API image tag |
| `CONTROL_MAPPING_API_PORT` | `8084` | Control Mapping API port on your machine |
| `CONTROL_MAPPING_API_LOCAL_IMAGE` | `control-mapping-api:local` | Image used by `compose.build.yaml` |
| `REGULATORY_INGESTION_SERVICE_IMAGE` | `ghcr.io/grace-grc/regulatory-ingestion-service` | Ingestion service image |
| `REGULATORY_INGESTION_SERVICE_TAG` | `latest` | Ingestion service image tag |
| `REGULATORY_INGESTION_SERVICE_PORT` | `8081` | Ingestion service port on your machine |
| `REGULATORY_INGESTION_SERVICE_LOCAL_IMAGE` | `regulatory-ingestion-service:local` | Image used by `compose.build.yaml` |
| `ADMIN_CONSOLE_SERVICE_IMAGE` | `ghcr.io/grace-grc/admin-console-service` | Admin console service image |
| `ADMIN_CONSOLE_SERVICE_TAG` | `latest` | Admin console service image tag |
| `ADMIN_CONSOLE_SERVICE_PORT` | `8082` | Admin console service port on your machine |
| `ADMIN_CONSOLE_SERVICE_LOCAL_IMAGE` | `admin-console-service:local` | Image used by `compose.build.yaml` |
| `ADMIN_CONSOLE_UI_IMAGE` | `ghcr.io/grace-grc/admin-console-ui` | Admin console UI image |
| `ADMIN_CONSOLE_UI_TAG` | `latest` | Admin console UI image tag |
| `ADMIN_CONSOLE_UI_PORT` | `4200` | Admin console UI port on your machine |
| `ADMIN_CONSOLE_UI_LOCAL_IMAGE` | `admin-console-ui:local` | Image built by `compose.build.yaml` |
| `ADMIN_CONSOLE_UI_SOURCE` | `../../admin-console-ui` | Clone that `compose.build.yaml` builds the UI from |

These values are for local use only. `compose/.env` is ignored by git.

## Databases

| Database | Schema | Owner | Used by |
|---|---|---|---|
| `regulatory` | `public` | `regulatory_api` | [regulatory-api](https://github.com/GRaCe-GRC/regulatory-api) |
| `controls` | `controls` | `control_api` | [control-api](https://github.com/GRaCe-GRC/control-api) |
| `controls` | `control_mappings` | `control_mapping_api` | [control-mapping-api](https://github.com/GRaCe-GRC/control-mapping-api) |

The `controls` database is shared by two APIs, one schema each ([ADR 0006](https://github.com/GRaCe-GRC/GRaCe-GRC-docs/blob/main/adr/0006-controls-database-schemas.md)).
Each user can only use and create tables in its own schema, and its `search_path` points to it.

The databases, schemas and users are created the first time PostgreSQL starts
(`compose/postgres/init/`). Tables are created by each API's Flyway migrations when the API starts,
not here.

Connect from your machine:

```bash
docker compose exec -e PGPASSWORD=regulatory_api postgres \
  psql -h 127.0.0.1 -U regulatory_api -d regulatory
```

JDBC URL for a service running on your machine: `jdbc:postgresql://localhost:5432/regulatory`

## Reset the data
Removing the volume deletes all data; the next start creates the databases, the LocalStack
resources and the example data again.

```bash
docker compose down -v
docker compose up -d --wait
```

## Contributing
See the organization's [contributing guide](https://github.com/GRaCe-GRC/.github/blob/main/CONTRIBUTING.md).
Commit messages use Conventional Commits with the ticket ID, for example
`feat: GRC-28: add regulatory-api`.

## License
Licensed under the [Apache License 2.0](LICENSE).
