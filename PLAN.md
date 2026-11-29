# Turf Booking Platform Plan

Status: Draft  
Last updated: 2026-11-28

## 1. Product Goal

Build an Android app that helps players find and book available turf slots, while giving turf owners a way to manage venues, schedules, and bookings. Start with a small pilot and validate the booking experience before expanding the feature set.

### Working assumptions

- India is the launch country, with Kolkata as the initial launch city, INR currency, and English as the initial language.
- The platform is a marketplace for independent turf owners, with multiple turfs potentially listed.
- Android is the initial mobile platform; iOS is not currently planned.
- Figma is the source of truth for screen designs and reusable UI components.
- Revenue model, payment provider, and owner payout flow are not yet confirmed.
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
| Payments | Region-appropriate provider; Razorpay for India or Stripe where supported | Payment collection and server-verified status |
| Owner/admin dashboard | React with a responsive web UI | Venue and operational management |
| Monitoring | Firebase Crashlytics and Analytics | Crash reporting and product insights |
| Design | Figma | Prototypes, design components, and handoff |

This is a starting recommendation, not an irreversible commitment. If iOS is needed soon, evaluate Flutter before mobile implementation begins. Confirm payment provider, marketplace payout support, pricing, and legal requirements for the launch region before integration.

## 4. Core Booking And Payment Rules

The server is responsible for availability and booking state. The app can show availability, but must not be trusted to enforce it.

1. A player selects a venue, date, and slot and sees the total and cancellation terms.
2. A trusted server operation atomically checks availability and creates a short-lived hold for the relevant resource and time. The hold has a server-defined expiry.
3. The player starts payment using a payment order created by the server.
4. The server verifies payment using the provider's trusted server-side mechanisms and confirms the booking only when the payment and hold are valid.
5. The app displays the confirmed booking, and the system sends a confirmation notification.
6. Failed, abandoned, or expired holds become available again. Late payments and payment/booking mismatches enter a reconciliation or refund process rather than silently confirming an invalid booking.

### Invariants to design and test

- Two confirmed bookings or active holds must never overlap for the same playing resource. Slot duration and granularity must be defined so the database transaction can enforce this even when requests arrive concurrently.
- Hold expiry and availability are determined using trusted server time; cleanup delays must not make an expired hold appear permanently unavailable.
- Payment callbacks, retries, and notification delivery must be idempotent. Verify callback signatures where the provider supports them.
- Store venue time zone and use unambiguous timestamps; account for date boundaries and daylight-saving changes where applicable.
- Cancellation, refund, and owner-initiated closure rules must be explicit, including who pays fees and how exceptions are handled.
- Owners must not be able to block a time that conflicts with an existing booking without an explicit resolution workflow.
- Payment status and booking status are separate; keep an auditable record of important transitions.

Before implementation, validate that the chosen Firestore data model and transaction strategy enforce these invariants at the expected booking volume. Do not rely on a query followed by a separate write to prevent overlapping bookings.

## 5. Initial Data Model

Refine these entities during technical design; this is conceptual rather than a database schema.

- **User:** identity, contact details, role, and account status.
- **Venue:** owner, name, location and time zone, photos, facilities, sports, policies, and approval status.
- **Playing resource:** a bookable turf or court within a venue.
- **Availability:** operating hours, slot configuration, pricing, and blocked periods for a playing resource.
- **Hold:** player, resource, time interval, expiry, and state.
- **Booking:** player, resource, time interval, price snapshot, policy snapshot, and booking state.
- **Payment:** provider reference, amount, currency, payment state, and refund records.
- **Audit event:** actor, action, affected record, and timestamp for important operations.

## 6. Figma Design Plan

### Reference

- [Turf Booking App - Figma Community](https://www.figma.com/community/file/1708414038965177930/turf-booking-app?fuid=1708411892059699088) (the page is reachable; the design preview was not confirmed to load).

### Player screens

1. Sign-in and location selection.
2. Home, search, filters, and turf listing.
3. Turf details, photos, facilities, location, price, and policies.
4. Date and slot selection.
5. Booking review and payment.
6. Booking confirmation, booking history, and booking details.
7. Cancellation and refund status.
8. Profile and account settings.

### Owner and admin screens

1. Owner sign-in and venue onboarding.
2. Venue details, photos, pricing, and operating hours.
3. Availability calendar and blocked times.
4. Bookings list and booking details.
5. Admin approval and issue-resolution views.

### Design handoff checklist

- Define color, typography, spacing, and reusable components in Figma.
- Show loading, empty, error, offline, and permission-denied states where relevant.
- Design available, selected, unavailable, and temporarily held slot states.
- Include payment failure, expired hold, cancellation, and refund states.
- Check readable contrast, touch targets, text scaling, and accessibility labels.
- Review layouts across representative Android screen sizes and dashboard viewport sizes.
- Link key screens into a prototype and test the booking journey with prospective players and owners.

## 7. Delivery Roadmap

### Phase 1: Product decisions and validation

- Confirm launch cities, revenue model, cancellation rules, and payment/payout flow.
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

- Implement atomic holds, booking state transitions, and expiry handling.
- Integrate payment creation, verification, callbacks, reconciliation, and refunds as required.
- Add booking confirmation, history, cancellation, and notifications.
- Test concurrent booking attempts, payment retries, and failure recovery.

**Exit:** A player can complete a test booking without double booking the same resource.

### Phase 5: Pilot and release

- Run end-to-end testing with pilot venues and resolve operational issues.
- Review accessibility, privacy, security rules, crash reporting, and production configuration.
- Prepare Google Play listing, privacy policy, account deletion flow, and release requirements.
- Roll out to a limited audience, monitor issues, and iterate based on feedback.

**Exit:** The pilot meets agreed reliability and user-feedback targets before wider rollout.

## 8. Testing And Operations

- Unit test pricing, availability, booking transitions, and cancellation rules.
- Integration test authentication, Firestore security rules, transactions, payment verification, and callbacks.
- Run concurrent booking tests and cover expired holds, late payments, duplicate callbacks, refunds, and owner closures.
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
| Payments and payouts | Which provider, payment methods, commissions, and owner payout flow will be used in India? |
| Booking rules | What are the slot durations, hold duration, booking window, and pricing rules? |
| Cancellations | Who can cancel, when are refunds allowed, and who absorbs fees? |
| Sign-in | Which methods are required, and how will users delete their accounts? |
| Owner operations | Can owners onboard directly, and who approves venues or resolves conflicts? |
| Pilot | How many venues and users will participate, and what targets define success? |
| Budget and timeline | What team capacity, delivery date, and service budget are available? |

## 11. Immediate Next Steps

1. Select launch cities and confirm the revenue model, payment provider, and owner payout flow.
2. Define booking, payment, payout, and cancellation policies with prospective owners.
3. Design and prototype the player booking journey in Figma, including failure states.
4. Review the prototype with potential users and select pilot venues.
5. Turn the agreed MVP and booking invariants into implementation tasks and test cases.