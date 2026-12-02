# Booking Flow Design

**Status:** Proposed  
**Scope:** Player booking, venue approval, and direct-to-venue payment

This document describes how a booking request moves through GameOn. GameOn coordinates the booking and records payment evidence, but the player pays the venue directly. GameOn does not collect, hold, or transfer payment funds.

## At a glance

### Architecture image

![GameOn high-level booking architecture](assets/booking-architecture.png)

### Editable flow diagram

```mermaid
flowchart LR
    player[Player]
    app[GameOn app]
    server[Backend server]
    db[(Database)]
    wa[WhatsApp Cloud API]
    admin[Venue admin]
    qr[Venue QR or UPI]

    player -->|Search and request a slot| app
    app <-->|Request status and updates| server
    server <-->|Booking, slot hold, and evidence| db
    server <-->|Approval request and admin replies| wa
    wa <-->|WhatsApp messages| admin
    app -->|Show venue payment details| player
    player -.->|Pays directly; outside GameOn| qr
    qr -.->|Funds go to venue| admin
    app -->|Screenshot and UTR| server
    server -->|Payment confirmation request and evidence| wa

    classDef gameon fill:#eeedff,stroke:#6257d9,color:#29245f
    classDef external fill:#e2f5ef,stroke:#26806b,color:#124d40
    class app,server,db gameon
    class player,wa,admin,qr external
```

The dashed arrows represent payment outside GameOn. The app displays the venue's payment details; the player sends money to the venue, not to GameOn.

## Booking journey

```mermaid
sequenceDiagram
    actor Player
    participant App as GameOn app
    participant Server as Backend server
    participant DB as Database
    participant WA as WhatsApp Cloud API
    actor Admin as Venue admin
    participant Venue as Venue QR / UPI

    Player->>App: Search and request a slot
    App->>Server: Submit booking request
    Server->>DB: Save request and place short-lived slot hold
    Server->>WA: Ask venue admin to approve or decline
    WA->>Admin: Deliver booking request
    Admin->>WA: Reply Yes or No
    WA->>Server: Deliver admin reply
    Server->>DB: Record reply and update booking
    Server-->>App: Send booking status

    alt Admin approves
        App-->>Player: Show venue QR / UPI details
        Player->>Venue: Pay venue directly, outside GameOn
        Player->>App: Upload payment screenshot and enter UTR
        App->>Server: Submit screenshot and UTR
        Server->>DB: Store evidence with booking
        Server->>WA: Forward evidence and request payment confirmation
        WA->>Admin: Deliver evidence and confirmation request
        Admin->>WA: Confirm payment received or not received
        WA->>Server: Deliver admin confirmation
        Server->>DB: Record confirmation and update booking
        alt Payment received
            Server-->>App: Confirm booking
            Server-->>WA: Send confirmation to venue admin
        else Payment not received
            Server->>DB: Mark payment rejected and release slot
            Server-->>App: Ask player to retry or contact support
        end
    else Admin declines
        Server->>DB: Record decline and release slot
        Server-->>App: Tell player the request was declined
    end
```

## Requirements

### Slot request and venue decision

1. The player searches for a venue and requests an available slot in the app.
2. The backend validates availability, saves the request, and briefly holds the slot while awaiting the venue's response.
3. The backend sends the request to the venue admin through the WhatsApp Cloud API.
4. The admin replies **Yes** or **No** on WhatsApp. The Cloud API delivers the reply to the backend, which records it and updates the player's app.
5. On **No**, the backend records the decline, releases the slot, and notifies the player. On **Yes**, the app shows the venue's QR/UPI payment details.

### Direct payment and confirmation

1. The player pays the venue directly, outside GameOn, using the displayed QR/UPI details.
2. The player uploads a payment screenshot and enters the UTR number in the app.
3. The backend saves both items against the booking, then forwards them to the venue admin on WhatsApp and asks the admin to confirm whether payment was received.
4. The admin's confirmation is the signal that finalizes the booking. A screenshot or UTR by itself must not confirm a booking.
5. When the admin confirms receipt, the backend records the reply and confirms the booking to the player and venue.
6. If the admin says payment was not received, the backend records **Payment rejected**, releases the slot, and tells the player to retry or contact support.

### Payment boundary and evidence

- GameOn must not collect, hold, route, or disburse the player's payment. Funds go directly to the venue.
- GameOn cannot independently prove that a transfer occurred. Screenshots may be altered, and a UTR is a reference for investigation rather than proof of settlement.
- Keep the screenshot, UTR, and venue admin's payment confirmation with the booking record so support can investigate disputes.
- Restrict access to payment evidence to authorized roles and define retention and deletion rules before launch.
- Process WhatsApp callbacks as server input: validate that callbacks are authentic, associate replies with the correct booking, and handle duplicate delivery without duplicating state transitions.

## Booking states

| State | Meaning | Slot handling |
| --- | --- | --- |
| `REQUESTED` | Request saved and sent to the venue; awaiting a Yes/No response. | Held temporarily. |
| `PAYMENT_PENDING` | Venue approved; player can pay the venue and submit evidence. | Hold remains subject to its configured expiry. |
| `PAYMENT_SUBMITTED` | Screenshot and UTR were received; awaiting venue confirmation. | Not confirmed until the venue replies. |
| `CONFIRMED` | Venue admin confirmed payment received. | Booking is confirmed. |
| `VENUE_DECLINED` | Venue admin replied No. | Released. |
| `PAYMENT_REJECTED` | Venue admin said payment was not received. | Released; player is told to retry or contact support. |
| `EXPIRED` | The configured hold deadline passed before confirmation. | Released. |

Store payment evidence and booking status separately, with an auditable record of important transitions. The exact hold duration, expiry behavior after venue approval, and handling of a payment made after expiry still need to be agreed.

## Architecture responsibilities

| Component | Responsibility |
| --- | --- |
| Player app | Search and request slots, show booking status and venue payment details, collect screenshot and UTR. |
| Backend server | Enforce booking transitions and slot holds; communicate with WhatsApp; store evidence; confirm or reject bookings from the admin's reply. |
| Database | Store venues, bookings, hold state, payment evidence, admin replies, and transition history. |
| WhatsApp Cloud API | Carry booking requests and payment-confirmation messages between GameOn and venue admins. |
| Venue admin | Approve or decline requests and confirm whether a direct payment was received. |
| Venue QR / UPI | Receive payment directly from the player, outside GameOn. |

## Decisions still needed

- How long a slot is held while awaiting the venue's response and while awaiting payment confirmation.
- Whether venue approval extends the initial hold and what the app tells the player as expiry approaches.
- What happens when a player pays after a hold expires or submits incomplete evidence.
- Who handles cancellations, refunds, and payment disputes between the player and venue.
- How long screenshots, UTRs, and WhatsApp confirmation records are retained, and who can access them.
