# Ebank Microservices App

A small e-banking app built with **Spring Boot microservices**, an **Angular** front end, and an **AI assistant** that answers questions about customers and bank accounts.

![Accounts page](docs/screenshots/accounts.jpg)

## Architecture

```
Angular (4200) ──► Gateway (9999) ──► customer-service (8056)
                         │        ──► ebank-service    (8057) ──Feign──► customer-service
                         │        ──► ebank-bot        (8058) ──MCP───► customer + ebank services
                         ▼
                 Eureka discovery (8761)
```

| Service | Port | Role |
|---|---|---|
| `discovery-service` | 8761 | Eureka server: every service registers here |
| `gateway-service` | 9999 | Spring Cloud Gateway: one entry point, routes by service name |
| `customer-service` | 8056 | Customers (H2 database) + MCP tools |
| `ebank-service` | 8057 | Bank accounts (H2 database) + MCP tools. Calls customer-service with OpenFeign and a Resilience4j circuit breaker |
| `ebank-bot` | 8058 | AI agent (Spring AI + Gemini) with chat memory. Uses the MCP tools of the two services. Also available as a Discord bot |
| `credit-service` | 8059 | Credit requests (H2 database): submit, advisor decision, dashboard. Publishes credit events to Kafka |
| `notification-service` | 8060 | Consumes credit decision events from Kafka and stores the customer notifications (H2). Ignores duplicate events (by `eventId`) |
| `angular-front` | 4200 | Web UI: accounts list and AI assistant chat |

## Tech stack

- Java 21, Spring Boot 4.1, Spring Cloud 2025.1 (Eureka, Gateway, OpenFeign, Resilience4j)
- Spring AI 2.0 (Gemini through the OpenAI-compatible API, MCP server and client)
- Angular 22, Bootstrap 5, ngx-markdown

## Screenshots

**AI assistant**: answers are streamed and rendered as markdown.

![AI assistant](docs/screenshots/ai-assistant.jpg)

**Eureka**: all services registered.

![Eureka dashboard](docs/screenshots/eureka.png)

## Getting started

### Requirements

- Java 21
- Node.js and npm (for the Angular app)
- Docker Desktop (for Kafka)
- A Gemini API key, and a Discord bot token if you use the Discord bot

Maven is not needed: each service has its own Maven wrapper (`mvnw`).

### 1. Set the environment variables (for `ebank-bot`)

```powershell
[Environment]::SetEnvironmentVariable('GEMINI_API_KEY','your-key','User')
[Environment]::SetEnvironmentVariable('DISCORD_BOT_TOKEN','your-token','User')
```

Open a new terminal afterwards, or set them in your IDE run configuration.

### 2. Start Kafka (Docker)

```powershell
docker compose up -d
```

| Container | Address | Role |
|---|---|---|
| `ebank-kafka` | `localhost:9092` | Kafka broker (KRaft mode, no ZooKeeper) |
| `ebank-kafka-ui` | http://localhost:8090 | Web UI to browse topics and messages |

Stop everything with `docker compose down`.

### 3. Start the services, in this order

```powershell
cd discovery-service; ./mvnw spring-boot:run
cd customer-service;  ./mvnw spring-boot:run
cd ebank-service;     ./mvnw spring-boot:run
cd gateway-service;   ./mvnw spring-boot:run
cd credit-service;    ./mvnw spring-boot:run
cd notification-service; ./mvnw spring-boot:run
cd ebank-bot;         ./mvnw spring-boot:run
```

Run each one in its own terminal. Start Eureka first, and start `ebank-bot` last: it connects to the MCP servers of the other two services when it starts.

### 4. Start the Angular app

```powershell
cd angular-front
npm install
npm start
```

Open http://localhost:4200.

> The gateway can return 404 for about 30 seconds after startup, until it picks up the services from Eureka.

## Main endpoints (through the gateway)

| Method | URL | Description |
|---|---|---|
| GET | `http://localhost:9999/CUSTOMER-SERVICE/customers` | All customers |
| GET | `http://localhost:9999/CUSTOMER-SERVICE/customers/{id}` | One customer |
| GET | `http://localhost:9999/EBANK-SERVICE/accounts` | All accounts |
| GET | `http://localhost:9999/EBANK-SERVICE/accounts/{id}` | One account, with its customer |
| GET | `http://localhost:9999/EBANK-BOT/chat?query=...&conversationId=...` | Ask the AI assistant (full answer) |
| GET | `http://localhost:9999/EBANK-BOT/chatStream?query=...&conversationId=...` | Ask the AI assistant (streamed answer) |

Service names in gateway URLs are in **upper case**. Swagger UI is available on each service at `/swagger-ui.html`.
