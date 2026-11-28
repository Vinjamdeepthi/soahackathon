# Online Job Recruitment System — Production-Grade Microservices

A robust, enterprise-ready microservices-based job recruitment platform developed with **Spring Boot 3.2.5**, **Spring Cloud 2023.0.1**, and **PostgreSQL**. Features client-side load balancing, Eureka service discovery, dynamic API Gateway routing, stateless JWT role-based security, comprehensive JUnit 5/Mockito test coverage, Docker containerization, and Terraform Infrastructure as Code (IaC).

---

## 1. System Architecture

The application adopts a decoupled **Microservices Architecture with Database-per-Service**:

```mermaid
flowchart TD
    Client["Client / Postman / Web"] -->|HTTP:8080| Gateway["API Gateway (Spring Cloud Gateway)"]
    
    subgraph Service Discovery
        Eureka["Eureka Server (:8761)"]
    end

    subgraph Microservices Cluster
        Gateway -->|lb://AUTH-SERVICE| Auth["Auth Service (:8084)"]
        Gateway -->|lb://JOB-SERVICE| Job1["Job Service (Instance 1 :8081)"]
        Gateway -->|lb://JOB-SERVICE| Job2["Job Service (Instance 2 :8085)"]
        Gateway -->|lb://APPLICATION-SERVICE| App["Application Service (:8082)"]
        Gateway -->|lb://RECRUITMENT-SERVICE| Rec["Recruitment Service (:8083)"]
    end

    subgraph Service-to-Service Invocations
        App -.->|@LoadBalanced RestTemplate| Auth
        App -.->|@LoadBalanced RestTemplate| Job1
        Rec -.->|@LoadBalanced RestTemplate| App
    end

    subgraph Databases
        Auth --> AuthDB[(auth_db)]
        Job1 --> JobDB[(job_db)]
        Job2 --> JobDB
        App --> AppDB[(application_db)]
        Rec --> RecDB[(recruitment_db)]
    end

    Auth -.->|Register| Eureka
    Job1 -.->|Register| Eureka
    Job2 -.->|Register| Eureka
    App -.->|Register| Eureka
    Rec -.->|Register| Eureka
    Gateway -.->|Fetch Registry| Eureka
```

---

## 2. Microservices Summary

| Module | Default Port | Responsibility | Database |
|:---|:---:|:---|:---|
| **`common`** | — | Shared security (`JwtUtil`) and email client | — |
| **`eureka-server`** | `8761` | Service discovery registry with self-preservation tuning | In-memory registry |
| **`api-gateway`** | `8080` | Entry point, JWT token validation, CORS, and LoadBalanced routing | — |
| **`auth-service`** | `8084` | User registration, login, BCrypt hashing, JWT issuance | `auth_db` |
| **`job-service`** | `8081` | Job postings, multi-criteria filtering (`role`, `location`, `status`) | `job_db` |
| **`application-service`** | `8082` | Candidate job application submission, email notifications | `application_db` |
| **`recruitment-service`** | `8083` | Interview scheduling, final status, sync rejection with application | `recruitment_db` |

---

## 3. Load Balancing Implementation

1. **Client-Side Load Balancing (`Spring Cloud LoadBalancer`)**:
   - Gateway routes use the `lb://` protocol (e.g. `lb://JOB-SERVICE`).
   - Inter-service REST calls in `application-service` and `recruitment-service` use `@LoadBalanced RestTemplate`.
2. **Dynamic Instance Registration**:
   - Each instance registers with unique instance IDs: `eureka.instance.instance-id: ${spring.application.name}:${server.port}`.
   - Allows running multiple instances on different ports (`8081`, `8085`) on the same host without collisions.
3. **Round-Robin Request Distribution**:
   - Requests entering the Gateway or inter-service clients alternate across active instances automatically.

---

## 4. Local Execution Guide

### Prerequisites
- JDK 17+
- Maven 3.8+
- PostgreSQL 14+ running on `localhost:5432`

### Step 1: Initialize PostgreSQL Databases
Open `psql` or pgAdmin and run `create_databases.sql`:
```sql
CREATE DATABASE auth_db;
CREATE DATABASE job_db;
CREATE DATABASE application_db;
CREATE DATABASE recruitment_db;
```

### Step 2: Build the Multi-Module Project
```bash
mvn clean install -DskipTests
```

### Step 3: Start Services in Order
Run each command in a separate terminal:
```bash
# 1. Start Eureka Server (Wait ~10s for startup)
cd eureka-server && mvn spring-boot:run

# 2. Start Auth Service
cd auth-service && mvn spring-boot:run

# 3. Start Job Service (Instance 1)
cd job-service && mvn spring-boot:run

# 4. Start Job Service (Instance 2 for Load Balancing Demo)
cd job-service && PORT=8085 mvn spring-boot:run

# 5. Start Application Service
cd application-service && mvn spring-boot:run

# 6. Start Recruitment Service
cd recruitment-service && mvn spring-boot:run

# 7. Start API Gateway (Entry point)
cd api-gateway && mvn spring-boot:run
```

Verify Eureka Dashboard: [http://localhost:8761](http://localhost:8761). `JOB-SERVICE` will show `(2) - job-service:8081, job-service:8085`.

---

## 5. Docker & Containerized Execution

All microservices are containerized with multi-stage Dockerfiles and orchestrated via Docker Compose:

```bash
# Build and start all services and PostgreSQL in containers:
docker-compose up --build -d

# Check running containers and health checks:
docker-compose ps

# View unified logs:
docker-compose logs -f api-gateway

# Stop and clean up containers:
docker-compose down
```

---

## 6. Postman & API Testing Guide

All requests are made through the **API Gateway** on port **8080**.

### 1. Register a Recruiter
- **POST** `http://localhost:8080/api/auth/register`
- **Body**:
  ```json
  {
    "username": "recruiter1",
    "password": "password123",
    "email": "recruiter@example.com",
    "role": "RECRUITER"
  }
  ```

### 2. Login & Obtain JWT Token
- **POST** `http://localhost:8080/api/auth/login`
- **Body**:
  ```json
  {
    "username": "recruiter1",
    "password": "password123"
  }
  ```
- **Response**: Copy `"token": "eyJhbGci..."`

### 3. Create a Job (Recruiter Only)
- **POST** `http://localhost:8080/api/jobs`
- **Headers**: `Authorization: Bearer <TOKEN>`
- **Body**:
  ```json
  {
    "companyName": "Tech Corp",
    "role": "Senior Java Engineer",
    "location": "Bengaluru",
    "status": "OPEN"
  }
  ```

### 4. Search / Filter Jobs (New Feature Demonstration)
- **GET** `http://localhost:8080/api/jobs?role=Java&location=Bengaluru&status=OPEN`
- Returns filtered job postings matching query criteria.

### 5. Verify Load Balancing Distribution
- Send `GET http://localhost:8080/api/jobs` multiple times consecutively.
- Observe the console logs of **Instance 1 (Port 8081)** and **Instance 2 (Port 8085)** handling alternate requests.

---

## 7. Cloud Infrastructure as Code (Terraform)

Terraform configurations are located in the `terraform/` directory:
- AWS VPC with dual public/private subnets across multiple AZs.
- Application Load Balancer (ALB) pointing to ECS Fargate containers.
- Amazon RDS PostgreSQL database in isolated private subnets.
- Fully parameterized deployment via `terraform.tfvars`.

```bash
cd terraform
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform plan
# terraform apply (requires AWS credentials and user approval)
```

---

## 8. Technical Viva Questions & Answers

### Q1: What is the difference between client-side and server-side load balancing?
> **Answer**: In server-side load balancing (e.g. AWS ALB, NGINX), the client sends requests to a central hardware/software proxy that routes them downstream. In client-side load balancing (Spring Cloud LoadBalancer), the client (e.g., API Gateway or inter-service RestTemplate) queries Eureka for all available instances and chooses an instance directly using algorithms like Round-Robin, eliminating single-point proxy bottlenecks.

### Q2: How does Eureka Service Discovery detect instance health and failure?
> **Answer**: Each service instance acts as a Eureka Client sending periodic heartbeats (default every 30 seconds) to the Eureka Server. If the server does not receive a heartbeat within the renewal threshold (default 90 seconds), the instance is evicted from the registry and no further traffic is routed to it.

### Q3: How is security handled between the API Gateway and downstream services?
> **Answer**: The architecture implements defense-in-depth:
> 1. The **API Gateway** intercepts requests, validates the JWT signature, and passes decoded headers (`X-Auth-Username`, `X-Auth-Role`).
> 2. Each **downstream service** independently validates the JWT token through its own `JwtAuthFilter`. A downstream service never blindly trusts HTTP headers from internal networks.

### Q4: How does Database-per-Service maintain consistency without distributed transactions?
> **Answer**: Instead of heavyweight distributed 2PC transactions (which fail in high-throughput microservices), services coordinate via asynchronous notifications and synchronous compensating calls (e.g., `recruitment-service` issues a REST sync call to update `application-service` when an applicant is rejected).
