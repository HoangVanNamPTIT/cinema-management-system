# Cinema demo guide

Run from the repository root with Docker Desktop, repository-pinned Java and Node, and Microsoft Edge installed. Use the persistent local Compose project and its private environment file. First-time setup and packaging commands are in [Local Compose demo](../deploy/README.md).

```powershell
. F:/cms-dev/cms-shell.ps1
docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --wait
powershell -NoProfile -ExecutionPolicy Bypass -File deploy/seed-demo.ps1
```

Open [Frame Cinema](http://127.0.0.1:8088) after Compose reports healthy. The seed runs through the Gateway, adds a rolling seven-date Vietnam schedule and retains existing records and cancellations. The two seeded rooms have 40 seats each. The fictional catalogue uses original, locally bundled illustrations. Use only the demo identities and passwords from the private environment file. Keep the file, screenshots containing private information, and browser profiles local.

| Scenario | Run and observe | Cleanup or recovery |
| --- | --- | --- |
| Booking and payment | Run `powershell -NoProfile -ExecutionPolicy Bypass -File deploy/check-demo-browser.ps1`, or open Movies → Find showtimes → Choose seats. Sign in as Demo Customer One, select an available seat, book, and use the successful payment simulation. Expect a valid ticket and confirmed order. The script also signs in as Admin and checks the seven sections and payment records. Screenshots and results go to `.tmp/demo/ref-browser/`. | Sign out. Confirmed demo orders remain as records. For repeated runs choose another available seat. |
| Gateway routing | Run the browser script above, or run `curl.exe -i http://127.0.0.1:8088/api/v1/movies` and `curl.exe -i http://127.0.0.1:8088/api/v1/users/me`. Expect a Cinema catalogue and an authentication-required response. The script checks status, ProblemDetail/correlation headers, static deep links, protected routes, and disabled showtime UPDATE. | Read-only checks. |
| Database per Service | Run `cmd /c "docker compose --env-file .tmp/demo/demo.env -p cms-demo exec -T mysql bash < deploy\check-demo-isolation.sh"`. Expect four PASS lines. Each application account reads its own schema and receives permission errors for the other three. | Read-only checks against container MySQL. |
| Concurrent booking | Run `node deploy/check-demo-scenarios.mjs concurrency` after seeding. Two customer accounts race for the same free seat with separate keys. Expect one order, one conflict, and a seat-unavailable response on a follow-up with a fresh key. The probe prints correlation IDs. | The probe cancels the winning pending order to release the seat. If interrupted, use My Orders to cancel the pending order or let it expire. |
| Idempotency | The same concurrency command replays the winner's original payload and key before cleanup. Expect the same order ID on replay. | Same pending-order cleanup. |
| Circuit Breaker | With all seven services healthy and the seed current, click **Circuit Breaker** in the local center. It pauses only the demo Cinema container. Inspect private CB01 state gauges, dependency responses, rejected-call counter and healthy recovery probes. Expect CLOSED ? OPEN ? HALF_OPEN ? CLOSED. The existing BookingInventoryBreakerTest covers the same policy at loopback. | The runner unpauses Cinema in a finally block and waits for health. A detached 30-second watchdog backs up the unpause. Use **Restore Compose services** if needed. |
| Payment recovery | Run `powershell -NoProfile -ExecutionPolicy Bypass -File deploy/check-demo-browser.ps1 -RecoverPayment`. It drops one successful payment response at the browser boundary, then follows reconciliation or replays the same request if the UI offers it. Expect a valid ticket. | Browser interception ends with the run. If interrupted after submission, sign in on the same tab and check the existing order before retrying. |
| Distributed showtime cancellation | Run `node deploy/check-demo-scenarios.mjs cancellation`. The probe creates tomorrow's 06:00 fixture in Demo Aurora, publishes it, places a pending order, cancels through the Admin API and checks that the public showtime disappears and the order becomes cancelled. | The cancelled fixture stays in history. If interrupted, find the 06:00 screening in Admin Showtimes, cancel it and refresh until coordination settles. Keep this fixture slot free before retrying. |

To check the fixture and Gateway-to-Booking inventory route without placing an order, run `node deploy/check-demo-scenarios.mjs inventory`. Management health is private. For instance, run `docker compose --env-file .tmp/demo/demo.env -p cms-demo exec -T booking-service bash /app/java-health.sh /actuator/health/liveness`. Current execution evidence is in the [refinement result](evidence/demo/ref-demo-01.md).

## Technical Demo Center

With the healthy seeded demo running, launch the separate local runner from the repository root:

```powershell
. F:/cms-dev/cms-shell.ps1
node deploy/demo-center.mjs
```

Open [Technical Demo Center](http://127.0.0.1:8099). Run one scenario at a time and inspect its expected result, observed result and projected request/response evidence. The center uses the same persistent `cms-demo` project and existing probes. Payment creates a confirmed demo order, while pending orders from the concurrency and idempotency probes are released. **Restore Compose services** starts existing services and waits for health using the same volume.

Use **Circuit Breaker** during a dedicated demo window. Cinema is briefly unavailable while paused. The center verifies that the actual Booking CB01 counter observes a protected call before pausing, then measures OPEN and fail-fast, resumes Cinema, and checks HALF_OPEN and CLOSED after successful probes. The Docker project and its data stay in place. Stop the runner with Ctrl+C to leave Compose running. See the [Vietnamese presentation guide](demo/trinh-bay-ky-thuat.md).
