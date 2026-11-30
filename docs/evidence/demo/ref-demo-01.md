# REF-DEMO-01 implementation result

## Identity and scope

REF-DEMO-01-R1, owner authorization and SIC01–10 recorded in [active handoff](../../execution/ACTIVE_HANDOFF.md) and [execution state](../../execution/EXECUTION_STATE.md). Source/worktree base 962f99b72ed8f3ed9d7d8f1767d2404f59c1842a. Result revision is the Git commit containing this record. Execution on Windows, Docker Desktop, MySQL 8.4.13, Node 26.13.1 and Microsoft Edge, 2026-11-30 Vietnam time. PR #2 draft. WBS paused at 37/45.

## Findings and implementation

- REF-01. Before the change, Gateway returned HTTP 200 empty arrays for all three seeded movies on the storefront's default Vietnam business date. Published screenings were visible only on December 1 and 2. Cinema's API-CS-PUB-03 query correctly filters by movie, visibility, publication, future start time and Vietnam business date. The seed scheduled only four screenings. Movie details now check today's availability and the next six dates when there is no explicit date, select the first date containing a server-eligible showtime, and retain explicit date selection and the existing error path.
- REF-01. A separate early-start connection refusal and an intermittent Reactor Netty premature close were observed in Gateway logs. The first cleared after Cinema readiness. For the second, the Gateway profile now evicts idle upstream connections. The existing connect and response budgets and all route matching remain intact. Compose startup instructions use its health wait.
- REF-02. Ten fictional movies, original local illustrations, ten genre records and two 5×8 demo rooms. Rolling schedule uses explicit +07:00 instants, approved publication, distinct room/time slots and VND prices. The seed retains older demo rooms, records and custom media, avoids overlapping active schedules and preserves cancellations.
- REF-03/04. Frame Cinema catalogue and movie detail, date tabs, selection legend and screen orientation, ticket treatment, admin dashboard, status badges and monitoring tables. Demo hides the showtime Edit control and the Gateway still denies its write. Auth, booking and payment recovery logic use their existing contracts.
- REF-05/06. Reusable browser, API and database scripts plus [demo guide](../../DEMO_GUIDE.md). Full pinned Compose build, persistent project and deployed checks. Applied migrations and owned schemas preserved.

## Verification and evidence

| Criterion | Command or artifact | Expected and actual | Status |
| --- | --- | --- | --- |
| Production build and frontend regression | `npm run build`, `npm test`, `docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --build --wait` | Frontend build succeeds, seven unit tests pass, rebuilt Compose services report healthy. Vite reports its bundle-size advisory. | PASS |
| Backend package | `mvnw.cmd -o -B -ntp '-Dmaven.test.skip=true' package` from backend | All five Java applications package from pinned cached dependencies. | PASS |
| DB isolation | `cmd /c "docker compose --env-file .tmp/demo/demo.env -p cms-demo exec -T mysql bash < deploy\check-demo-isolation.sh"` | Four owned reads succeed and twelve foreign reads are denied. | PASS |
| Inventory route | `node deploy/check-demo-scenarios.mjs inventory` | Signed Booking layout through Gateway has 40 seats with booking eligibility. | PASS |
| Concurrent create and idempotency | `node deploy/check-demo-scenarios.mjs concurrency` | One order admitted; simultaneous loser rejected with coordination guard busy; fresh follow-up received seat unavailable; original winner key returned the same order; pending winner released. | PASS |
| Distributed cancellation | `node deploy/check-demo-scenarios.mjs cancellation` | Dedicated showtime and pending order both cancelled and showtime disappeared from public API. | PASS |
| CB01 technical failure and recovery | `mvnw.cmd -o -B -ntp -pl booking-service -Dtest=BookingInventoryBreakerTest test` from backend | One existing loopback HTTP test passed, no failures/errors/skips. Native Surefire report. | PASS |
| CB01 live Compose lifecycle | Existing loopback test and prior controlled C01 probe cover breaker transition logic. | Live Compose state transitions not exercised. | Not Executed |
| Gateway after idle | Public catalogue request, 35 seconds idle, repeat at 23:25:57 ICT | Both requests returned HTTP 200. Single local idle interval. | PASS |
| Seed replay and public coverage | `deploy/seed-demo.ps1` twice, then public catalogue and per-movie showtime reads over seven Vietnam dates | Both seeds reported 10 movies, 2 demo rooms and 60 upcoming published screenings. Public API returned 64 distinct bookable screenings including four earlier fixtures, with at least one for each of the 10 movies. | PASS |
| Customer booking and Admin portal | `deploy/check-demo-browser.ps1`, desktop 1440×1000 and catalogue 390×844 | Movie through valid ticket and confirmed order, Admin seven sections, prefilled movie form, add-showtime form, signed monitoring tables and demo UPDATE denial. | PASS |
| Payment response recovery | `deploy/check-demo-browser.ps1 -RecoverPayment` | Edge CDP discarded the successful payment response. Browser reached a valid ticket using existing recovery behavior. | PASS |

Post-build runtime checks were run around 23:22–23:25 ICT. Screenshots reviewed from `.tmp/demo/ref-browser/` and the `recovery/` subdirectory. Native browser output is in each run's `results.txt`. Commit contains test procedures and this sanitized report. Demo fixture identifiers from the final API cancellation run were screening 67 and pending order 12. Earlier verification attempts exposed probe defects involving seat click polling, case-sensitive payment status checks and simultaneous coordination rejection. These were corrected and rerun against the deployed revision.

## Residual conditions and handoff

Payment is the approved simulation. Production payment providers and new business operations are outside the approved contracts. Admin browser verification covers navigation, records and form usability. The cancellation write was run through the signed API, and full Admin mutation regression was outside the targeted verification. Circuit Breaker transition evidence is loopback; the live Compose lifecycle remains unverified. Scope stops at REF-06 with 37/45 WBS packages. Owner review and acceptance pending. Human effort Unknown. Aggregate automated elapsed time Unknown; the targeted Maven breaker run reported 33.810 seconds.
