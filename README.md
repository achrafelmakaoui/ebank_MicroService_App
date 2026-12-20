# Ebank Microservices App

A small e-banking app built with **Spring Boot microservices**, an **Angular** front end, and an **AI assistant** that answers questions about customers and bank accounts.

![Accounts page](docs/screenshots/accounts.jpg)

## Architecture

```
Angular (4200) ──► Gateway (9999) ──► customer-service (8056)
                         │        ──► ebank-service    (8057) ──Feign──► customer-service
                         │        ──► ebank-bot        (8058) ──MCP───► customer + ebank + credit services
                         ▼
                 Eureka discovery (8761)
```

| Service | Port | Role |
|---|---|---|
| `discovery-service` | 8761 | Eureka server: every service registers here |
| `gateway-service` | 9999 | Spring Cloud Gateway: one entry point, routes by service name |
| `customer-service` | 8056 | Customers (H2 database) + MCP tools. Needs a Keycloak token: clients only reach their own profile |
| `ebank-service` | 8057 | Bank accounts (H2 database) + MCP tools. Calls customer-service with OpenFeign and a Resilience4j circuit breaker. Needs a Keycloak token: clients only reach their own accounts |
| `ebank-bot` | 8058 | AI agent (Spring AI + Gemini) with chat memory. Uses the MCP tools of customer-service and ebank-service, and calls the credit-service one itself: the AI model cannot submit a request. Also available as a Discord bot: `!link CODE` links a Discord account to a bank customer, then credit requests are made in a private message |
| `credit-service` | 8059 | Credit requests (H2 database): submit, advisor decision, dashboard. Publishes credit events to Kafka. MCP tools `checkCreditRequest`, `submitCreditRequest` and `listMyCreditRequests` for the bot (role `CHATBOT`). Needs a Keycloak token: customers only reach their own requests, advisors review them |
| `notification-service` | 8060 | Consumes credit decision events from Kafka and stores the customer notifications (H2). Ignores duplicate events (by `eventId`). Needs a Keycloak token: customers only reach their own notifications |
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
- Docker Desktop (for Kafka and Keycloak)
- A Gemini API key, and a Discord bot token if you use the Discord bot

Maven is not needed: each service has its own Maven wrapper (`mvnw`).

### 1. Set the environment variables (for `ebank-bot`)

```powershell
[Environment]::SetEnvironmentVariable('GEMINI_API_KEY','your-key','User')
[Environment]::SetEnvironmentVariable('DISCORD_BOT_TOKEN','your-token','User')
```

Open a new terminal afterwards, or set them in your IDE run configuration.

### 2. Start Kafka and Keycloak (Docker)

```powershell
docker compose up -d
```

| Container | Address | Role |
|---|---|---|
| `ebank-kafka` | `localhost:9092` | Kafka broker (KRaft mode, no ZooKeeper) |
| `ebank-kafka-ui` | http://localhost:8090 | Web UI to browse topics and messages |
| `ebank-keycloak` | http://localhost:8080 | Identity provider (OpenID Connect). Admin console: `admin` / `admin` |

Keycloak imports the `ebank` realm from [keycloak/ebank-realm.json](keycloak/ebank-realm.json) on its first start:

- Roles: `CLIENT` (bank customer) and `CONSEILLER` (bank advisor)
- Client `ebank-angular`: public client, authorization code flow with PKCE, redirects only to `http://localhost:4200`
- `ebank-bot` logs in with its own service account (role `CHATBOT`), the only one accepted by the MCP servers. Its demo secret can be replaced with the `EBANK_BOT_CLIENT_SECRET` environment variable, set for both Docker and the bot
- `ebank-service` calls customer-service with its own service account (role `SERVICE`), secret in `EBANK_SERVICE_CLIENT_SECRET`
- Tokens carry the realm roles (`realm_access.roles`) and, for customers, a `customerId` claim linking the user to customer-service

Demo users (password = username, for local demos only):

| User | Role | Customer |
|---|---|---|
| `achraf` | CLIENT | 1 (Achraf) |
| `ayoub` | CLIENT | 2 (Ayoub) |
| `conseiller` | CONSEILLER | none |

Stop everything with `docker compose down`. After changing the realm file, recreate Keycloak so it imports it again: `docker compose rm -sf keycloak` then `docker compose up -d keycloak`.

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

Run each one in its own terminal. Start Eureka first, and start `ebank-bot` last: it connects to Keycloak and to the MCP servers of customer-service, ebank-service and credit-service when it starts.

### 4. Start the Angular app

```powershell
cd angular-front
npm install
npm start
```

Open http://localhost:4200.

> The gateway can return 404 for about 30 seconds after startup, until it picks up the services from Eureka.

Keycloak must be running: the app sends you to its login page first. Customers (`CLIENT`) get the credit and notification pages, advisors (`CONSEILLER`) get the advisor pages.

### Link a Discord account

1. Log in to Angular as a customer, open **Credit > Discord** and click **Get a code**.
2. Send `!link CODE` to the bot in a private message. The code works once and expires after 10 minutes.
3. The Angular page shows the linked account. **Unlink** removes the link.

### Request a credit from Discord

1. Link the account first, then write to the bot in a private message, for example `Je veux un crédit de 50000 MAD sur 24 mois`. It asks for what is missing.
2. The bot shows a summary with two buttons. Nothing is saved until the customer clicks **Confirmer**; the buttons work for 10 minutes.
3. The bot answers with the reference, and the request appears in **My requests** in Angular.

### Follow the requests from Discord (extension)

Ask the bot in a private message, for example `Où en sont mes demandes ?`. It calls the MCP tool `listMyCreditRequests` and answers with the status and the advisor's reason. The bot passes the Discord id of the author itself, so a customer only sees their own requests.

## Who can do what

| | Client (`CLIENT`) | Advisor (`CONSEILLER`) |
|---|---|---|
| Accounts and profile | Their own | All, and can create |
| Credit requests | Submit, and see their own | See all, decide, dashboard |
| Notifications | Their own | None |
| Assistant (web) | Answers about their own accounts only | Answers about every customer and account |
| Discord bot | Same as the web assistant, plus credit requests, once the account is linked | Not used |

The rules are applied by each service, not only by Angular. The AI model never chooses the customer: the bot takes it from the Keycloak token or from the linked Discord account.

## Main endpoints (through the gateway)

All of them need an `Authorization: Bearer <token>` header.

| Method | URL | Description |
|---|---|---|
| GET | `http://localhost:9999/CUSTOMER-SERVICE/customers` | All customers (advisor) |
| GET | `http://localhost:9999/CUSTOMER-SERVICE/customers/{id}` | One customer (advisor, or the client's own) |
| GET | `http://localhost:9999/EBANK-SERVICE/accounts` | All accounts (advisor), or the client's own |
| GET | `http://localhost:9999/EBANK-SERVICE/accounts/{id}` | One account, with its customer (advisor, or the client's own) |
| GET | `http://localhost:9999/EBANK-BOT/chat?query=...&conversationId=...` | Ask the AI assistant (full answer) |
| GET | `http://localhost:9999/EBANK-BOT/chatStream?query=...&conversationId=...` | Ask the AI assistant (streamed answer) |

Service names in gateway URLs are in **upper case**. Swagger UI is available on each service at `/swagger-ui.html`.
