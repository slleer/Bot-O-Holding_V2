# Bot-O-Holding

**Bot-O-Holding** is a modular, distributed Inventory Management System (IMS) and Discord platform built with **Java 17** and **Spring Boot 3**. Originally inspired by Tabletop RPG (TTRPG) inventory tracking (e.g., Dungeons & Dragons 5e), the platform features a **dynamic theming engine** that adapts command terminology, descriptions, and data contexts between a **D&D** theme (`player`, `character`, `campaign`) and a **Generic** inventory theme (`user`, `container`, `group`).

---

## Architecture Overview

The project is structured as a **multi-module Maven** ecosystem that decouples the reactive Discord bot client from the stateless RESTful backend via a shared contract library.

```mermaid
flowchart LR
    User["Discord User / Server"] <-->|"Slash Commands & Autocomplete"| Discord["Discord Gateway / REST API"]
    Discord <-->|"Reactive Streams (Discord4J)"| Bot["bot module (WebFlux / Reactor)"]
    Bot -->|"JWT + Impersonation Headers (WebClient)"| API["api module (Spring Web / Security / JPA)"]
    API <-->|"Hibernate / JDBC Batching"| DB[("Microsoft SQL Server")]

    Contract["contract module (Shared DTOs)"] -.-> Bot
    Contract -.-> API
    SharedConfig["shared-config module (Themes & Log4j2)"] -.-> Bot
    SharedConfig -.-> API
```

### Maven Modules

| Module | Description |
| --- | --- |
| **`api`** | Stateless Spring Boot REST API handling business logic, JWT authentication/impersonation, Spring Data JPA persistence, MapStruct DTO mapping, Liquibase schema migrations, and entity auditing. |
| **`bot`** | Reactive Discord client built with Discord4J, Spring WebFlux, and Project Reactor. Handles slash command dispatching, sub-250ms autocomplete streams, dynamic command registration, and AOP-based error recovery. |
| **`contract`** | Shared library defining all Request and Response DTOs (`StandardApiResponse`, `ContainerSummaryDto`, `ItemSummaryDto`, `AutoCompleteDto`, etc.) to guarantee contract consistency across services. |
| **`shared-config`** | Centralized configuration shared across services, including Log4j2 logging configuration (`log4j2-spring.xml`) and canonical theme definitions (`themes.properties`). |

---

## Key Features

- **Dynamic Pluggable Theming:** Switch the entire bot's slash command schema, reply headers, and data scoping using Spring profiles (`generic` vs. `dnd`). Commands are dynamically built via `CommandFactory` and bulk-registered on startup with Discord's REST API (`GlobalCommandRegistrar`).
- **Hierarchical Nested Inventory:** Supports recursive, self-referencing `ContainerItem` relationships—allowing items to be placed inside other container-capable items (e.g., storing potions inside a pouch inside a backpack) with controlled child-drop and move operations.
- **Polymorphic Ownership Model:** Uses JPA `InheritanceType.JOINED` on an abstract `Owner` entity (`BohUser`, `Guild`, `SystemOwner`) to seamlessly support both personal and server-wide shared inventories.
- **Stateless JWT & Context Delegation:** The bot authenticates as a trusted service account (`ROLE_BOT`) and passes user/server execution context via custom `WebClient` filters (`X-On-Behalf-Of-User-*`, `X-Target-Owner-*`). The API separates the request **Actor** from the target **Principal**, integrates with Spring Security `AuditorAware` for automatic audit trails, and performs **Just-In-Time (JIT) provisioning** for new Discord users and guilds.
- **Real-Time Autocomplete:** Dedicated autocomplete dispatchers and providers query indexed prefix-search endpoints on the API to deliver contextual suggestions for items, containers, and parent items.
- **Reactive Cross-Cutting Error Handling:** Uses **Spring AOP** (`@Around` advice) to intercept reactive `Mono` pipelines across all command parsers and autocomplete handlers, ensuring unified logging and graceful ephemeral Discord error replies.
- **User Privacy Preferences:** Per-user settings allow toggling ephemeral (private) vs. public responses independently for user, container, and item commands.
- **Database Schema Management & Tuning:** Managed via **Liquibase** YAML changelogs and T-SQL stored procedures, with Hibernate JDBC batching (`batch_size=50`), ordered inserts/updates, and fetch-join queries to avoid N+1 performance issues.

---

## Tech Stack

| Category | Technologies |
| --- | --- |
| **Language & Runtime** | Java 17 |
| **Backend Framework** | Spring Boot 3.5, Spring Web, Spring Security, Spring Data JPA (Hibernate), Spring Validation, Spring Actuator |
| **Reactive & Discord Client** | Discord4J 3.2, Spring WebFlux, Project Reactor, Spring AOP |
| **Authentication** | Stateless JWT (JJWT 0.12) with custom `OncePerRequestFilter` |
| **Database & Migrations** | Microsoft SQL Server (MSSQL), Liquibase 4.27, H2 (integration testing) |
| **Mapping & Code Generation** | MapStruct 1.6, Lombok |
| **Build, Logging & Testing** | Apache Maven (multi-module), Log4j2, JUnit 5, AssertJ, `@SpringBootTest` |

---

## Discord Slash Commands

Commands adapt automatically based on the active Spring theme profile (`generic` by default, or `dnd`).

| Generic Command | D&D Theme Equivalent | Subcommands | Description |
| --- | --- | --- | --- |
| `/user` | `/player` | `get`, `update`, `settings` | View/update profile info and configure ephemeral visibility settings (`hide-container`, `hide-user`, `hide-item`). |
| `/container` | `/character` | `new`, `find`, `get-active`, `set-active`, `delete` | Create, search (with autocomplete), switch active, or delete personal or server-owned containers/characters. |
| `/inventory` | `/inventory` | `add`, `drop`, `modify` | Add items (with quantity, notes, or `put-inside` nesting), drop items (optionally dropping nested children), or modify notes/nesting in the active container. |
| `/item` | `/item` | `find` | Look up item definitions, weights, values, and descriptions with real-time autocomplete. |

---

## REST API Overview

All API responses are wrapped in a consistent `StandardApiResponse<T>` envelope and secured with JWT + method-level `@PreAuthorize` checks.

| Resource | Endpoints | Purpose |
| --- | --- | --- |
| **Auth** | `GET /api/auth/bot-token` | Issues a signed JWT for the bot service account. |
| **Users** | `GET /api/users/me`, `PUT /api/users/me` | Retrieve and update the authenticated user's profile. |
| **Settings** | `GET /api/users/me/settings`, `PUT /api/users/me/settings` | Manage user-specific ephemeral reply preferences. |
| **Containers** | `POST /api/containers`, `GET /api/containers`, `GET /api/containers/{id}`, `DELETE /api/containers/{id}` | Full lifecycle CRUD and theme-aware container search. |
| **Active Container & Inventory** | `GET /api/containers/active`, `PUT /api/containers/{id}/activate`, `PUT /api/containers/activate`, `POST/PATCH/DELETE /api/containers/active/items` | Switch active containers and add, modify, nest, or drop inventory items. |
| **Items** | `GET /api/items`, `GET /api/items/{id}` | Query item catalog by name, ID, and theme. |
| **Autocomplete** | `GET /api/containers/autocomplete`, `GET /api/items/autocomplete`, `GET /api/containers/active/items/autocomplete`, `GET /api/containers/active/parents/autocomplete` | Prefix-based lookups capped at Discord's 25-choice limit. |
| **Themes** | `PUT /api/themes` | System-level endpoint to upsert theme definitions on startup. |

---

## Getting Started

### Prerequisites

- **Java 17** (JDK 17+)
- **Maven 3.9+** (or use the included Maven Wrapper `./mvnw` / `mvnw.cmd`)
- **Microsoft SQL Server** instance (for running the API locally)
- **Discord Bot Token** from the [Discord Developer Portal](https://discord.com/developers/applications) (with Slash Commands enabled)

### 1. Configure Environment Properties

Create or update your profile-specific configuration files (do **not** commit real secrets to source control):

**`api/src/main/resources/application-dev.properties`**
```properties
jwt.secret=<256-bit-base64-or-long-random-secret>

spring.datasource.driverClassName=com.microsoft.sqlserver.jdbc.SQLServerDriver
spring.datasource.url=jdbc:sqlserver://<host>:1433;databaseName=Bot_Of_Holding_DEV;encrypt=true;trustServerCertificate=true;
spring.datasource.username=<db-username>
spring.datasource.password=<db-password>

spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.SQLServerDialect
spring.jpa.properties.hibernate.globally_quoted_identifiers=true
spring.jpa.hibernate.ddl-auto=none
```

**`bot/src/main/resources/application-dev.properties`**
```properties
api.base-url=http://localhost:8990/api
bot_token=<your-discord-bot-token>
```

### 2. Run Database Migrations (Liquibase)

Liquibase automatic startup migrations are intentionally disabled in `application.properties` so schema updates are applied explicitly via the Maven plugin:

```bash
./mvnw -pl api liquibase:update \
  -Dliquibase.url="jdbc:sqlserver://<host>:1433;databaseName=Bot_Of_Holding_DEV;encrypt=true;trustServerCertificate=true;" \
  -Dliquibase.username="<db-username>" \
  -Dliquibase.password="<db-password>"
```

### 3. Build the Project

From the repository root, build all modules (`contract`, `shared-config`, `api`, `bot`):

```bash
./mvnw clean install
```

### 4. Run the Services

Start the **API** service first (defaults to port `8990`):

```bash
./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev
```

Then start the **Bot** service (append `,dnd` to activate the D&D theme, or omit it for the default `generic` theme):

```bash
# Generic theme
./mvnw -pl bot spring-boot:run -Dspring-boot.run.profiles=dev

# D&D theme
./mvnw -pl bot spring-boot:run -Dspring-boot.run.profiles=dev,dnd
```

### 5. Running Tests

Integration tests run against an isolated in-memory **H2** database with automatic transaction rollbacks:

```bash
./mvnw test
```

---

## Project Structure

```text
Bot-O-Holding_V2/
├── api/                    # Spring Boot REST API service
│   └── src/main/
│       ├── java/.../api/   # Config, Controller, Domain, ExceptionHandling, Mapper, Repository, Security, Service
│       └── resources/db/   # Liquibase YAML changelogs & SQL procedures
├── bot/                    # Reactive Discord4J bot service
│   └── src/main/
│       ├── java/.../bot/   # AutoComplete, CommandSetup, Config, EventListeners, Exception (AOP), Service, SlashCommands
│       └── resources/      # Theme profiles (application-dnd.properties) & command definitions
├── contract/               # Shared Request/Response DTOs
├── shared-config/          # Shared Log4j2 configuration & canonical themes.properties
├── SQL Scripts/            # Reference DDL creation scripts & database triggers
└── pom.xml                 # Parent POM with centralized dependency & plugin management
```
