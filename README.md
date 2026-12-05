# Contact Management Microservice (`contact-ms`)

A cloud-native Spring Boot 4 REST microservice for managing contact details, deployed in an **isolated Amazon VPC private subnet** (with no Internet Gateway or NAT Gateway), backed by **Amazon RDS (MySQL)**, **Amazon ElastiCache (Redis)** for distributed caching, and **AWS Secrets Manager** via **AWS PrivateLink**.

---

## Architecture & Network Topology

Because the EC2 host runs inside an isolated private subnet without outbound internet or NAT access, all AWS API calls (`Secrets Manager`) and data-tier traffic (`RDS MySQL` and `ElastiCache Redis`) remain strictly inside the AWS private network:

```mermaid
flowchart LR
    Client["User / Client<br/>(Swagger UI)"]
    
    subgraph VPC["Amazon VPC (Custom, Isolated)"]
        subgraph PrivSubnets["Isolated Private Subnets (No Internet / No NAT Gateway)"]
            subgraph EC2["Amazon EC2 (Private Subnet)"]
                App["contact-ms<br/>(Docker Container)<br/>Spring Boot 4 / Java 25"]
            end
            VPCE["AWS PrivateLink<br/>Interface VPC Endpoint<br/>(com.amazonaws.us-east-1.secretsmanager)"]
            RDS[("Amazon RDS<br/>for MySQL<br/>(Port 3306)")]
            Redis[("Amazon ElastiCache<br/>for Redis<br/>(TLS / Port 6379)")]
        end
    end

    SM["AWS Secrets Manager<br/>(RDS Credentials)"]

    Client -->|"HTTP Request :90<br/>(via VPN / Direct Connect)"| App
    App <-->|"1. Fetch Secrets Privately<br/>(HTTPS / Port 443)"| VPCE
    VPCE <-->|"Private AWS Backbone"| SM
    App <-->|"2. Persist / Query Data<br/>(Port 3306)"| RDS
    App <-->|"3. Cache Lookups / Evictions<br/>(TLS / Port 6379)"| Redis
```

### Text / ASCII Architecture Overview

```text
User / Client (Swagger UI)
        │
        ▼  HTTP :90 (via Internal VPN / Direct Connect)
┌──────────────────────────────────────────────────────────────────────────────┐
│ Amazon VPC (Custom, Isolated)                                                │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │ Isolated Private Subnets (No Internet / No NAT Gateway)                │  │
│  │                                                                        │  │
│  │  ┌──────────────────────────────┐   1. Fetch Secrets (HTTPS :443)      │  │
│  │  │ Amazon EC2 (Private Subnet)  │──────────────────▶┌───────────────┐  │  │
│  │  │ ┌──────────────────────────┐ │                   │ AWS           │  │  │
│  │  │ │ contact-ms (Docker)      │ │                   │ PrivateLink   │──┼──▶ AWS Secrets
│  │  │ │ Spring Boot 4 / Java 25  │ │                   │ VPC Endpoint  │  │    Manager
│  │  │ └──────────────────────────┘ │                   └───────────────┘  │  │
│  │  └──────┬───────────────┬───────┘                                      │  │
│  │         │               │                                              │  │
│  │         │ 2. MySQL      │ 3. Redis (TLS)                               │  │
│  │         │    :3306      │    :6379                                     │  │
│  │         ▼               ▼                                              │  │
│  │  ┌────────────┐  ┌──────────────┐                                      │  │
│  │  │ Amazon RDS │  │ ElastiCache  │                                      │  │
│  │  │   MySQL    │  │    Redis     │                                      │  │
│  │  └────────────┘  └──────────────┘                                      │  │
│  └────────────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────────────┘
```

---

## Tech Stack

- **Language & Runtime:** Java 25
- **Framework:** Spring Boot 4, Spring Data JPA (Hibernate), Spring Data Redis, Spring Cloud AWS 4
- **Database:** Amazon RDS for MySQL 8 (private VPC subnets, port `3306`)
- **Distributed Cache:** Amazon ElastiCache for Redis with TLS in-transit encryption (`contacts` and `contactsPage` caches with 10-minute TTL, port `6379`)
- **Secrets Management:** AWS Secrets Manager (`rds!db-...` managed secret) accessed privately over **AWS PrivateLink** (`Interface VPC Endpoint`) using an EC2 IAM Instance Profile
- **API Documentation:** OpenAPI 3 / Swagger UI (port `90`)
- **Build & Containerization:** Gradle, Multi-stage Docker build (non-root container)

---

## Prerequisites

- **Java 25** & **Gradle** (or use the included `./gradlew` wrapper)
- **Docker** (for building and running the containerized application)
- **AWS Infrastructure (Isolated VPC Setup):**
  - Custom VPC with isolated private subnets (no IGW/NAT route required)
  - **Interface VPC Endpoint** (`com.amazonaws.<region>.secretsmanager`) with Private DNS enabled and security group allowing inbound TCP `443` from the EC2 security group
  - Amazon RDS MySQL instance allowing inbound TCP `3306` from the EC2 security group
  - Amazon ElastiCache Redis cluster (TLS enabled) allowing inbound TCP `6379` from the EC2 security group
  - EC2 IAM Instance Profile with `secretsmanager:GetSecretValue` and `secretsmanager:DescribeSecret` permissions
  - Internal connectivity (AWS Client VPN, Site-to-Site VPN, Direct Connect, or bastion/port-forwarding) to reach port `90` in the private subnet

---

## Environment Variables

Configure the container or runtime environment with the following variables:

| Variable | Required | Default | Description |
| :--- | :---: | :--- | :--- |
| `AWS_REGION` | Yes | `us-east-1` | AWS region where Secrets Manager and the VPC Endpoint reside. |
| `RDS_SECRET_ARN` | Yes | — | Secrets Manager **Secret Name** (e.g., `rds!db-177cec38-c4ab-411d-971c-56d646722412`). |
| `RDS_ENDPOINT` | Yes | — | RDS MySQL host and port (e.g., `mydb.xxxxxxxxxxxx.us-east-1.rds.amazonaws.com:3306`). |
| `REDIS_HOST` | Yes | — | ElastiCache Redis primary endpoint hostname. |
| `DDL_AUTO` | No | `update` | Hibernate schema DDL mode (`update` for dev, `validate` for prod). |
| `SQL_LOG_LEVEL` | No | `WARN` | Logging level for `org.hibernate.SQL` (`DEBUG` or `WARN`). |
| `SWAGGER_ENABLED` | No | `true` | Enable or disable Swagger UI (`true` or `false`). |

---

## Running the Application

### Option 1: Run via Docker (EC2 in Private Subnet)

1. **Build the Docker image** (or pull from Amazon ECR via ECR VPC Endpoints):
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

From a client connected to your private VPC network (via VPN, Direct Connect, or SSH tunnel), access:
- **Swagger UI:** `http://<EC2_PRIVATE_IP>:90/swagger-ui/index.html`
- **Health Check:** `http://<EC2_PRIVATE_IP>:90/actuator/health`

### Core Operations
- **Create Contact (`POST`)** — Persists a new contact (`name`, `mobileNumber`, `emailId`) in RDS MySQL and evicts paginated list caches (`contactsPage`).
- **Get Contact by ID (`GET /{id}`)** — Checks Redis (`contacts::<id>`) first; on a cache miss, fetches from MySQL and caches the JSON payload for 10 minutes.
- **List Contacts (`GET`)** — Returns paginated and sorted contacts, cached under `contactsPage::<pageNo>-<pageSize>-<sortProperty>`.
- **Update Contact (`PUT`)** — Updates contact details in MySQL and invalidates/refreshes Redis cache entries.

---

## Cache Inspection (ElastiCache Redis)

From inside the private subnet EC2 host, inspect cached entries using `redis-cli` over TLS:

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
