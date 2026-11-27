# CMS Testing, Integration & Deployment Planning v1.0

Approved 2026-11-27 — Planning Completed with Conditions. All ten checkpoints closed with conditions. TID-DEC01–96, TID-AC01–15 and corrections TID-F07–11 approved; TID-RC01–11 retained. This is a consolidated operational handoff, not a verbatim transcript. Detailed historical scenario/decision wording for checkpoints 7.5.5–7.5.8 is not fully available in the current context; recover targeted original wording where necessary, never infer a new normative contract. Existing approved design sources control. No runtime PASS, implementation authorization or release approval.

## 1. Foundation (7.5.1)
Sources: 00_project_status.md latest disposition; 01–06 design documents; 07_implementation_readiness.md, 07_technology_foundation.md, 07A_blocker_resolution.md, 07_implementation_planning.md, 07_wbs_scheduling.md and four service YAMLs. Preserve IP-DEC01–110, WBS-DEC01–110, FPR01–06 (06 partial), FRV-F01–05, IRA-DEP01–22, SIC01–10, MS01–08, EW01–08, INC01–07, PILOT-01. Full Approved Scope: 74 FR (60 Must/8 Should/6 Could); delivery classification 60 MVP/5 optional conditional/9 deferred. Four services/private databases, 16 tables, 36 canonical TX, 53 active APIs (39 external/14 internal), 3 deferred, 83 schemas, 4 CB and 4 workers. 45 packages, 133 tasks, 85 supporting units unchanged. MVP first; lean planning; Codex-assisted; deduplicate execution, not acceptance criteria. DBC before affected code, PPR before dependent package, VAC during/after authorized implementation. No new gates, tasks or effort.

Deliverables: D01 Master Testing Strategy prepared; D02 Verification Traceability Matrix partial group-level; D03 environment/data, D04 functional/contract, D05 integrity/recovery, D06 security/resilience, D07 integration, D08 deployment/demo prepared with conditions; D09 acceptance/release plan approved with conditions. All IDs prefixed TID-. Objectives OBJ01–06: coverage, strategy, incremental integration, deployment readiness, evidence, release readiness. R01–12: source authority, full scope, MVP first, reuse, deduplication, risk-based, real MySQL, incremental delivery, evidence, resources, replanning, authorization separation.

## 2. Strategy and traceability (7.5.2)
TL01 static, TL02 unit, TL03 integration, TL04 contract, TL05 E2E. Lowest sufficient level; real MySQL for constraints/locks/TX; WireMock for simulated dependency contracts, not proof of durable recovery. VD01 functional, 02 validation/boundary, 03 integrity, 04 TX/concurrency, 05 API compatibility, 06 coordination/recovery, 07 security/isolation, 08 resilience, 09 performance, 10 deployment/operability, 11 provenance. TS01 static, 02 fast local, 03 persistence, 04 service contract, 05 cross-service, 06 system acceptance. Automated regression where useful; manual semantic audit, usability and demo. No arbitrary coverage percentage gate.

Semantic chain FR→BR/INV→API/mechanism→canonical TX→criterion→scenario/WBS→evidence. Record criterion ID/source/version/source status, FR/rules/API/TX/ADR, DBC/PPR/VAC, scope, level/dimension, scenario/package/task, preconditions/restrictions, expected evidence, execution and acceptance status. Many-to-many links; reuse evidence only if preconditions, assertions, environment, versions and completeness match. Evidence record: ID, scenario, criteria, commit/contract, environment/data, command, expected/actual, location, result, findings/reviewer/disposition. Invalidate affected evidence on change. Source Verified/Partial/Missing; execution Not Executed/In Progress/PASS/FAIL/Blocked; acceptance Pending/Satisfied/Not Satisfied/Conditional/N/A (reason required). Report source recovery, traceability, planning, execution and acceptance separately. Individual coverage not determined.

| IRA-SV | Focus | Status | Owner |
|---|---|---|---|
|01|Artifact identity|Partial|VAL-R04|
|02|Historical provenance|Partial|VAL-R04|
|03|Full OAS|Not Executed|VAL-R01|
|04|Read-only reproducible validation|Pending|VAL-R01|
|05|DB/API compatibility|Partial|VAL-R03|
|06|Semantic RTM|Partial|VAL-R02|
|07|Canonical TX audit|Partial|VAL-R02|
|08|Coordination|Pending|CRB-R01–05|
|09|Payment|Pending|PWR-R01–03|
|10|Internal permission|Pending|GSR-R01|
|11|Gateway allowlist/precedence|Pending|GSR-R02|
|12|CB/budget|Pending|GSR-R03|
|13|Room amendment|Pending|CIN-IP03|
|14|Technology compatibility|Pending|XSP-IP01|

| IRA-RV | Focus | Checkpoint |
|---|---|---|
|01|Migration|7.5.5/9|
|02|Isolation|7.5.5/9|
|03|Atomicity|7.5.5|
|04|Booking concurrency|7.5.5|
|05|Room history|7.5.5|
|06|Scheduling concurrency|7.5.5|
|07|Deadline|7.5.5|
|08|Coordination|7.5.6|
|09|Payment idempotency|7.5.6|
|10|Reconciliation|7.5.6|
|11|Workers|7.5.6|
|12|Security|7.5.7|
|13|Gateway isolation|7.5.7|
|14|CB|7.5.7|
|15|Performance|7.5.10|
|16|MVP|7.5.4/10|

All RV Not Executed. Retain 107 inherited AC, TC-CO-V01–49, Room Amendment V01–32 and AC-MVP-01–23; individual traceability incomplete, no fabricated criteria. Recover only affected gaps before corresponding work. VAL-R04 provenance before affected baseline; VAL-R03→R01→R02; CRB-R01→R02→R03. Read-only OAS validation with fingerprints, no mutation.

## 3. Environment and data (7.5.3)
ENV01 targeted development; ENV02 isolated JUnit/Testcontainers/WireMock; ENV03 partial/full Compose integration/demo. Three logical environments, not three machines. Java 21/MySQL 8.4 and approved technology candidates in 07_technology_foundation.md; exact compatibility pending. ENV-V01–10: Java/Maven, Boot/Cloud, CPU/virtualization, Docker/Compose, MySQL, Testcontainers, Flyway, Node/npm, storage, RAM. No automatic version change. Host RAM16GB; C drive ~10GB free, other drive ~146GB reported, paths and measurements TBD. Sequential suites except intentional concurrent tests. Real MySQL InnoDB READ COMMITTED, Flyway, Hibernate validate; service-owned credentials and fixtures; no H2 as proof, no HTTP under lock. TD01 reference,02 functional,03 negative,04 concurrency/recovery,05 demo. API fixtures preferred; service-owned SQL only for valid special states. No production test migrations. Unit Java Clock only; DB relative time and authoritative DB decision time for integration. Initialize/migrate/seed/run/verify/cleanup; collect evidence before cleanup; do not assume rollback cleans concurrent/HTTP commits. Separate dev/test/demo credentials, actual signed JWT, no real PII or security bypass.

## 4. Functional, contract and E2E (7.5.4)
47 functional groups (not individual tests): FT-US01 registration,02 duplicate/invalid,03 login,04 wrong login,05 profile,06 admin users,07 customer denied admin,08 optional profile update. FT-CS01 add/update movie,02 duration DBD140,03 hide,04 list/detail,05 search/classification,06 genres/delete in use,07 room create seats,08 room view/update history,09 showtime create,10 overlap,11 update eligible,12 publish inventory,13 cancel order/ticket,14 search movie/date,15 optional genre filter,16 optional room filter. FT-BK01 seat status,02 1–6 seats,03 invalid/duplicate,04 ineligible showtime,05 all seats,06 authoritative total,07 unavailable no partial hold,08 cancel eligible,09 reject ineligible cancel,10 expiry,11 success confirmed booked,12 history/detail,13 one ticket,14 admin orders,15 confirmed orders external refund list,16 optional status filter. FT-PS01 success,02 failed,03 invalid,04 retry definite FAILED eligible,05 personal ownership,06 admin transactions,07 replay no duplicate. Optional FR-CS-29 calendar verification XSP10-T05 retained if implemented (F10); not counted in original 47.

API inventory external/internal: User 5/0, Cinema 21/3, Booking 10/9, Payment 3/2. Verify method/path/params/content type/schema/validation/ProblemDetail/authorization/ownership/idempotency. Producer actual endpoints, consumer WireMock, real cross-service integration. Exact status/error applicability from approved OAS/amendments, no invented mappings. P01 five aliases and 409 mapping require verification. Deferred routes denied.

E2E01 register/login/profile; 02 browse/search/showtime; 03 book/pay success; 04 failed retry; 05 cancel eligible; 06 expiry; 07 history/ticket/transaction; 08 admin genre/movie/room/seat; 09 create/publish; 10 update without order; 11 cancel confirmed order preserve history/invalid ticket/refund list; 12 admin users/orders/payments. E2E03 asserts CONFIRMED, BOOKED, SUCCESS, one ticket, amount, ownership and UI. Frontend component/integration/manual workflow, no mandatory new browser automation framework. P0 core, P1 remaining MVP, P2 optional, P3 supplementary; security/concurrency/recovery remain mandatory. Minimal case: ID/FR/API/preconditions/action/expected/evidence. FT-BK02 seven distinct seats rejected without order/hold. Reuse USR-IP06/CIN-IP09/BKG-IP12/PAY-IP06, XSP09/10/12, OAS/RTM/RV packages.

## 5. Database, TX and concurrency (7.5.5)
Operational verification summary, not reconstruction of unavailable individual scenario IDs. Apply 05_database_design.md and amendments in 06_api_design.md/07A. Verify clean migration, constraints, privileges, no cross-DB access/FK, rollback/atomicity, READ COMMITTED projections, canonical lock order, no network under locks. 50 simultaneous requests for one seat: no double booking; multi-seat all-or-nothing; concurrent pay/cancel/expire; verify committed state via service-owned assertions. Room history prevents prohibited structural changes; recover Room V01–32 before affected acceptance. Scheduling overlap and publish/mutation races; DBD140 movie lock prevents duration change with noncancelled unfinished showtime. BK02 DB UTC_TIMESTAMP(6) separate statement after locks/final checks, decision strictly before start−300s, equality rejects; expiry decision+300s, commit may follow deadline; durable admitted cutoff rejection, no hold/order, replay terminal before cutoff. RG02 cancellation block decision before start, no extension. Payment acceptance independent min(expiry,start), decision under lock. Test before/equal/after boundaries and lock-wait crossing, not mocked DB clock. Reuse RV01–07, CIN09/BKG12/XSP12 and RV-IP02/03. No runtime evidence.

## 6. Coordination, payment and workers (7.5.6)
Apply AM-07A01–07 and exact approved OAS; TC-CO-DEC20–24 pending, TC-CO-V01–49 individual recovery required. CREATE/UPDATE/CANCEL admission, immutable context, fencing, durable ledger/tombstone, late-command race, no-op, version/block/sync/completion, safe abort only where approved; cancellation forward-only after BK10. Test crash before/after commits, duplicate/reordered messages, unknown result and restart. No guessed absent-operation context or terminal fields. Durable business rejection distinct from HTTP protocol/technical failure; internal admitted terminal result HTTP200, protocol conflict409 not terminal; known pending202, unknown503 SYS_OPERATION_OUTCOME_UNKNOWN, unavailable without admission503 SYS_DEPENDENCY_UNAVAILABLE; exact allowlists from AM-07A05. No blanket rejection mapping.

Payment same key/context replay before eligibility, owner before replay even ADMIN; mismatch rejected, different key PROCESSING rejected; new attempt only definite FAILED or none and eligible. Authoritative amount, protected seats, no deadline reset. Unknown/NOT_FOUND/timeout not FAILED; no new attempt or release; query/replay same attempt only. No payment safe abort. Latest attempt reserved PROCESSING/SUCCESS else FAILED accepted_at DESC,id DESC; multiple reserved integrity failure. Lost-key frontend reads detail, monitors processing, explicit retry only if eligible; null/old FAILED not proof of absent in-flight request. SessionStorage scoped user/order, no JWT. Late SUCCESS confirms BOOKED and exactly one historical invalid ticket if cancelled; FAILED releases/cancels/expires or retains pending per contract. Refund outside system, no refund API.

WRK01–04 verify due ordering, bounded batches, duplicate/restart/terminal race, no forced FAILED by age/count. WRK02/04 fixed delay5s, backoff5/10/20/30s, batches10/20 respectively; exact observation enum AM-07A07. Query first max one GET CB04 and conditional POST CB03 per attempt/cycle; replay only authoritative NOT_FOUND with immutable protected PROCESSING, no known transaction ID/conflict, budget/CB permission; re-read state, no HTTP under lock. Known ID+NOT_FOUND mismatch. Initial BK05 may POST once. Terminal due NULL, unresolved due nonnull; counters and timestamps per BK14/PS03; terminal race no-op. Reuse RV08–11, CRB/PWR packages, CIN09/BKG12/PAY06/XSP08/12. No runtime evidence.

## 7. Security, Gateway and resilience (7.5.7)
39 external routes (5 public/10 personal/24 admin), 14 internal routes default deny at gateway, 3 deferred denied; confirmed-orders precedence; management/docs not exposed. JWT RS256 at gateway and services, ownership before replay even ADMIN, conceal via404, same-origin stateless CORS/CSRF, strip untrusted internal headers. Directional X-Service-Token independent 256-bit entropy env CMS_SVC_BOOKING_TO_CINEMA_TOKEN, CMS_SVC_CINEMA_TO_BOOKING_TOKEN, CMS_SVC_BOOKING_TO_PAYMENT_TOKEN; separate internal principal/filter chains, constant-time comparison, reject ambiguous headers, fail fast missing secret, no logs/Git/frontend, manual rotation. No User JWT forwarding or gateway internal credentials. Internal401 SYS_AUTHENTICATION_REQUIRED/403 SYS_ACCESS_DENIED. Verify exact caller permissions from AM-07A08.

CB01 Booking→Cinema, CB02 Cinema→Booking, CB03 execute payment, CB04 query. Count10/min5/failure50%/open10s/half-open3/slow rate100%; slow threshold800ms except CB03 1500ms; connect300ms total1s except CB03 2s; workflow4s/gateway5s/frontend8s. Canonical CBF01–19 in technology foundation: valid business outcomes not technical failures, transport/5xx/malformed technical, CBF16 valid internal auth failures IGNORED but fail closed; CBF17 no new call,18 no call,19 outside CB. Verify OPEN/HALF_OPEN/CLOSED, downstream counts, timing and recovery; no fake fallback/retry/bypass/forced FAILED. 07A-DD01 required X-Workflow-Budget-Ms integer1–4000, monotonic workflow deadline, independent worker budget, send floor(min(call cap,remaining−100ms)), no call if nonpositive; receiver local deadline from received budget, no reset, caller includes transit. Missing/invalid/duplicate400 SYS_INVALID_REQUEST no admission; strip external; not durable context; timeout not rollback. Reuse GSR01–03, XSP04/05/12, RV12–14.

## 8. Incremental integration (7.5.8)
Canonical WBS delivery views: INC01 foundation EW01–02; INC02 account/catalog EW02–03; INC03 showtime/booking EW04; INC04 payment/ticket EW05; INC05 coordination/recovery EW06; INC06 integrated MVP EW07; INC07 remaining/acceptance EW07–08. MS01 foundation,02 core service foundations,03 MVP local functions,04 core cross-service,05 gateway/security/resilience,06 MVP E2E,07 remaining scope,08 deployment/acceptance evidence. Not additional gates or executable calendar. Entry: relevant source/contract, DBC/PPR, dependencies, environment, scoped SIC and explicit authorization. Exit: applicable VAC, integration/regression evidence, defects and restrictions recorded; stop affected scope on unresolved correctness, preserve independent eligible work. No parallel human resources assumed. PILOT-01 account registration USR-IP02, prerequisites XSP-IP01/USR-IP01, FR-US-01/API-US-PUB-01/DB-TX-F-US01, USR-IP06 applicable verification; not authorized. Measure human effort/review/rework/environment/compliance, no extrapolation to distributed workflows without evidence. Replan from measured evidence, not analytical CPM.

## 9. Deployment, observability and demo (7.5.9)
Single host Compose: NGINX React SPA, Gateway, User/Cinema/Booking/Payment, MySQL with four private DBs. Edge frontend+gateway; app gateway+four services; DB four services+MySQL. Demo only loopback 8088→80, internal gateway8080/services8081–84/MySQL3306; dev Vite5173. Network segmentation not substitute for auth/privileges. Candidate compose.yaml/.env.example/deploy/nginx/deploy/mysql/Dockerfiles/docs; pin compatible images after verification. Preflight→build/provision→Flyway/Hibernate validate→startup→smoke→system verification. No global all-services-UP prerequisite. Separate DB accounts, no root runtime, persistent volume, explicit reset only; backup/restore simple candidate. External config, User private JWT key only, public verification keys, directional tokens, no secrets image/Git/frontend. Liveness distinct readiness/dependency health; downstream failure not cascading restart. unless-stopped candidate; unhealthy alone not restart; durable state survives restart; CB statistics may reset. Verify clean startup, DB unavailable/migration failure, dependency outage, each service restart, full restart and recovery. DPV01–10, LCV01–10, DV01–16 are planning groups, not new tasks.

Candidate memory MiB Gateway512/User512/Cinema768/Booking768/Payment512/MySQL1024/NGINX128; host reserve8GiB illustrative, not limits or benchmark. Measure CPU/RAM/disk/startup/OOM and Docker overhead before tuning. Actuator/Micrometer/Resilience4j events/SLF4J logs; correlation context, no secret/PII or high-cardinality ID metric tags. EVT01–14 and DEMO-RES01–08 from architecture. Candidate rotation10MiB×3×7=210MiB nominal. Verify builds/config/network/ports/provision/migrations/health/static hosting/proxy/secrets/persistence/recovery/metrics/resources/reproducible startup. XSP-IP11 7.5 PH unchanged, XSP12/VAL05 evidence.

Demo candidate 12min: architecture1, admin2, customer3, gateway/security1.5, CB3, results1.5. Dataset 1 admin/2 customers/3 genres/3 movies/2 rooms/24 seats each/4 future showtimes relative to demo. DEMO-RES01 routing,02 Cinema failure,03 fail fast,04 recovery,05 Payment failure,06 lost response,07 isolation,08 business classification. Capture actual CB transitions/counts/durations; unknown payment retains durable state, recovery same attempt, one ticket. Rehearse, preserve evidence, disclose limitations. No runtime demo executed.

## 10. Acceptance and release (7.5.10)
Planning acceptance distinct scoped eligibility, package verification, increment/system acceptance and Full Release Gate. AC-MVP01–23 retained, 0/23 verified; RV0/16. Mandatory scenarios include booking contention/all-or-nothing/expiry, payment success/failure/replay/unknown, showtime update/cancel, ownership, CB/recovery/restart and full deployment. Performance NFR through gateway ordinary P95≤1s, booking≤2s, payment≤3s, 20 VU technical errors<1%; PF01–08 ordinary/booking/payment/20VU/50-seat contention/workers/outage/full topology. Warm-up, workload mix/duration/hardware/dataset, classify legitimate business rejection separately, report actuals and evidence. k6 candidate only; architecture names JMeter, do not silently replace approved tool requirement. No measured results. Defect register minimal ID/package/severity/expected/actual/repro/evidence/contracts/resolution/reverification; Critical integrity/security stop affected scope, High MVP/recovery fix before acceptance, Medium impact disposition, Low minor; change control for contract deviations. No new formal gates.

SIC01–10: approved MVP scope, verified relevant sources, sufficient contracts, hard dependencies, applicable conditional dependencies, DB/API/TX consistency, security/resilience defined, acceptance/verification plan, restrictions in handoff, explicit authorization. 0/45 authorized. Planning approval does not satisfy all SIC. Full Release Gate Not Passed; G7-01 controlled planning only. 07.A Closed with Conditional Handoff. TC-CO-DEC20–24 Pending Approval.

## 11. Canonical blocker register
| Blocker | Status | Deliverable | Affected scope / acceptance and restriction |
|---|---|---|---|
| BLK-C01 | Blocked | CRB-R01/R02 | BK-INT-09/BK13/CS12/WRK03: exact absent-operation immutable context, tombstone, fence and late-command race; no guessed context |
| BLK-C02 | Conditional | CRB-R03 | D37 update no-op detection/admission/version/block/sync/completion; no invented result |
| BLK-C03 | Conditional | CRB-R04 | D38 BK02 lock/clock/deadline/durable rejection; no RG-02 extension |
| BLK-C04 | Open | CRB-R01 | Exact operation_context/terminal_result and durable abort intent; no invented fields/states |
| BLK-C05 | Partial | CRB-R05 | Exact Cinema–Booking business/technical translation; no blanket durable rejection |
| BLK-P01 | Design Resolved | PWR-R01 | Five approved aliases, verify 409 mapping |
| BLK-P02 | Conditional | PWR-R02 | WRK02/04 BK14 PS03 exact observation enum/batch/replay; no forced FAILED |
| BLK-P03 | Conditional | PWR-R03 | Local latest attempt selection/tie-break and frontend lost-key recovery; no guessed behavior |
| BLK-S01 | Open | GSR-R01 | 14 internal APIs caller identity/credentials/permissions; header alone insufficient |
| BLK-S02 | Conditional | GSR-R02 | 39 external APIs exact allowlist/precedence/RBAC/isolation; no wildcard exposure |
| BLK-S03 | Conditional | GSR-R03 | 4 CB timeout/budget/exception classification/observability; no bypass |
| BLK-V01 | Open | VAL-R01 | Full OAS validation and reproducible read-only script; no full PASS claim |
| BLK-V02 | Open | VAL-R02 | FR→Rule→API→TX→Test semantic RTM; inventory not implementation |
| BLK-V03 | Partial | VAL-R03 | DB/API type/range/length/nullability/format/collation matrix and boundaries; no silent changes |
| BLK-V04 | Partial | VAL-R04 | Approved versions/provenance/metadata/file identity; archive byte identity unverified |
| BLK-V05 | Not Executed | VAL-R05 | Migration/concurrency/fault/integration/performance evidence plan; no runtime claim |

Zero fully resolved. P01 design resolved only. C01/02/04/05 and P02/03 focus 7.5.6; C03/V03 7.5.5; P01 7.5.4; S01–03 7.5.7; V01/02/04 7.5.2; V05 7.5.10. Scoped resolution before affected implementation, not blanket waiver or requirement to resolve all before independent work.

## 12. Residual conditions and corrections
| TID-RC | Condition |
|---|---|
|01|107 individual AC incomplete; targeted recovery|
|02|TC-CO-V01–49 incomplete; recover before affected verification|
|03|Room V01–32 incomplete; recover before affected verification|
|04|Historical WBS task completion detail incomplete; recover as needed|
|05|Semantic RTM and DB/API compatibility partial|
|06|Runtime not executed|
|07|TC-CO-DEC20–24 pending approval|
|08|Gates and Critical Schedule Risk retained|
|09|Environment/technology compatibility unverified|
|10|RAM/storage/resource consumption unbenchmarked|
|11|Fixtures/config/demo not implemented|

TID-F01–06: missing individual107/TC49/Room32/task details, RTM/compatibility partial, archive missing. TID-F07 corrected C01 R01/R02, C02 R03, C03 R04, C04 R01; F08 CBF16 IGNORED; F09 DD01 exact budget; F10 optional calendar FR-CS-29/XSP10-T05; F11 individual traceability incomplete. Approved corrections supersede earlier planning errors, not technical contracts. Historical archive CMS_source_archive.zip unavailable. No invented evidence or IDs.

## 13. Approved decision register (condensed)
All ranges Approved. Individual titles below are condensed where available; ranges 49–80 preserve approval and checkpoint scope only, not invented individual wording.
- TID-DEC01–12: baseline, scope, objectives, principles, risk priority, reuse/dedup, deliverables, checkpoints, targeted recovery, WBS/effort reuse, gates/restrictions, controlled progression.
- 13–32 respectively: inventory, five levels, dimensions, lowest sufficient, automation/manual, suites, regression, SV mapping, RV mapping, blocker mapping (corrected), many-to-many, evidence reuse, RTM schema, evidence record, validity/invalidation, independent statuses, coverage, WBS/effort reuse, DBC/PPR/VAC, targeted recovery/conditional closure.
- 33–40: three environments, resource-aware targeted first, preflight, isolated MySQL/Testcontainers, reproducible data, controlled time, independent lifecycle, configuration/secrets.
- 41–48: functional strategy, active API contract, producer/consumer, E2E, lean frontend, priority, minimal case spec, WBS/effort reuse.
- 49–56: Database, Transaction & Concurrency Verification (7.5.5).
- 57–64: Coordination, Payment & Worker Verification (7.5.6).
- 65–72: Security, Gateway & Resilience Verification (7.5.7).
- 73–80: Incremental Integration Planning (7.5.8).
- 81–88: single-host Compose, environment/network/port isolation, DB provisioning/persistence, configuration/secrets, health/lifecycle/restart, evidence-based resources, lightweight observability/deployment verification, demo planning.
- 89–96: acceptance baselines, separate acceptance levels, performance/NFR, lean defects/reverification, blockers/residuals/scoped eligibility, release/authorization separation, consistency corrections/planning acceptance, conditional closure/handoff.

## 14. Planning acceptance register
| TID-AC | Criterion | Status |
|---|---|---|
|01|Scope preserved|Satisfied|
|02|Architecture/contracts preserved|Satisfied|
|03|Master strategy|Satisfied|
|04|Traceability|Conditional|
|05|Environment/data|Conditional|
|06|Functional/contract/E2E|Satisfied|
|07|DB/concurrency|Satisfied|
|08|Coordination/payment/workers|Satisfied|
|09|Security/Gateway/resilience|Satisfied|
|10|Incremental integration|Satisfied|
|11|Deployment/observability/demo|Satisfied|
|12|Acceptance/evidence|Satisfied|
|13|Blockers/dependencies/restrictions|Satisfied|
|14|WBS/effort/schedule|Satisfied|
|15|Final review/user approval|Satisfied|

13 satisfied, 2 conditional; planning only. Preserve 350.5 PH active/conditional,334.5 MVP,16 optional; reference capacity12 PH, reserve20%, deficit338.5 PH; CPM109.83 activity-hours/resource-levelled350.5 hours analytical only. One developer, deadline 2026-12-01 hour TBD, actual availability/productivity unverified. 14 risks (7 Critical/7 High), Critical Schedule Risk Active Unresolved. Preserve WDS-RC01–06, EEA-RC01–08, SCH-RC01–08, SCH-F02–06, SFR-RC01–08 and effort/scheduling/risk baselines v1.0. Controlled Incremental Delivery with Evidence-based Replanning. No new estimate or scope reduction.

## 15. Handoff restriction
7.6 Codex Implementation Handoff Not Started; phase 7 In Progress; phase 8 Not Started. Next only on explicit instruction. Prepare minimal scoped handoff: package ID/name, FR/rules/IRM, exact source versions/contracts, deliverables, DBC/PPR/dependencies, restrictions, VAC/evidence/completion, SIC assessment, authorization status. Prioritize environment preflight and PILOT-01 eligibility assessment, not execution. No code, migration, runtime test or Codex authorization by this document. Manual Project Sources addition/replacement required.
