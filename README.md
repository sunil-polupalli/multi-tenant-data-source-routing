# Multi-Tenant Data Source Routing Starter

![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.x-brightgreen.svg?logo=spring)
![Java 17](https://img.shields.io/badge/Java-17-blue.svg?logo=java)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14-blue.svg?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Supported-blue.svg?logo=docker)

An industry-grade, reusable Spring Boot Starter that provides **auto-configured, header-based multi-tenant data source routing**. 

This repository encapsulates the complex logic required for database-per-tenant isolation in SaaS applications, leveraging Spring's `AbstractRoutingDataSource`, Thread-Local context management, and Spring Boot Auto-Configuration capabilities. 

---

## 📖 Table of Contents

- [Overview](#-overview)
- [Architecture](#-architecture)
- [Features](#-features)
- [Prerequisites](#-prerequisites)
- [Getting Started](#-getting-started)
- [Configuration](#-configuration)
- [API Reference](#-api-reference)
- [Project Structure](#-project-structure)
- [Design Decisions](#-design-decisions)

---

## 🌟 Overview

In modern SaaS applications, data isolation is critical. The "Database-per-Tenant" strategy provides the highest level of data isolation. This repository provides:
1. **`multitenancy-spring-boot-starter`**: A library that can be imported into any Spring Boot application to instantly enable dynamic database routing based on an HTTP header.
2. **`demo-application`**: A fully functional Spring Boot consumer application illustrating how to use the starter with a PostgreSQL database cluster.

---

## 🏗️ Architecture

The starter evaluates incoming requests through an `HandlerInterceptor`. It intercepts the `X-Tenant-ID` header, validates it against registered tenants, and attaches the Tenant ID to the thread scope using a `ThreadLocal` wrapper (`TenantContext`). 

When Hibernate/Spring Data JPA attempts to acquire a database connection, the `TenantAwareRoutingDataSource` interrogates the `TenantContext` to route the database connection dynamically to the appropriate PostgreSQL database instance.

---

## ✨ Features

- **Zero-Boilerplate Integration**: Follows standard Spring Boot Auto-Configuration rules. Just include the starter and define your properties.
- **Dynamic Routing**: Uses `AbstractRoutingDataSource` for on-the-fly, thread-safe connection switching.
- **Data Isolation**: Strictly ensures data is isolated by returning `404 Not Found` for invalid tenants and `400 Bad Request` for missing headers.
- **Health Indicators**: Provides customized Actuator Health Indicators aggregating the database statuses for all configured tenants.
- **Automated Containerization**: Full Docker Compose setup with automated database seeding and service orchestration.

---

## 🛠️ Prerequisites

- **Java**: JDK 17+
- **Maven**: 3.8+ (for local builds)
- **Docker**: Docker & Docker Compose (for containerized execution)

---

## 🚀 Getting Started

### 1. Build the Starter Locally

To use the custom starter in the demo application, you must first compile and install it into your local Maven repository.

```bash
mvn clean install
```
*(Note: If you run via Docker Compose, this step is handled automatically inside a multi-stage Dockerfile).*

### 2. Run the Stack (Docker Compose)

The fastest way to test the solution is using Docker Compose. The `docker-compose.yml` file is configured to spin up:
- A PostgreSQL container that automatically provisions `tenant1_db`, `tenant2_db`, and `tenant3_db`.
- The demo application exposing endpoints on port `8080`.

```bash
docker-compose up -d --build
```

Wait a few seconds for the containers to become healthy and the application to complete startup schema initializations.

---

## ⚙️ Configuration

The consumer application (`demo-application`) defines the tenant configurations directly in `application.yml`:

```yaml
multitenancy:
  enabled: true
  tenants:
    - id: tenant1
      url: jdbc:postgresql://db:5432/tenant1_db
      username: user
      password: password
    - id: tenant2
      url: jdbc:postgresql://db:5432/tenant2_db
      username: user
      password: password
```

You can easily disable multi-tenancy dynamically by setting `multitenancy.enabled: false`.

---

## 📡 API Reference

All requests mapping to tenant-aware endpoints must include the `X-Tenant-ID` header.

### 1. Create a User
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -H "X-Tenant-ID: tenant1" \
  -d '{"name": "Alice", "email": "alice@tenant1.com"}'
```

### 2. List All Users for a Tenant
```bash
curl -X GET http://localhost:8080/api/users \
  -H "X-Tenant-ID: tenant1"
```

### 3. Retrieve User by ID
```bash
curl -X GET http://localhost:8080/api/users/1 \
  -H "X-Tenant-ID: tenant1"
```

### 4. Application Health & Datasource Status
```bash
curl -s http://localhost:8080/actuator/health/datasources
```
*Expected Response Segment:*
```json
{
  "status": "UP",
  "components": {
    "tenant1": { "status": "UP" },
    "tenant2": { "status": "UP" },
    "tenant3": { "status": "UP" }
  }
}
```

---

## 📂 Project Structure

```text
.
├── multitenancy-spring-boot-starter
│   ├── src/main/java/com/example/multitenancy/
│   │   ├── TenantContext.java                   # ThreadLocal Context Manager
│   │   ├── TenantAwareRoutingDataSource.java    # Dynamic DB Router
│   │   ├── TenantInterceptor.java               # HTTP Header Interceptor
│   │   ├── properties/MultiTenancyProperties.java 
│   │   └── autoconfigure/MultiTenancyAutoConfiguration.java
│   └── src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
├── demo-application
│   ├── src/main/java/com/example/demo/
│   │   ├── DemoApplication.java
│   │   ├── DatabaseInitializer.java             # Automated Schema Creator
│   │   ├── controller/UserController.java
│   │   ├── entity/User.java
│   │   ├── health/TenantDataSourceHealthContributor.java # Actuator Config
│   │   └── repository/UserRepository.java
│   └── src/main/resources/application.yml
├── db-init/
│   └── init-tenant-dbs.sh                       # PostgreSQL Init Script
├── docker-compose.yml
└── pom.xml                                      # Parent POM
```

---

## 🧠 Design Decisions

1. **Thread-Safety & Context Bleeding**: 
   - Uses `ThreadLocal` safely by ensuring the `HandlerInterceptor` clears the context in the `afterCompletion` method, avoiding memory leaks and cross-request state pollution within Tomcat's thread pool.
2. **Schema Generation**: 
   - `hibernate.ddl-auto` natively runs against the `defaultTargetDataSource`. To guarantee robust initialization across all tenants, an explicit `ApplicationRunner` (`DatabaseInitializer`) iterates over all tenant configurations to generate tables.
3. **Graceful Error Handling**: 
   - Validates the `X-Tenant-ID` in the `preHandle` phase of the request, cutting off processing early and responding with HTTP 400 or HTTP 404 cleanly.
