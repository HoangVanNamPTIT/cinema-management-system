# INC01 r2 evidence

Owner approval in this session on 2026-11-27 accepted r1 and conditionally authorized the r2 enumeration and permissions. Source baseline `8d58b51279627310a59c72c05a802cbed315e723`, execution base `e6f23fa2edd6fa06efde506ccdb7c403c1bc0862`. Environment evidence reused. No r2 owner acceptance.

## WS01 source inventory and fingerprints

2026-11-27 ICT, Windows PowerShell in the CMS checkout. `git ls-tree -r --name-only <source baseline> -- AGENTS.md docs/approved docs/contracts docs/handoff` and `git diff --quiet <source baseline> -- <inventoried paths>` returned the expected 22 controlled files and no differences. `Get-FileHash -Algorithm SHA256 -LiteralPath <each path>` recorded all 22 working file hashes. See the execution state for SIC.

- SRC-IP01 / IRA-SV01 inventory: PASS, 14 approved files, four contracts, three handoff files and AGENTS.md.
- SRC-IP02 / IRA-SV01 fingerprinting: PASS for the pinned repository inputs. Project Sources and historical archive byte identity remain unverified.

| Controlled path | SHA-256 |
| --- | --- |
| AGENTS.md | `5d3429c980d46c8b8042e472d29a727ce9a257426e4b0df7c115485e8d04ce70` |
| docs/approved/00_project_status.md | `369ccfb595d36c9b076ac1fe64a640d5bfcf8feb88fada244efe2585a61ae191` |
| docs/approved/01_project_overview.md | `cc09e6718a4022d7110e7cf4bc7279b6ba82f7e82e6c4e6a4535f218800bed86` |
| docs/approved/02_project_scope.md | `65bc3d07d479e01324193cd63e593b10da13029dd92b4bf9da2015c9628e7a24` |
| docs/approved/03_business_requirements.md | `4a058c84d501a89c9322e453372ad7a576ca51bf075ae607738b51539a711ad5` |
| docs/approved/04_system_architecture.md | `dff78192b547604525ec5c0780c0934fe798d8de6bd823946d725cfa3d64ed7b` |
| docs/approved/05_database_design.md | `6c5bf228ec59d1ddd7bc665aad233da4afeea47184bfc14857b01de09508cd65` |
| docs/approved/06_api_design.md | `979d8b3467fcb917056a4fa0cab3af82c5485dfc25f3a5c7925ff77b4771bb5a` |
| docs/approved/07A_blocker_resolution.md | `9158843d07adeb471ba76bffd917d95acbe1f0763bbbfd6b6e36f22c98d53cdf` |
| docs/approved/07_codex_implementation_handoff.md | `2cee45568babcff197be06d5285d6b5ed86cd721d32974761b6d3a0ab8c43d0e` |
| docs/approved/07_implementation_planning.md | `3418c42406019c11416a2175db31443e2b360c3a10716bbba7d45e640d9e9f49` |
| docs/approved/07_implementation_readiness.md | `31ee3a64ca1a3215c6bca76e2a07c8c8f741534c2ef9e616a54073420b0c518a` |
| docs/approved/07_technology_foundation.md | `0a15a018a1de52fcd27cdda0a636f7ace038d4936d9d5a07f97d96bd5d355bd0` |
| docs/approved/07_testing_integration_deployment_planning.md | `d8ebb5ef9472e21dbf259e677337762bce57c860b101e9afccc358b751caa1fd` |
| docs/approved/07_wbs_scheduling.md | `bfa44e749fd96b996282bf4e722ee7ed131244e14270c9bbe0ae3a26bc6a8aee` |
| docs/contracts/booking-service.yaml | `06dd9d896a1c7de9f9deae2e1ae2407cd484622c93a769b34c88879fc15bfb89` |
| docs/contracts/cinema-service.yaml | `4e42f0746aa7b85499e26187ab8ffaa5d6f08c6f10085d3133b539f0f2b50427` |
| docs/contracts/payment-service.yaml | `72c70f8f14785e442eb25bd99f687cc0d5457d510f36293e81ad772d200abfce` |
| docs/contracts/user-service.yaml | `454635e79586812b8b1e9d637333ece1f209d6025e8c9862dfce3318bdc55661` |
| docs/handoff/PILOT-01_handoff.md | `57d2fbeed1baa5b77241eedc965d76e903d205a9b4749aa026099608a1657101` |
| docs/handoff/implementation_handoff_template.md | `75d72ce31b5f7de4ee9174c62e2295556709d66d47f7db40eeb61893b2de16ac` |
| docs/handoff/implementation_result_template.md | `18585af9447d36e630ba75ebae0df9419c2bb312d31e9b23dcf0e2f9dbafdf0d` |

## Source recovery and gate impact

- SRC-IP03 / IRA-SV02 **Blocked**. Targeted `rg --files`, exact-text searches and `git log --all -- <technology and DB sources>` found consolidated records at the pinned baseline and no standalone authoritative 7.2.7, 5.9, or historical archive. No accessible connected source supplied them. See [technology foundation §§6 and 7.2.7–8](../../approved/07_technology_foundation.md) and [DB restrictions](../../approved/05_database_design.md). Missing requirements remain missing.
- SRC-IP04 / IRA-SV02 **PASS for scoped ordering**. The status and AM-07A-01 through -12 establish applicable amendment precedence. EG controls operational clauses only; technical versions and pending TC-CO-DEC20–24 are not replaced. Repository byte identity is established only to the owner-pinned snapshot.
- SRC-IP05 / IRA-DEP03 **PASS for findings and gate routing**. The exact Java base package/tree is required for introducing application entry points, owned clients or persistence classes. The DB 5.9 physical rules and account/migration privilege decision are required for affected migrations and provisioning. Inherited security, exposure and resilience gates remain. Work that only compares explicit clauses is independent of these missing inputs.


## Static contract verification

23:26–23:28 ICT, Windows PowerShell. Read the immutable 05/06/07A clauses and bounded YAML regions using `Get-Content -Encoding UTF8 -Raw`, exact-token assertions and extracted regex checks. Native compact field results in `.tmp/inc01/r2-static-checks.txt`.

| Slice / criterion | Expected | Actual | Result |
| --- | --- | --- | --- |
| CMP-IP01 / IRA-SV05 | Inventory affected table and API inputs | 16 distinct table IDs in the physical dictionary, four pinned contracts. Existing field sources referenced directly. | PASS for inventory |
| CMP-IP02 / IRA-SV05 | Compare explicit User lengths and Booking seat/snapshot limits | Checked User lengths 254/150/20 and Booking max signed int32 coordinates in PhysicalSeat, seat code length/pattern, title 255, room 100. ShowtimeSeatResponse declares int32 and minimum 1, but has no explicit max keyword. Unicode length and format enforcement remain open. | PASS for selected explicit clauses, broader audit Blocked |
| CMP-IP03 / IRA-SV05 | Boundary for durable UTC timestamps | Extracted pattern accepts six fractional digits and rejects seven and offsets. DB DATETIME(6) agrees. Exhaustive UUID/money and alias audit not established. | PASS for checked boundaries, broader audit Blocked |
| CMP-IP04 / IRA-SV05 | Payment terminal outcome and nullable User phone | SUCCESS/FAILED cross-field condition and nullable phone agree across checked source sections. Other result/nullability reviews remain open. | PASS for checked fields |
| CMP-IP05 / IRA-SV05 | Exact collations and physical constraints | §5.9 per-column assignment unavailable. | Blocked |
| CMP-IP06 / IRA-SV05 | Retain open issues and gate impact | Static results above. Database/API boundary integration withheld pending affected source recovery. | PASS for recording findings, runtime Not Executed |
| PAY-ERR-IP01 / scoped IRA-SV09 | Five aliases resolve to canonical 409 codes | SRC-PW-DEC03 mappings agree with initiatePayment 409 schema. The old aliases are absent from that operation. | PASS static |
| REC-IP01 / scoped IRA-SV09 | Exact observations and replay sentinel | 13 approved observations fit VARCHAR(30). PS_TRANSACTION_NOT_FOUND sentinel present; known-ID mismatch remains no-replay. | PASS static |
| ERR-IP06 / scoped IRA-SV08 | Approved Booking durable REJECTED code sets | CREATE three codes, UPDATE one, CANCEL one, all exact. Remaining Cinema cause/error applicability and dependent runtime checks unresolved. | PASS for checked allowlists, remainder Blocked |

IRA-DEP04 blocks OAS-IP01–05 while applicable VAL-R03 remains incomplete. IRA-DEP05 blocks RTM-IP01–05. OAS validator version and acquisition boundary remain undecided. No full static or runtime gate PASS.

## XSP-IP05-T01 circuit-breaker configuration

23:28–23:30 ICT, Java 21/Maven 3.9.16 with the accepted Boot/Cloud BOM. Changed only Booking and Cinema service POMs and application YAML. Booking owns CB01/03/04 and Cinema owns CB02. Scope covers the four AM-07A-10 configurations and state independence, with no protected calls, retries, timeout configuration, fallback or classification included in this slice.

| Criterion | Expected / method | Actual / evidence | Result |
| --- | --- | --- | --- |
| IRA-SV12 scoped registry settings | Disposable `mvn.cmd -B -ntp -f .tmp/inc01/r2-breakers/pom.xml compile spring-boot:run` with each exact service YAML. Assert all settings and instance ownership. | `CMS_CB_CONFIG_OK booking-service [CB04, CB03, CB01]` and `CMS_CB_CONFIG_OK cinema-service [CB02]`. All count, rate, threshold, wait and automatic transition properties matched. `.tmp/inc01/r2-breakers/{booking,cinema}/run.log`. | PASS |
| Scoped IRA-RV14 independence | In disposable Booking registry, record five failures in CB03, expect CB03 OPEN and CB04 CLOSED. | Assertion passed before the Booking success marker. No protected transport calls exercised. | PASS |
| Actual Maven module configuration | `backend/mvnw.cmd -B -ntp -pl booking-service,cinema-service verify dependency:tree -DoutputFile=target/inc01-r2-dependencies.txt`. Expect both modules to resolve the non-reactive starter, with no WebFlux and resource YAML matching the probe. | Both builds succeeded, Spring Cloud starter 5.0.3 and Resilience4j 2.3.0 resolved under the imported BOM. Packaged YAML matched. `.tmp/inc01/r2-breakers/reactor.log` and module target dependency reports. Maven time 2.746 s. Final targeted verify after trimming trailing blank lines also passed in 2.078 s. See final-verify.log. | PASS |

No repair attempts for this slice. No full GSR-R03 or runtime gate closure. Owner review pending.

## Checkpoint disposition

Independent eligible work completed for this checkpoint. Remaining work is recorded in [execution state](../../execution/EXECUTION_STATE.md). Request approved §7.2.7 Java base package/tree, §5.9 per-column physical rules and approved application/migration account and privilege decisions. Recover additional task-specific constraints and criteria where affected. Preserve MySQL80, the pinned technical baseline and inherited blockers. No deployable full system, release acceptance, merge or INC02 activity.

Human effort Unknown. Total active automated time Unknown. Commands, scoped results and known timing are recorded above.

## 07B checkpoint — 2026-11-28 ICT

Owner-supplied [FIX-DEC01–11](../../approved/07B_implementation_design_amendment.md) applied over the prior source baseline, resuming from `d41784e`. The amendment SHA-256 is `a1a41b46ac0fd5d3b2c4484df990bfe8dd8c24fb678cc4863cc81fc5fc450996`. The project status disposition was appended and the prior bytes were compared in-place. PASS for overlay integrity, with no historical source recovery asserted.

Windows PowerShell and the installed F: Java/Maven environment. Native artifacts under `.tmp/inc01/` and module `target/surefire-reports/`. See [execution state](../../execution/EXECUTION_STATE.md) for activation records and remaining dependencies.

| Slices and criterion | Command / expected | Observed / evidence | Status |
| --- | --- | --- | --- |
| XSP-IP02-T01 and four service IP01-T01 tasks | `mvnw.cmd -B -ntp -pl <module> verify`; start each executable JAR on loopback/ephemeral port and GET an unmapped path. Expect approved entry point, Netty only for Gateway, Tomcat for business services, HTTP 404. | Five executable JARs started on their expected stacks and returned 404. Gateway has no persistence configuration. All four services carry separate externally supplied datasource and Flyway credentials, READ COMMITTED, UTC and Hibernate validate settings. Build/start logs in `07b-startup/`. | PASS scoped startup/configuration |
| USR-IP01-T02 / IRA-RV01 | Fresh digest-pinned MySQL 8.4.13.1, build/start actual executable JAR with disposable accounts. Expect Flyway V1, Hibernate validate, matching metadata, unique email and scoped privilege behavior. | V1 success, Hibernate startup, runtime `CUSTOMER:1`, duplicate email, runtime DDL and cross-DB reads rejected. `07b-database/user-{build,start}.log`, `user-verification.txt`. | PASS fresh schema |
| CIN-IP01-T02 / IRA-RV01 and scoped Room physical checks | Same disposable MySQL method. Expect seven tables and six local FKs, `has_showtime_history` default false, scoped collation, duplicate and FK/boolean constraints. | V1 and Hibernate validate passed, 7 InnoDB tables, 6 FKs, `0:A1`, CHECK/UQ/FK and access failures asserted. `07b-database/cinema-{build,start}.log`, `cinema-verification.txt`. Legacy history/backfill and room transaction tests were not executed. | PASS fresh schema |
| PAY-IP01-T02 / IRA-RV01 | Same disposable MySQL method. Expect V1, Hibernate validate, CHAR/ASCII UUIDs, generated reservation column, constraint and access behavior. | V1 success, Hibernate startup and `PENDING:42` generated key; invalid amount, runtime DDL and cross-DB access rejected. `07b-database/payment-{build,start}.log`, `payment-verification.txt`. Conditional IDX-PS04 remains subject to query review. | PASS fresh schema |
| XSP-IP04-T01 | Maven `verify dependency:tree` for Booking/Cinema. Expect pooled HttpClient5, independent Spring builders, one actual loopback 503 request, and zero requests to redirect target. | One native test per module, 2 passed. Managed HttpClient5 5.6.5. `07b-transport/run.log` and native Surefire outputs. | PASS transport foundation |
| XSP-IP04-T02 | `mvnw.cmd -B -ntp -pl booking-service,cinema-service,payment-service test -Dtest=DirectionalServiceCredentialsTest`. Expect required and blank/missing behavior plus rejection of reusing tokens across directions in services that own more than one. | 8 tests passed, 0 failures/errors/skips. No outbound propagation or receiver authorization exercised. `07b-credentials/run.log` and native Surefire outputs. | PASS credential binding |

The initial Gateway probe treated the expected 404 as an execution error because it used curl's fail-on-HTTP option. The corrected probe checked the status explicitly. Cinema needed two repairs to quote the unchanged MySQL reserved identifier `row_number` throughout V1, Hibernate and probe SQL. Each retry used a fresh disposable database. No applied migration was edited. Disposable containers were removed. MySQL80 was Running at the final check.

CMP-IP05/IP06 received new scoped physical evidence from User/Cinema/Payment metadata and constraints. Full VAL-R03 remains incomplete because Booking's payment key comparison is unspecified, some limits remain unverified and exhaustive field coverage is incomplete. Downstream OAS/RTM gates remain blocked.

At 00:18 ICT C: had 0.24 GiB free, down from 3.20 GiB at 00:11. F: had 127.09 GiB free. Stopped additional resource-consuming probes. Human effort and total active automation time Unknown. Owner review pending.

## MVP authentication foundation checkpoint — 2026-11-28 ICT

Owner authorized cross-increment approved MVP work from 6242b03, keeping existing SIC gates. F: CMS shell, Java 21, Maven Wrapper 3.9.16. See the execution state for per-task SIC. C: free at 00:47 ICT was 7.623 GiB and F: 127.093 GiB.

| Slice | Expected and actual | Verification |
| --- | --- | --- |
| USR-IP03-T01 | Read-only normalized email lookup, exact BCrypt password matching, no truncation, generic failure. | PASS, two tests, no failures. `mvnw.cmd -B -ntp -pl user-service test -Dtest=CredentialsAuthenticatorTest`, 5.900 s. |
| USR-IP03-T02 | External PKCS#8 RSA key, RS256, positive int64 subject string, approved claims and 1800 s TTL. | PASS, two real RSA tests, including wrong public key and missing/undersized key. `mvnw.cmd -B -ntp -pl user-service test -Dtest=JwtTokenIssuerTest`, 4.036 s. First test attempt used a URL accessor for the plain-string issuer and was repaired without changing the contract. |
| XSP-IP03-T01 | Verify RS256/issuer/audience/key/subject/expiry with 30 s skew. | PASS for decoder foundation: all five modules compiled and one Gateway reactive plus one User servlet signed-token test passed. `mvnw.cmd -B -ntp -pl api-gateway,user-service,cinema-service,booking-service,payment-service test -Dtest=JwtVerificationConfigurationTest -Dsurefire.failIfNoSpecifiedTests=false`, 11.309 s. No route/RBAC/ownership or login endpoint PASS. |

Native logs `.tmp/inc01/mvp-auth/{credentials,jwt,verify-jwt}.log` and Surefire reports under the owning modules' targets. Signing startup uses `CMS_USER_JWT_PRIVATE_KEY_PATH` only in User. All verification modules read `CMS_JWT_PUBLIC_KEY_PATH`; no keys are committed. Prior database verification reused for the foundation. Human effort and aggregate automation time Unknown.

## MVP Login and Booking V1 checkpoint — 2026-11-28 ICT

Owner clarified API-BK-AUTH-07 Idempotency-Key uses `*id001`, anchored to the canonical lowercase UUID regex. This satisfies FIX-DEC03 for `TBL-BK-06`. The source baseline and approved contracts are unchanged.

- **XSP-IP03-T03 User boundary scoped PASS.** `mvnw.cmd -B -ntp -pl user-service test -Dtest=UserSecurityConfigurationTest`. A real signed-token servlet test verified absent, malformed and expired token handling on exact paths, with ADMIN enforcement. Other modules' HTTP boundaries remain separate.
- **USR-IP03-T03 PASS.** `mvnw.cmd -B -ntp -pl user-service verify dependency:build-classpath` passed six tests. The executable User JAR ran Flyway/Hibernate against disposable MySQL and returned HTTP 200 with the approved response, 401 US_INVALID_CREDENTIALS, 400 SYS_VALIDATION_FAILED, 400 SYS_INVALID_REQUEST, and 415 SYS_UNSUPPORTED_MEDIA_TYPE. The initial DEBUG response formatting exposed a disposable token; the scratch log was redacted and the fixed JAR was verified to return 200 with `Writing [LoginResponse]` and no JWT in the completed log. See `.tmp/inc01/mvp-auth/{login-build,login-repaired-start,user-security}.log` and `login-results.txt`. The remaining response verification reused unchanged error-path evidence.
- **BKG-IP01-T02 / IRA-RV01 fresh scope PASS.** `mvnw.cmd -B -ntp -pl booking-service verify` succeeded in 7.029 s, then the actual JAR applied Flyway V1 and completed Hibernate validate on fresh, digest-pinned MySQL 8.4.13.1. Seven InnoDB tables and eight local FKs. Key is VARCHAR(128) ASCII/ascii_bin, canonical check, UNIQUE(order_id,idempotency_key). Native checks accepted the same key across different orders, rejected same-order reuse, rejected uppercase, leading/trailing whitespace and truncated keys, and confirmed the stored unique reservation. Runtime DDL and cross-DB access by both owned accounts were denied. See `.tmp/inc01/mvp-booking-db/booking-{build,start}.log` and `booking-verification.txt`. Payment ownership-before-replay and public ingress validation remain BKG-IP06/verification work.
- C: 4.073 GiB and F: 126.925 GiB at 00:57. Application probes ran sequentially. Existing MySQL80 was outside the probes. Human effort and aggregate automated time Unknown. Owner review pending.

## MVP Gateway boundary checkpoint — 2026-11-28 ICT

- XSP-IP02-T02/T03 and scoped XSP-IP03-T03 Gateway boundary **PASS**. `mvnw.cmd -B -ntp -pl api-gateway verify` passed both tests in 11.966 s. Exact route data comes from the AM-07A access matrix. Retained all 39 inventory entries, activated 38 MVP methods and withheld the optional profile PUT. Real Netty/loopback upstream tests exercised public forwarding, invalid/expired bearer responses, missing auth, role denial, Booking confirmed-order precedence, wrong method, path boundary, internal/management/deferred exposure and header stripping. Gateway and User have separate JWT verification, no private key in Gateway. Evidence `.tmp/inc01/mvp-auth/gateway-test.log` and module Surefire reports. The first compile used a removed Spring 7 HttpHeaders method, repaired without changing policy.
- USR-IP03-T03 reverified after finding the MVC converter logged a disposable plaintext password at DEBUG. Removed the credential request from converter formatting and sanitized the scratch logs. A new disposable MySQL/actual User JAR run passed HTTP 200 and 400 malformed JSON with no fixture JWT or password in DEBUG logs. Marker `CMS_LOGIN_REQUEST_AND_RESPONSE_REDACTION_OK`. See `.tmp/inc01/mvp-auth/login-request-repair-results.txt` and `login-request-repaired-start.log`. No changes to response contract.
- Full GSR and service ownership, production integration, and release verification remain pending. Owner review pending. Human effort and aggregate automation Unknown.

## MVP User registration checkpoint — 2026-11-28 ICT

USR-IP02-T01/T02/T03 scoped **PASS**. Pinned API-US-PUB-01 and DB-TX-F-US01. `mvnw.cmd -B -ntp -pl user-service verify` ran 8 tests, zero failures/errors/skips. Targeted validation proved Unicode lengths, 72 UTF-8 bytes, normalization and rejection of extra role. Persistence unit verified BCrypt10 and server-only CUSTOMER assignment. On a fresh disposable MySQL instance the actual JAR handled concurrent normalized duplicates with 201/409, exactly one committed BCrypt CUSTOMER, exact-password login and rejection of role injection. First duplicate-key attempt exposed a synthetic address in Hibernate diagnostics. Suppressed that narrow raw JDBC logger, kept generic application diagnostics and reverified HTTP 201/409 and zero fixture email/password in logs. Native reports and `.tmp/inc01/mvp-auth/registration-{build,start,log-repair-build,repaired-start}.log`, `registration-results.txt` and `registration-log-repair-results.txt`. No new phone format rule, ADMIN seed, full acceptance, or release PASS. Human effort Unknown. Owner review pending.

## MVP User queries and FIX-DEC12–14 checkpoint — 2026-11-28 ICT

- **USR-IP05-T01 PASS** for fresh external ADMIN seed, repeat-safe restart, and existing CUSTOMER collision without promotion. Reused native output `.tmp/inc01/mvp-auth/admin-seed-results.txt`. Deployment requires externally provided ADMIN email, full name and password.
- **USR-IP04-T01 / USR-IP05-T02 scoped PASS.** `mvnw.cmd -B -ntp -pl user-service verify` ran 8 tests, zero failures, errors or skips. The actual User JAR and digest-pinned disposable MySQL verified caller identity, CUSTOMER denied admin access, default size 20, size 100 accepted, size 101 and unsupported sort rejected. Native Maven log at `.tmp/inc01/mvp-auth/user-queries-build.log`; HTTP marker `CMS_USER_QUERIES_OK` in `.tmp/inc01/fix12-14/user-results.txt`. Docker Desktop was started after finding its daemon unavailable on the first probe.
- **FIX-DEC12–14 targeted contract and native SQL PASS.** F: Java and cached SnakeYAML 2.6 parsed four amended contracts with 7 pagination parameters and 38 capped schemas, including monetary int64. Source probe `.tmp/inc01/VerifyLimits.java`, output `.tmp/inc01/fix12-14/yaml-results.txt`. On digest-pinned disposable MySQL 8.4, separately applying each service's V1 and V2 accepted inclusive limit fixtures and rejected seven writes with native CHECK error 3819. Probe `.tmp/inc01/fix-limits.ps1`, result `.tmp/inc01/fix12-14/sql-results.txt`, 11:37 ICT. Business ingress checks, full OpenAPI validation, and service Flyway V2 startup Not Executed at this checkpoint. No existing MySQL80 data accessed. Human effort and aggregate automation Unknown. Owner review pending.

### V2 Flyway and Cinema security follow-up

- **CIN/BKG/PAY-IP01-T02 fresh V2 PASS.** F: Maven Wrapper `-B -ntp -pl cinema-service,booking-service,payment-service verify` succeeded. On disposable MySQL 8.4, each executable applied V1 and V2 with an owned migration identity and completed Hibernate validation using an owned runtime identity. Evidence `.tmp/inc01/fix12-14/services-build.log`, `{cinema,booking,payment}-flyway.log` and `flyway-results.txt`, 11:39–11:40 ICT.
- **XSP-IP03-T03 Cinema servlet boundary PASS.** On the candidate Cinema source, F: Maven Wrapper `-B -ntp -pl cinema-service verify` passed all five tests. Signed JWT servlet probe covered public access, invalid and expired tokens, missing bearer, CUSTOMER denial, ADMIN access, unapproved method and internal path denial. Initial compile lacked the resource-server starter. Existing Boot-managed starter fixed compilation and tests without changing approved versions. Native Surefire and `.tmp/inc01/fix12-14/cinema-security-{build,repair}.log`, 11:41 ICT. Internal credential endpoints and full system verification remain pending.

## Cinema room and catalog checkpoint — 2026-11-28 ICT

- **CIN-IP03 scoped CS-04 / API-CS-ADM-10/12/13 PASS.** Signed HTTP on the actual JAR and disposable MySQL 8.4 verified trimmed names, 500 generated seats, numeric ordering and IDs, inclusive capacity enforcement, 404 and case-insensitive conflict. Initial 500 due to qualified MySQL unique-key name repaired and verified. `mvnw.cmd -B -ntp -pl cinema-service verify` succeeded. Probe `.tmp/inc01/probe-cinema-room.ps1`, marker `.tmp/inc01/fix12-14/room-results.txt`, 12:04 ICT.
- **CIN-IP02 API-CS-ADM-06/07 PASS.** Signed actual HTTP verified create/list, ID order, normalization, conflict and bad input on disposable MySQL 8.4. Cinema Maven verify passed. Probe `.tmp/inc01/probe-cinema-genre.ps1`, marker `.tmp/inc01/fix12-14/genre-results.txt`, 12:06 ICT.
- **CIN-IP02 / CIN-IP05 API-CS-ADM-05 and API-CS-PUB-02 scoped PASS.** Actual HTTP/MySQL verified hidden ADMIN detail, public hidden 404, visible null/COMING_SOON/NOW_SHOWING classification and missing ADMIN token 401. Cinema Maven verify passed. Probe `.tmp/inc01/probe-cinema-movie-detail.ps1`, marker `.tmp/inc01/fix12-14/movie-detail-results.txt`, 12:07 ICT. Full integration and owner acceptance pending. Actual human effort Unknown.

- **CIN-IP05 API-CS-PUB-03 PASS.** F: Maven Wrapper `-B -ntp -pl cinema-service verify` succeeded. Actual Cinema JAR and disposable MySQL 8.4 verified filtered published future showtimes, hidden movies, local date windows, numeric tie ordering, both sides of the advisory 300-second cutoff, invalid/missing date, supplied invalid JWT and 10m VND response. Probe `.tmp/inc01/probe-public-showtimes.ps1`, marker `.tmp/inc01/fix12-14/public-showtimes-results.txt`, 12:16 ICT. Owner review pending.

- **CIN-IP04 API-CS-ADM-18 scoped PASS.** F: Maven Wrapper `-B -ntp -pl cinema-service verify` succeeded, then the actual JAR with disposable MySQL 8.4 verified signed ADMIN query, anonymous denial, conjunctive filters, tie ordering, page totals, size 100/101 and coordination projections. Evidence `.tmp/inc01/probe-admin-showtimes.ps1`, `.tmp/inc01/fix12-14/admin-showtimes-results.txt`, 12:23 ICT. UPDATE_IN_PROGRESS and full workflows remain unverified.

- **PAY-IP05 scoped PASS.** F: Maven Wrapper payment-service verify succeeded and actual JAR with disposable MySQL 8.4 verified owner projection, another owner concealed even for ADMIN, admin details and page sort/size, invalid UUID and anonymous denial. Probe .tmp/inc01/probe-payment-query.ps1, artifacts .tmp/inc01/fix12-14/payment-query-{build,start}.log and payment-query-results.txt, 12:41 ICT. Owner review pending.

- Payment extreme pagination PASS. F: Maven Wrapper payment-service verify passed after clearing the mock lifecycle calls captured by the test fixture. MockMvc checked Long.MAX_VALUE at size 100, overflow, negative page, oversized size, hex input and explicit blank size. HTTP 400 distinguishes malformed/unrepresentable values from parsed values outside bounds. Native Surefire PaymentPaginationTest report and .tmp/inc01/fix12-14/payment-pagination-repair.log. Existing signed MySQL evidence reused.

- PAY-IP03 PS02 focused unit PASS. F: Maven Wrapper payment-service -Dtest=PaymentOutcomeTest test ran four cases. First test fixture treated expected stub calls as unverified; repaired mock interaction assertions and reran. Evidence native Surefire and .tmp/inc01/fix12-14/payment-outcome-repair.log, 13:04 ICT. Live MySQL transaction and workflow Not Executed.

- PAY-IP02 PS01 / PAY-IP03 PS02 local MySQL PASS. On digest-pinned disposable MySQL 8.4, Flyway applied both migrations using the owned migration account. F: Maven Wrapper payment-service targeted PaymentTransactionsMySqlTest and PaymentOutcomeTest ran five tests, zero failures/errors/skips. Two concurrent same-attempt admissions converged on one PENDING result, order reservation and changed context returned exact conflict codes, and concurrent completion plus terminal replay preserved the durable result. FAILED freed the reservation. Native Surefire and .tmp/inc01/fix12-14/payment-transaction-mysql.log, 13:13 ICT. Internal HTTP and Booking integration Not Executed.

- C03 Payment receiver scoped PASS. F: Maven Wrapper payment-service clean verify succeeded after the matcher overload repair and stale generated-class cleanup. Actual JAR on disposable MySQL 8.4 verified missing/wrong credential, missing/duplicate/out-of-range budget, authoritative absent attempt, completed execution/replay/query and 409 context mismatch. Evidence .tmp/inc01/probe-payment-internal.ps1, payment-internal-clean.log and payment-internal-results.txt under .tmp/inc01/fix12-14, 13:24 ICT. End-to-end latency, Booking sender/recovery and expired-budget timing Not Executed.

- Booking C03 transport scoped PASS. F: Maven Wrapper booking-service -Dtest=PaymentTransportTest test passed two real loopback cases. Verified direction token without user JWT, correlation, CB04 budget cap, expired budget with zero calls, in-flight timeout and no retry. Native Surefire and .tmp/inc01/fix12-14/booking-payment-transport.log. Live Payment/MySQL unknown-outcome and Booking recovery Not Executed.

- CB03/CB04 focused classification PASS. F: Maven Wrapper booking-service -Dtest=PaymentRemoteTest test passed two cases: ignored auth, technical invalid response opening CB03 without affecting CB04, context and reservation conflicts, timeout, known-ID absence and valid terminal response. Native Surefire and .tmp/inc01/fix12-14/booking-payment-remote.log. A real Payment JAR on disposable MySQL committed SUCCESS, then a loopback HTTP proxy discarded the response. GET by the same attempt returned the identical result without POST replay. Evidence .tmp/inc01/probe-payment-lost.ps1, LostPayment.java and .tmp/inc01/fix12-14/payment-lost-results.txt at 13:38 ICT. Probe used a fixture client; Booking worker integration and breaker HALF_OPEN timing Not Executed.

- BKG-IP06 BK05 local MySQL PASS. BookingPaymentAdmissionMySqlTest, F: Maven Wrapper and digest-pinned disposable MySQL 8.4, V1/V2 migrated. Durable PROCESSING and order transition committed, due timestamp exact, owner replay returned same context, non-owner concealed, changed context rejected, different key in progress rejected and uppercase key denied. Native Surefire and .tmp/inc01/fix12-14/booking-payment-admission.log at 13:47 ICT. HTTP and worker not executed.

- Booking MySQL targeted PASS. F: BookingPaymentAdmissionMySqlTest on disposable 8.4 observed both writes before forced rollback and neither after, then concurrent same-key requests produced one durable attempt. Verified BK06 confirmation, booked seat, single ticket and terminal replay. First race used server-default REPEATABLE READ; repaired fixture and explicitly applied approved READ COMMITTED. See booking-payment-admission-initial.log and booking-payment-admission.log under .tmp/inc01/fix12-14. PaymentRemoteTest confirmed CB04 OPEN and three HALF_OPEN probes closing it without affecting CB03. See booking-payment-half-open.log. BK07 live branches and end-to-end Booking response loss Not Executed.

- BK07 and scoped WRK02 core native MySQL PASS. BookingPaymentAdmissionMySqlTest ran two cases with 0 failures/errors/skips on disposable MySQL 8.4. FAILED before deadline kept the hold; cancellation won over expiry; expiry released seats; terminal replay returned without tickets. The recovery timeout fixture verified a due attempt, recorded timeout, retained order/seat and sent no POST. Native Surefire and .tmp/inc01/fix12-14/booking-payment-admission.log at 14:00 ICT. Recovery transport was mocked; scheduled worker, Booking API and real cross-service recovery were Not Executed.

- BK-AUTH-07 / WRK02 scoped PASS. Booking clean verify passed; disposable MySQL fixture passed concurrency, including overlapping reconciliation calls with one GET and one replay after authoritative absence. Fixed a fixture query missing its order predicate. Real Booking and Payment JARs with separate disposable MySQL schemas passed two loopback response-loss probes: committed POST then GET 200 with no resend, and pre-commit loss then GET 404, one POST replay, and a later GET 200 after its response was also dropped. Both returned durable 202 then same-attempt 200 with one ticket and BOOKED seat. Artifacts .tmp/inc01/fix12-14/booking-payment-{wiring-final,admission}.log, booking-payment-{flow,absent}-results.txt and {flow,absent}-proxy.log. Owner review pending.

## Draft PR #2 scope audit — 2026-11-28 ICT

Reviewed implementation head 3ba7104 against main/base 8d58b51279627310a59c72c05a802cbed315e723, WBS delivery views, approved 07A/07B, contract inventory and execution evidence. PR is draft. Static audit reused recorded evidence; no tests rerun.

| Delivery view | Evidence and gap |
|---|---|
| INC01 Foundation | r1 owner accepted. Remaining foundation has executable startup, owned schemas, JWT, Gateway and C03 evidence. Full contract/DB reconciliation and C01/C02 runtime isolation/resilience remain open. Route inventory is insufficient evidence of service implementation. |
| INC02 Accounts/catalog | Registration, login, ADMIN seed, profile and user list verified in scope. Cinema genre create/list, room create/list/layout and movie detail verified. Mandatory catalog list/search/movie administration and remaining supported genre/room mutations lack closure. |
| INC03 Showtime/booking | Cinema public/admin showtime queries verified. Draft/publication and the user flow from inventory/availability to atomic new order, cancellation and expiry remain incomplete. Payment test orders were seeded. |
| INC04 Payment/ticket | Smallest coherent review milestone is BK05/BK06/BK07, CB03/04 and PS01/02 through the Booking payment API and WRK02, from an existing eligible held order through durable terminal state and one persisted ticket. Existing evidence covers committed-response-loss GET recovery without replay and authoritative absence with one replay. Personal ticket retrieval/validity and order/admin projections still need implementation and evidence. |
| INC05 Coordination/recovery | WRK02 scoped evidence only. WRK04 and remaining worker/coordination cases require their own verification. Cinema mutation workflows, C01/C02 and applicable blockers stay gated, including UPDATE_IN_PROGRESS runtime verification. Preserve one Booking instance; no distributed-worker safety claim. |
| INC06 Integrated MVP | No complete browser-to-system mandatory path or full verification and acceptance record. Require traceability across 60 Must FR, system integration, fault/compatibility and release evidence. |

Remaining gates: CS-05 approved rename-only transaction mapping/trusted history; revised CS-03 lock protocol and unresolved Cinema query/mutation input rules; coordination immutable context/abort, mutation/no-op, cutoff and outcome translation as applicable (BLK-C01–05 with approved targeted overlays); remaining caller/RBAC/whole-budget and breaker coverage (BLK-S01–03); Payment projection/lost-key and unverified worker cases (BLK-P01–03 as applicable); OAS, semantic RTM, DB/API alignment, provenance and full runtime (BLK-V01–05). Earlier PASS applies only to its verified branch and does not close these registers.

Next implementation priority outside this audit: (1) eligible Booking personal order/latest-attempt and ticket reads, aligning the existing payment result with user-visible recovery; (2) eligible local expiry/cancellation and Payment WRK04, then Cinema publication/inventory and Booking creation as dependencies clear; (3) mandatory SPA and integrated acceptance along the verified path. Keep draft PR #2 limited to the current implementation checkpoint and this audit. Owner review pending. Human effort Unknown.

- BKG-IP11 BK-AUTH-03/04/06 and PAY-IP04 WRK04 scoped PASS. F: Booking verify and Payment clean verify passed. Disposable MySQL and actual JARs verified signed owner list, latest SUCCESS/detail, valid ticket and historical invalid ticket after cancellation blocking. Payment scheduler completed a due FAILED and preserved future PENDING and terminal timestamp via authenticated HTTP. Evidence .tmp/inc01/probe-booking-reads.ps1, probe-payment-wrk04.ps1 and .tmp/inc01/fix12-14/{booking-personal-reads,payment-wrk04}-{build.log,results.txt}. PS03 fault injection, live nonowner read and latest FAILED tie-break not executed. Owner review pending.

- BKG-IP05 BK03/BK04, BKG-IP11 nonowner reads and PAY-IP04 PS03 scoped PASS. Disposable MySQL 8.4 Booking tests covered forced rollback, concurrent cancellation and cancellation racing an admitted payment, expiry and replay, and held seats for unresolved payments. Actual signed HTTP verified owner cancellation/replay, nonowner ADMIN list concealment and order/ticket 404. Payment MySQL fixture injected completion failure and verified pending retention, 30s capped backoff, counter saturation and terminal no-op. Evidence .tmp/inc01/fix12-14/{booking-payment-admission.log,booking-cancel-http-results.txt,payment-transaction-mysql.log}. WRK01 defaults chosen for a bounded local implementation: 20 items per cycle and 5s fixed delay. Standalone WRK01 scheduler timing and restart Not Executed. Owner review pending.

- WRK01 timing/restart scoped PASS on implementation 66b8bbe. Existing Booking executable, single instance, digest-pinned disposable MySQL 8.4, retained Booking database across stop/restart. Order became due while stopped and stayed pending until restart. EXPIRED and AVAILABLE/unowned observed within 112 ms of the probe detecting app startup, 9.123 s after deadline including downtime. Running worker did not expire before cutoff and released the second fixture 1.732 s after deadline. Evidence .tmp/inc01/probe-wrk01.ps1 and .tmp/inc01/fix12-14/booking-wrk01-results.txt, 15:16 ICT. Single fixture timing only. Full publication-to-ticket flow Blocked on CS07/APID-452, C01 authoritative inventory context and coordinated BK02 CREATE. Existing payment-to-ticket evidence reused.

- FIX-DEC15 → CIN-IP04 → API-CS-ADM-16 → DB-TX-F-CS07 verified scoped PASS. Cinema Maven verify plus signed actual HTTP/disposable MySQL 8.4 applied publication to version 7, retained its version and preserved both timestamps on repeat. Native artifacts .tmp/inc01/fix12-14/cinema-publish-build.log and cinema-publish-results.txt at 15:26 ICT. Broader publication rejection/concurrency cases, API-CS-INT-01, BK01 and BK02 Not Executed.

- C01 API-CS-INT-01 receiver scoped PASS. Cinema Maven verify and .tmp/inc01/probe-cinema-c01.ps1 against the actual Cinema executable and disposable MySQL 8.4. Missing/wrong credentials, missing budget, unknown showtime and eight concurrent authenticated snapshots with version 7 and full fixture layout passed. See .tmp/inc01/fix12-14/cinema-c01-{build.log,results.txt} at 15:30 ICT. BK01 local transaction compiled via F: Maven (bk01-build.log), runtime and caller Not Executed. BK02 admission/fencing/replay/cutoff Not Executed.

- API-CS-INT-01 → API-BK-AUTH-01 → DB-TX-F-BK01 scoped PASS. F: Booking verify returned 12 tests, 0 failures/errors and 3 environment-scoped skips. Actual Cinema and Booking JARs with isolated MySQL verified draft refusal, real CS07 publication, eight concurrent first reads (seven control insert attempts in trace, one committed inventory), stable seat IDs, stale version and corrupt stored layout denial. A disposable DB trigger rejected the second seat insertion and verified zero committed control/seat rows before retry. Initial trigger fixture had SQL delimiter error, corrected with single-statement trigger. Evidence .tmp/inc01/probe-bk01-{flow,rollback}.ps1 and .tmp/inc01/fix12-14/bk01-{final.log,flow.txt,rollback-flow.txt,booking.log}. CB01 state transitions and end-to-end CREATE through ticket Not Executed.

- CS08 local CREATE scoped PASS. F: Maven targeted CreateBookingAdmissionMySqlTest with disposable MySQL 8.4; verified atomic rollback, concurrent immutable replay, reconnect, stale version, conflicting owner, guard contention and stale guard fence. Initial concurrency fixture used MySQL default isolation; reran with approved READ COMMITTED. Native Surefire and .tmp/inc01/fix12-14/cinema-create-admission.log. Full process restart, coordination HTTP, ledger and BK02 cutoff Not Executed.

- API-CS-INT-03 C01 CREATE status scoped PASS. Cinema clean verify succeeded. Disposable MySQL 8.4 and actual Cinema process verified missing credential, wrong direction, missing budget, observational 404 and identical seeded terminal result/version/fence after process restart. Evidence .tmp/inc01/probe-cinema-create-status.ps1 and .tmp/inc01/fix12-14/cinema-create-status-{build.log,results.txt}, 21:32 ICT. POST CREATE, C02 execution, BK02 ledger/cutoff and CS12/WRK03 workflow Not Executed.

- BK02 CUT-DEC01–06 scoped native PASS at 22:11 ICT. F: Maven targeted BookingCreateCutoffMySqlTest, actual disposable MySQL 8.4 with V1/V2, one test and zero failures/errors/skips. Verified DB-clock cutoff outcome, microsecond comparison boundaries, atomic rollback of control/ledger, no seats/orders on rejection, stale fence and changed context rejection and historical replay after watermark increase. Exact equality checked using DB-sourced time as comparator input. .tmp/inc01/probe-booking-cutoff.ps1 and .tmp/inc01/fix12-14/booking-create-cutoff.log. Cross-service HTTP and successful allocation/recovery Not Executed.
