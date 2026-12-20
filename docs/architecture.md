# Architecture

The images in [diagrams](diagrams) are generated from the Mermaid sources below.

## 1. Overview

A credit request can be submitted from **Angular** (blue) or from the **Discord bot** (purple). Both paths end in the same `credit-service`, which publishes its events to **Kafka** (orange).

```mermaid
flowchart LR
    client(["Client"])
    advisor(["Advisor"])

    subgraph channels["User interfaces"]
        angular["Angular<br/>:4200"]
        discord["Discord"]
    end

    keycloak["Keycloak<br/>:8080<br/>realm ebank"]
    gateway["gateway-service<br/>:9999"]
    gemini["Gemini"]

    subgraph services["Microservices"]
        bot["ebank-bot<br/>:8058<br/>AI agent<br/>MCP client"]
        credit["credit-service<br/>:8059<br/>REST API<br/>MCP server"]
        ebank["ebank-service<br/>:8057<br/>REST API<br/>MCP server"]
        customer["customer-service<br/>:8056<br/>REST API<br/>MCP server"]
        notif["notification-service<br/>:8060<br/>REST API"]
    end

    kafka[["Kafka :9092<br/>topic<br/>credit-events"]]

    client --> angular
    advisor --> angular
    client --> discord

    angular -->|"login (OpenID Connect)"| keycloak
    angular ==>|"REST + user token"| gateway
    gateway ==> credit
    gateway --> notif
    gateway --> ebank
    gateway --> customer
    gateway --> bot

    discord ==>|"private message,<br/>Confirmer button"| bot
    bot <-->|"chat"| gemini
    bot ==>|"MCP + bot token"| credit
    bot -->|"MCP"| ebank
    bot -->|"MCP"| customer
    bot -->|"service account"| keycloak

    ebank -->|"OpenFeign<br/>+ service token"| customer
    credit ==>|"publishes"| kafka
    kafka ==>|"consumes"| notif
    services -.->|"check the tokens<br/>(public keys)"| keycloak

    classDef ui fill:#e7f0ff,stroke:#0d6efd,color:#111
    classDef svc fill:#f6f8fa,stroke:#57606a,color:#111
    classDef auth fill:#e6f6ec,stroke:#198754,color:#111
    classDef bus fill:#fff1e0,stroke:#e8710a,color:#111
    classDef ext fill:#f1ebff,stroke:#6f42c1,color:#111
    class angular ui
    class discord,gemini ext
    class gateway,bot,credit,ebank,customer,notif svc
    class keycloak auth
    class kafka bus
    linkStyle 4,5 stroke:#0d6efd,stroke-width:3px
    linkStyle 10,12 stroke:#6f42c1,stroke-width:3px
    linkStyle 17,18 stroke:#e8710a,stroke-width:3px
    linkStyle 19 stroke:#198754,stroke-width:2px
    style services fill:#fcfcfd,stroke:#c9ced6,color:#111
    style channels fill:#fcfcfd,stroke:#c9ced6,color:#111
```

Not drawn, to keep the diagram readable:

- **Eureka** (`discovery-service`, 8761): every service registers there, and the gateway and OpenFeign use it to find them.
- **Databases**: customer-service, ebank-service, credit-service and notification-service each have their own H2 database.
- **The service account of ebank-service**: it also gets its token from Keycloak.

The gateway only forwards the token. Each service checks its signature and roles itself.

## 2. Submitting from Angular

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant A as Angular
    participant K as Keycloak
    participant G as Gateway
    participant S as credit-service
    participant T as Kafka

    C->>A: Opens the app
    A->>K: Login (authorization code + PKCE)
    K-->>A: Token with role CLIENT and customerId
    C->>A: Enters amount and duration, confirms
    A->>G: POST /CREDIT-SERVICE/credit-requests + token
    G->>S: POST /credit-requests + token
    S->>S: Checks the token and role, reads customerId
    S->>S: Validates and saves (PENDING, channel ANGULAR)
    S-)T: CREDIT_SUBMITTED, after the commit, key = reference
    S-->>A: Reference
    A-->>C: Shows the reference
```

## 3. Submitting from Discord through MCP

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant A as Angular
    participant D as Discord
    participant B as ebank-bot
    participant L as Gemini
    participant S as credit-service
    participant T as Kafka

    rect rgb(231, 240, 255)
    Note over C,S: Once: link the Discord account
    C->>A: Logged in with Keycloak, asks for a code
    A->>S: POST /discord-links/me/code + token (through the gateway)
    S-->>A: One-time code, valid 10 minutes
    C->>D: !link CODE
    D->>B: Message + Discord user id
    B->>S: POST /discord-links + bot token
    S->>S: Links the Discord id to the customer
    end

    rect rgb(241, 235, 255)
    Note over C,T: Credit request
    C->>D: "Un crédit de 50000 MAD sur 24 mois"
    D->>B: Message + Discord user id
    B->>L: Message + allowed tools
    L-->>B: prepareCreditRequest(50000, 24)
    B->>S: MCP checkCreditRequest
    S-->>B: VALID (linked customer, accepted values)
    B-->>C: Summary with Confirmer / Annuler buttons
    alt Clicks Confirmer
        C->>B: Click
        B->>S: MCP submitCreditRequest + bot token
        S->>S: Finds the customer, validates, saves (PENDING, channel DISCORD)
        S-)T: CREDIT_SUBMITTED, after the commit, key = reference
        S-->>B: Reference
        B-->>C: Shows the reference
    else Clicks Annuler, or does nothing
        Note over B,S: Nothing is sent to credit-service, nothing is saved
    end
    end
```

The AI model only collects the values. It cannot submit the request, and it never chooses the customer: the Discord user id comes from Discord.

## 4. Decision and notification

```mermaid
sequenceDiagram
    autonumber
    actor V as Advisor
    actor C as Client
    participant A as Angular
    participant S as credit-service
    participant T as Kafka
    participant N as notification-service

    V->>A: Accepts or rejects, with a reason
    A->>S: PUT /credit-requests/{reference}/decision + token (through the gateway)
    S->>S: Checks role CONSEILLER, saves the decision
    S-)T: CREDIT_ACCEPTED or CREDIT_REJECTED, after the commit
    T-)N: Event (kept by Kafka if the service is stopped)
    alt New eventId
        N->>N: Saves one notification
    else eventId already stored
        N->>N: Ignores the duplicate
    end
    loop Every 15 seconds
        A->>N: GET /notifications/me/unread-count + token (through the gateway)
    end
    N-->>A: Number of unread notifications
    A-->>C: Bell
```
