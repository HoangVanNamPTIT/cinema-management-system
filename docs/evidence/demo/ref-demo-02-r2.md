# REF-DEMO-02-R2 breaker verification

Owner-authorized baseline bdcb2b0bcc8c87a3e865d567d868ce65bc248c50. See [handoff](../../execution/ACTIVE_HANDOFF.md) and [execution state](../../execution/EXECUTION_STATE.md) for SIC01?10. Result revision is the commit containing this record. Windows, Docker Desktop, existing cms-demo MySQL volume, Microsoft Edge, 2026-12-01 ICT.

Booking CB01/CB03/CB04 and Cinema CB02 each register the instance used for protected traffic in their existing service registry. Duplicate YAML instances were removed so the runtime policy and exception predicates have one definition per breaker. Count, slow/failure thresholds, waiting interval, half-open allowance, ignored classifications and independence follow AM-07A-10. Automatic OPEN ? HALF_OPEN follows the previously configured policy and is now effective on the actual instances.

| Criterion | Command or evidence | Expected and observed | Status |
| --- | --- | --- | --- |
| Runtime wiring and classifications | `mvnw.cmd -o -B -ntp -pl booking-service,cinema-service -Dtest=BookingInventoryBreakerTest,PaymentRemoteTest,BookingCreateRemoteTest test` from backend, after scoped package | Six tests passed, no skips, failures or errors. CB01/CB03 registry rejection counters, CB02/CB04 call counters, classification, isolation and recovery verified. Native Surefire reports. | PASS |
| Rebuild and exposure | `docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --build --wait booking-service cinema-service`; private Actuator tagged state gauges; public edge metric GET | Two services rebuilt. CB01?04 gauges emitted by their owning services, public edge request denied with 404. | PASS |
| Live CB01 transitions | Click Circuit Breaker at http://127.0.0.1:8099 in Edge | Baseline signed inventory 200 incremented the actual metric. After Cinema pause, gauges recorded CLOSED ? OPEN ? HALF_OPEN ? CLOSED. Three recovery inventory calls returned 200 with 40 seats. | PASS |
| Fail-fast | Same browser action, Actuator counter and HTTP evidence | Fail-fast 503 in 12 ms versus 1013?1020 ms for paused dependency requests. Rejected counter 1?2 and downstream failed counter 8?8. Existing problem code SYS_DEPENDENCY_UNAVAILABLE. | PASS |
| Restore | Runner finally path and Restore Compose services control in Edge | Cinema unpaused and all seven services healthy. Existing data volume retained. Detached watchdog available as fallback if the runner exits during the pause. Watchdog crash fallback was not separately induced. | PASS for normal restore and explicit recovery control |

First attempt exposed a transient Docker health status after unpause. The runner now waits for fresh health and settles a prior half-open breaker before starting a new measurement. Browser screenshots and response/metric observations are local in `.tmp/demo/ref3-center-*`. Automated targeted test run 39.123 s. Human effort and aggregate automated time Unknown. Owner acceptance pending. WBS stays paused at 37/45.
