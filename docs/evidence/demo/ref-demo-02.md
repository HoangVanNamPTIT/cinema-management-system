# REF-DEMO-02 implementation result

## Scope and authorization

REF-DEMO-02-R1 on source and worktree baseline `847ed3ea250c371601219b8c003bd9a39c573992`. [Handoff](../../execution/ACTIVE_HANDOFF.md) and [state](../../execution/EXECUTION_STATE.md) record SIC01–10. Result revision is the commit containing this report, on draft PR #2. WBS paused at 37/45. Approved API contracts, role checks, idempotency, host MySQL, persistent demo data and demo UPDATE restriction retained.

## Implementation

- Existing action controls use Ant Design Button, including form submissions, retries and destructive confirmations. CTA links use Ant Design anchor rendering and React Router navigation, preserving their href and in-memory sign-in across internal clicks. Semantic navigation and interactive seat cells retain their existing behavior.
- A standalone runner binds to 127.0.0.1:8099 with fixed scenario IDs, same-origin POST controls, no request payload, serialized execution and projected evidence. It uses the existing local setup and browser/API/MySQL probes. Restore starts the existing Compose images and waits for health.
- Launch instructions are in the [demo guide](../../DEMO_GUIDE.md) and presentation material is in the [Vietnamese guide](../../demo/trinh-bay-ky-thuat.md).

## Verification

Windows, pinned Node 26.13.1, local Edge, Docker Desktop and existing `cms-demo` MySQL volume, 2026-12-01 ICT around 00:04. Targeted browser artifacts and sanitized result data under `.tmp/demo/ref2-center-*`. Booking, ticket and Admin screenshots in `.tmp/demo/ref-browser/`. Actual human effort and aggregate automated time Unknown.

| Criterion | Method | Expected and actual | Result |
| --- | --- | --- | --- |
| Product delivery | `docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --build --wait frontend` | Pinned TypeScript/Vite build, new frontend healthy. All services stayed healthy after view and probe runs. | PASS |
| Accessible product actions | `deploy/check-demo-browser.ps1`, including its payment-recovery variant | Anchor CTAs navigate without losing the session. Seat selection, booking form, payment, valid ticket and Admin navigation/forms/records remain usable in Edge. Screenshot inspection included desktop showtime CTAs and mobile layout. | PASS |
| Gateway | Click API Gateway in Edge | 200 catalogue, 401 protected user route, 404 missing Cinema movie and 403 showtime UPDATE, with live correlation IDs. | PASS |
| Database isolation | Click Database isolation | Four owned reads allowed. Twelve foreign schema reads denied. | PASS |
| Concurrent booking | Click Concurrent booking | One 201; other request returned 409. Fresh attempt got BK_SEAT_UNAVAILABLE; cleanup cancelled the pending winner. | PASS |
| Idempotency | Click Idempotency | HTTP 201 and HTTP 200 returned the same order ID. Pending booking released. | PASS |
| Payment recovery | Click Payment recovery | Edge discarded an actual HTTP 200 payment response. Ticket rendered as valid. | PASS |
| Distributed cancellation | Click Distributed cancellation | Dedicated showtime cancelled; pending order became CANCELLED and public showtime disappeared. | PASS |
| Console controls and isolation | Click Refresh health and Restore Compose services; run browser at 1440 and 390 CSS pixels; send cross-origin and unknown-action POSTs | All seven services reported healthy, mobile view fit viewport, foreign origin rejected with 403, unknown action rejected with 404. | PASS |
| CB01 live state sequence | Read the private Actuator closed gauge and successful call counter before/after running the signed inventory probe, then repeat using Circuit Breaker control | Closed gauge was 1 and successful counter stayed 0→0 despite live Booking inventory HTTP 200 with 40 seats. Runtime `CinemaCircuit` constructs a private instance via `CircuitBreaker.of` outside the tagged Actuator registry. The requested runtime states and fail-fast metrics cannot be attributed to that endpoint. | BLOCKED |

## Residual condition

Live CLOSED → OPEN → HALF_OPEN → CLOSED demonstration, fail-fast measurement and post-fault restoration require authorized observability wiring for the actual backend breaker. Backend source sits outside REF-DEMO-02-R1's allowed files. No outage was induced. Existing loopback breaker evidence remains in [REF-DEMO-01](ref-demo-01.md). Demo Center reports the live preflight blocker and restoration control remains available. Owner acceptance pending.
