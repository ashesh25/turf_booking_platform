# Turf Booking Platform Plan

Status: Draft  
Last updated: 2026-12-04

## 1. Product Goal

Build an Android app that helps players find and book available turf slots, while giving turf owners a way to manage venues, schedules, and bookings. Start with a small pilot and validate the booking experience before expanding the feature set.

### Working assumptions

- India is the launch country, with Kolkata as the initial launch city, INR currency, and English as the initial language.
- The platform is a marketplace for independent turf owners, with multiple turfs potentially listed.
- Android is the initial mobile platform; iOS is not currently planned.
- Figma is the source of truth for screen designs and reusable UI components.
- Players pay venues directly; GameOn does not collect or route funds. GameOn agents coordinate refunds and disputes, while the venue sends any refund.
- Initial scope focuses on booking individual turf slots, not tournaments or team management.

## 2. Users And MVP Scope

### Players

- Sign in and manage basic account information.
- Browse and search turfs by location and date; filter by relevant facilities or sport.
- View photos, location, facilities, price, opening hours, and cancellation policy.
- Select an available slot, review the total, and pay for a booking.
- View upcoming and past bookings, confirmation details, and cancellation status.
- Receive booking confirmations and relevant updates.

### Turf owners

- Create and update venue details, photos, pricing, and opening hours.
- Configure bookable slots and block unavailable times.
- View bookings and their payment or cancellation status.
- Manage venue availability through a responsive web dashboard.

### Platform administrators

- Review and approve venues and owner accounts.
- View bookings and help resolve payment, cancellation, and refund issues.
- Manage users and venues with role-based access.

### Later releases

Reviews, favorites, chat, loyalty programs, coupons, tournaments, team management, advanced recommendations, and multi-language support are outside the initial MVP unless research shows they are essential.

## 3. Proposed Tech Stack

| Area | Proposed choice | Purpose |
| --- | --- | --- |
| Android | Kotlin and Jetpack Compose | Native Android app and UI |
| App architecture | ViewModel, repositories, coroutines, and Flow | UI state, data access, and asynchronous work |
| Navigation | Navigation Compose | Screen navigation and deep links |
| Authentication | Firebase Authentication | Player and owner sign-in; sign-in methods to be decided |
| Database | Cloud Firestore | Venues, availability, bookings, and user records |
| Server logic | Cloud Functions for Firebase | Trusted booking, payment, and administrative operations |
| Images | Firebase Storage | Venue images with restricted upload access |
| Push notifications | Firebase Cloud Messaging | Confirmations and booking updates |
| Maps | Google Maps SDK and Places API | Location display and discovery; confirm API needs and costs |
| Payments | Venue payment link or direct GPay payment | Direct-to-venue payment; GPay screenshot cases are manually verified by GameOn agents; GameOn does not collect funds |
| Owner/admin dashboard | React with a responsive web UI | Venue and operational management |
| Monitoring | Firebase Crashlytics and Analytics | Crash reporting and product insights |
| Design | Figma | Prototypes, design components, and handoff |

The User App and Admin App/Portal communicate with the backend. The backend mediates application data access and performs database reads and writes; neither app connects directly to the database.

This is a starting recommendation, not an irreversible commitment. If iOS is needed soon, evaluate Flutter before mobile implementation begins. Confirm direct-payment policies, GameOn's revenue model, and legal requirements for the launch region before implementation.

## 4. Core Booking And Payment Rules

The intended booking and direct-payment flow is described in [Booking Flow Design](docs/booking-flow-design.md). GameOn does not collect, hold, or transfer player payments.

These are product rules for the proposed booking flow; implementation of this flow has not started.

1. A venue and each 30-minute timeslot have one unique slot key (`venueId + timeslot`). A booking attempt also receives its own identifier so a later attempt can be recorded separately.
2. Creating a booking holds the slot for 30 minutes. The payment link is available for those same 30 minutes. At expiry, the slot is released even if a GPay screenshot is awaiting manual verification.
3. Players pay the venue directly. GameOn does not collect, hold, or transfer payment funds.
4. For direct GPay payments, the player submits a screenshot in the app. A GameOn agent contacts the venue and manually verifies the case; a screenshot alone does not count as verification.
5. If payment is verified after the hold expires and the slot has been taken, the agent looks for an alternate slot. If none is available, the venue refunds the player. If the refund is not completed, the agent ensures the paid amount is credited against the player's next booking.
6. If an agent cannot reach the venue, the agent makes three attempts. After three unsuccessful attempts, the booking is marked not booked and the player is offered the option to try again later or choose another ground. Any reported payment remains part of the recorded case for follow-up.
7. GameOn coordinates refunds and records the outcome; the venue sends the refund.
8. Venue owners are contacted monthly about price changes. A changed price applies only to new bookings; the price is fixed and recorded when a booking is created.
9. If a player has not read or acknowledged a booking decision in the app within four hours, send an SMS.
10. Admin agents use the admin portal to add grounds and manage booking/payment disputes. Booking, payment evidence, agent contact attempts, decisions, refund/credit outcomes, and other case actions are recorded and accessible only to authorized agents.

Owner identity is associated with a client ID. The current process supports one mobile number per account. A future owner-submitted form will declare multiple numbers associated with an account; that flow is not yet defined.

### Invariants to design and test

- A venue's 30-minute timeslot can have at most one active booking/hold. Booking attempts have separate identifiers from the unique slot key.
- Hold expiry is measured from booking creation using trusted server time; cleanup delays must not make an expired slot appear permanently unavailable.
- Payment-link expiry and slot-hold expiry are both 30 minutes from booking creation. Payment evidence submitted before expiry does not extend the hold.
- Store venue time zone and use unambiguous timestamps; account for date boundaries and daylight-saving changes where applicable.
- GameOn agents record payment evidence and dispute actions with access restricted to authorized agents. The evidence retention period still needs to be set.
- Refunds are coordinated by GameOn but sent by the venue. If a verified payment cannot be refunded, credit the amount against the player's next booking.
- Owners must not be able to block a time that conflicts with an existing booking without an explicit resolution workflow.
- Payment status and booking status are separate; keep an auditable record of important transitions, including agent contact attempts and resolution.

Before implementation, validate that the chosen Firestore data model and transaction strategy enforce these invariants at the expected booking volume. Do not rely on a query followed by a separate write to prevent overlapping bookings.

## 5. Initial Data Model

Refine these entities during technical design; this is conceptual rather than a database schema.

- **User:** identity, client ID where applicable, contact details, role, and account status. Owner mobile-number declarations need a future onboarding form; currently one number is supported.
- **Venue:** owner, name, location and time zone, photos, facilities, sports, policies, and approval status.
- **Playing resource:** a bookable turf or court within a venue.
- **Availability:** operating hours, slot configuration, pricing, and blocked periods for a playing resource.
- **Slot:** unique venue and 30-minute timeslot key, with active hold/booking state.
- **Booking:** unique booking-attempt identifier, player, venue, timeslot, 30-minute expiry, price snapshot, and booking state.
- **Payment evidence:** screenshot and relevant payment details linked to the booking, plus manual verification outcome. Restrict access to authorized agents; retention duration remains to be decided.
- **Dispute/refund case:** payment amount, contact attempts, alternate-slot offer, refund or next-booking credit outcome, and case status.
- **Audit event:** actor, action, affected record, and timestamp for booking, payment, agent, and administrative actions.

## 6. Figma Design Plan

### Reference

- [Turf Booking App - Figma Community](https://www.figma.com/community/file/1708414038965177930/turf-booking-app?fuid=1708411892059699088) (the page is reachable; the design preview was not confirmed to load).

### Player screens

1. Sign-in and location selection.
2. Home, search, filters, and turf listing.
3. Turf details, photos, facilities, location, price, and policies.
4. Date and slot selection.
5. Booking request, venue decision, and direct-to-venue payment instructions.
6. Payment link and its 30-minute expiry, GPay screenshot submission, agent verification status, booking history, and booking details.
7. Cancellation and payment-dispute guidance.
8. Profile and account settings.

### Owner and admin screens

1. Owner sign-in and venue onboarding.
2. Venue details, photos, pricing, and operating hours.
3. Availability calendar and blocked times.
4. Bookings list and booking details.
5. Admin ground management, booking operations, agent verification, and dispute/refund coordination views.

### Design handoff checklist

- Define color, typography, spacing, and reusable components in Figma.
- Show loading, empty, error, offline, and permission-denied states where relevant.
- Design available, selected, unavailable, and temporarily held slot states.
- Include venue decline, payment not received, expired hold, cancellation, and payment-dispute states.
- Check readable contrast, touch targets, text scaling, and accessibility labels.
- Review layouts across representative Android screen sizes and dashboard viewport sizes.
- Link key screens into a prototype and test the booking journey with prospective players and owners.

## 7. Delivery Roadmap

### Phase 1: Product decisions and validation

- Confirm launch cities, revenue model, direct-payment terms, and remaining cancellation/refund policies.
- Interview prospective players and turf owners; validate their main needs.
- Identify pilot venues and define success measures.
- Prototype the booking journey in Figma and review it with users.

**Exit:** MVP scope, policies, and critical flows are agreed.

### Phase 2: Foundation

- Set up separate development and production Firebase environments and project access.
- Establish Android app structure, authentication, role checks, and basic monitoring.
- Define the venue and booking data model, security rules, and transaction strategy.
- Set up version control conventions and a basic build/test pipeline.

**Exit:** A signed-in test user can access the appropriate environment and role-protected functionality.

### Phase 3: Discovery and venue management

- Build venue onboarding and admin approval.
- Implement venue browsing, search, details, images, and location display.
- Add owner configuration for resources, schedules, pricing, and blocked times.

**Exit:** An approved pilot venue can publish accurate details and availability.

### Phase 4: Booking and payments

- Implement atomic unique 30-minute slot holds, booking state transitions, and expiry handling.
- Implement payment-link expiry, GPay screenshot submission, agent verification and contact-attempt tracking, and evidence access controls.
- Add admin ground management, dispute handling, venue-coordinated refunds/next-booking credits, booking history, and notifications including the four-hour SMS fallback.
- Test concurrent booking attempts, payment retries, and failure recovery.

**Exit:** A player can complete a test booking without double booking the same resource.

### Phase 5: Pilot and release

- Run end-to-end testing with pilot venues and resolve operational issues.
- Review accessibility, privacy, security rules, crash reporting, and production configuration.
- Prepare Google Play listing, privacy policy, account deletion flow, and release requirements.
- Roll out to a limited audience, monitor issues, and iterate based on feedback.

**Exit:** The pilot meets agreed reliability and user-feedback targets before wider rollout.

## 8. Testing And Operations

- Unit test pricing snapshots, unique 30-minute slot availability, booking transitions, and expiry rules.
- Integration test authentication, role-restricted agent access, transactions, payment evidence, SMS fallback, and admin actions.
- Run concurrent booking tests and cover expired holds, late GPay verification, three failed venue contact attempts, alternate slots, refunds/credits, disputes, and owner closures.
- Test Android UI flows on multiple screen sizes and network conditions, including accessibility checks.
- Keep payment credentials and privileged operations on the server; use least-privilege roles and protect personal data.
- Define backups, retention, incident response, and manual reconciliation procedures before launch.
- Monitor booking failures, payment mismatches, crashes, and support requests; avoid logging sensitive data.

## 9. Success Measures

Agree targets before the pilot. Useful measures include completed bookings, booking conversion, payment failure rate, double-booking incidents, cancellation/refund turnaround, owner activation, and crash-free sessions. Collect qualitative feedback from players and owners alongside these metrics.

## 10. Decisions To Confirm

| Decision | Confirmed decision / remaining question |
| --- | --- |
| Launch market | India; Kolkata; INR; English. |
| Business model | Marketplace for independent owners, with multiple turfs potentially listed. How is revenue earned? |
| Mobile platforms | Android initially; iOS is not currently planned. |
| Payments and payouts | Venue is paid directly; GameOn coordinates disputes/refunds and the venue sends refunds. Revenue model and cancellation policy remain open. |
| Booking rules | A venue-timeslot is unique in 30-minute increments; the slot and payment link expire 30 minutes after booking. Late verified payment: alternate slot, otherwise venue refund; if refund is not completed, credit the amount against the next booking. |
| Booking confirmation | How payment-link settlement is detected and whether venue approval is separately required remain open. Late payment after expiry when the slot is still available also needs a rule. |
| Pricing | Owners are contacted monthly about price changes; changes apply to new bookings only, with the booking-time price retained. |
| Agent operations | Agents make three attempts to reach a venue; if unsuccessful, mark not booked and offer retry later or another ground. Payment/dispute actions are recorded; timing between attempts remains to be set. |
| Owner identity | Owner access is associated with a client ID; currently one mobile number is supported. A future declaration form for multiple numbers is planned. |
| Notifications | Send SMS when a player has not read/acknowledged a booking decision in the app within four hours. |
| Evidence | Access limited to authorized agents; retention duration remains to be decided. |
| Cancellations | Who can cancel, when are refunds allowed, and who absorbs fees? |
| Sign-in | Which methods are required, and how will users delete their accounts? |
| Owner operations | Can owners onboard directly, and who approves venues or resolves conflicts? |
| Pilot | How many venues and users will participate, and what targets define success? |
| Budget and timeline | What team capacity, delivery date, and service budget are available? |

## 11. Immediate Next Steps

1. Select launch cities and confirm the revenue model and remaining direct-payment/cancellation policies.
2. Define evidence retention and the owner multiple-number declaration flow with prospective owners.
3. Design and prototype the player booking journey in Figma, including failure states.
4. Review the prototype with potential users and select pilot venues.
5. Turn the agreed MVP and booking invariants into implementation tasks and test cases.