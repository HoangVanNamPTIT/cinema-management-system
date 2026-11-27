# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 07_technology_project_foundation.md (nguồn gốc)

# CMS-TPF-001 — Technology & Project Foundation v1.0

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

**Approved with Conditions — 2026-11-27.** 7.2.1–7.2.10 Completed with Conditions; user approved TPF-DEC-01–272. Full Approved Scope, MVP First, Codex-assisted Implementation. G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. 7.3 Not Started.

## 1. Authority and source limitations
Read with 00–06, four approved YAML, inventory, RTM, DB-AM-ROOM-01, CMS-SR-001, CMS-IRA-001 and CMS-IRM-001. Approved amendments supersede only affected content. This is a consolidated handoff, not a verbatim archive of all 272 decisions. Exact individual wording for 7.2.7–8 and portions of earlier compatibility/verification registers was not recoverable in the current context; retrieve original approval records before relying on missing details. No invented individual ID mappings. Earlier reported official web evidence is not independently revalidated; exact releases remain approved candidates. TPF-SRC namespace was reused for source conditions and references; preserve original labels with context, do not silently renumber. VAL-R04 remains partial. No source identity or semantic audit claimed.

## 2. Scope and principles (TPF-DEC-01–10)
4 business services, 1 gateway, 1 SPA, 1 MySQL server, 4 private databases, 16 business tables, 14 local FK, 36 canonical TX (includes deferred), 4 CB, 4 workers, 56 API inventory entries (39 external +14 internal active, 3 deferred), 83 schemas, 74 FR (60 Must,8 Should,6 Could). Seven deployment units, three logical networks. No scope reduction or expansion. No refund service/API, new table/state/worker. Compatibility first; stable GA/LTS; managed dependencies; reproducible wrapper/lockfile/images; minimal complexity; security/integrity; testability; evidence-based verification; controlled technology changes. No Kafka/Redis/Eureka/Kubernetes/XA/CQRS/BFF/Redux/Next.js or additional infrastructure by default. Mandatory selection criteria: architecture, compatibility, stability, functional support, security, testability, licensing. Comparative weights if needed: simplicity30%, maintainability25%, docs20%, resources15%, familiarity10%.

## 3. Backend foundation (TPF-DEC-11–24)
| Component | Approved candidate / policy |
|---|---|
| Java | 21 LTS, Eclipse Temurin 21.0.13+9 |
| Spring Boot | 4.1.3 |
| Spring Cloud | 2025.1.5 (Oakwood) |
| Maven / Wrapper | 3.9.16 / 3.3.4 |
| API documentation | OpenAPI 3.1, Springdoc 3.2.1 |
| Testing | JUnit 6 (DEC-20 approved amendment to JUnit5), Mockito, Spring Boot Test, Testcontainers, WireMock |
| JSON | Jackson 3 candidate, managed by Boot |

Exact versions above are not independently verified in this export. Boot Parent + Cloud BOM; no arbitrary overrides, snapshots, dynamic ranges or disabling compatibility checks. Java release21, UTF8, standard JVM executable JAR, constructor injection, explicit DTO mapping. Gateway reactive only, no MVC/JPA/Flyway/MySQL; four business apps MVC/servlet. Parent manages versions, not blanket inherited runtime dependencies. Standard Maven lifecycle; integration tests configured explicitly. Springdoc generated output must match approved YAML; not a replacement for contracts. JUnit6.0.3 and Mockito5.23.0 previously reported candidates; exact effective BOM pending. WireMock exact TBD. No Lombok/MapStruct by default.

## 4. Gateway, HTTP and resilience (TPF-DEC-25–43)
Gateway Server WebFlux/Reactor Netty, exact method/path allowlist 39 external operations, confirmed-orders precedence, default deny, internal14/deferred3/management not public. Internal direct REST/JSON via configured service URLs, no discovery service. RestClient + HttpClient5 candidate; pooling, disable automatic retry/redirect. Separate logical clients; CBFactory wraps remote call/response validation, not local TX. Four CB: CB01 Booking→Cinema, CB02 Cinema→Booking, CB03 Booking→Payment execute/replay, CB04 query; independent CB03/04. Preserve COUNT_BASED10, min5, failure50%, OPEN10s, HALF_OPEN3, auto transition, slow rate100%, slow thresholds800ms CB01/02/04 and1500ms CB03. Frontend8s, gateway5s response/500ms connect, workflow4s, internal connect300ms, total1s CB01/02/04 and2s CB03; remaining budget caps calls, include pool/DNS/response, verify exact enforcement. TimeLimiter/Bulkhead behavior conditional, cancellation not rollback. Technical failures (transport/5xx/malformed contract) vs valid business rejection distinct; internal401/403 classification TBD. No fake success/failure, no UNKNOWN→FAILED, no implicit retries. WRK01 expiry, WRK02 Booking reconciliation, WRK03 Cinema coordination, WRK04 Payment recovery: single instance, fixed delay5s, backoff5–30s, durable metadata; batch/observation conditional. Scheduler capacity candidate User0/Cinema1/Booking2/Payment1; no replacement for locks. Correlation context reactive/MDC; Actuator/Micrometer, CB metrics, no high-cardinality ID tags/secrets. GSR-R02/R03 retained.

## 5. Persistence (TPF-DEC-44–69)
MySQL8.4 LTS InnoDB; 8.4.13.1 candidate, exact Community/image availability pending; 8.4.13 fallback only after evaluation. Boot-managed Connector/J, JPA/Hibernate, HikariCP, Flyway core/MySQL module. Previously reported candidates Connector/J26.10.0, Hibernate7.4.15.Final, JPA3.2, Data JPA4.1.3, Flyway12.4.0; exact BOM pending. Four private DB/accounts, least privilege, no cross DB joins/FK/access. Account naming cms_* vs cms_*_app and separate migration accounts conditional; settle before provisioning. Pool max5/10/10/5, min idle1/2/2/1 candidate; connection/SQL/lock timeouts distinct TBD. OSIV false, Hibernate validate only, Flyway service-owned migrations in src/main/resources/db/migration, no automatic repair/baseline/clean or edit applied migrations. Explicit mappings, local relationships only, no blanket cascade remove/orphan removal/@Version; local ACID READ COMMITTED, pessimistic locks, canonical TX, no HTTP under lock, full rollback on failed transaction, no automatic TX retry. Long/BIGINT signed, UUID CHAR36, Instant UTC DATETIME6, integer VND, enum String, explicit JSON; exact collation/limits VAL-R03/5.9 conditional. DB decision time after locks/final checks, strict deadline, commit required, late commit allowed, unknown same ID. DB-AM-ROOM-01 monotonic history flag, fresh vs legacy migration distinct; unknown legacy history blocks migration, no guessed backfill, stop writers/backup/verify, no stale reset. Testcontainers real MySQL, not H2 substitute. See 05 and amendment for normative schema/TX.

## 6. Security (TPF-DEC-70–100)
Boot-managed Spring Security (7.1.3 candidate), Resource Server/JOSE, Nimbus encoder/decoder, servlet vs reactive chains. User Service signs RS256 RSA≥2048; private PKCS8 only User, public SPKI PEM read-only for verification; no automatic rotation/JWKS infrastructure. TTL30min, skew30s, sub/role/jti/iat and exp; issuer cms-user-service and audience cms-api approved proposals, verify exact validators. BCrypt10 benchmark, min8 max72 UTF8 bytes, no trim/truncate; Unicode counting TBD. CUSTOMER/ADMIN, guest anonymous, backend registration CUSTOMER, owner even ADMIN personal routes. Stateless bearer, no refresh/session/auth cookie; memory-only JWT, reload login, logout does not alter booking. Internal X-Service-Token pairwise credentials, separate service principal and operation permission checks; BK→CS, CS→BK, BK→PS provisional relationships; exact D26/GSR-R01 unresolved, no worker user JWT. Strip untrusted internal headers, exact CORS allowlist, no credentials, scoped CSRF disable only stateless header endpoints. RFC9457 handlers per contract; no invented error codes. External secrets, isolated dev/test/demo keys, no VITE secrets/logging. Real signed JWT tests and mock contexts; no security closure.

## 7. Frontend (TPF-DEC-101–138)
Node26.13.1 LTS candidate, npm, React/DOM19.x, TS strict, Vite React plugin, Ant Design6.x, React Router7.x declarative, Axios1.x, Hooks/Context; exact packages/engines/peer deps TBD. npm ci and committed lockfile, no force/legacy-peer-deps. One SPA customer/admin, feature modules FM01–15 retained, dashboard Could. Page→hook→adapter→Axios→Gateway, typed DTOs, backend authoritative. JWT memory only, CMS destination only, route guards UX not authorization, no blind mutation retry. Lossless JSON raw integer decoding before Number, internal ID strings candidate, outbound numeric JSON exact; no API type change. Java Long max 9223372036854775807 vs JS safe 9007199254740991; verify round-trip. Seat selection local, 1–6, polling10s no overlap, conflict refresh, no optimistic hold. Idempotency key/context preserved on unknown, no new key blindly; sessionStorage only nonsecret key if appropriate; lost-key PWR-R03 retained. Backend deadline countdown, payment polling5s max30s batch, UNKNOWN not FAILED, no ticket solely from payment success. UTC display Asia/Ho_Chi_Minh, exact VND. AntD + CSS Modules/native CSS, responsive/accessibility. Vite proxy dev, NGINX static SPA and same-origin API demo; no API fallback to index.html. Public config only. Vitest/RTL/jsdom/ESLint candidates; browser integration required.

## 8. Repository (TPF-DEC-139–182; consolidated, exact individual register unavailable)
Monorepo, five independently deployable Java apps, no shared business module or cross-service imports; feature-oriented packages, service-owned DTOs/migrations/tests. GitHub Flow, small branches/commits, AGENTS.md for Codex instructions. Central docs/contracts/deployment; approved YAML not overwritten by generated docs. Root layout as final review:

```text
cinema-management-system/
  backend/ (pom.xml, mvnw, mvnw.cmd, .mvn/)
    api-gateway/
    user-service/
    cinema-service/
    booking-service/
    payment-service/
  frontend/
  docs/
  deploy/nginx/
  deploy/mysql/
  scripts/
  compose.yaml
  .env.example
  .gitignore
  README.md
```
No actual repository created. Exact package names, detailed tree and individual decision wording require original 7.2.7 record if needed.

## 9. Environment & deployment (TPF-DEC-183–234; consolidated, exact individual register unavailable)
Hybrid dev (local backend/frontend, MySQL Docker preferred), isolated test, full Compose demo. Ports dev 5173 frontend,8080 gateway,8081 User,8082 Cinema,8083 Booking,8084 Payment,3306 MySQL; demo frontend loopback 127.0.0.1:8088→80, other ports internal. Docker DNS hostnames api-gateway/user-service/cinema-service/booking-service/payment-service/mysql/frontend. Edge: frontend+gateway; Application: gateway+four services; Database: four services+MySQL. Network not auth. NGINX same-origin proxy; named DB volume; external config/profiles/secrets, no hardcoded IP or credentials. Verify explicit CMS_* property binding. Health/readiness, restart/recovery, structured logs/correlation, no secrets. Exact images, budgets, operational settings candidate. Docker Compose v2, Temurin21/Node LTS/NGINX stable/MySQL8.4 candidates. No environment provisioned.

## 10. Feasibility (TPF-DEC-235–266)
Four evidence levels: L1 documentation, L2 dependency resolution, L3 build/startup, L4 integration/runtime. Exact releases and official evidence audit pending; no L2–4 executed. Keep candidate stack; no unnecessary upgrade. Flyway/MySQL, frontend peer deps, lossless int64, image selection, testing, vulnerabilities/licenses conditional. GAP-06 partially resolved: 1 developer, instructor approved four services, deadline 2026-12-01 (hour TBD), RAM16GB, C free10GB, other drives total146GB, CPU/virtualization TBD, Docker/MySQL not set up, Spring Boot intermediate self-reported. User proposed max10h/day, not guaranteed capacity or schedule requirement; preserve rest and contingency. Prefer data drive, 70GB illustrative budget not benchmark. Hybrid development, small Codex batches, incremental verification. Critical schedule risk; full scope target retained, no guarantee of completion. No deadline-based waiver. Scope reduction requires separate approval. See compatibility matrix for risks and verification.

## 11. Final decisions (TPF-DEC-267–272)
267 AI-assisted Full Scope Implementation; 268 Consolidated Technology Baseline; 269 Conditional Compatibility Acceptance; 270 Preserve Implementation Restrictions; 271 Lean Implementation Planning; 272 Technology Foundation Conditional Closure. All approved with conditions. No additional decision IDs.

## 12. Gates and handoff
All 16 blockers and 16 resolution deliverables retained (0 fully resolved,1 design resolved,15 other unresolved). CRB-R01–05, PWR-R01–03, GSR-R01–03, VAL-R01–05; see CMS-IRA/IRM for exact acceptance, IRA-DEP01–22, SV01–14/RV01–16, SIC01–10 and CMS-SR restrictions. Integrated CREATE/UPDATE/CANCEL and internal auth/affected recovery blocked. Independent local planning retains readiness. IRA-DEP18/SV14/TD04 compatibility pending; GAP06 partial. D26/D37/D38, DBH01–16, TD01–04, GAP01–06, DB-AM-ROOM-01 and all original issue families retained. No implementation/migration/runtime authorized. TPF-AC01 design aligned;02 conditional;03 partial;04 approved;05–07 approved with conditions;08–10 satisfied at planning level;11 partial;12 user approved. 7.2 closed at conditional planning level, not full verification. Next 7.3 Service & Cross-service Implementation Planning only on explicit request; then 7.4 WBS/schedule,7.5 testing/integration/deployment planning,7.6 Codex handoff. No Project Sources mutation by export.


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.

### AM-07A-06
PAY-DEC01–08: LatestPaymentAttempt selects unique PROCESSING/SUCCESS reserved attempt else FAILED ordered accepted_at DESC,id DESC else null. Multiple reserved integrity failure. Single-statement local projection for order/items/attempt, order/ticket/control and control/seats; READ COMMITTED unchanged. Owner check before replay even ADMIN personal. PROCESSING resolvedAt null, terminal transaction ID/resolvedAt required. Lost key: read detail, monitor PROCESSING, SUCCESS show order/ticket, FAILED explicit retry only eligible; null/old FAILED not proof prior in-flight request absent. SessionStorage per user/order key/context/uncertainty, no JWT; no automatic new key on uncertainty. BK05 new attempt only definite FAILED or none, owner, pending order, no reserved, decision before min(expiry,start), eligible control and own HELD seats, authoritative amount. Same key/context replay before eligibility; mismatch BK_PAYMENT_CONTEXT_MISMATCH; different key PROCESSING BK_PAYMENT_IN_PROGRESS; SUCCESS BK_ORDER_INVALID_STATE. No hold reset. Five SRC-PW-DEC03 aliases retained. Ticket invalid when cancellation blocked/cancelled, fail closed if unverifiable; no new validity column.

### AM-07A-07
REC-DEC01–08, CMP05: Observation enum PENDING,SUCCESS,FAILED,NOT_FOUND,TIMEOUT,CONNECTION_ERROR,CIRCUIT_OPEN,REMOTE_ERROR,AUTH_ERROR,CONTEXT_MISMATCH,RESERVED_CONFLICT,INVALID_RESPONSE,BUDGET_EXHAUSTED. Not payment status. Query first max one GET CB04 and one conditional POST CB03 per attempt/cycle. Only authoritative PS_TRANSACTION_NOT_FOUND permits replay with durable PROCESSING, protected seats/order, immutable context, no known transaction ID/conflict, budget and CB permission; re-read local state, no HTTP under lock. Known ID+NOT_FOUND context mismatch, no replay. Initial BK05 may POST once. Postadmission independent of expiry/start/cancel; no new attempt. Valid terminal result BK06/07 atomic, late success historical confirmed BOOKED invalid ticket; failure cancel/expire/release or pending retain. BK05/PS01 due=accepted+5s, count0, last NULL; unresolved due nonnull, terminal due NULL. BK14 records final observation, DB last_checked_at, count+1, next due backoff; PS03 analogous last_processing_at/count; terminal race no-op. Fixed delay5s, backoff5/10/20/30s, batches10 WRK02/20 WRK04 sequential, due order due,id; benchmark before claims. No forced FAILED/release by age/count; metadata edge cases remain restricted.

### AM-07A-08
SEC-DEC01–08: SVC-C01 Booking→Cinema 3, C02 Cinema→Booking 9, C03 Booking→Payment 2 exact method/path. Independent static directional credentials X-Service-Token, 256-bit entropy, external config CMS_SVC_BOOKING_TO_CINEMA_TOKEN/CMS_SVC_CINEMA_TO_BOOKING_TOKEN/CMS_SVC_BOOKING_TO_PAYMENT_TOKEN, no defaults/log/Git/frontend, fail fast, manual maintenance rotation. Separate internal Service Principal and external RS256 User Principal filter chains; default deny, constant-time comparison, reject ambiguous headers. Internal 401 SYS_AUTHENTICATION_REQUIRED, 403 SYS_ACCESS_DENIED. No User JWT forwarding, no Gateway internal credentials; trusted sender durable admission and receiver local checks. WRK02 C03, WRK03 C02, WRK01/04 local. Local isolated HTTP only; secure channel untrusted network.

### AM-07A-09
GW-DEC01–08: Exact inventory allowlist 39 external, 5 public/10 authenticated personal/24 admin. Confirmed-orders Booking route before Cinema admin showtimes. Gateway and service JWT validation; personal ownership even ADMIN before idempotency replay; conceal ownership via 404. Default deny internal/deferred/management/docs; strip untrusted internal headers. Stateless same-origin deployment, scoped CORS/CSRF. Generic unknown route 404 code TBD; no invented code.

### AM-07A-10
CB-DEC01–08: CB01 Booking→Cinema, CB02 Cinema→Booking, CB03 Payment execute, CB04 query cover 14 internal operations. Keep baseline count10/min5/failure50/open10s/half-open3/slow rate100%, thresholds800ms except CB03 1500ms. Internal connect300ms, total1s except CB03 2s; workflow4s, Gateway5s, frontend8s. Remaining budget caps remote calls; exact enforcement pending. Remote call and validation only, no local TX or double decoration. Internal auth/authorization IGNORED in statistics, fail closed and separate security error. Valid business outcomes not technical failures; transport/5xx/malformed response technical failure; no fake result/retry/bypass/forced FAILED. Independent state and liveness; exact CBF01–19 is recorded in the approved AM-07A-10 matrix in 07A_blocker_resolution.md (phần 3); historical provenance remains separate.

### AM-07A-11
CMP-DEC01–08: UTC Instant/DATETIME(6), RFC3339 Z max six fractional digits for durable context; reject excess precision, canonical lowercase UUID, checked signed int64 VND arithmetic, lossless frontend integers. Align Booking seat row/column max int32, seatCode max20 pattern ^[A-Z]+[1-9][0-9]*$, movieTitle255 roomName100; ProblemDetail status400–599. Payment terminal status equals simulationOutcome. Historical 5.9 limits, exact collation, archive identity, DBH/APID missing originals remain restrictions. Targeted supersession not historical recovery.

### AM-07A-12
BR-DEC01–08, VER-DEC01–06: retain 16 blockers, 74 FR (60/8/6), 4 services/DB,16 tables,36 TX,53 active API (39/14),3 deferred,4 CB/worker. Reuse 107 acceptance criteria, IRA-SV01–14/RV01–16, TC-CO-V01–49 and room V01–32. Read-only OAS validator separate from historical review.py; fingerprint input/output, no mutation. Semantic RTM FR→rule→API/mechanism→TX→criterion→evidence; missing links explicit, no invented historical IDs. Deduplicate execution not criteria. SIC01–10/IRA-DEP01–22 scoped prerequisites; runtime after authorized implementation. Evidence version/environment/expected/actual/status; no inherited automatic PASS. G7-01 controlled planning only; full gate not passed; Codex not granted.


## AM-07A-10 — approved exact CBF matrix

Supersedes the earlier CBF reconstruction restriction: recovered from the explicit 07.A.4.3 approval in this conversation, not historical archive.

| ID | Observation | Classification |
|---|---|---|
| CBF-01 | Connection refused | FAILURE |
| CBF-02 | DNS/network failure | FAILURE |
| CBF-03 | Connect timeout | FAILURE |
| CBF-04 | Read/response timeout | FAILURE |
| CBF-05 | Total deadline exceeded after call starts | FAILURE |
| CBF-06 | HTTP 500/502/503/504 technical failure | FAILURE |
| CBF-07 | Malformed response/JSON decoding failure | FAILURE |
| CBF-08 | Response identity/context mismatch | FAILURE |
| CBF-09 | Valid COMPLETED/SUCCESS | SUCCESS |
| CBF-10 | Valid durable REJECTED/ABORTED | SUCCESS |
| CBF-11 | Valid payment FAILED | SUCCESS |
| CBF-12 | Valid PENDING/IN_PROGRESS | SUCCESS |
| CBF-13 | Valid business NOT_FOUND | SUCCESS |
| CBF-14 | Valid business validation/conflict | SUCCESS |
| CBF-15 | Valid protocol conflict/stale fence/ownership conflict | SUCCESS |
| CBF-16 | Valid internal authentication/authorization failure | IGNORED |
| CBF-17 | CB call not permitted | NO NEW CALL |
| CBF-18 | Budget exhausted before call | NO CALL |
| CBF-19 | Local validation/database failure outside remote call | OUTSIDE CB |

SUCCESS means contract-valid response, not business success. IGNORED excludes the sample from the sliding window; unexpected HTTP responses are contract failures. Automatic transition enabled; no synthetic probes. Effective call budget = min(call cap, remaining workflow budget minus local reserve); reserve and transport enforcement remain conditional. Nested Booking→Cinema→Booking deadline propagation is not specified; do not claim end-to-end enforcement. Gateway connect 500ms. No automatic retry or redirect.



## Delegated transport contract — supersedes earlier budget TBD
07A-DD01 — Internal HTTP header X-Workflow-Budget-Ms (required, integer 1–4000). At workflow entry establish a 4000ms monotonic deadline; each independent worker cycle starts its own budget. Before each call send floor(min(call cap, remaining minus 100ms)); do not call if nonpositive. Receiver starts a local deadline from received budget, never resets to 4000ms; caller enforces its own total deadline including transit. This is a relative budget, not a synchronized global deadline; network transit may outlive caller timeout. Missing/invalid/duplicate header: 400 SYS_INVALID_REQUEST; no admission. Gateway strips external copies. Header is transport metadata, never durable context or idempotency identity. No retry, timeout is not rollback; recovery uses existing durable operation. Runtime enforcement pending.


## Recovery metadata clarification
07A-DD02: BK14/PS03 only update unresolved rows under local lock; count saturates at 2147483647, next due from DB clock using 5/10/20/30s backoff (count after increment: 1→5, 2→10, 3→20, >=4→30). Terminal race no-op; PS03 has no observation column. No new columns.


---

# Phần 2 — 07_technology_compatibility_matrix.md (nguồn gốc)

# CMS — Technology Compatibility & Verification Register v1.0

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

Approved with Conditions — 2026-11-27. Companion to CMS-TPF-001. This is a consolidated evidence register, not a verbatim reproduction of all TPF-CMP-01–128 or TPF-V-01–321. All original IDs and approvals retained; missing exact rows require original conversation retrieval. No new IDs assigned. No L2 dependency resolution, L3 build/startup or L4 runtime execution. Prior reported L1 PASS is historical reported evidence, not independently verified here; exact releases remain candidates. Do not infer compatibility failure solely from missing evidence.

## 1. Register coverage
| Step | Decisions | Compatibility IDs | Verification IDs |
|---|---|---|---|
|7.2.1–2|01–24|01–13|01–12|
|7.2.3|25–43|14–23|13–36|
|7.2.4|44–69|24–39|37–73|
|7.2.5|70–100|40–55|74–120|
|7.2.6|101–138|56–78|121–177|
|7.2.7–8|139–234|79–114|178–294|
|7.2.9|235–266|115–128|295–321|
|7.2.10|267–272|No new|No new|

Exact split and individual wording for 7.2.7–8 unavailable; do not reconstruct. Counts are identifier ranges, not verified independent tests.

## 2. Consolidated compatibility
| Area | Candidate / condition | Evidence status |
|---|---|---|
|Java/Boot/Cloud|21 /4.1.3 /2025.1.5|Reported L1; exact release audit pending|
|JDK/Maven/Wrapper|Temurin21.0.13+9 /3.9.16 /3.3.4|Exact metadata pending|
|Springdoc/Jackson|3.2.1 /Jackson3|Reported L1; generated OAS pending|
|Managed dependencies|Boot Parent + Cloud BOM|Exact effective POM/tree pending|
|Gateway|WebFlux/Netty, no servlet/persistence|Design aligned; graph/routes pending|
|HTTP/CB|RestClient/HttpClient5/Resilience4j|Conditional; deadline, TimeLimiter/Bulkhead, classification|
|Persistence|MySQL8.4/ConnectorJ26.10 candidate|Reported L1; exact BOM/image pending|
|JPA/Hibernate/Hikari|Boot managed|Mapping, locks, pool pending|
|Flyway|Core + MySQL module|Conditional MySQL8.4 smoke test|
|Security|Spring Security/JWT RS256/BCrypt|Conditional; GSR-R01 blocked scope|
|Frontend|Node LTS/React/TS/Vite/AntD/Router/Axios|Exact engines/peers pending|
|int64|Lossless JSON|Known Number precision mismatch; candidate solution pending|
|Testing|JUnit6/Mockito/Testcontainers/WireMock/Vitest|Exact versions pending|
|Deployment|Docker Compose/NGINX/Temurin/MySQL|Host/images/runtime pending|
|Observability|Actuator/Micrometer/MDC|Context/metrics pending|

## 3. Verification groups (original ranges retained)
- V01–12: JDK, wrapper, compiler, Boot/Cloud, effective POM/tree, Gateway isolation, testing baseline, build, vulnerabilities, serialization.
- V13–36: reactive gateway, 39 external/14 internal/3 deferred, precedence/default deny, four CB and independent execution/query, state transitions, business/technical classification, UNKNOWN, deadline, no retries/HTTP under lock, worker recovery, correlation/metrics/secrets, TimeLimiter/Bulkhead.
- V37–73: MySQL/InnoDB/driver/JPA/Flyway/Hikari, private DBs/16 tables/14 FK/constraints/collation, no schema auto-update/cross JPA, isolation/rollback/locks/concurrency/unknown commit/budget, bigint/UUID/UTC/decision time/enum/JSON/generated fields, fresh/legacy migrations/checksum/monotonic room flag/startup failure/Testcontainers.
- V74–120: security versions/chains/fail closed, BCrypt bounds/benchmark, login/role/eligibility, RSA key isolation, JWT validators, guest/RBAC/ownership, internal identity/permissions/isolation, workers, security errors/CORS/statelessness/memory JWT/CMS destination, RFC9457/secrets/environment isolation.
- V121–177: Node/npm/lockfile/peer deps/React/Vite/AntD/TS/lint/build, SPA/modules/guards, JWT, API/DTO/error/timeout, lossless integer, VND/UTC, seats/polling/key/context/deadline/payment UNKNOWN/retry/ticket/logout, proxy/same origin/SPA reload/no Node runtime, responsive/accessibility/component/browser tests.
- V178–294: repository and environment verification; exact rows unavailable. Retain approval ranges, retrieve before affected work. No execution claimed.

## 4. Final compatibility checkpoints (TPF-CMP)
|ID|Subject|Status|
|---|---|---|
|115|Boot4.1.3 / Cloud2025.1.5|Reported L1 PASS; evidence audit pending|
|116|Java21 / Boot4.1|Reported L1 PASS; evidence audit pending|
|117|Maven3.9.16 / Boot|Reported L1 PASS; evidence audit pending|
|118|Springdoc3.2.1 / Boot4.1|Reported L1 PASS; evidence audit pending|
|119|Connector/J26.10 / MySQL8.4|Reported L1 PASS; evidence audit pending|
|120|Connector/J26.10 / Java21|Reported L1 PASS; evidence audit pending|
|121|Exact JDK / Wrapper|Pending|
|122|Boot4.1.3 effective BOM|Pending|
|123|Flyway / exact MySQL image|Conditional|
|124|Frontend dependency graph|Pending|
|125|Lossless JSON / int64|Conditional|
|126|Images / host architecture|Pending|
|127|Testing stack / BOM|Pending|
|128|Stack / resources|Conditional; critical schedule risk|

## 5. Final verification criteria (TPF-V)
|ID|Evidence|Status|
|---|---|---|
|295|Exact Boot/Cloud release evidence|Reported L1; audit pending|
|296|JDK distribution metadata|Pending|
|297|Wrapper release metadata|Pending|
|298|Boot managed inventory|Pending|
|299|Cloud managed inventory|Pending|
|300|Effective POM/conflict report|Not Executed|
|301|MySQL distribution/image|Pending|
|302|Flyway migration compatibility|Not Executed|
|303|Frontend engines/peers|Pending|
|304|Lossless integer round-trip|Not Executed|
|305|Container image inventory|Pending|
|306|Testing stack compatibility|Pending|
|307|Vulnerability assessment|Not Executed|
|308|License assessment|Not Executed|
|309|Source/decision consistency|Partial|
|310|Instructor scope|Confirmed by user|
|311|Team capacity|Assessed high risk|
|312|Deadline feasibility|Assessed critical risk|
|313|Hardware|Partial|
|314|Final feasibility|Approved with Conditions|
|315|CPU/virtualization|Pending|
|316|Disk suitability|Pending|
|317|Docker storage location|Not Executed|
|318|Docker runtime|Not Executed|
|319|Submission hour/demo preparation|Pending|
|320|MVP workload|Pending detailed planning|
|321|Schedule contingency|Pending detailed planning|

## 6. Risk register (TPF-RISK)
|ID|Risk|Severity / treatment|
|---|---|---|
|01|Dependency conflict|High — BOM and graph|
|02|Flyway/MySQL|High — migration smoke test|
|03|Integer precision|High — lossless round-trip|
|04|Hardware/storage|Medium — hybrid/data drive|
|05|Internal security|Critical — GSR-R01|
|06|Coordination/recovery|Critical — CRB deliverables|
|07|Deadline|Critical — dependency-driven planning|
|08|Instructor scope|Resolved by user confirmation|
|09|Source completeness|High — VAL-R04|
|10|Static mistaken for runtime PASS|High — evidence levels|
|11|Single developer bottleneck|High — small Codex batches|
|12|Environment delays|High — setup verification|
|13|Workload/rest|High — sustainable schedule and contingency|

ACC-01–10: MVP first, no expansion, managed dependencies, small Codex tasks, independent verification, early integration, reuse contracts, minimal UI complexity, evidence-based completion, sustainable workload. Full scope target unchanged.

## 7. GAP-06 and evidence handling
TPF-GAP01 instructor confirmed;02 one developer confirmed;03 deadline 2026-12-01 confirmed;04 hardware partial (16GB RAM, C10GB free, other drives146GB total, CPU TBD);05 Docker setup/verification pending;06 intermediate Spring Boot self-reported. GAP-06 Partially Resolved. 70GB data-drive budget illustrative. No guarantee of deadline.

Evidence record for each future check: ID, artifact/version/hash, source URL or command, environment, preconditions, expected/actual, result, finding, reviewer. L1 official docs/metadata, L2 graph, L3 build/startup, L4 runtime. Historical REF citations not independently recovered; retrieve exact official metadata before asserting PASS. TPF-SRC collision retained with contextual qualification. No new closure of 16 blockers; IRA-SV14/DEP18 and TD04 pending. All inherited runtime groups Not Executed. Full Release Gate Not Passed, Codex Authorization Not Granted. 7.3 Not Started.


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.

### AM-07A-07
REC-DEC01–08, CMP05: Observation enum PENDING,SUCCESS,FAILED,NOT_FOUND,TIMEOUT,CONNECTION_ERROR,CIRCUIT_OPEN,REMOTE_ERROR,AUTH_ERROR,CONTEXT_MISMATCH,RESERVED_CONFLICT,INVALID_RESPONSE,BUDGET_EXHAUSTED. Not payment status. Query first max one GET CB04 and one conditional POST CB03 per attempt/cycle. Only authoritative PS_TRANSACTION_NOT_FOUND permits replay with durable PROCESSING, protected seats/order, immutable context, no known transaction ID/conflict, budget and CB permission; re-read local state, no HTTP under lock. Known ID+NOT_FOUND context mismatch, no replay. Initial BK05 may POST once. Postadmission independent of expiry/start/cancel; no new attempt. Valid terminal result BK06/07 atomic, late success historical confirmed BOOKED invalid ticket; failure cancel/expire/release or pending retain. BK05/PS01 due=accepted+5s, count0, last NULL; unresolved due nonnull, terminal due NULL. BK14 records final observation, DB last_checked_at, count+1, next due backoff; PS03 analogous last_processing_at/count; terminal race no-op. Fixed delay5s, backoff5/10/20/30s, batches10 WRK02/20 WRK04 sequential, due order due,id; benchmark before claims. No forced FAILED/release by age/count; metadata edge cases remain restricted.

### AM-07A-08
SEC-DEC01–08: SVC-C01 Booking→Cinema 3, C02 Cinema→Booking 9, C03 Booking→Payment 2 exact method/path. Independent static directional credentials X-Service-Token, 256-bit entropy, external config CMS_SVC_BOOKING_TO_CINEMA_TOKEN/CMS_SVC_CINEMA_TO_BOOKING_TOKEN/CMS_SVC_BOOKING_TO_PAYMENT_TOKEN, no defaults/log/Git/frontend, fail fast, manual maintenance rotation. Separate internal Service Principal and external RS256 User Principal filter chains; default deny, constant-time comparison, reject ambiguous headers. Internal 401 SYS_AUTHENTICATION_REQUIRED, 403 SYS_ACCESS_DENIED. No User JWT forwarding, no Gateway internal credentials; trusted sender durable admission and receiver local checks. WRK02 C03, WRK03 C02, WRK01/04 local. Local isolated HTTP only; secure channel untrusted network.

### AM-07A-09
GW-DEC01–08: Exact inventory allowlist 39 external, 5 public/10 authenticated personal/24 admin. Confirmed-orders Booking route before Cinema admin showtimes. Gateway and service JWT validation; personal ownership even ADMIN before idempotency replay; conceal ownership via 404. Default deny internal/deferred/management/docs; strip untrusted internal headers. Stateless same-origin deployment, scoped CORS/CSRF. Generic unknown route 404 code TBD; no invented code.

### AM-07A-10
CB-DEC01–08: CB01 Booking→Cinema, CB02 Cinema→Booking, CB03 Payment execute, CB04 query cover 14 internal operations. Keep baseline count10/min5/failure50/open10s/half-open3/slow rate100%, thresholds800ms except CB03 1500ms. Internal connect300ms, total1s except CB03 2s; workflow4s, Gateway5s, frontend8s. Remaining budget caps remote calls; exact enforcement pending. Remote call and validation only, no local TX or double decoration. Internal auth/authorization IGNORED in statistics, fail closed and separate security error. Valid business outcomes not technical failures; transport/5xx/malformed response technical failure; no fake result/retry/bypass/forced FAILED. Independent state and liveness; exact CBF01–19 is recorded in the approved AM-07A-10 matrix in 07A_blocker_resolution.md (phần 3); historical provenance remains separate.

### AM-07A-11
CMP-DEC01–08: UTC Instant/DATETIME(6), RFC3339 Z max six fractional digits for durable context; reject excess precision, canonical lowercase UUID, checked signed int64 VND arithmetic, lossless frontend integers. Align Booking seat row/column max int32, seatCode max20 pattern ^[A-Z]+[1-9][0-9]*$, movieTitle255 roomName100; ProblemDetail status400–599. Payment terminal status equals simulationOutcome. Historical 5.9 limits, exact collation, archive identity, DBH/APID missing originals remain restrictions. Targeted supersession not historical recovery.

### AM-07A-12
BR-DEC01–08, VER-DEC01–06: retain 16 blockers, 74 FR (60/8/6), 4 services/DB,16 tables,36 TX,53 active API (39/14),3 deferred,4 CB/worker. Reuse 107 acceptance criteria, IRA-SV01–14/RV01–16, TC-CO-V01–49 and room V01–32. Read-only OAS validator separate from historical review.py; fingerprint input/output, no mutation. Semantic RTM FR→rule→API/mechanism→TX→criterion→evidence; missing links explicit, no invented historical IDs. Deduplicate execution not criteria. SIC01–10/IRA-DEP01–22 scoped prerequisites; runtime after authorized implementation. Evidence version/environment/expected/actual/status; no inherited automatic PASS. G7-01 controlled planning only; full gate not passed; Codex not granted.
