# Contact Management Microservice (`contact-ms`)

A cloud-native Spring Boot 4 REST microservice for managing contact details, backed by **Amazon RDS (MySQL)**, **Amazon ElastiCache (Redis)** for distributed caching, and **AWS Secrets Manager** for dynamic database credential retrieval.

---

## Architecture & Tech Stack

- **Language & Runtime:** Java 25
- **Framework:** Spring Boot 4, Spring Data JPA (Hibernate), Spring Data Redis, Spring Cloud AWS 4
- **Database:** Amazon RDS for MySQL 8 (deployed in private VPC subnets)
- **Distributed Cache:** Amazon ElastiCache for Redis with TLS in-transit encryption (`contacts` and `contactsPage` caches with 10-minute TTL)
- **Secrets Management:** AWS Secrets Manager (`rds!db-...` managed secret via IAM Instance Profile / AWS credentials)
- **API Documentation:** OpenAPI 3 / Swagger UI
- **Build & Containerization:** Gradle, Multi-stage Docker build (non-root container running on port `90`)

```text
Client / Swagger UI
        │
        ▼  (HTTP :90)
┌─────────────────────────┐       ┌──────────────────────────┐
│   contact-ms (Docker)   │──────▶│   AWS Secrets Manager    │
│    Spring Boot 4 App    │       │  (RDS Master Credentials) │
└───────────┬─────────────┘       └──────────────────────────┘
            │
     ┌──────┴──────┐
     ▼             ▼
┌─────────┐   ┌──────────────┐
│  Redis  │   │  RDS MySQL   │
│ (Cache) │   │ (Persistent) │
└─────────┘   └──────────────┘
```

---

## Prerequisites

- **Java 25** & **Gradle** (or use the included `./gradlew` wrapper)
- **Docker** (for containerized execution)
- **AWS Infrastructure** (or local MySQL + Redis instances):
  - Amazon RDS MySQL database instance
  - Amazon ElastiCache Redis cluster (TLS enabled)
  - AWS Secrets Manager secret storing `username` and `password`
  - IAM Role (EC2 Instance Profile) or AWS CLI credentials with `secretsmanager:GetSecretValue` and `secretsmanager:DescribeSecret` permissions

---

## Environment Variables

Configure the application using the following environment variables:

| Variable | Required | Default | Description |
| :--- | :---: | :--- | :--- |
| `AWS_REGION` | Yes | `us-east-1` | AWS region where Secrets Manager is hosted. |
| `RDS_SECRET_ARN` | Yes | — | Secrets Manager **Secret Name** (e.g., `rds!db-xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`). |
| `RDS_ENDPOINT` | Yes | — | RDS MySQL host and port (e.g., `mydb.xxxxxxxxxxxx.us-east-1.rds.amazonaws.com:3306`). |
| `REDIS_HOST` | Yes | — | ElastiCache Redis primary endpoint hostname. |
| `DDL_AUTO` | No | `update` | Hibernate schema DDL mode (`update` for dev, `validate` for prod). |
| `SQL_LOG_LEVEL` | No | `WARN` | Logging level for `org.hibernate.SQL` (`DEBUG` or `WARN`). |
| `SWAGGER_ENABLED` | No | `true` | Enable or disable Swagger UI (`true` or `false`). |

---

## Running the Application

### Option 1: Run via Docker (Recommended for EC2 / Production)

1. **Build the Docker image:**
   ```bash
   docker build -t contact-ms:latest .
   ```

2. **Run the container:**
   *(Wrap `RDS_SECRET_ARN` in single quotes `'...'` in Linux Bash so `!` is not expanded by the shell.)*
   ```bash
   docker run -d \
     --name contact-ms \
     --restart unless-stopped \
     -p 90:90 \
     -e AWS_REGION="us-east-1" \
     -e RDS_SECRET_ARN='rds!db-177cec38-c4ab-411d-971c-56d646722412' \
     -e RDS_ENDPOINT="<your-rds-endpoint>:3306" \
     -e REDIS_HOST="<your-redis-primary-endpoint>" \
     -e DDL_AUTO="update" \
     -e SQL_LOG_LEVEL="WARN" \
     -e SWAGGER_ENABLED="true" \
     contact-ms:latest
   ```

3. **Verify startup logs:**
   ```bash
   docker logs -f contact-ms
   ```

### Option 2: Run Locally with Gradle

1. Export the required environment variables in your terminal.
2. Build and run the application:
   ```bash
   ./gradlew clean bootRun
   ```

---

## API Endpoints & Swagger UI

Once running, access the interactive API documentation at:
- **Swagger UI:** `http://<HOST>:90/swagger-ui/index.html`
- **Health Check:** `http://<HOST>:90/actuator/health`

### Core Operations
- **Create Contact (`POST`)** — Saves a new contact (`name`, `mobileNumber`, `emailId`) to MySQL and evicts paginated list caches (`contactsPage`).
- **Get Contact by ID (`GET /{id}`)** — Checks Redis (`contacts::<id>`) first; on a cache miss, loads from MySQL and caches the JSON response for 10 minutes.
- **List Contacts (`GET`)** — Returns paginated and sorted contacts, cached under `contactsPage::<pageNo>-<pageSize>-<sortProperty>`.
- **Update Contact (`PUT`)** — Updates contact details in MySQL and invalidates stale Redis entries.

---

## Caching & Verification

To inspect cached entries directly in ElastiCache Redis (with TLS enabled):

```bash
docker run -it --rm redis:7-alpine \
  redis-cli -h <your-redis-primary-endpoint> -p 6379 --tls
```

Inside `redis-cli`:
```redis
SCAN 0 MATCH * COUNT 100
GET "contacts::1"
TTL "contacts::1"
```
