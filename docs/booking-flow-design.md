# Booking Flow Design

**Status:** Product logic draft; implementation of this flow has not started

**Scope:** Player booking, direct-to-venue payment, manual GPay verification, and agent-managed disputes

This document records the currently agreed product logic. GameOn coordinates booking support and records payment evidence, but the player pays the venue directly. GameOn does not collect, hold, or transfer payment funds.

## At a glance

```mermaid
flowchart LR
    player[Player]
    app[User App]
    server[Backend server]
    db[(Database)]
    agent[GameOn agent]
    portal[Admin App / Portal]
    venue[Venue owner]
    pay[Venue payment link or GPay]

    player -->|Search and request 30-minute slot| app
    app <-->|Booking requests, evidence, and decisions| server
    server <-->|Unique venue-timeslot lock; 30-minute expiry| db
    server -->|Payment link active for 30 minutes| app
    player -->|Pays venue directly| pay
    player -->|GPay screenshot| app
    server <-->|Case queue, verification, and admin actions| portal
    agent -->|Manual verification call, up to 3 attempts| venue
    agent -->|Works through| portal
    server -->|Booking decision| app
    app -->|Displays booking decision| player
    server -->|SMS if decision unread after 4 hours| player

    classDef gameon fill:#eeedff,stroke:#6257d9,color:#29245f
    classDef external fill:#e2f5ef,stroke:#26806b,color:#124d40
    class app,server,db,agent,portal gameon
    class player,venue,pay external
```

Payment goes directly to the venue, not to GameOn. The diagram shows the agreed GPay/manual-agent path; the exact payment-link settlement integration is still to be specified.

The User App and Admin App/Portal communicate with the backend. The backend is the intermediary for application data and is responsible for database reads and writes; neither app connects directly to the database.

## Booking journey

```mermaid
sequenceDiagram
    actor Player
    participant App as User App
    participant Server as Backend server
    participant DB as Database
    participant Admin as Admin App/Portal
    participant Agent as GameOn agent
    actor Venue as Venue owner

    Player->>App: Select venue and 30-minute timeslot
    App->>Server: Create booking attempt
    Server->>DB: Reserve unique venue-timeslot for 30 minutes
    Server-->>App: Payment link and expiry time
    Player->>Venue: Pay venue directly (link or GPay)
    opt Player pays via GPay
        Player->>App: Submit payment screenshot
        App->>Server: Save evidence with booking
        Server-->>Admin: Add case to authorized-agent queue
        Admin-->>Server: Request case details
        Server-->>Admin: Return authorized case details
        Agent->>Venue: Call to verify payment (up to 3 attempts)
        Venue-->>Agent: Confirm or deny payment
        Agent->>Admin: Submit verification and case outcome
        Admin->>Server: Submit authorized case update
        Server->>DB: Save verification and case outcome
    end
    Note over Server,DB: Hold and payment link expire 30 minutes after booking; screenshot submission does not extend the hold.
    alt Payment verified while slot remains held
        Server->>DB: Record booking/payment decision
        Server-->>App: Notify player of decision
    else Payment verified after expiry and slot is taken
        Agent->>Venue: Arrange an alternate slot or refund
        opt Refund is not completed
            Agent->>Admin: Record credit for the next booking
            Admin->>Server: Submit credit record
            Server->>DB: Save credit record
        end
    else Venue cannot be reached after 3 attempts
        Agent->>Admin: Mark booking not booked and record attempts
        Admin->>Server: Submit not-booked outcome
        Server->>DB: Save outcome and contact attempts
        Server-->>App: Offer retry later or another ground
    end
```

## Requirements

### Slot and payment window

1. A venue and each 30-minute timeslot have a unique slot key (`venueId + timeslot`). A booking attempt has its own identifier so a later attempt can be distinguished from an earlier one.
2. When a booking is created, the slot is held for 30 minutes and its payment link is available for 30 minutes. Both expire 30 minutes after booking creation.
3. Expiry releases the slot even if the player submitted a GPay screenshot before the deadline and an agent has not yet verified it.
4. Slot availability is determined by the unique venue-timeslot key, not by a client-side availability check alone.

### Direct payment and manual verification

1. Players pay the venue directly. GameOn never collects or transfers the funds.
2. For a direct GPay payment, the player submits a screenshot in the app. A GameOn agent calls the venue to verify the payment; the screenshot alone is not proof of receipt.
3. The agent records the evidence, verification result, and contact attempts. The agent makes up to three attempts to reach the venue.
4. If the venue cannot be reached after three attempts, mark the booking **Not booked** and tell the player they can try again later or choose another ground.
5. If payment is verified after the original hold expires and another player has taken the slot, the agent looks for an alternate slot. If none is available, the venue refunds the player.
6. GameOn coordinates and records a refund; the venue sends the money. If the refund is not completed, the agent ensures the paid amount is credited against the player's next booking.
7. An unread/unacknowledged booking decision in the app triggers an SMS after four hours.

### Price, owner identity, and admin operations

- GameOn contacts venue owners monthly to check for price changes. New prices apply to new bookings only; the price is fixed at booking creation.
- Owner authentication is associated with a client ID. The current process supports one mobile number per account. A future form will let an owner declare multiple associated numbers; that flow is not yet defined.
- Authorized GameOn agents use the admin portal to add grounds and handle booking, payment, and dispute cases.

### Payment boundary and evidence

- GameOn must not collect, hold, route, or disburse the player's payment. Funds go directly to the venue.
- Record booking/payment evidence, agent contact attempts, decisions, disputes, and refund or next-booking credit outcomes.
- Restrict access to payment screenshots and dispute records to authorized GameOn agents.
- The evidence retention duration still needs to be defined.

## Booking states

| State | Meaning | Slot handling |
| --- | --- | --- |
| `PAYMENT_PENDING` | Booking created; payment link is active and the player may pay the venue. | Held for 30 minutes from booking creation. |
| `PAYMENT_EVIDENCE_SUBMITTED` | Player uploaded a GPay screenshot; agent verification is pending. | Hold is not extended; it expires at the original 30-minute deadline. |
| `CONFIRMED` | Payment/booking decision is confirmed while the slot is still held. | Booked. |
| `NOT_BOOKED` | Venue could not be reached after three attempts. | Released; player may retry later or choose another ground. |
| `EXPIRED` | The 30-minute payment/hold deadline passed. | Released, even if evidence is awaiting review. |
| `ALTERNATE_SLOT_PENDING` | Payment was verified after expiry and the original slot was taken. | Original slot remains released; agent looks for an alternate. |
| `REFUND_PENDING` | No alternate is available and the venue needs to refund the player. | Original slot remains released. |
| `NEXT_BOOKING_CREDIT` | Refund was not completed; agent arranged credit for the paid amount against the next booking. | Original slot remains released. |

Keep booking status and payment/dispute status distinct, with an auditable record of important transitions. The exact relationship between payment-link settlement and booking confirmation is still to be specified.

## Architecture responsibilities

| Component | Responsibility |
| --- | --- |
| User App | Search and request slots, show payment-link expiry, collect GPay screenshot, and show booking decisions; communicates with the backend, not the database. |
| Backend server | Serve both apps; enforce unique slot holds and expiry; perform database reads/writes; store booking/payment state; send the four-hour SMS fallback. |
| Admin App/Portal | Communicates with the backend to let authorized agents add grounds, review evidence, record contact attempts, resolve disputes, and track refund/credit outcomes; does not connect directly to the database. |
| GameOn agent | Manually call the venue for GPay verification, up to three attempts; coordinate alternate slots/refunds and record the result. |
| Database | Store venues, unique slot keys, booking attempts, price snapshots, evidence, cases, and audit history. |
| Venue owner | Receive payment directly and verify receipt when contacted by an agent. |
| Venue payment link / GPay | Send payment directly to the venue, outside GameOn. |

## Decisions still needed

- How payment-link settlement is detected and how it finalizes a booking.
- Whether a venue must approve a booking separately from confirming a direct GPay payment.
- What happens if late payment is verified after expiry but the original timeslot is still available.
- How long screenshots and dispute records are retained (access is limited to authorized GameOn agents).
- The exact process and verification requirements for owners declaring multiple mobile numbers.
- The cadence/timing of the three venue contact attempts.
- Cancellation policy and other cases not covered by the late-payment/refund rules.
