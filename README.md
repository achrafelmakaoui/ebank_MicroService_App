# Ebank Microservices App

A small e-banking app built with **Spring Boot microservices**, an **Angular** front end, and an **AI assistant** that answers questions about bank accounts. Clients can request a credit from the website or from **Discord**, advisors decide, and clients are notified through **Kafka**.

![Accounts page](docs/screenshots/accounts.jpg)

## Architecture

![Architecture](docs/diagrams/1-overview.png)

Credit requests are submitted from Angular (blue) or from Discord through MCP (purple). Both use the same `credit-service`, which publishes its events to Kafka (orange). [docs/architecture.md](docs/architecture.md) shows each path step by step.

| Service | Port | Role |
|---|---|---|
| `discovery-service` | 8761 | Eureka server: every service registers here |
| `gateway-service` | 9999 | Spring Cloud Gateway: one entry point, routes by service name |
| `customer-service` | 8056 | Customers (H2 database) + MCP tools. Needs a Keycloak token: clients only reach their own profile |
| `ebank-service` | 8057 | Bank accounts (H2 database) + MCP tools. Calls customer-service with OpenFeign and a Resilience4j circuit breaker. Needs a Keycloak token: clients only reach their own accounts |
| `ebank-bot` | 8058 | AI agent (Spring AI + Gemini) with chat memory. Uses the MCP tools of customer-service and ebank-service, and calls the credit-service one itself: the AI model cannot submit a request. Also available as a Discord bot: `!link CODE` links a Discord account to a bank customer, then credit requests are made in a private message |
| `credit-service` | 8059 | Credit requests (H2 database): submit, advisor decision, dashboard. Publishes credit events to Kafka. MCP tools `findLinkedCustomer`, `checkCreditRequest`, `submitCreditRequest` and `listMyCreditRequests` for the bot (role `CHATBOT`). Needs a Keycloak token: customers only reach their own requests, advisors review them |
| `notification-service` | 8060 | Consumes credit decision events from Kafka and stores the customer notifications (H2). Ignores duplicate events (by `eventId`). Needs a Keycloak token: customers only reach their own notifications |
| `angular-front` | 4200 | Web UI: accounts, credit requests, notifications and AI assistant for clients; dashboard and decisions for advisors |

## Tech stack

- Java 21, Spring Boot 4.1, Spring Cloud 2025.1 (Eureka, Gateway, OpenFeign, Resilience4j)
- Spring AI 2.0 (Gemini through the OpenAI-compatible API, MCP server and client)
- Kafka 3.9 (credit events), Keycloak 26 (OAuth 2.0 / OpenID Connect)
- Angular 22, Bootstrap 5, ngx-markdown
- Discord bot with JDA

## Screenshots

**Credit requests of a client**, sent from the website and from Discord.

![Credit requests](docs/screenshots/credit-requests.jpg)

**Discord**: the client links their account, then the bot shows a summary and gives the reference after the confirmation.

![Credit request from Discord](docs/screenshots/discord.jpg)

**Notifications**, created from the Kafka events.

![Notifications](docs/screenshots/notifications.jpg)

**Advisor**: dashboard and decisions.

![Advisor dashboard](docs/screenshots/advisor-dashboard.jpg)

![Requests to review](docs/screenshots/advisor-requests.jpg)

**AI assistant**: a client only gets answers about their own accounts.

![AI assistant](docs/screenshots/ai-assistant.jpg)

**Kafka**: credit events in the `credit-events` topic (Kafka UI).

![Kafka events](docs/screenshots/kafka-events.jpg)

**Eureka**: all services registered.

![Eureka dashboard](docs/screenshots/eureka.jpg)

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

> The databases are in memory (H2): restarting a service clears its data. After restarting `credit-service`, link the Discord account again.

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

## Kafka configuration

`credit-service` publishes, `notification-service` consumes. Both connect to `localhost:9092`, or to the address in the `KAFKA_BOOTSTRAP_SERVERS` environment variable.

| Setting | Value | Why |
|---|---|---|
| Topic | `credit-events`, 3 partitions, 1 replica | Created by `credit-service` when it starts |
| Message key | Reference of the request | The events of one request stay in order, in the same partition |
| Message value | JSON | No Java class name in the message, so each service keeps its own classes |
| Producer | `acks=all`, idempotent | No event lost or written twice by a network retry |
| When it is sent | After the database commit | No event for a request that was not saved |
| Consumer group | `notification-service` | Kafka remembers where it stopped, so it catches up after a restart |
| On a consumer error | 3 retries, 1 second apart, then the message is skipped and logged | One bad message does not block the others |

Event types: `CREDIT_SUBMITTED`, `CREDIT_ACCEPTED` and `CREDIT_REJECTED`. Only the two decisions create a notification.

```json
{
  "eventId": "5d38edc7-e587-48da-ac43-5660a3973fe4",
  "type": "CREDIT_ACCEPTED",
  "occurredAt": "2026-12-20T02:30:45.621Z",
  "reference": "CR-EED66A82",
  "customerId": 1,
  "amount": 50000.0,
  "durationMonths": 24,
  "status": "ACCEPTED",
  "channel": "ANGULAR",
  "decisionReason": "Stable income"
}
```

Kafka can deliver the same event twice. The `eventId` is unique in the notification database, so a second delivery is ignored.

If Kafka is down when an event is sent, the request is still saved but the event is only logged as failed: it is not sent again later.

## Test scenarios

Start everything first. Use a private window for the second user, so both stay logged in.

| # | Do this | Expected result |
|---|---|---|
| 1 | As `achraf`, open **Credit > New request**, enter 50000 and 24, then confirm | A reference, and the request is **Pending** in **My credit requests** |
| 2 | Link Discord, then write `Je veux un crédit de 80000 MAD sur 24 mois` to the bot and click **Confirmer** | The bot gives a reference. The request appears in Angular, sent from **Discord** |
| 3 | Start another request in Discord and click **Annuler**, or click nothing | No new request in **My credit requests** |
| 4 | As `conseiller`, open **Advisor > Review requests** and accept the Discord request with a reason | The dashboard counts it as accepted |
| 5 | Go back to `achraf` and wait up to 15 seconds | The bell shows a new notification, and the request shows the advisor's answer |
| 6 | As `ayoub`, open **Credit** and **Accounts** | Nothing from `achraf` |
| 7 | As `achraf`, open http://localhost:4200/advisor/dashboard | Sent back to the accounts. The server refuses too, see below |
| 8 | Stop `notification-service`, decide on a request, then start it again | The notification arrives after the restart, see below |
| 9 | Send the same Kafka event again | No second notification, see below |
| 10 | Ask the bot `Où en sont mes demandes ?` (extension) | The status and the advisor's answer, only for the linked client |

### Scenario 7: the server refuses, not only the page

Without a token, the answer is `401`:

```powershell
curl.exe -i http://localhost:9999/CREDIT-SERVICE/credit-requests/dashboard
```

With the token of a client, it is `403`. Log in as `achraf`, open the browser tools (F12) > **Network**, click a request to `localhost:9999` and copy the token after `Bearer` in its `Authorization` header. It is valid for 5 minutes.

```powershell
$token = "paste-the-token-here"
curl.exe -i -H "Authorization: Bearer $token" http://localhost:9999/CREDIT-SERVICE/credit-requests/dashboard
```

Another client's request gives `404`, so nobody can find out which references exist.

### Scenario 8: the notification service is stopped

While it is stopped, the `LAG` column shows the events that are waiting:

```powershell
docker exec ebank-kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group notification-service
```

After the restart `LAG` goes back to 0 and the waiting notification appears. Older notifications are gone, because the database is in memory.

### Scenario 9: the same event twice

Use the reference of a request that was decided since `notification-service` started. This reads its decision event and sends the same one again:

```powershell
$ref = "CR-XXXXXXXX"
docker exec ebank-kafka sh -c "/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning --timeout-ms 5000 --property print.key=true --property key.separator='|' 2>/dev/null | grep $ref | grep -E 'ACCEPTED|REJECTED' | tail -n 1 | /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic credit-events --property parse.key=true --property key.separator='|'"
```

The log of `notification-service` shows `Duplicate event ... ignored`, and the number of notifications does not change.

### Automated tests

They cover the access rules, the MCP tools, the Discord linking and the confirmation. For example:

```powershell
cd credit-service
./mvnw test
```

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
| POST | `http://localhost:9999/CREDIT-SERVICE/credit-requests` | Submit a credit request (client) |
| GET | `http://localhost:9999/CREDIT-SERVICE/credit-requests/me` | The client's own requests |
| GET | `http://localhost:9999/CREDIT-SERVICE/credit-requests` | All requests (advisor) |
| GET | `http://localhost:9999/CREDIT-SERVICE/credit-requests/{reference}` | One request (advisor, or the client's own) |
| PUT | `http://localhost:9999/CREDIT-SERVICE/credit-requests/{reference}/decision` | Accept or reject with a reason (advisor) |
| GET | `http://localhost:9999/CREDIT-SERVICE/credit-requests/dashboard?from=...&to=...` | Numbers for a period (advisor) |
| GET | `http://localhost:9999/NOTIFICATION-SERVICE/notifications/me` | The client's own notifications |
| GET | `http://localhost:9999/EBANK-BOT/chat?query=...&conversationId=...` | Ask the AI assistant (full answer) |
| GET | `http://localhost:9999/EBANK-BOT/chatStream?query=...&conversationId=...` | Ask the AI assistant (streamed answer) |

Service names in gateway URLs are in **upper case**. Swagger UI is available on each service at `/swagger-ui.html`.
