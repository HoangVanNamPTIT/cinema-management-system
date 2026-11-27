# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 07A_handoff.md (nguồn gốc)

# Approved conditional handoff — 2026-11-27

## Authoritative disposition — user approval 2026-11-27

User explicitly approved conditional handoff of 07.A. Branch status: Closed with Conditional Handoff (administrative handoff only). 07.A.5.1 Completed; 07.A.5.2 Partial; 07.A.5.3 Partial; 07.A.6 Approved with Conditions. All 16 blockers retained, zero fully resolved. Existing technical decisions and restrictions remain unchanged. Prior progress, pending approval and pause statements are historical; this disposition supersedes them only for handoff status.

7.3.2 Ready to Resume on explicit instruction, at CRB-R02 (DEC20–24 approval status unchanged). G7-01 Passed for Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No automatic progression to 7.4 or phase 8. Carry forward unresolved design audits as prerequisites for affected implementation and runtime checks as future verification gates. Full OAS Not Executed; semantic RTM, DB/API compatibility, error applicability and provenance incomplete; runtime Not Executed. No new verification PASS or application code. See 07A_blocker_resolution.md (phần 2) for blocker-specific gates. This package is approved for manual Project Sources replacement; actual replacement has not been performed.

## Replace (15)
- 00_project_status.md
- 04_system_architecture.md
- 05_database_design.md
- 06_api_design.md
- 06_api_design.md (phần 2)
- 06_api_design.md (phần 3)
- 00_project_status.md (phần 2)
- 07_implementation_readiness.md (phần 1)
- 07_implementation_readiness.md (phần 2)
- 07_technology_foundation.md (phần 2)
- 07_technology_foundation.md (phần 1)
- booking-service.yaml
- cinema-service.yaml
- payment-service.yaml
- user-service.yaml

## Add (10)
- 07A_blocker_resolution.md (phần 3)
- 07A_blocker_resolution.md (phần 4)
- 07A_blocker_resolution.md (phần 2)
- 07A_blocker_resolution.md (phần 6)
- 07A_blocker_resolution.md (phần 5)
- 07A_validation_results.json
- 07A_additional_checks.json
- validate_07A.py
- 07A_final_sha256.json
- 07A_blocker_resolution.md (phần 1)

## Retain unchanged (7)
- 01_project_overview.md
- 02_project_scope.md
- 03_business_requirements.md
- 07A_blocker_resolution.md (phần 7)
- 05_database_design.md (phần 2)
- review.py
- validation_results.json

## Resume prompt
Tiếp tục giai đoạn 7.3.2 — Implementation Planning tại CRB-R02. Đọc 00_project_status.md, 00_project_status.md (phần 2), 07A_blocker_resolution.md (phần 1), 07A_blocker_resolution.md (phần 2) và các Project Sources liên quan. Nhánh 07.A đã Closed with Conditional Handoff theo phê duyệt của tôi. Kế thừa các quyết định đã phê duyệt; giữ nguyên trạng thái phê duyệt DEC20–24. G7-01 Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. Giữ toàn bộ 16 blocker, implementation restrictions và verification gates; phân biệt thiếu sót thiết kế cần xử lý trước triển khai với kiểm thử runtime sau khi được cấp quyền. Tiếp tục lập kế hoạch trong phạm vi được phép, không mở lại toàn bộ 07.A, không triển khai application code, không tự chuyển 7.4 hoặc giai đoạn 8. Không tạo bằng chứng giả hoặc đánh dấu PASS khi chưa kiểm chứng.


---

# Phần 2 — 07A_delivery_review.md (nguồn gốc)

# 07.A — Delivery review (conditional, not full closure)

Actual results: 53 operations, 83 schemas, 534 refs, 285 operation examples; zero findings in validator. Additional checks: 14 internal budget headers, 236 error status examples, zero findings. Full OAS unavailable after installation attempt. 74 FR source crosswalk generated, not semantic audit. No runtime. DD01 relative budget wire contract is new delegated decision, not historical recovery; DD02 count/backoff clarified. Canonical UUID and UTC microsecond patterns applied, snapshot lengths aligned. No new API or DB columns. Historical limits/collations and exact provenance remain restricted; no guessed replacements.

| Blocker | Disposition | Remaining gate |
|---|---|---|
| BLK-C01 | Retained | Fence/tombstone design retained; race tests |
| BLK-C02 | Retained | No-op design retained; concurrency tests |
| BLK-C03 | Retained | Cutoff design retained; DB clock tests |
| BLK-C04 | Retained | Context design retained; complete schema/state audit |
| BLK-C05 | Retained | Examples corrected; exhaustive error applicability audit |
| BLK-P01 | Retained | Design resolved; alias verification |
| BLK-P02 | Retained | Metadata clarified; worker/replay tests |
| BLK-P03 | Retained | Projection/lost-key design retained; integration tests |
| BLK-S01 | Retained | Internal declarations checked; auth tests |
| BLK-S02 | Retained | Inventory checked; RBAC/route tests |
| BLK-S03 | Retained | Budget wire synchronized; transport/CB runtime |
| BLK-V01 | Retained | Static checks passed; full OAS unavailable |
| BLK-V02 | Retained | Literal crosswalk; semantic FR/TX/criterion audit |
| BLK-V03 | Retained | Schema patterns aligned; full DB matrix/collation |
| BLK-V04 | Retained | Current hashes; historical archive identity unavailable |
| BLK-V05 | Retained | Runtime not executed |

## Final candidate disposition — latest status
07.A.5.2 Partial: DD01 wire contract and DD02 metadata applied, UUID/timestamp/string schema alignment applied; exhaustive normative/error/DB review remains incomplete. 07.A.5.3 Partial: executed static checks pass within scope, full OAS unavailable (pip installation attempted, no distribution available), semantic RTM incomplete. 07.A.6 Conditional handoff only. 16 blockers retained, zero fully resolved. G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. 7.3.2 remains paused until explicit user instruction. No application code, runtime evidence or official source replacement. Earlier status sections are historical.


## Authoritative disposition — user approval 2026-11-27

User explicitly approved conditional handoff of 07.A. Branch status: Closed with Conditional Handoff (administrative handoff only). 07.A.5.1 Completed; 07.A.5.2 Partial; 07.A.5.3 Partial; 07.A.6 Approved with Conditions. All 16 blockers retained, zero fully resolved. Existing technical decisions and restrictions remain unchanged. Prior progress, pending approval and pause statements are historical; this disposition supersedes them only for handoff status.

7.3.2 Ready to Resume on explicit instruction, at CRB-R02 (DEC20–24 approval status unchanged). G7-01 Passed for Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No automatic progression to 7.4 or phase 8. Carry forward unresolved design audits as prerequisites for affected implementation and runtime checks as future verification gates. Full OAS Not Executed; semantic RTM, DB/API compatibility, error applicability and provenance incomplete; runtime Not Executed. No new verification PASS or application code. See 07A_blocker_resolution.md (phần 2) for blocker-specific gates. This package is approved for manual Project Sources replacement; actual replacement has not been performed.


---

# Phần 3 — 07_design_amendment_register.md (nguồn gốc)

# AM-07A consolidated register — authorized, partial application


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.

### AM-07A-01
TC-CO-DEC01–24: Identity is operationId/showtimeId/operationType/scheduleVersion/fencingToken in existing columns; CREATE ID is UUID Idempotency-Key. Typed businessContext: CREATE userId, sorted distinct 1–6 seat IDs, immutable scheduleSnapshot; UPDATE write-once targetScheduleVersion then snapshot/layout at BK09; CANCEL startTime. Cinema JSON envelope adds controlMetadata.abortIntent (nullable, write-once requestedAt and nullable causeErrorCode); Booking stores businessContext only. CS09 persists intent before HTTP; guard lock excludes incompatible CS10. Validate authentication, identity/context, then terminal replay before fencing. Existing nonterminal requires F=W and eligible ownership; absent F<W no effect/tombstone, F=W collision, F>W only valid admission. Unique showtime/token; higher token not ownership. Advance max(W,F) atomically with durable admission/rejection/tombstone only; no advance on invalid/stale/replay/rollback. CS12 releases guard only safe durable outcome and completed workflow; WRK03 same identity, no TTL or replacement. No HTTP under locks.

### AM-07A-02
TC-CO-DEC24, MUT07/08, CUT06, ERR08, CMP01–03: TBL-BK-01/07 retain FK and fields. Absent control: BK01 full inventory OPEN, watermark 0 unless valid admission; BK02 cutoff rejection/BK13 abort/BK10 deadline rejection minimal OPEN; BK08 minimal MUTATION_BLOCKED; BK10 success minimal CANCELLATION_BLOCKED. Minimal fields: verified base version, room/start/end NULL, initialized FALSE, watermark F, DB created/updated timestamps. OPEN active/cancel IDs and cancellation times NULL; MUTATION_BLOCKED active=O, cancellation fields NULL; CANCELLATION_BLOCKED active=cancel=O, blocked_at=decision time, finalized NULL; CANCELLED active NULL, retain cancel ID and blocked time, finalized DB time. Atomic ledger with minimal control; no standalone minimal commit. BK01 existing eligible OPEN uninitialized initializes authoritative snapshot without resetting watermark/ledger; terminal operation cannot create new effect, later eligible operation allowed. BK08 checks no historical order even if uninitialized. BK09 actual updates version/snapshot, retains block and initialized flag; no seats if false. BK15 releases own block; BK13 before CS10 releases own mutation block atomically with ABORTED; BK11 no lifecycle change; BK12 finalizes cancellation. Preserve other fields. PK insert race loser rolls back entire TX then fresh same-ID reconciliation; existing row pessimistic lock; no implicit retry. Sender durable CS08/CS09 evidence, not reverse HTTP. Absent stale remains restricted.

### AM-07A-03
MUT-DEC01–08: CS08 detects equality of movieId/roomId/startTime normalized Instant/price/endTime derived; no-op T=B, actual T=B+1 immutable. Both require before start, not cancelled, no historical order and guard. Actual CS08→BK08→CS09→CS10→BK09→BK15→CS12; no-op skips BK09. CS10 revalidates; no-op LOCAL_COMMITTED without business version or updated_at change; if classification changes reject/safe abort before commit. BK15 requires own block and committed sender evidence; actual requires sync, no-op requires no contradictory sync and base version. No abort after CS10; forward recovery. BK13 releases own mutation block only before CS10 with durable intent, no sync effects. SHOWTIME_UPDATED target=base for no-op. TC-CO-V18 split actual/no-op.

### AM-07A-04
CUT-DEC01–06: BK02 strict decision time < start−300s, DB UTC_TIMESTAMP(6) separate statement after locks/final checks; equality rejects. CreatedAt=decision time, ExpiresAt=+300s, successful commit may be later. Terminal replay before cutoff check, no hold reset. Valid admitted cutoff rejection durable REJECTED with watermark, no order/hold. Absent control use validated immutable snapshot startTime and exclusive PK insertion, atomic minimal control+ledger; if cutoff not reached no independent minimal commit. Invalid context/fence/auth and technical failure not durable business rejection. Payment deadline independent.

### AM-07A-05
ERR-DEC01–08: Separate durable result, internal HTTP, external HTTP. Nonterminal result null; terminal compatible immutable result. BLOCK_ESTABLISHED only UPDATE/CANCEL; LOCAL_COMMITTED Cinema only UPDATE/CANCEL. Booking durable REJECTED allowlist CREATE BK_SHOWTIME_NOT_ELIGIBLE/BK_SEAT_UNAVAILABLE (409 external), BK_SEAT_NOT_IN_SHOWTIME (422); UPDATE BK_SHOWTIME_HAS_BOOKING_HISTORY→CS_SHOWTIME_HAS_BOOKING_HISTORY 409; CANCEL BK_CANCELLATION_DEADLINE_EXCEEDED→CS_SHOWTIME_ALREADY_STARTED 409. Internal 200 durable result after admission; 409 protocol conflict not terminal. Cinema CREATE admission CS_SHOWTIME_NOT_FOUND→BK_SHOWTIME_NOT_FOUND 404; CS_SHOWTIME_INVALID_STATE/CS_SHOWTIME_ALREADY_STARTED/CS_SHOWTIME_MOVIE_HIDDEN→BK_SHOWTIME_NOT_ELIGIBLE 409. Retain coordination guard/context/version conflicts. ABORTED reason CO_SAFE_ABORTED; Cinema ABORTED even with cause, external cause or SYS_OPERATION_ABORTED 409. Unknown/malformed/mismatch 503 SYS_OPERATION_OUTCOME_UNKNOWN; known durable pending 202; known unavailable without admission 503 SYS_DEPENDENCY_UNAVAILABLE; integrity without uncertainty 500 SYS_INTERNAL_ERROR. Internal auth failure not user auth failure. Exact remaining cause allowlist restricted. Cancellation after BK10 forward only.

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

## Remaining restrictions
Full decision-level register, abort cause allowlist, response examples/error applicability, semantic RTM and historical source gaps require review. No verification PASS.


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



## 07.A.5.2 continuation — working revision r2
108 approved decisions; 16 blockers retained, 0 fully resolved. AM-07A-08 internal 401/403 YAML synchronized; exact CBF-01–19 recorded; targeted RTM extension added. Application remains partial: full normative consolidation, exact error applicability/cause allowlist, timestamp alignment and semantic audit pending. 07.A.5.3 not started. No new verification PASS, no Codex authorization, no release approval. This section supersedes earlier progress statements only.

## R3 application checkpoint
Booking REJECTED response now has exact per-operation allowlists; BK08/BK10 admitted business rejection moved out of HTTP 409 into durable HTTP 200 semantics. Durable start/end/bookingAcceptedAt schema precision aligned where directly declared. Known obsolete API/DB normative sentences replaced in place. All 74 SRS acceptance conditions copied into RTM as audit inputs, not completed semantic links. Remaining: exhaustive architecture/DB/API conflict review, Cinema exact cause/rejection mapping, external error response applicability, affected examples, remaining timestamp aliases, full semantic RTM, nested workflow budget propagation, historical limits/collations, recovery metadata edge cases. 07.A.5.2 remains In Progress; no new PASS or Codex authorization.

## R4 application checkpoint

- booking-service.yaml: 2 operation descriptions aligned
- cinema-service.yaml: 2 operation descriptions aligned
- 06_api_design.md: 4 targeted text replacements
- 05_database_design.md: 1 targeted text replacements
- RTM: 38 additional candidate links

07.A.5.2 remains partial. Exact Cinema cause allowlist, exhaustive external applicability/examples, remaining semantic links and normative conflicts require review. No new PASS; no implementation authorization. Historical restrictions retained.

## R5 — ERR-DEC04/06/07 applicability clarification
The following approved pre-CS10 UPDATE revalidation causes are confirmed in the original Cinema OpenAPI error catalog: CS_SHOWTIME_SCHEDULE_CONFLICT, CS_SHOWTIME_ALREADY_STARTED, CS_SHOWTIME_INVALID_STATE (409); CS_SHOWTIME_INVALID_MOVIE_REFERENCE, CS_SHOWTIME_INVALID_ROOM_REFERENCE, CS_SHOWTIME_START_TIME_INVALID, CS_SHOWTIME_BEFORE_RELEASE_DATE (422). They may be returned externally after confirmed safe abort with that persisted cause. They are not Booking durable REJECTED codes or ABORTED reason codes. CO_SAFE_ABORTED remains the canonical reason. No generalization to CREATE/CANCEL cause allowlists is authorized; remaining applicability stays restricted. CS_SHOWTIME_MOVIE_HIDDEN spelling confirmed in original Cinema YAML.

## R5 application checkpoint
Confirmed seven approved UPDATE precommit cause codes against original Cinema OpenAPI; documented their external status and distinction from durable Booking rejection and canonical abort reason. Removed obsolete CBF restriction from current register. Clarified nonnormative status of RTM candidate links. Remaining: exact other-operation cause applicability, exhaustive example/schema alignment, decision-level traceability and normative consolidation. 07.A.5.2 remains In Progress; 07.A.5.3 not started. No verification PASS, no Codex authorization.

## Final review candidate — delegated clarification
See 07A_blocker_resolution.md (phần 5), 07A-DD01–03, for new decisions and remaining synchronization restrictions. Two Cinema examples corrected to CO_SAFE_ABORTED. Static checks executed with zero final findings in tested scope only. Earlier revision progress statements are historical. Full application and semantic review remain incomplete.


## Delegated transport contract — supersedes earlier budget TBD
07A-DD01 — Internal HTTP header X-Workflow-Budget-Ms (required, integer 1–4000). At workflow entry establish a 4000ms monotonic deadline; each independent worker cycle starts its own budget. Before each call send floor(min(call cap, remaining minus 100ms)); do not call if nonpositive. Receiver starts a local deadline from received budget, never resets to 4000ms; caller enforces its own total deadline including transit. This is a relative budget, not a synchronized global deadline; network transit may outlive caller timeout. Missing/invalid/duplicate header: 400 SYS_INVALID_REQUEST; no admission. Gateway strips external copies. Header is transport metadata, never durable context or idempotency identity. No retry, timeout is not rollback; recovery uses existing durable operation. Runtime enforcement pending.


## Recovery metadata clarification
07A-DD02: BK14/PS03 only update unresolved rows under local lock; count saturates at 2147483647, next due from DB clock using 5/10/20/30s backoff (count after increment: 1→5, 2→10, 3→20, >=4→30). Terminal race no-op; PS03 has no observation column. No new columns.

## Final candidate disposition — latest status
07.A.5.2 Partial: DD01 wire contract and DD02 metadata applied, UUID/timestamp/string schema alignment applied; exhaustive normative/error/DB review remains incomplete. 07.A.5.3 Partial: executed static checks pass within scope, full OAS unavailable (pip installation attempted, no distribution available), semantic RTM incomplete. 07.A.6 Conditional handoff only. 16 blockers retained, zero fully resolved. G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. 7.3.2 remains paused until explicit user instruction. No application code, runtime evidence or official source replacement. Earlier status sections are historical.


## Authoritative disposition — user approval 2026-11-27

User explicitly approved conditional handoff of 07.A. Branch status: Closed with Conditional Handoff (administrative handoff only). 07.A.5.1 Completed; 07.A.5.2 Partial; 07.A.5.3 Partial; 07.A.6 Approved with Conditions. All 16 blockers retained, zero fully resolved. Existing technical decisions and restrictions remain unchanged. Prior progress, pending approval and pause statements are historical; this disposition supersedes them only for handoff status.

7.3.2 Ready to Resume on explicit instruction, at CRB-R02 (DEC20–24 approval status unchanged). G7-01 Passed for Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No automatic progression to 7.4 or phase 8. Carry forward unresolved design audits as prerequisites for affected implementation and runtime checks as future verification gates. Full OAS Not Executed; semantic RTM, DB/API compatibility, error applicability and provenance incomplete; runtime Not Executed. No new verification PASS or application code. See 07A_blocker_resolution.md (phần 2) for blocker-specific gates. This package is approved for manual Project Sources replacement; actual replacement has not been performed.


---

# Phần 4 — 07_blocker_resolution_report.md (nguồn gốc)

# 07.A blocker resolution — interim application report

07.A.4 Completed with Conditions; 07.A.5.2 partial; 07.A.5.3 not started. 108 approved decisions recorded by family; 16 retained, zero fully resolved.

- C01: Design Approved with Conditions
- C02: Design Approved with Conditions
- C03: Design Approved with Conditions
- C04: Design Approved with Conditions
- C05: Design Approved with Conditions
- P01: Design Resolved
- P02: Design Approved with Conditions
- P03: Design Approved with Conditions
- S01: Design Approved with Conditions
- S02: Design Approved with Conditions
- S03: Design Approved with Conditions
- V01: Verification/Audit Plan Approved; execution pending
- V02: Verification/Audit Plan Approved; execution pending
- V03: Design Approved with Conditions
- V04: Partially Resolved; restrictions retained
- V05: Verification/Audit Plan Approved; execution pending

No Codex authorization; no full release PASS. See amendment register for outstanding application work.


## 07.A.5.2 continuation — working revision r2
108 approved decisions; 16 blockers retained, 0 fully resolved. AM-07A-08 internal 401/403 YAML synchronized; exact CBF-01–19 recorded; targeted RTM extension added. Application remains partial: full normative consolidation, exact error applicability/cause allowlist, timestamp alignment and semantic audit pending. 07.A.5.3 not started. No new verification PASS, no Codex authorization, no release approval. This section supersedes earlier progress statements only.

## R3 application checkpoint
Booking REJECTED response now has exact per-operation allowlists; BK08/BK10 admitted business rejection moved out of HTTP 409 into durable HTTP 200 semantics. Durable start/end/bookingAcceptedAt schema precision aligned where directly declared. Known obsolete API/DB normative sentences replaced in place. All 74 SRS acceptance conditions copied into RTM as audit inputs, not completed semantic links. Remaining: exhaustive architecture/DB/API conflict review, Cinema exact cause/rejection mapping, external error response applicability, affected examples, remaining timestamp aliases, full semantic RTM, nested workflow budget propagation, historical limits/collations, recovery metadata edge cases. 07.A.5.2 remains In Progress; no new PASS or Codex authorization.

## R4 application checkpoint

- booking-service.yaml: 2 operation descriptions aligned
- cinema-service.yaml: 2 operation descriptions aligned
- 06_api_design.md: 4 targeted text replacements
- 05_database_design.md: 1 targeted text replacements
- RTM: 38 additional candidate links

07.A.5.2 remains partial. Exact Cinema cause allowlist, exhaustive external applicability/examples, remaining semantic links and normative conflicts require review. No new PASS; no implementation authorization. Historical restrictions retained.

## R5 application checkpoint
Confirmed seven approved UPDATE precommit cause codes against original Cinema OpenAPI; documented their external status and distinction from durable Booking rejection and canonical abort reason. Removed obsolete CBF restriction from current register. Clarified nonnormative status of RTM candidate links. Remaining: exact other-operation cause applicability, exhaustive example/schema alignment, decision-level traceability and normative consolidation. 07.A.5.2 remains In Progress; 07.A.5.3 not started. No verification PASS, no Codex authorization.

## Latest 07.A review candidate
See 07A_blocker_resolution.md (phần 5). 07.A.5.2 partial; 07.A.5.3 partial static checks executed; 07.A.6 conditional handoff candidate, not full closure. All 16 blockers retained, zero fully resolved. Full OAS and runtime Not Executed; semantic RTM and DB/API audit incomplete. 7.3.2 paused; G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. Project Sources unchanged.

## Final candidate disposition — latest status
07.A.5.2 Partial: DD01 wire contract and DD02 metadata applied, UUID/timestamp/string schema alignment applied; exhaustive normative/error/DB review remains incomplete. 07.A.5.3 Partial: executed static checks pass within scope, full OAS unavailable (pip installation attempted, no distribution available), semantic RTM incomplete. 07.A.6 Conditional handoff only. 16 blockers retained, zero fully resolved. G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. 7.3.2 remains paused until explicit user instruction. No application code, runtime evidence or official source replacement. Earlier status sections are historical.


## Authoritative disposition — user approval 2026-11-27

User explicitly approved conditional handoff of 07.A. Branch status: Closed with Conditional Handoff (administrative handoff only). 07.A.5.1 Completed; 07.A.5.2 Partial; 07.A.5.3 Partial; 07.A.6 Approved with Conditions. All 16 blockers retained, zero fully resolved. Existing technical decisions and restrictions remain unchanged. Prior progress, pending approval and pause statements are historical; this disposition supersedes them only for handoff status.

7.3.2 Ready to Resume on explicit instruction, at CRB-R02 (DEC20–24 approval status unchanged). G7-01 Passed for Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No automatic progression to 7.4 or phase 8. Carry forward unresolved design audits as prerequisites for affected implementation and runtime checks as future verification gates. Full OAS Not Executed; semantic RTM, DB/API compatibility, error applicability and provenance incomplete; runtime Not Executed. No new verification PASS or application code. See 07A_blocker_resolution.md (phần 2) for blocker-specific gates. This package is approved for manual Project Sources replacement; actual replacement has not been performed.


---

# Phần 5 — 07A_final_review.md (nguồn gốc)

# 07.A — Final review / conditional handoff candidate

## Actual execution
07.A.5.2 remains partial; 07.A.5.3 executed within static scope below; 07.A.6 conditional handoff only. Not a full closure. R5 approved families retained. Corrected two Cinema internal examples (API-CS-INT-02/03) from OPERATION_SAFELY_ABORTED to CO_SAFE_ABORTED, as already required by AM-07A-05. Initial and final reports retained. Validator is read-only, separate from historical review.py. 53 operations, 83 schemas, 534 local references, 285 operation examples; zero findings in final executed checks. Full OpenAPI validator unavailable. No runtime, migration, build, or application implementation executed.

## Delegated decisions (new, not historical recovery)
- 07A-DD01: Nested calls inherit a decreasing remaining budget; use monotonic local elapsed time, sender caps child budget by its own remaining time minus 100ms local reserve. Receiver must not reset the budget to 4s. Internal budget propagation wire contract remains to be synchronized; until then no claim of nested deadline enforcement. No call when remaining budget <= reserve. Timeout never implies rollback.
- 07A-DD02: BK14/PS03 increment counts only for unresolved rows under local lock, saturate at signed INT max, calculate next due from DB clock using existing 5/10/20/30s backoff; terminal race is no-op. PS03 does not persist observation enum (no column in TBL-PS-01). No new columns. Runtime pending.
- 07A-DD03: Do not broaden abort cause allowlists beyond R5 confirmed UPDATE causes; for safe abort without applicable confirmed cause use existing SYS_OPERATION_ABORTED 409. Unknown outcomes remain 503. Full error applicability audit pending.

## Remaining blockers
AM-01–04 coordination and cutoff: design clauses retained; state/lock/race verification pending. AM-05: two example defects fixed; full error applicability pending. AM-06–07: projection/recovery design retained, metadata clarification above; runtime pending. AM-08–09: internal security declarations and inventory checked, actual authentication/routing and complete RBAC audit pending. AM-10: nested budget wire synchronization pending. AM-11: full field-by-field compatibility, collation and historical limits pending. AM-12: semantic RTM candidate links not verified, historical decision-level provenance incomplete. All 16 blockers retained; zero fully resolved. VAL-R01 partial static only; VAL-R02/03/04 incomplete; VAL-R05 runtime Not Executed. No blanket implementation authorization.

## Handoff
G7-01 controlled planning only. Full Release Gate Not Passed. Codex Authorization Not Granted. 7.3.2 paused; user may resume controlled planning explicitly, with unresolved scopes restricted. Do not treat this candidate as approved replacement. No Project Sources modified.

## Final candidate disposition — latest status
07.A.5.2 Partial: DD01 wire contract and DD02 metadata applied, UUID/timestamp/string schema alignment applied; exhaustive normative/error/DB review remains incomplete. 07.A.5.3 Partial: executed static checks pass within scope, full OAS unavailable (pip installation attempted, no distribution available), semantic RTM incomplete. 07.A.6 Conditional handoff only. 16 blockers retained, zero fully resolved. G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. 7.3.2 remains paused until explicit user instruction. No application code, runtime evidence or official source replacement. Earlier status sections are historical.


## Authoritative disposition — user approval 2026-11-27

User explicitly approved conditional handoff of 07.A. Branch status: Closed with Conditional Handoff (administrative handoff only). 07.A.5.1 Completed; 07.A.5.2 Partial; 07.A.5.3 Partial; 07.A.6 Approved with Conditions. All 16 blockers retained, zero fully resolved. Existing technical decisions and restrictions remain unchanged. Prior progress, pending approval and pause statements are historical; this disposition supersedes them only for handoff status.

7.3.2 Ready to Resume on explicit instruction, at CRB-R02 (DEC20–24 approval status unchanged). G7-01 Passed for Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No automatic progression to 7.4 or phase 8. Carry forward unresolved design audits as prerequisites for affected implementation and runtime checks as future verification gates. Full OAS Not Executed; semantic RTM, DB/API compatibility, error applicability and provenance incomplete; runtime Not Executed. No new verification PASS or application code. See 07A_blocker_resolution.md (phần 2) for blocker-specific gates. This package is approved for manual Project Sources replacement; actual replacement has not been performed.


---

# Phần 6 — 07A_source_crosswalk.md (nguồn gốc)

# 07.A source crosswalk — literal references, not semantic PASS

| FR | Explicit BR references | Existing mechanism | Explicit AC references | Evidence |
|---|---|---|---|---|
| FR-US-01 | BR-US-02, BR-US-03, BR-US-11, BR-US-12, BR-US-13, BR-US-14, BR-US-17 | US-PUB-01 | AC-MVP-05 | Not Executed |
| FR-US-02 | BR-US-17, BR-US-18 | US-PUB-02 | TBD | Not Executed |
| FR-US-03 | BR-BK-08, BR-US-05, BR-US-18 | JWT Validation | TBD | Not Executed |
| FR-US-04 | BR-SYS-06, BR-US-01, BR-US-03, BR-US-05, BR-US-09 | RBAC, Ownership | TBD | Not Executed |
| FR-US-05 | TBD | US-AUTH-01 | TBD | Not Executed |
| FR-US-06 | BR-US-10, BR-US-13, BR-US-14 | US-AUTH-02 | TBD | Not Executed |
| FR-US-07 | TBD | US-ADM-01 | TBD | Not Executed |
| FR-US-08 | BR-US-18, BR-US-19, BR-US-20, BR-US-21 | Deferred | TBD | Not Executed |
| FR-US-09 | BR-US-12, BR-US-15 | US-AUTH-03 (not in active YAML) | TBD | Not Executed |
| FR-US-10 | BR-US-16 | Deferred — Could | TBD | Not Executed |
| FR-CS-01 | BR-MOV-01, BR-MOV-02, BR-MOV-03, BR-MOV-04, BR-MOV-05, BR-MOV-06 | CS-ADM-01 | AC-MVP-06 | Not Executed |
| FR-CS-02 | BR-MOV-01, BR-MOV-02, BR-MOV-03, BR-MOV-04, BR-MOV-05, BR-MOV-06, BR-MOV-09 | CS-ADM-02 | TBD | Not Executed |
| FR-CS-03 | BR-MOV-01, BR-MOV-10, BR-MOV-11, BR-MOV-12 | CS-ADM-03 | TBD | Not Executed |
| FR-CS-04 | BR-MOV-12, BR-MOV-15, BR-MOV-16 | CS-PUB-01, CS-ADM-04 | TBD | Not Executed |
| FR-CS-05 | TBD | CS-PUB-02, CS-ADM-05 | TBD | Not Executed |
| FR-CS-06 | TBD | Keyword filter | TBD | Not Executed |
| FR-CS-07 | BR-MOV-07, BR-MOV-08 | CS-ADM-06–09 | TBD | Not Executed |
| FR-CS-08 | BR-MOV-13, BR-MOV-14, BR-MOV-15, BR-MOV-16 | CS-PUB-01, derived classification | TBD | Not Executed |
| FR-CS-09 | TBD | Genre filter — Should | TBD | Not Executed |
| FR-CS-10 | TBD | Deferred — Could | TBD | Not Executed |
| FR-CS-12 | BR-ROOM-01, BR-ROOM-02, BR-ROOM-03, BR-ROOM-04, BR-ROOM-08 | CS-ADM-10 | TBD | Not Executed |
| FR-CS-13 | BR-ROOM-02, BR-ROOM-03, BR-ROOM-09 | CS-ADM-11 | TBD | Not Executed |
| FR-CS-14 | BR-ROOM-01 | CS-ADM-12 | TBD | Not Executed |
| FR-CS-15 | BR-ROOM-04, BR-ROOM-05, BR-ROOM-06, BR-ROOM-07, BR-ROOM-08, BR-ROOM-11 | CS-ADM-10/11, BL | TBD | Not Executed |
| FR-CS-16 | TBD | CS-ADM-13 | TBD | Not Executed |
| FR-CS-17 | BR-ROOM-12, BR-ROOM-13 | Deferred | TBD | Not Executed |
| FR-CS-21 | BR-ROOM-12, BR-SHOW-01, BR-SHOW-02, BR-SHOW-03, BR-SHOW-04, BR-SHOW-12, BR-SHOW-13, BR-SHOW-16, BR-SHOW-17 | CS-ADM-14/16 | AC-MVP-07 | Not Executed |
| FR-CS-22 | BR-SHOW-02, BR-SHOW-09, BR-SHOW-14 | CS-ADM-15, Coordination | TBD | Not Executed |
| FR-CS-23 | BR-SHOW-02, BR-SHOW-10, BR-SHOW-11, BR-SHOW-14, BR-SHOW-19 | CS-ADM-17, Coordination, BK-ADM-03 | TBD | Not Executed |
| FR-CS-24 | BR-SHOW-16, BR-SHOW-18 | CS-PUB-03, CS-ADM-18 | TBD | Not Executed |
| FR-CS-25 | BR-MOV-09, BR-SHOW-04, BR-SHOW-05, BR-SHOW-06, BR-SHOW-15, BR-SHOW-17, BR-SHOW-20, BR-SYS-07 | Transaction Validation | AC-MVP-08 | Not Executed |
| FR-CS-26 | BR-SHOW-07, BR-SHOW-08, BR-SHOW-17 | CS-ADM-14/15/16 | TBD | Not Executed |
| FR-CS-27 | BR-SHOW-13, BR-SHOW-18 | CS-PUB-03, query filters | TBD | Not Executed |
| FR-CS-28 | TBD | CS-ADM-18, room filter | TBD | Not Executed |
| FR-CS-29 | TBD | CS-ADM-18, Calendar UI | TBD | Not Executed |
| FR-BS-01 | BR-BK-11, BR-ROOM-10, BR-SYS-03, BR-US-06 | BK-AUTH-01 | AC-MVP-09 | Not Executed |
| FR-BS-02 | BR-BK-02 | BK-AUTH-02, Cinema Coordination | AC-MVP-10, AC-MVP-11 | Not Executed |
| FR-BS-03 | BR-BK-01, BR-BK-11, BR-SHOW-11, BR-SHOW-16, BR-SHOW-19, BR-SHOW-21 | BK-AUTH-02, Cinema Coordination | TBD | Not Executed |
| FR-BS-04 | BR-BK-03, BR-BK-04, BR-BK-05, BR-BK-11 | BK-AUTH-02, Cinema Coordination | TBD | Not Executed |
| FR-BS-05 | BR-BK-05, BR-BK-06, BR-SYS-07 | BK-AUTH-02, Cinema Coordination | AC-MVP-12 | Not Executed |
| FR-BS-06 | BR-BK-12, BR-BK-18 | BK-AUTH-02, Cinema Coordination | AC-MVP-13 | Not Executed |
| FR-BS-07 | BR-BK-09, BR-BK-10 | BK-AUTH-02, Cinema Coordination | TBD | Not Executed |
| FR-BS-08 | BR-BK-01, BR-BK-07, BR-BK-08, BR-BK-19, BR-US-06 | BK-AUTH-02, Cinema Coordination | TBD | Not Executed |
| FR-BS-09 | BR-BK-20, BR-BK-21, BR-BK-25, BR-PAY-19, BR-PAY-25, BR-PAY-26, BR-PAY-27, BR-SYS-04, BR-TKT-01, BR-TKT-04 | Payment Result Application | AC-MVP-15 | Not Executed |
| FR-BS-10 | BR-BK-25, BR-BK-26, BR-BK-27, BR-BK-28, BR-BK-29, BR-BK-30, BR-US-07 | BK-AUTH-05 | TBD | Not Executed |
| FR-BS-11 | BR-BK-14, BR-BK-18, BR-BK-23, BR-BK-25 | WRK-01 | AC-MVP-14 | Not Executed |
| FR-BS-12 | BR-BK-15, BR-BK-16, BR-BK-17, BR-BK-23, BR-BK-24, BR-BK-28, BR-BK-30, BR-PAY-23 | BK-AUTH-05, WRK-01/02, Cancellation Processing | TBD | Not Executed |
| FR-BS-13 | BR-SYS-05, BR-US-20 | BK-AUTH-03 | AC-MVP-20 | Not Executed |
| FR-BS-14 | BR-MOV-11, BR-SYS-05, BR-TKT-06, BR-US-08 | BK-AUTH-04, BK-ADM-02 | TBD | Not Executed |
| FR-BS-15 | BR-BK-31, BR-PAY-26, BR-SYS-04, BR-TKT-01, BR-TKT-02, BR-TKT-03, BR-TKT-04, BR-TKT-05, BR-TKT-06, BR-TKT-07, BR-TKT-08 | Ticket Creation, BK-AUTH-06 | TBD | Not Executed |
| FR-BS-16 | BR-PAY-24, BR-US-08 | BK-ADM-01 | AC-MVP-21 | Not Executed |
| FR-BS-17 | TBD | Status filter | TBD | Not Executed |
| FR-BS-19 | TBD | Deferred — Could | TBD | Not Executed |
| FR-PS-01 | BR-BK-20, BR-PAY-02, BR-PAY-11, BR-US-06, BR-US-07 | BK-AUTH-07 | TBD | Not Executed |
| FR-PS-02 | BR-BK-14, BR-BK-18, BR-BK-20, BR-PAY-02, BR-PAY-03, BR-PAY-27, BR-SHOW-22, BR-SHOW-23 | Booking Acceptance Validation | TBD | Not Executed |
| FR-PS-03 | BR-PAY-04, BR-PAY-27 | Booking/Payment Context Validation | TBD | Not Executed |
| FR-PS-04 | BR-PAY-05, BR-PAY-13, BR-PAY-17 | PS-INT-01 | TBD | Not Executed |
| FR-PS-05 | BR-PAY-01, BR-PAY-06, BR-PAY-14 | PS-INT-01, WRK-04 | AC-MVP-15 | Not Executed |
| FR-PS-06 | BR-BK-22, BR-BK-23, BR-PAY-01, BR-PAY-06, BR-PAY-15 | PS-INT-01, WRK-04 | AC-MVP-16 | Not Executed |
| FR-PS-07 | BR-PAY-13, BR-PAY-14, BR-PAY-15, BR-PAY-16, BR-PAY-18, BR-PAY-21, BR-SYS-02 | PS-INT-02, PS-AUTH-01 | TBD | Not Executed |
| FR-PS-08 | BR-PAY-19, BR-PAY-20, BR-PAY-25, BR-PAY-27 | PS-INT-01/02, WRK-02 | TBD | Not Executed |
| FR-PS-09 | BR-PAY-08, BR-PAY-12, BR-PAY-26, BR-SYS-04, BR-SYS-07 | Idempotency, Unique Constraint | AC-MVP-18 | Not Executed |
| FR-PS-10 | BR-BK-13, BR-BK-22, BR-PAY-07, BR-PAY-09, BR-PAY-10, BR-PAY-12, BR-PAY-17, BR-US-07 | BK-AUTH-07, Eligibility Validation | AC-MVP-17 | Not Executed |
| FR-PS-11 | BR-SYS-05, BR-US-08, BR-US-20 | PS-AUTH-01, PS-ADM-02 | TBD | Not Executed |
| FR-PS-12 | BR-PAY-24, BR-US-08 | PS-ADM-01 | AC-MVP-21 | Not Executed |
| FR-PS-13 | TBD | PS-AUTH-02 (not in active YAML) | TBD | Not Executed |
| FR-PS-14 | BR-SYS-08 | PS-ADM-03 (not in active YAML) | TBD | Not Executed |
| FR-SYS-01 | BR-US-04 | ADMIN Initialization | TBD | Not Executed |
| FR-SYS-02 | BR-BK-24, BR-PAY-20, BR-PAY-22, BR-PAY-23, BR-US-21 | WRK-02/04, Payment Internal API | AC-MVP-19 | Not Executed |
| FR-SYS-03 | BR-PAY-21, BR-SYS-01, BR-SYS-02, BR-SYS-03, BR-SYS-06 | Transactions, Constraints, Coordination, Recovery | TBD | Not Executed |
| FR-SYS-04 | TBD | APIS-10–12, Error Handling | TBD | Not Executed |
| FR-SYS-05 | TBD | Customer Portal | AC-MVP-22 | Not Executed |
| FR-SYS-06 | TBD | Admin Portal | TBD | Not Executed |
| FR-SYS-07 | BR-SYS-08 | Deferred Dashboard — Could | TBD | Not Executed |

Ranges and indirect links require manual semantic review; existing candidate TX mappings remain in RTM. Literal references do not prove applicability.


---

# Phần 7 — 07_source_recovery_report.md (nguồn gốc)

# CMS-SR-001 — Source Recovery Report v1.0

**Approved with Conditions — 2026-11-27.** SRE-DEC01–08 approved by user. Source Recovery Completed with Conditions; Phase 7 In Progress, 7.1 Not Started. Overall Partial PASS; Full Release Gate and G7-01 Not Passed; Codex Authorization Not Granted.

## 1. Authority and scope
Approved 00–06, inventory, RTM and four YAML are baseline; approved amendments and recovery decisions supersede only explicitly affected content. Historical sources for targeted retrieval only; Proposed/TBD not implementation authority. Conflicts without explicit supersession require user approval. Retain 4 services, 4 private DBs, 16 tables (1/7/7/1), 36 canonical TX (5/13/15/3; includes deferred), 4 CB, 4 workers, 56 inventory entries (39 external +14 internal active, 3 deferred US-AUTH-03/PS-AUTH-02/PS-ADM-03), 83 schemas, 74 FR (60 Must,8 Should,6 Could). No refund, new service/table/endpoint/state/worker. MySQL private ownership, no cross DB access or HTTP under locks.

## 2. Closure and decision register
SR-A Completed; SR-B, SR-C, SR-D, SR-E Completed with Conditions. SRC-A standards, SRC-B service contracts, SRC-C coordination, SRC-D payment, SRC-E gateway/security/resilience, SRC-F final review all closed with conditions. Retain SRB-DEC01–06, SRCC-CON-DEC01–07, SRC-PW-DEC01–08, SRC-GSR-DEC01–07, SRC-FIN-DEC01–08, SRD-DEC01–08 and all earlier approved subpackage decisions. SRE-DEC01 consolidation; 02 authority/supersession; 03 scope; 04 blockers/deliverables; 05 restrictions; 06 verification; 07 report/handoff; 08 closure. All approved. Retain APID-01–553 and D1–38 per respective approval records, API-AM-01/02, REC-BK 60, REC-PS 14, REC-CO 30. Not a reconstruction of every original decision. Historical APID-161–196 and API-V-CO-01–40 missing, D26 original missing, D37/D38 conditional; other individual APID and approval provenance partial. Retrieve only when needed. Retain API-ISSUE-01–68, DB-ISSUE register (42 partial), DBH-01–16, TD-01–04, GAP-01–06, IMP-FIND01–04, SRC-FIN-F01–10, SRD-F01–10 and all earlier findings/test registers. GAP-06 instructor confirmation/resources/deadline pending.

## 3. Database and workflow handoff
DB-AM-ROOM-01 approved D01–15; V01–32 Not Executed. Use approved integrated 05, not old mounted copy. Monotonic has_showtime_history BOOLEAN NOT NULL DEFAULT FALSE with named CHECK chk_cs_room_showtime_history; CS04 initializes, CS05 locks/checks, CS06 and CS10 set TRUE atomically on committed assignment; never reset. TRUE layout mutation 409 CS_ROOM_LAYOUT_CHANGE_BLOCKED; FALSE with current reference integrity failure 500 SYS_INTERNAL_ERROR. Unknown legacy history blocks migration. No new table/index/API. DBD-140 movie duration restriction and DB-2026-11-26 Decision Time under Lock retained. RG-02 only cancellation block, not BK02 cutoff. DB time after all locks at final check strictly before deadline, successful commit required, late commit allowed, rollback no acceptance, unknown reconcile same ID. Payment deadline min(expiry,start); replay exempt. BK02 cutoff start−5min; exact D38 conditional.

Canonical TX DB-TX-F: US01 register,02 profile,03 password deferred,04 seed,05 reset deferred; CS01 movie create,02 update,03 genre,04 room,05 layout,06 draft,07 publish,08 guard,09 progress,10 edit commit,11 cancel commit,12 terminal/release,13 recovery metadata; BK01 inventory,02 order,03 personal cancel,04 expiry,05 acceptance,06 SUCCESS,07 FAILED,08 mutation block,09 sync,10 cancel block,11 cancel batch,12 finalize cancel,13 safe abort,14 reconcile metadata,15 finish mutation block; PS01 acceptance,02 completion,03 recovery metadata. Historical numbering not authoritative; DB-ISSUE-42 partial. Cinema owns guard/fence/schedule; Booking inventory/orders/ledger. CREATE uses UUID Idempotency-Key operation ID, normalized distinct seats 1–6, 201 new/200 replay/202 durable processing/503 unknown. UPDATE CS08→BK08→CS09→CS10→BK09→BK15→CS12; CANCEL CS08→BK10→CS09→CS11→BK11→BK12→CS12. No abort after CS10 or BK10 commit. No TTL release. Booking no LOCAL_COMMITTED. Exact persistent JSON and absent-operation abort blocked. No-op and cutoff conditional. Do not infer durable rejection from technical error.

Payment BK05 durable PROCESSING attempt/order PAYMENT_PROCESSING before HTTP; PS01 durable PENDING then PS02 deterministic outcome. BK06 atomic SUCCESS/CONFIRMED/BOOKED/one ticket; BK07 FAILED: cancellation blocked→CANCELLED release, else expired→EXPIRED release, else PENDING_PAYMENT hold unchanged. Owner before key, same key/context replay before eligibility; changed context reject; new key only definite FAILED and eligible. UQ(order_id,idempotency_key), unique transaction ID, reserved_order_key generated for PROCESSING/SUCCESS in Booking, PENDING/SUCCESS in Payment; unique conflict rollback/reread. Query first, conditional same-attempt replay max one query + one replay per cycle; no fallback on auth/context/invalid response. NOT_FOUND not FAILED. No payment Safe Abort. Late SUCCESS after cancellation historical confirmed/BOOKED/invalid ticket; cancellation completion independent of reconciliation. Local LatestPaymentAttempt projection id/status/paymentTransactionId/acceptedAt/resolvedAt; exact selection and lost-key conditions retained. Five approved aliases (409): BK_IDEMPOTENCY_KEY_MISMATCH→BK_PAYMENT_CONTEXT_MISMATCH; BK_PAYMENT_ALREADY_SUCCEEDED, BK_ORDER_NOT_PAYABLE, BK_ORDER_EXPIRED, BK_SHOWTIME_BLOCKED→BK_ORDER_INVALID_STATE.

WRK01 expiry, WRK02 Booking reconciliation, WRK03 Cinema coordination, WRK04 Payment pending; single instance, fixed delay 5s, backoff 5–30s; exact observation enum/batch verification conditional. CB01 Booking→Cinema, CB02 Cinema→Booking, CB03 execute/replay, CB04 query. Preserve 04/6.10 configuration, no automatic retry, no user JWT for recovery. Gateway exact method/path allowlist default deny; confirmed-orders route before Cinema admin showtimes; internal bypass gateway; JWT RS256, owner checks even ADMIN personal routes, admin monitoring separate. X-Service-Token declaration not enforcement; D26 missing. Limits: email254, title255, room/genre100, seat code20, ticket price 1–10m VND, order/payment max60m, 1–6 seats, hold300s; exact per-column constraints/collation and API compatibility VAL-R03.

## 4. Consolidated blockers and resolution acceptance criteria
16 tracked API blockers; 0 fully resolved, 1 design resolved, 15 other unresolved. Original issue families remain separate and overlapping. Resolution deliverables approved as work items, not completed specifications.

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

Dependencies: VAL-R04 before affected baseline work; CRB-R01→R02→R03; VAL-R03→VAL-R01→VAL-R02; R04 cutoff and payment/security work can be analyzed in parallel when sources suffice; CRB-R05 aligns final contracts. Not a WBS. Preserve DB/API schema gaps: Booking state/result compatibility, Cinema empty terminal errorCode, physical seat pattern/int bounds, snapshot string limits, amount bounds, outcome/status and timestamp precision. Original validation script path/release-generation coupling issue SRC-FIN-F09 retained under VAL-R01.

## 5. SRE-IR01–16 (Approved)
- SRE-IR01: No MVP expansion.
- SRE-IR02: No unapproved decision changes.
- SRE-IR03: No direct cross-service DB access.
- SRE-IR04: No HTTP under DB locks.
- SRE-IR05: No Safe Abort from incomplete context.
- SRE-IR06: No invented persistent JSON or business state.
- SRE-IR07: No NOT_FOUND/timeout/CB OPEN as durable failure.
- SRE-IR08: No release of seats/guard on unknown outcome.
- SRE-IR09: No new payment attempt while prior unresolved.
- SRE-IR10: No RG-02 extension.
- SRE-IR11: No public internal/deferred APIs.
- SRE-IR12: No auth/RBAC/ownership bypass.
- SRE-IR13: No blind retry/CB bypass.
- SRE-IR14: No silent DB/API constraint changes.
- SRE-IR15: No static PASS as runtime PASS.
- SRE-IR16: No implementation authorization before corresponding readiness conditions.
Preserve CO-IR01–12, PW-IR01–12, GSR-IR01–12 and earlier restrictions; summary does not supersede them.

## 6. Verification evidence
Inherited scoped static PASS: YAML 4/4, active operations 53/53 exact inventory tuple, unique IDs/operationIds, required path parameters, 83/83 schema metaschema, 538/538 local refs, 285/285 existing operation examples, coordination identity 5/5, payment immutable context 6/6, FR ID/priority 74/74, Must mapped 60/60. Not full OAS or exhaustive semantics. Full OAS Not Executed; semantic RTM and DB/API compatibility Partial; migration/concurrency/fault/security/CB/performance/acceptance Not Executed. No measured runtime results. Historical validation script not portable; read-only checks rerun in SRC-F per audit record. No new validation run in this handoff except local fingerprints. SRE-G01–08 satisfied at consolidation level, G09 conditional, G10 approved. No full release PASS.

## 7. Local artifact manifest
These hashes are local files, not verified approved archive identity. Versions User 0.11.2-draft, Cinema 0.11.3-rc2, Booking/Payment 0.11-rc2; unchanged.

- `booking-service.yaml`: `4b932f80b0169e6f396d2ce322c6cbda9f3acbaded20fc2930419da7a83039b0`
- `cinema-service.yaml`: `81a5aebe7d395fd26eddd1a8c9a4cb76bb18dc454322cf4c1cf598dc8d63c64d`
- `payment-service.yaml`: `3661576161748250d8725c79d2d73bd7c5e7e93081c05326fc42da50f72740e3`
- `user-service.yaml`: `011da0f768acbf8f0c48f988e1dce81df532c5e79ba54aed77ab98be287965e8`

## 8. Source replacement and limitations
Replace 00 and 06 with supplied metadata-synchronized documents; add this report. Retain 01–04, inventory, RTM, YAML unchanged; review.py and validation_results.json evidence only. Approved integrated 05_database_design(1).md and 05_database_design.md (phần 2) were readable as indexed text but raw materialization denied; obtain originals from Library and rename integrated 05 to canonical name. Do not overwrite with old mounted 05 or pretend byte identity. No Project Sources mutation. Approved archive raw contents unverified. This report is consolidated handoff, not exhaustive reproduction of historical registers; retrieve originals for affected decisions. Source replacement remains conditional until user completes it.

## 9. Next authorized workflow
7.1 Implementation Readiness Assessment (Not Started): classify Ready for Planning / Conditional / Blocked / Verification Pending / Deferred; each blocker affected scope, resolution, acceptance evidence and prohibited implementation. G7-01 need not require all runtime tests before planning; no unconditional implementation of blocked paths. Present for approval before 7.2. Subsequent 7.2 foundation, 7.3 service/cross-service, 7.4 WBS, 7.5 testing/integration/deployment planning, 7.6 Codex handoff all Not Started. Phase 8 Not Started. Stop after handoff; no code or 7.1 execution.
