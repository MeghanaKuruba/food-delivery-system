# Food Delivery System

An **event-driven microservices backend** that simulates the complete lifecycle of an online food delivery platform (think Swiggy / Zomato):
user sign-up, restaurant & menu management, cart, ordering, online payments with Razorpay, kitchen workflow, delivery-partner assignment, live order tracking, and **KYC verification of restaurant owners and delivery partners using OCR**.

The project focuses on real-world backend engineering: service decomposition, asynchronous communication with Apache Kafka, reliable event publishing (Transactional Outbox), idempotency, schedulers for failure recovery, secure webhooks, JWT authentication and document verification.

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.14-brightgreen)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-KRaft-black)
![Python](https://img.shields.io/badge/Python-3.13-blue)
![Status](https://img.shields.io/badge/status-active%20development-yellow)

---

## Table of Contents

1. [Overview for Beginners](#1-overview-for-beginners)
2. [Features](#2-features)
3. [Tech Stack & Versions](#3-tech-stack--versions)
4. [Architecture](#4-architecture)
5. [Services](#5-services)
6. [Event Catalogue (Kafka Topics)](#6-event-catalogue-kafka-topics)
7. [End-to-End Flows](#7-end-to-end-flows)
8. [Status Lifecycles](#8-status-lifecycles)
9. [Design Patterns](#9-design-patterns)
10. [Repository Structure](#10-repository-structure)
11. [Prerequisites](#11-prerequisites)
12. [Getting Started (Local Setup)](#12-getting-started-local-setup)
13. [Configuration](#13-configuration)
14. [Quick API Walkthrough](#14-quick-api-walkthrough)
15. [API Documentation & Dev Tools](#15-api-documentation--dev-tools)
16. [Testing](#16-testing)
17. [Troubleshooting](#17-troubleshooting)
18. [Current Limitations](#18-current-limitations)
19. [Roadmap](#19-roadmap)
20. [Author](#20-author)

---

## 1. Overview for Beginners

**What is a microservice?** Instead of one big application, the system is split into small independent applications (services). Each one owns a single business area (orders, payments, delivery...), has its own database and runs on its own port.

**How do services talk?**

| Style | When it is used | Example |
|---|---|---|
| **REST (synchronous)** | The caller needs an answer *right now* | Order Service asks Restaurant Service "is this restaurant open?" |
| **Kafka events (asynchronous)** | Something *happened* and others may react later | Payment Service announces "payment succeeded" and Order Service updates the order |

**Analogy:** think of a restaurant. The waiter (Order Service) writes an order slip and pins it on a board (Kafka). The cashier (Payment Service), the kitchen (Restaurant Service) and the delivery desk (Delivery Service) each read the slips that matter to them and do their job. Nobody waits for anybody, and if one desk is busy the slips stay on the board until it is free.

**The journey of one order in plain words:**

1. A customer registers and logs in, then gets a JWT token.
2. They add dishes from **one** restaurant into their cart and check out.
3. An order is created with status `PENDING_PAYMENT`.
4. A payment is created and the customer pays through Razorpay.
5. When the payment succeeds the order becomes `CONFIRMED` and the restaurant starts `PREPARING` it.
6. The restaurant marks the food `READY_FOR_PICKUP`.
7. The system finds an available delivery partner (`ASSIGNED`). The partner picks up the food and delivers it (`DELIVERED`).
8. During delivery the customer sees the partner's live location over WebSocket.

Before restaurant owners and delivery partners can operate, they go through **KYC verification**. They upload documents such as PAN, GST, FSSAI, driving licence, vehicle RC and insurance. The documents are read with OCR, validated and checked against a (mock) government registry.

---

## 2. Features

### Identity & Users
- Role-based registration: `CUSTOMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER` (plus `ADMIN`)
- JWT access tokens, refresh-token rotation and logout (token revocation)
- Stateless Spring Security with a custom JWT filter
- Automatic user-profile creation through a `user-created` Kafka event
- Profile management and multiple delivery addresses (default address, duplicate detection, ownership checks)
- Address validation and geocoding (lat/long) using the **Geoapify** API

### Restaurant & Menu
- Restaurant CRUD, search by name / cuisine / status
- Open / close the restaurant, pause / resume accepting orders
- Menu item CRUD with availability toggling and duplicate validation
- Kitchen workflow: auto-accept on payment, `PREPARING`, `READY_FOR_PICKUP`, `REJECTED`

### Cart & Orders
- Cart with single-restaurant restriction, item merge, removal and total recalculation
- Checkout that converts the cart into an order
- Order placement with restaurant availability and menu validation (prices taken from Restaurant Service)
- Order history by customer and by restaurant, cancellation rules
- Order status kept in sync across services through Kafka

### Payments (Razorpay)
- Pending payment created automatically when an order is created
- Razorpay order creation, Checkout and signature verification
- Secure webhook processing (`payment.captured`, `order.paid`, `payment.failed`) with HMAC signature validation
- Payment retry with a configurable attempt limit
- Automatic expiry of abandoned payments (scheduler)
- Retry scheduler for failed Razorpay order creation
- **Transactional Outbox** with retry, failure tracking and admin replay APIs
- Idempotency: duplicate `order-created` events never create duplicate payments
- Refunds when a restaurant rejects an order
- Payment history with filtering and pagination

### Delivery & Tracking
- Delivery partner onboarding, login/logout (active / available)
- Automatic partner assignment when food is ready
- Scheduler-based recovery:
  - retry assignment
  - handle offline partners
  - handle assignment timeouts
  - handle searching timeouts
- Delivery lifecycle: `ASSIGNED`, `PICKED_UP`, `OUT_FOR_DELIVERY`, `DELIVERED`
- Real-time location tracking over **WebSocket (STOMP + SockJS)**

### Verification (KYC) & OCR
- Verification applications for restaurant owners and delivery partners, each with its own required documents
- Document upload with real content-type detection (Apache Tika), re-upload support
- Verification starts when the applicant submits the application and runs asynchronously in the background (`202 Accepted`)
- Document status lifecycle with controlled transitions
- **Python OCR microservice (PaddleOCR)** that extracts structured fields from PAN, GST, FSSAI, Driving Licence, Vehicle RC and Vehicle Insurance images
- Automated decisions per document: format validation, expiry checks and **mock government registry** matching
- Manual review workflow for documents that need a human decision (approve / re-upload / reject)
- Application status calculated automatically from document statuses

### Platform
- OpenAPI / Swagger UI on every Spring service
- Global exception handling with a consistent error response format
- Layered architecture (Controller, Service, Repository) with DTOs and mappers

---

## 3. Tech Stack & Versions

| Area | Technology | Version |
|---|---|---|
| Language | Java | 17 |
| Framework | Spring Boot (Web, Data JPA, Validation, Security, WebSocket, Scheduling) | 3.5.14 |
| Messaging | Apache Kafka (KRaft mode, no ZooKeeper) | 3.9+ / 4.x |
| Kafka client | Spring for Apache Kafka | managed by Spring Boot |
| Database | H2 (in-memory, one per service) | managed by Spring Boot |
| Auth | JJWT | 0.12.5 |
| Payments | Razorpay Java SDK | 1.4.4 |
| API docs | springdoc-openapi (Swagger UI) | 2.8.13 |
| File type detection | Apache Tika | 3.3.2 |
| Embedded OCR (optional) | Tesseract via Bytedeco | 5.5.3-1.5.14 |
| OCR service | Python, FastAPI, Uvicorn | 3.13 / 0.141.1 / 0.53.0 |
| OCR engine | PaddleOCR / PaddlePaddle | 3.7.0 / 3.2.0 |
| Image processing | OpenCV (contrib), Pillow, NumPy | 4.10 / 12.1 / 2.3.5 |
| Geocoding | Geoapify Geocoding API | v1 |
| Build | Maven (wrapper included in each service) | 3.9+ |
| Boilerplate | Lombok | managed by Spring Boot |

---

## 4. Architecture

### 4.1 High-level architecture

```mermaid
flowchart TB
    CLIENT(["Clients<br/>Postman / Browser / Test pages"])

    subgraph SERVICES["Spring Boot Microservices (each with its own H2 database)"]
        direction LR
        subgraph ID["Identity"]
            direction TB
            AUTH["Auth Service<br/>:8081"]
            PROFILE["User Profile Service<br/>:8087"]
        end
        subgraph ORD["Ordering"]
            direction TB
            CART["Cart Service<br/>:8086"]
            ORDER["Order Service<br/>:8082"]
            REST["Restaurant Service<br/>:8080"]
        end
        subgraph FUL["Fulfilment"]
            direction TB
            PAY["Payment Service<br/>:8083"]
            DEL["Delivery Service<br/>:8084"]
            TRACK["Tracking Service<br/>:8085"]
        end
        subgraph KYC["KYC Verification"]
            direction TB
            VER["Verification Service<br/>:8088"]
            OCR["OCR Service - Python<br/>:8089"]
        end
    end

    KAFKA[("Apache Kafka<br/>:9092")]

    subgraph EXT["External APIs"]
        direction LR
        RZP["Razorpay"]
        GEO["Geoapify"]
    end

    CLIENT -->|"REST / JSON"| SERVICES
    CLIENT -.->|"WebSocket live tracking"| TRACK

    CART -->|REST| ORDER
    ORDER -->|REST| REST
    VER -->|REST| OCR

    SERVICES <==>|"publish / consume events"| KAFKA

    PAY -->|"orders, verify, webhooks"| RZP
    PROFILE -->|"geocoding"| GEO
```

How to read it:
- **Solid arrows** are synchronous REST calls: the caller waits for the answer.
- The **thick double arrow** is asynchronous Kafka messaging: services publish events and react to them later. Section 4.2 shows exactly which service sends which event.
- Each Spring Boot service has its **own H2 database** (database-per-service). No service reads another service's tables. Data is shared only through REST calls or Kafka events.
- Other REST calls not drawn here to keep it readable: Cart → Restaurant (menu check) and Delivery → Order (delivery address).

### 4.2 Event-driven choreography

There is no central "orchestrator". Each service reacts to events and publishes new ones (choreography):

```mermaid
flowchart LR
    AUTH[Auth] -- user-created --> PROFILE[User Profile]
    ORDER[Order] -- order-created --> PAY[Payment]
    PAY -- payment-event<br/>via Outbox --> ORDER
    ORDER -- order-confirmed --> REST[Restaurant]
    REST -- restaurant-order-status --> ORDER
    REST -- restaurant-order-status<br/>REJECTED --> PAY
    REST -- order-ready-for-pickup --> DEL[Delivery]
    DEL -- delivery-status-updated --> ORDER
    DEL -- delivery-status-updated --> REST
    DEL -- delivery-assigned --> TRACK[Tracking]
```

---

## 5. Services

| Service | Port | Responsibility | Talks to |
|---|---|---|---|
| **restaurant-service** | 8080 | Restaurants, menus, open/close, kitchen workflow | Kafka |
| **auth-service** | 8081 | Registration, login, JWT, refresh tokens, logout | Kafka (`user-created`) |
| **order-service** | 8082 | Order placement, history, cancellation, status sync | Restaurant (REST), Kafka |
| **payment-service** | 8083 | Razorpay payments, webhooks, retry, expiry, outbox, refunds | Razorpay, Kafka |
| **delivery-service** | 8084 | Delivery partners, assignment, delivery lifecycle, recovery schedulers | Order (REST), Kafka |
| **tracking-service** | 8085 | Live partner location, WebSocket push | Kafka |
| **cart-service** | 8086 | Cart management and checkout | Restaurant & Order (REST) |
| **user-profile-service** | 8087 | User profiles and addresses, address geocoding | Geoapify, Kafka |
| **verification-service** | 8088 | KYC applications, document upload, OCR-based verification, manual review | OCR Service (REST) |
| **ocr-service** (Python) | 8089 | Extract text and structured fields from document images | - |
| gateway-service | - | *Planned:* API gateway (routing, JWT validation) | - |
| notification-service | - | *Planned:* email / SMS / push notifications | - |

Each service follows the same internal layout:

```text
com.ordertracking.<service>
├── controller     REST endpoints
├── service        business interfaces
│   └── impl       business logic
├── repository     Spring Data JPA repositories
├── entity         JPA entities and enums
├── dto            request / response / event objects
├── mapper         entity <-> DTO mapping
├── kafka          producers and consumers
├── scheduler      background jobs (where applicable)
├── config         beans and configuration properties
└── exception      custom exceptions + GlobalExceptionHandler
```

Each service will get its own detailed README (endpoints, data model, internals). See [`backend/auth-service/AUTH_README.md`](backend/auth-service/AUTH_README.md) and [`backend/ocr-service/README.md`](backend/ocr-service/README.md).

---

## 6. Event Catalogue (Kafka Topics)

All events are JSON strings.

| Topic | Producer | Consumer(s) | Purpose | Key fields |
|---|---|---|---|---|
| `user-created` | Auth | User Profile | Create a profile for a newly registered user | `authUserId, fullName, email, role, phoneNumber` |
| `order-created` | Order | Payment | Create a pending payment for a new order | `orderId, customerId, restaurantId, status, totalAmount` |
| `payment-event` | Payment (Outbox) | Order | Payment result: `SUCCESS`, `FAILED` or `EXPIRED` | `orderId, paymentId, paymentStatus, amount, transactionId, paymentMethod, failureReason` |
| `order-confirmed` | Order | Restaurant | Paid order goes to the kitchen | `orderId, restaurantId, customerId, status, totalAmount` |
| `restaurant-order-status` | Restaurant | Order, Payment | Kitchen status (`PREPARING`, `READY_FOR_PICKUP`, `REJECTED`). `REJECTED` triggers a refund | `orderId, restaurantId, customerId, orderStatus` |
| `order-ready-for-pickup` | Restaurant | Delivery | Start finding a delivery partner | `orderId, restaurantId, customerId, restaurantAddress` |
| `delivery-status-updated` | Delivery | Order, Restaurant | Delivery progress | `orderId, restaurantId, customerId, deliveryStatus` |
| `delivery-assigned` | Delivery | Tracking | Partner assigned, so tracking can start | `orderId, deliveryPartnerId` |

| Consumer group | Service |
|---|---|
| `user-profile-group` | user-profile-service |
| `payment-group` | payment-service |
| `order-group` | order-service |
| `restaurant-group` | restaurant-service |
| `delivery-group` | delivery-service |
| `tracking-group` | tracking-service |

---

## 7. End-to-End Flows

### 7.1 Registration & authentication

```mermaid
sequenceDiagram
    autonumber
    actor U as User
    participant A as Auth Service
    participant K as Kafka
    participant P as User Profile Service

    U->>A: POST /auth/{customer|restaurant|delivery}/register
    A->>A: Validate, hash password (BCrypt), save user with role
    A->>K: user-created
    K->>P: user-created
    P->>P: Create UserProfile (idempotent)
    U->>A: POST /auth/login
    A-->>U: accessToken (JWT) + refreshToken + role
    U->>A: POST /auth/refresh (refreshToken)
    A-->>U: new accessToken + rotated refreshToken
    U->>A: POST /auth/logout (refreshToken)
    A->>A: Revoke refresh token
```

### 7.2 Order to delivery (happy path)

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer
    participant CA as Cart
    participant O as Order
    participant R as Restaurant
    participant K as Kafka
    participant PA as Payment
    participant RZ as Razorpay
    participant D as Delivery
    participant T as Tracking

    C->>CA: POST /api/cart/addItems
    CA->>R: GET /menuItems/{id} (validate)
    C->>CA: POST /api/cart/checkout
    CA->>O: POST /api/orders
    O->>R: GET /restaurants/available/{id}
    O->>R: GET /menuItems/{id} (price)
    O->>O: Save order (PENDING_PAYMENT)
    O->>K: order-created
    K->>PA: order-created
    PA->>PA: Create payment (PENDING_PAYMENT)
    PA->>RZ: Create Razorpay order
    C->>PA: GET /api/payments/{paymentId}/checkout
    C->>RZ: Pay via Razorpay Checkout
    RZ-->>PA: Webhook (signed) / POST /api/payments/verify
    PA->>PA: Verify signature, mark SUCCESS, write Outbox event
    PA->>K: payment-event (Outbox scheduler)
    K->>O: payment-event SUCCESS
    O->>O: CONFIRMED
    O->>K: order-confirmed
    K->>R: order-confirmed
    R->>R: Kitchen order PREPARING
    R->>K: restaurant-order-status (PREPARING)
    Note over R: Restaurant clicks "ready"
    R->>K: restaurant-order-status (READY_FOR_PICKUP)
    R->>K: order-ready-for-pickup
    K->>D: order-ready-for-pickup
    D->>O: GET /api/orders/{id} (delivery address)
    D->>D: SEARCHING_FOR_PARTNER, then assign partner (ASSIGNED)
    D->>K: delivery-status-updated + delivery-assigned
    K->>T: delivery-assigned
    Note over D: Partner: picked up, out for delivery, delivered
    D->>K: delivery-status-updated (each step)
    C-->>T: Subscribe /topic/orders/{orderId} (WebSocket)
    Note over T: Partner app POSTs location, pushed live to customer
```

### 7.3 Payment flow with outbox, retry & expiry

```mermaid
flowchart TD
    A[order-created consumed] --> B{Payment exists for orderId?}
    B -- yes --> Z[Ignore duplicate - idempotent]
    B -- no --> C[Save payment PENDING_PAYMENT]
    C --> D{Razorpay order created?}
    D -- no --> E[Razorpay Order Retry Scheduler<br/>retries up to max attempts]
    E -- exhausted --> F[FAILED]
    D -- yes --> G[Customer opens Checkout]
    G --> H{Outcome}
    H -- captured / verify OK --> I[SUCCESS]
    H -- failed --> F
    H -- no action within expiry window --> J[Expiry Scheduler: EXPIRED]
    F --> R{Customer retries?<br/>attempts left}
    R -- yes --> C2[New Razorpay order, PENDING_PAYMENT] --> G
    R -- limit reached --> J
    I & F & J --> O[(Outbox table<br/>same DB transaction)]
    O --> P[Outbox Scheduler every 5s]
    P --> Q{Published to Kafka?}
    Q -- yes --> S[Mark SENT]
    Q -- no --> T{Retries left?}
    T -- yes --> P
    T -- no --> U[Mark FAILED<br/>replay via /admin/outbox]
```

### 7.4 Delivery assignment & recovery schedulers

```mermaid
flowchart TD
    A[order-ready-for-pickup] --> B[Create delivery: SEARCHING_FOR_PARTNER]
    B --> C{Active and available partner?}
    C -- yes --> D[ASSIGNED]
    C -- no --> E[Assignment Scheduler retries every 30s]
    E --> C
    B -. searching longer than timeout .-> X[DELIVERY_EXCEPTION]
    D -. not picked up within timeout .-> B
    D -. partner goes offline .-> B
    D --> F[PICKED_UP] --> G[OUT_FOR_DELIVERY] --> H[DELIVERED<br/>partner available again]
    F -. partner goes offline .-> X
    G -. partner goes offline .-> X
```

| Scheduler | Interval | What it does |
|---|---|---|
| DeliveryAssignmentScheduler | 30 s | Retries assignment for deliveries still searching |
| DeliveryMonitoringSchelduler | 5 s | Handles partners who went offline mid-delivery |
| MonitorAssignedTimeouts | 5 s | Re-queues deliveries not picked up within 1 minute |
| MonitorSearchingTimeouts | 10 s | Marks deliveries with no partner after 1 minute as `DELIVERY_EXCEPTION` |
| OutboxScheduler (payment) | 5 s | Publishes pending outbox events to Kafka |
| PaymentExpiryScheduler (payment) | 10 s | Expires payments left pending past the expiry window |
| RazorpayOrderRetryScheduler (payment) | configurable | Retries failed Razorpay order creation |

### 7.5 KYC document verification (with OCR)

Required documents:

| Applicant type | Required documents |
|---|---|
| `RESTAURANT_OWNER` | PAN, GST, FSSAI |
| `DELIVERY_PARTNER` | PAN, Driving Licence, Vehicle RC, Vehicle Insurance |

```mermaid
sequenceDiagram
    autonumber
    actor A as Applicant
    participant V as Verification Service
    participant O as OCR Service (Python)
    participant M as Mock Registry (H2)
    actor RV as Reviewer

    A->>V: POST /verifications (authUserId, applicantType)
    loop each required document
        A->>V: POST /verifications/{appId}/documents (file + documentType)
        V-->>A: 201, document UPLOADED (no verification yet)
    end
    A->>V: POST /verifications/{appId}/submit
    V->>V: Check all required documents uploaded, move new documents to UNDER_REVIEW
    V-->>A: 202 Accepted, application UNDER_REVIEW
    Note over V: Background thread (after the submit is saved)
    loop each submitted document
        V->>O: POST /api/v1/ocr/extract (document_type, file)
        O-->>V: Extracted fields (e.g. PAN number, name, DOB)
        V->>V: Format validation (regex), expiry checks
        V->>M: Look up registry record
        V->>V: Decide VERIFIED / EXPIRED / REJECTED / REUPLOAD_REQUIRED / MANUAL_REVIEW
        V->>V: Recalculate application status
    end
    A->>V: GET /verifications/{appId}/documents (check results)
    opt Document needs a human
        RV->>V: POST /verifications/documents/{id}/review-decision
    end
    opt Re-upload requested (REUPLOAD_REQUIRED or EXPIRED)
        A->>V: PUT /verifications/documents/{id} (new file only)
        V-->>A: document back to UPLOADED
        A->>V: POST /verifications/{appId}/submit (verifies the re-uploaded document)
    end
```

- **Upload** only stores and validates the file. Nothing is verified until the applicant clicks **Submit**.
- **Submit** returns immediately (`202 Accepted`). Verification (OCR + registry check) runs in the background, and each document's status is updated when its check finishes.
- Submit is refused (`400`) if a required document is missing, a document still needs re-upload, or there is nothing new to verify (for example, submitting twice).
- **Re-upload** takes only the new file. Its details are read from the image by OCR, never typed in, and the document is verified on the next Submit.
- `POST /verifications/documents/{id}/verify` is only a manual retry, for a document stuck in `UNDER_REVIEW`.

**Manual review (KYC reviewer):** documents the system can't decide on its own (OCR failed, a field couldn't be read, no registry record, or a mismatch) go to `MANUAL_REVIEW`. An internal reviewer with the `ADMIN` role resolves them:

| Step | Endpoint |
|---|---|
| See what's waiting (oldest first, includes documents stuck in `UNDER_REVIEW`) | `GET /verifications/admin/review-queue?documentType=&page=&size=` |
| Open the uploaded image/PDF | `GET /verifications/documents/{id}/file` |
| Compare OCR-extracted values with the registry record, field by field | `GET /verifications/admin/documents/{id}/review-details` |
| Decide: `VERIFIED`, `REUPLOAD_REQUIRED` or `REJECTED` (reason required unless approving) | `POST /verifications/documents/{id}/review-decision` with `{"decision", "reason", "reviewedBy"}` |

A demo **review console** is served at `http://localhost:8088/review.html`. It shows the queue on the left and, for the selected document, the image next to an extracted-vs-registry table, with Approve / Ask for re-upload / Reject buttons. Who reviewed and when is stored on the document (`reviewedBy`, `reviewedAt`).

> These review endpoints are not protected yet. Restricting them to the `ADMIN` JWT is planned together with the API gateway.

```mermaid
flowchart TD
    S[Document UNDER_REVIEW] --> OCR{OCR succeeded?}
    OCR -- no --> MR[MANUAL_REVIEW]
    OCR -- yes --> FMT{Document number<br/>format valid?}
    FMT -- no --> RU[REUPLOAD_REQUIRED]
    FMT -- yes --> REQ{Mandatory fields<br/>extracted?}
    REQ -- no --> MR
    REQ -- yes --> EXP{Expired?}
    EXP -- yes --> EX[EXPIRED]
    EXP -- no --> REG{Registry record found<br/>and active?}
    REG -- not found --> MR
    REG -- inactive --> RJ[REJECTED]
    REG -- yes --> MATCH{Fields match registry?}
    MATCH -- yes --> OK[VERIFIED]
    MATCH -- no --> MR
```

| Document | Automated checks |
|---|---|
| PAN | Format `AAAAA9999A`, name, father's name and DOB matched with registry |
| GST | GSTIN format, legal name matched with registry |
| FSSAI | 14-digit licence, business name, validity date, active status |
| Vehicle RC | Registration number format (e.g. `MH12AB1234`, BH series), owner, chassis and engine numbers (+ class, fuel, make, model when available), active status |
| Vehicle Insurance | Registration number format, policy, registration, owner, insurer, validity (+ optional vehicle details), active status |
| Driving Licence | Licence number format (2 letters + 13 digits, e.g. `MH1220110012345`), name, DOB and validity matched with registry (+ issue date and vehicle classes when available), expiry, active status |

Adding the same number to a mock registry twice returns `409 Conflict`, and so does uploading the same document type twice to one application.

---

## 8. Status Lifecycles

### 8.1 Order

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: order placed
    PENDING_PAYMENT --> CONFIRMED: payment SUCCESS
    PENDING_PAYMENT --> FAILED: payment FAILED
    PENDING_PAYMENT --> EXPIRED: payment EXPIRED
    PENDING_PAYMENT --> CANCELLED: customer cancels
    CONFIRMED --> PREPARING: kitchen accepts
    CONFIRMED --> CANCELLED: customer cancels
    PREPARING --> REJECTED: restaurant rejects (refund)
    PREPARING --> READY_FOR_PICKUP
    READY_FOR_PICKUP --> SEARCHING_FOR_PARTNER
    SEARCHING_FOR_PARTNER --> ASSIGNED
    SEARCHING_FOR_PARTNER --> DELIVERY_EXCEPTION: no partner found
    ASSIGNED --> SEARCHING_FOR_PARTNER: timeout / partner offline
    ASSIGNED --> PICKED_UP
    PICKED_UP --> OUT_FOR_DELIVERY
    OUT_FOR_DELIVERY --> DELIVERED
    PICKED_UP --> DELIVERY_EXCEPTION: partner offline
    OUT_FOR_DELIVERY --> DELIVERY_EXCEPTION: partner offline
    DELIVERED --> [*]
```

### 8.2 Payment

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT
    PENDING_PAYMENT --> SUCCESS: verified / webhook captured
    PENDING_PAYMENT --> FAILED: payment failed
    PENDING_PAYMENT --> EXPIRED: inactivity or retry limit
    FAILED --> PENDING_PAYMENT: retry
    SUCCESS --> REFUNDED: restaurant rejected order
```

### 8.3 Verification document

```mermaid
stateDiagram-v2
    [*] --> UPLOADED: upload
    UPLOADED --> UNDER_REVIEW: application submitted
    UNDER_REVIEW --> VERIFIED
    UNDER_REVIEW --> EXPIRED
    UNDER_REVIEW --> REJECTED
    UNDER_REVIEW --> REUPLOAD_REQUIRED
    UNDER_REVIEW --> MANUAL_REVIEW
    EXPIRED --> UPLOADED: re-upload
    REUPLOAD_REQUIRED --> UPLOADED: re-upload
    MANUAL_REVIEW --> VERIFIED: reviewer approves
    MANUAL_REVIEW --> REUPLOAD_REQUIRED: reviewer asks again
    MANUAL_REVIEW --> REJECTED: reviewer rejects
    VERIFIED --> [*]
    REJECTED --> [*]
```

The **application** status comes from its documents, checked in this order:

1. Any document `REJECTED` → `REJECTED`
2. Any document needs action (re-upload or expired) → `ACTION_REQUIRED`
3. Any document in manual review → `MANUAL_REVIEW`
4. Any document under review → `UNDER_REVIEW`
5. All required documents verified → `VERIFIED`
6. Otherwise → `PENDING`

---

## 9. Design Patterns

| Pattern | Where | Why |
|---|---|---|
| Microservices + database per service | All services | Independent development, deployment and scaling |
| Event-driven choreography | Kafka topics | Loose coupling; services react to facts instead of calling each other |
| Transactional Outbox | Payment Service | A DB change and its event are never out of sync, even if Kafka is down |
| Idempotent consumer | Payment (unique `orderId`), User Profile | Duplicate events don't create duplicate records |
| Retry with limits | Payment retry, Razorpay order retry, outbox retry, delivery assignment | Recover from transient failures |
| Scheduler / background jobs | Payment, Delivery | Expiry, timeouts, recovery |
| Webhook signature validation | Payment Service | Reject fake or tampered payment callbacks |
| JWT + refresh-token rotation | Auth Service | Stateless auth with revocable long-lived sessions |
| Strategy (pluggable providers) | Verification OCR (`python` / `tesseract`), decision services per document | Swap implementations by configuration |
| State machine with guarded transitions | Delivery, verification documents | Prevent invalid status jumps |
| DTO + Mapper, Layered architecture | All services | Clean separation of API, business logic and persistence |
| Global exception handling | All services | Consistent error responses |

---

## 10. Repository Structure

```text
food-delivery-system/
├── backend/
│   ├── auth-service/            # JWT auth, roles, refresh tokens (+ AUTH_README.md, images/)
│   ├── user-profile-service/    # Profiles & addresses, Geoapify validation
│   ├── restaurant-service/      # Restaurants, menus, kitchen workflow
│   ├── cart-service/            # Cart & checkout
│   ├── order-service/           # Orders & status synchronisation
│   ├── payment-service/         # Razorpay, webhooks, outbox, schedulers (+ static/payment.html)
│   ├── delivery-service/        # Partners, assignment, delivery schedulers
│   ├── tracking-service/        # Live location, WebSocket
│   ├── verification-service/    # KYC applications, documents, OCR-based verification (+ tessdata/)
│   ├── ocr-service/             # Python FastAPI + PaddleOCR field extraction
│   ├── gateway-service/         # (planned)
│   └── notification-service/    # (planned)
├── frontend/
│   └── tracking-test.html       # WebSocket live-tracking test page
└── README.md
```

---

## 11. Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 or newer | `java -version` |
| Maven | 3.9+ | Optional, each service ships `mvnw` / `mvnw.cmd` |
| Apache Kafka | 3.9+ (KRaft) | [kafka.apache.org/downloads](https://kafka.apache.org/downloads) |
| Python | 3.13.x | Only needed for the OCR service |
| Razorpay account | Test mode | Key ID, Key Secret, Webhook Secret |
| Geoapify account | Free tier | API key for address validation |
| ngrok | latest | Exposes the local webhook endpoint to Razorpay |
| Postman / curl | any | API testing |
| IDE | IntelliJ IDEA / STS / VS Code | Lombok plugin / annotation processing enabled |

---

## 12. Getting Started (Local Setup)

### Step 1 - Clone

```bash
git clone https://github.com/MeghanaKuruba/food-delivery-system.git
cd food-delivery-system
```

### Step 2 - Start Kafka (KRaft mode, Windows)

Run from the Kafka installation folder:

```bat
:: one-time: generate a cluster id and format storage
bin\windows\kafka-storage.bat random-uuid
bin\windows\kafka-storage.bat format --standalone -t <CLUSTER_UUID> -c config\server.properties

:: every time
bin\windows\kafka-server-start.bat config\server.properties
```

> Linux/macOS: use `bin/kafka-storage.sh` and `bin/kafka-server-start.sh` with the same arguments.

### Step 3 - Create Kafka topics

Save this as `create-topics.bat` in the Kafka folder and run it once:

```bat
@echo off
for %%T in (user-created order-created payment-event order-confirmed restaurant-order-status order-ready-for-pickup delivery-status-updated delivery-assigned) do (
  call bin\windows\kafka-topics.bat --create --if-not-exists --topic %%T --bootstrap-server localhost:9092 --partitions 1 --replication-factor 1
)
call bin\windows\kafka-topics.bat --list --bootstrap-server localhost:9092
```

### Step 4 - Configure secrets

Real keys are kept in a git-ignored local profile. Create `backend/payment-service/src/main/resources/application-local.yaml`:

```yaml
razorpay:
  key-id: rzp_test_xxxxxxxx
  key-secret: <your-razorpay-key-secret>
  webhook-secret: <your-razorpay-webhook-secret>
```

Similarly, create `backend/user-profile-service/src/main/resources/application-local.yaml` (also git-ignored):

```yaml
geoapify:
  api-key: <your-geoapify-api-key>
```

And the platform admin (KYC reviewer) in `backend/auth-service/src/main/resources/application-local.yaml` (also git-ignored). Auth Service creates this `ADMIN` user at startup if it doesn't exist yet. No public endpoint can create an admin:

```yaml
admin:
  bootstrap:
    email: admin@example.com
    password: <strong-password>   # 8+ chars, upper + lower case, digit, special character
```

(Or set the environment variables `ADMIN_EMAIL` / `ADMIN_PASSWORD`.)

All three services run with `spring.profiles.active: local`, so these files are picked up automatically. Never commit real keys.

### Step 5 - Start the OCR service (needed for verification)

```powershell
cd backend\ocr-service
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8089
```

Check it: `GET http://localhost:8089/health` returns `{"status":"UP","service":"ocr-service"}`.
The first run downloads the PaddleOCR models, so it may take a few minutes.

### Step 6 - Start the Spring Boot services

Open one terminal per service and run:

```powershell
cd backend\<service-name>
.\mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run            # Linux / macOS
```

Recommended start order:

1. `auth-service`
2. `user-profile-service`
3. `restaurant-service`
4. `order-service`
5. `payment-service`
6. `delivery-service`
7. `tracking-service`
8. `cart-service`
9. `verification-service`

You can also run each `*Application` class from your IDE.

### Step 7 - (Optional) Razorpay webhooks

```bash
ngrok http 8083
```

In the Razorpay dashboard (test mode), add the webhook URL `https://<ngrok-id>.ngrok.io/api/payments/webhook`, select the events `payment.captured`, `order.paid` and `payment.failed`, and use the same webhook secret as in Step 4.

---

## 13. Configuration

Each service is configured through `src/main/resources/application.yaml`.

| Property | Service | Default | Description |
|---|---|---|---|
| `server.port` | all | see [Services](#5-services) | HTTP port |
| `spring.kafka.bootstrap-servers` | Kafka services | `localhost:9092` | Kafka broker |
| `spring.datasource.url` | all | `jdbc:h2:mem:...` | In-memory DB (data is reset on restart) |
| `razorpay.key-id` / `key-secret` / `webhook-secret` | payment | placeholders | Razorpay credentials |
| `payment.expiry.expiry-minutes` | payment | `1` | Pending payment expiry window |
| `payment.expiry.max-attempts` | payment | `3` | Max customer payment attempts |
| `payment.razorpay-order.max-attempts` | payment | `3` | Razorpay order-creation retries |
| `payment.razorpay-order.retry-interval-seconds` | payment | `30` | Interval between Razorpay order retries |
| `outbox.retry.max-attempts` | payment | `3` | Outbox publish retries before `FAILED` |
| `outbox.retry.retry-interval-seconds` | payment | `5` | Delay between outbox retries |
| `geoapify.api-key` / `geoapify.base-url` | user-profile | placeholder / Geoapify v1 | Geocoding API |
| `verification.ocr.provider` | verification | `python` | `python` (OCR service) or `tesseract` (embedded) |
| `verification.ocr.url` / env `OCR_SERVICE_URL` | verification | `http://localhost:8089/api/v1/ocr/extract` | OCR service endpoint |
| `document.storage.location` | verification | `storage` | Folder for uploaded documents |
| `spring.servlet.multipart.max-file-size` | verification | `5MB` | Upload limit |

---

## 14. Quick API Walkthrough

A minimal end-to-end run with curl (Postman works just as well). The IDs below assume a fresh start.

```bash
# 1. Register & login
curl -X POST localhost:8081/auth/customer/register -H "Content-Type: application/json" \
  -d '{"fullName":"Test User","email":"test@example.com","password":"Passw0rd@1","phoneNumber":"9876543210"}'
curl -X POST localhost:8081/auth/login -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"Passw0rd@1"}'

# 2. Create & open a restaurant, add a menu item
curl -X POST localhost:8080/restaurants/create -H "Content-Type: application/json" \
  -d '{"name":"Spice Hub","cuisineType":"Indian","address":{"street":"MG Road","city":"Bengaluru","state":"KA","pinCode":"560001","country":"India"}}'
curl -X PATCH localhost:8080/restaurants/open/1
curl -X POST localhost:8080/menuItems/menu/1 -H "Content-Type: application/json" \
  -d '{"name":"Paneer Tikka","description":"Starter","price":250,"available":true}'

# 3. Register & log in a delivery partner
curl -X POST localhost:8084/api/delivery-partners -H "Content-Type: application/json" \
  -d '{"name":"Ravi","phoneNumber":"9123456780","vehicleNumber":"KA01AB1234","vehicleType":"BIKE"}'
curl -X PUT localhost:8084/api/delivery-partners/activate/1

# 4. Add to cart & checkout (creates order + pending payment)
curl -X POST localhost:8086/api/cart/addItems -H "Content-Type: application/json" \
  -d '{"customerId":1,"restaurantId":1,"menuItemId":1,"menuItemName":"Paneer Tikka","quantity":2,"price":250}'
curl -X POST localhost:8086/api/cart/checkout -H "Content-Type: application/json" \
  -d '{"customerId":1,"deliveryAddress":{"street":"Indiranagar","city":"Bengaluru","state":"KA","pinCode":"560038","country":"India"}}'

# 5. Pay: open http://localhost:8083/payment.html, enter the paymentId and complete Razorpay test checkout

# 6. Kitchen & delivery
curl -X PUT  localhost:8080/restaurants/markReadyForPickup/1
curl -X POST localhost:8084/api/delivery/mark-picked-up/1
curl -X POST localhost:8084/api/delivery/mark-out-for-delivery/1
curl -X POST localhost:8085/api/delivery-location/update -H "Content-Type: application/json" \
  -d '{"orderId":1,"latitude":12.9716,"longitude":77.5946}'
curl -X POST localhost:8084/api/delivery/mark-delivered/1

# 7. Check the order
curl localhost:8082/api/orders/1
```

**KYC verification example** (restaurant owner, PAN):

```bash
# seed the mock registry (in-memory, so repeat after every restart)
curl -X POST localhost:8088/verifications/mock-registry/pan -H "Content-Type: application/json" \
  -d '{"panNumber":"ABCDE1234F","fullName":"TEST USER","fatherName":"TEST FATHER","dateOfBirth":"01/01/1990"}'
# create an application and upload ALL required documents (status: UPLOADED)
curl -X POST localhost:8088/verifications -H "Content-Type: application/json" \
  -d '{"authUserId":1,"applicantType":"RESTAURANT_OWNER"}'
curl -X POST localhost:8088/verifications/1/documents -F documentType=PAN -F document=@pan.jpg
curl -X POST localhost:8088/verifications/1/documents -F documentType=GST -F document=@gst.jpg
curl -X POST localhost:8088/verifications/1/documents -F documentType=FSSAI -F document=@fssai.jpg
# submit: returns 202 immediately, verification runs in the background
curl -X POST localhost:8088/verifications/1/submit
# check the results after a few seconds
curl localhost:8088/verifications/1/documents
# if a document comes back REUPLOAD_REQUIRED / EXPIRED: re-upload the file, then submit again
curl -X PUT localhost:8088/verifications/documents/<documentId> -F document=@pan-clear.jpg
curl -X POST localhost:8088/verifications/1/submit
```

Other registries are seeded the same way: `/verifications/mock-registry/{gst|fssai|vehicle-rc|vehicle-insurance|driving-license}`. For example, a driving licence for a delivery partner:

```bash
curl -X POST localhost:8088/verifications/mock-registry/driving-license -H "Content-Type: application/json" \
  -d '{"dlNumber":"MH12 20110012345","name":"RAVI KUMAR","dateOfBirth":"1990-05-18","authorisationToDrive":"MCWG, LMV","validFrom":"2011-06-01","validTo":"2031-05-17"}'
```

> Live tracking: open `frontend/tracking-test.html` in a browser. It subscribes to `/topic/orders/2`, so change the order ID in the file if needed.

---

## 15. API Documentation & Dev Tools

| Tool | URL |
|---|---|
| Swagger UI | `http://localhost:<port>/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:<port>/v3/api-docs` |
| H2 console | `http://localhost:<port>/h2-console` (user `sa`, empty password, JDBC URL from the service's `application.yaml`) |
| Health | `http://localhost:<port>/actuator/health` (services with actuator) |
| OCR service docs | `http://localhost:8089/docs` (FastAPI) |
| Payment test page | `http://localhost:8083/payment.html` |
| KYC review console (demo) | `http://localhost:8088/review.html` |
| Tracking test page | `frontend/tracking-test.html` |
| WebSocket endpoint | `http://localhost:8085/tracking-websocket` (SockJS), topic `/topic/orders/{orderId}` |

---

## 16. Testing

```powershell
cd backend\<service-name>
.\mvnw.cmd test                       # run all tests of a service
.\mvnw.cmd test -Dtest=ClassNameTest  # run one test class
.\mvnw.cmd clean install              # full build
```

- **verification-service** has the broadest unit-test suite: PAN/GST decision rules, mock registries, application status calculation, verification engine, manual review, OCR response parsing, repository mapping, JSON serialisation.
- **user-profile-service** has tests for Geoapify location validation.
- The other services currently have Spring context-load tests. Business flows are verified end-to-end with Postman.

---

## 17. Troubleshooting

| Problem | Likely cause / fix |
|---|---|
| `Connection to node -1 could not be established` | Kafka is not running on `localhost:9092` |
| Events not consumed | Topic missing (see Step 3) or consumer service not started |
| Order placement fails with restaurant closed / not accepting | Call `PATCH /restaurants/open/{id}` first |
| Delivery stays `SEARCHING_FOR_PARTNER` then `DELIVERY_EXCEPTION` | No partner is active. Call `PUT /api/delivery-partners/activate/{id}` |
| Payment becomes `EXPIRED` quickly | `payment.expiry.expiry-minutes` is `1` for development |
| Webhook returns 401 | Webhook secret mismatch between Razorpay dashboard and config |
| Verification document goes to `MANUAL_REVIEW` | OCR service not running, image unclear, registry not seeded, or extracted details don't match the registry |
| Verification document goes to `REUPLOAD_REQUIRED` | The document number read by OCR has the wrong format (usually a blurry image) |
| PDF upload fails OCR | Only JPG/PNG are supported by OCR currently |
| Data disappeared | H2 is in-memory, so restarting a service clears its data |
| Port already in use | Another instance is running. Stop it or change `server.port` |

---

## 18. Current Limitations

This is a learning project under active development. Known gaps:

- No API gateway yet. Only Auth Service enforces JWT, and the other services are open for local testing. This includes the KYC review endpoints and review console, which should be limited to `ADMIN` users.
- In-memory H2 databases, so data is reset on restart.
- Service URLs are hard-coded to `localhost` (no service discovery or config server).
- Kafka consumers do not use dead-letter topics yet.
- PDF OCR is not supported yet (JPG/PNG only).
- Verification results are not yet linked to restaurant / delivery-partner activation.

---

## 19. Roadmap

- [ ] API Gateway with central JWT validation
- [ ] Notification service (email / SMS / push)
- [x] Driving Licence verification rules + registry
- [ ] PDF support in the OCR service
- [ ] Publish verification results as events (activate partners/restaurants automatically)
- [ ] MySQL / PostgreSQL with migrations
- [ ] Docker & Docker Compose for one-command startup
- [ ] Service discovery (Eureka) and Spring Cloud Config
- [ ] Dead Letter Queues and correlation IDs
- [ ] Redis caching
- [ ] Metrics, tracing and centralised logging
- [ ] CI/CD pipeline
- [ ] Frontend (React / Angular) and admin dashboard

---

## 20. Author

**Meghana K** - Full Stack Developer | Java | Spring Boot | Microservices | Kafka

If this project helped you understand microservices, consider giving it a star.
