# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 06_api_design.md (nguồn gốc)

# CMS-API-001 — API Design v1.0

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

Status: Closed — Approved with Conditions (2026-11-26). Full release gate NOT PASS. Scope: phase 6 only.

## 1. Source precedence and scope
Use approved 00–05, DB-AM-ROOM-01 and DB-2026-11-26 amendments, then approved API decisions and targeted reconstruction records. Historical conflicting text is not normative. Four business services, 4 private databases, 16 tables, 36 canonical transactions, 4 circuit breakers and 4 workers retained. 56 inventory entries, 53 active (39 external, 14 internal), 3 deferred: US-AUTH-03, PS-AUTH-02, PS-ADM-03. No refund API, new service or endpoint.

## 2. API standards and access
REST JSON, /api/v1 and /internal/v1; internal traffic bypasses Gateway. Exact method/path allowlist, default deny; confirmed-orders route before Cinema admin showtimes. JWT RS256, owner checks even for ADMIN personal endpoints; admin monitoring separate. Internal X-Service-Token follows SEC-DEC01–08 (targeted D26 supersession); original D26 provenance remains incomplete. RFC9457 problem detail with code, timestamp, correlationId; no fake success/failure. Positive int64 IDs and VND, canonical UUID, UTC timestamps, strict request fields, extensible responses. Page content/page/size/totalElements/totalPages; bounds conditional. Deployment origins placeholders.

## 3. Normative contracts and traceability
Four accompanying YAML files are the machine-readable contracts retained under conditional approval; archive byte identity unverified. All four YAML files are amended working contracts; historical version identity is retained in the manifest. Booking and Payment rc2 encode approved conditional nullability rules: PROCESSING resolvedAt null, terminal attempt transaction ID and resolvedAt non-null; PENDING completedAt null, terminal completedAt non-null. No new state. See 06_api_design.md (phần 2) for every active method/path/operationId and 06_api_design.md (phần 3) for all 74 FR, including 60 Must Have. Mapping is inventory-level, not implementation or semantic acceptance evidence.

## 4. Coordination and payment invariants
Cinema owns schedule, guard, fence and operation admission. Booking owns inventory, orders and local coordination ledger. Existing identity/context first, no duplicate effects, no locks across HTTP. CREATE_BOOKING uses canonical UUID Idempotency-Key as operation ID; sorted distinct seat set 1–6; 201 new, 200 replay, 202 durable processing, 503 unknown; no hold reset. Actual UPDATE: CS08 → BK08 → CS09 → CS10 → BK09 → BK15 → CS12. Coordinated no-op omits BK09 and retains base version. CANCEL: CS08 → BK10 → CS09 → CS11 → BK11 → BK12 → CS12. RG-02 decision under lock before start, successful commit may follow start. No abort after cancellation block or Cinema mutation commit. No TTL release. Booking has no LOCAL_COMMITTED enum. D37/D38 are targeted supersessions under AM-07A-03/04. BK-INT-09 uses typed context and controlled minimal initialization under AM-07A-01/02; absent stale operation remains restricted.

Payment acceptance BK05 durable before HTTP; PS01 PENDING durable before PS02 completion; same attempt/context on recovery. Booking applies SUCCESS/FAILED atomically BK06/07. Unknown protects seats; no new attempt until definite FAILED and eligible. Query first, conditional same-attempt replay, max one query and one replay per cycle; no fallback on authentication/context/invalid response. Late SUCCESS after cancellation confirms historical order, BOOKED seats, invalid ticket; FAILED cancels/releases. Cancellation completion independent of reconciliation. No refund tracking. LatestPaymentAttempt local projection uses id/status/paymentTransactionId/acceptedAt/resolvedAt. Historical 6.9 error aliases reconciled under approved SRC-PW-DEC03: BK_IDEMPOTENCY_KEY_MISMATCH → BK_PAYMENT_CONTEXT_MISMATCH; BK_PAYMENT_ALREADY_SUCCEEDED, BK_ORDER_NOT_PAYABLE, BK_ORDER_EXPIRED, BK_SHOWTIME_BLOCKED → BK_ORDER_INVALID_STATE. All five mappings approved, HTTP 409 retained; runtime verification pending.

## 5. Resilience
CB01 Booking→Cinema, CB02 Cinema→Booking, CB03 Booking→Payment execute, CB04 query. Preserve approved timeout/budget and CB configurations in 04 and 6.10. No automatic retry; durable recovery, no inference of failure from timeout or NOT_FOUND. Gateway does not host business circuit breakers. No user JWT for recovery. Exact configuration and runtime verification pending.

## 6. Final review results
Executed review.py: 53 operations, 83 component schemas checked against JSON Schema 2020-12 metaschema, 538 local references resolved, 285 existing operation-level examples checked against associated schemas with format checker; unique API IDs and operationIds, required path parameters, internal security declarations, exact active method/path match to 6.3 inventory, shared coordination identity field schemas and payment immutable request/response echo schemas matched. No findings in these checks. This does not validate every possible payload or cross-service state transition. Full OpenAPI validator unavailable; no runtime tests. Missing examples not generated exhaustively. Overall Partial PASS.

## 7. Retained blockers and implementation restrictions
Preserve all API-ISSUE-01–68, TD-01–04, GAP-01–06, DBH-01–16, DB issues and conditional limits/collations. Historical APID originals missing remain missing; no invented recovery. Preserve APID-01–553 as historical/approved per respective records, D1–38, REC-BK, REC-PS, REC-CO and verification registers. Exact error applicability and Cinema–Booking external mapping not fully proven; historical D26 source identity, remaining JSON/schema compatibility and runtime evidence for approved no-op, Safe Abort, cutoff and recovery contracts, full OAS validation, detailed semantic RTM, exhaustive examples, concurrency/fault/performance and migration verification remain open. No unconditional implementation of affected paths. Phase 7 must explicitly plan resolution before implementation of blocked behavior. No runtime acceptance claim.

## 8. Release decision
Approved with Conditions for design baseline only, not full release PASS. Phase 7 In Progress; Source Recovery Completed with Conditions (SRE-DEC01–08, 2026-11-27). Phase 8 Not Started. See CMS-SR-001 for blockers and evidence. G7-01 Passed for Controlled Planning Only; Codex Authorization Not Granted. Working YAML amended under AM-07A; original Project Sources unchanged.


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


## AM-07A-08 — internal security synchronization
Internal 401 uses SYS_AUTHENTICATION_REQUIRED only; 403 uses SYS_ACCESS_DENIED only. External JWT errors remain unchanged. Internal authentication failure does not establish a terminal outcome or release protection. All 14 internal operations use the approved directional caller mapping.

## R5 — ERR-DEC04/06/07 applicability clarification
The following approved pre-CS10 UPDATE revalidation causes are confirmed in the original Cinema OpenAPI error catalog: CS_SHOWTIME_SCHEDULE_CONFLICT, CS_SHOWTIME_ALREADY_STARTED, CS_SHOWTIME_INVALID_STATE (409); CS_SHOWTIME_INVALID_MOVIE_REFERENCE, CS_SHOWTIME_INVALID_ROOM_REFERENCE, CS_SHOWTIME_START_TIME_INVALID, CS_SHOWTIME_BEFORE_RELEASE_DATE (422). They may be returned externally after confirmed safe abort with that persisted cause. They are not Booking durable REJECTED codes or ABORTED reason codes. CO_SAFE_ABORTED remains the canonical reason. No generalization to CREATE/CANCEL cause allowlists is authorized; remaining applicability stays restricted. CS_SHOWTIME_MOVIE_HIDDEN spelling confirmed in original Cinema YAML.


## Delegated transport contract — supersedes earlier budget TBD
07A-DD01 — Internal HTTP header X-Workflow-Budget-Ms (required, integer 1–4000). At workflow entry establish a 4000ms monotonic deadline; each independent worker cycle starts its own budget. Before each call send floor(min(call cap, remaining minus 100ms)); do not call if nonpositive. Receiver starts a local deadline from received budget, never resets to 4000ms; caller enforces its own total deadline including transit. This is a relative budget, not a synchronized global deadline; network transit may outlive caller timeout. Missing/invalid/duplicate header: 400 SYS_INVALID_REQUEST; no admission. Gateway strips external copies. Header is transport metadata, never durable context or idempotency identity. No retry, timeout is not rollback; recovery uses existing durable operation. Runtime enforcement pending.


---

# Phần 2 — 06_api_inventory.md (nguồn gốc)

# Active API inventory

| API ID | Service | Method | Path | operationId |
|---|---|---|---|---|
| API-US-PUB-01 | user | POST | /api/v1/auth/register | registerUser |
| API-US-PUB-02 | user | POST | /api/v1/auth/login | loginUser |
| API-US-AUTH-01 | user | GET | /api/v1/users/me | getCurrentUserProfile |
| API-US-AUTH-02 | user | PUT | /api/v1/users/me | updateCurrentUserProfile |
| API-US-ADM-01 | user | GET | /api/v1/admin/users | listUsers |
| API-CS-PUB-01 | cinema | GET | /api/v1/movies | getPublicMovies |
| API-CS-PUB-02 | cinema | GET | /api/v1/movies/{movieId} | getPublicMovie |
| API-CS-ADM-01 | cinema | POST | /api/v1/admin/movies | createMovie |
| API-CS-ADM-04 | cinema | GET | /api/v1/admin/movies | getAdminMovies |
| API-CS-ADM-02 | cinema | PUT | /api/v1/admin/movies/{movieId} | updateMovie |
| API-CS-ADM-05 | cinema | GET | /api/v1/admin/movies/{movieId} | getAdminMovie |
| API-CS-ADM-03 | cinema | POST | /api/v1/admin/movies/{movieId}/hide | hideMovie |
| API-CS-ADM-06 | cinema | GET | /api/v1/admin/genres | getAdminGenres |
| API-CS-ADM-07 | cinema | POST | /api/v1/admin/genres | createGenre |
| API-CS-ADM-08 | cinema | PUT | /api/v1/admin/genres/{genreId} | updateGenre |
| API-CS-ADM-09 | cinema | DELETE | /api/v1/admin/genres/{genreId} | deleteGenre |
| API-CS-ADM-10 | cinema | POST | /api/v1/admin/rooms | createRoom |
| API-CS-ADM-12 | cinema | GET | /api/v1/admin/rooms | getAdminRooms |
| API-CS-ADM-11 | cinema | PUT | /api/v1/admin/rooms/{roomId} | updateRoom |
| API-CS-ADM-13 | cinema | GET | /api/v1/admin/rooms/{roomId}/seats | getRoomPhysicalSeats |
| API-CS-PUB-03 | cinema | GET | /api/v1/showtimes | getPublicShowtimes |
| API-CS-ADM-14 | cinema | POST | /api/v1/admin/showtimes | createShowtime |
| API-CS-ADM-18 | cinema | GET | /api/v1/admin/showtimes | getAdminShowtimes |
| API-CS-ADM-15 | cinema | PUT | /api/v1/admin/showtimes/{showtimeId} | updateShowtime |
| API-CS-ADM-16 | cinema | POST | /api/v1/admin/showtimes/{showtimeId}/publish | publishShowtime |
| API-CS-ADM-17 | cinema | POST | /api/v1/admin/showtimes/{showtimeId}/cancel | cancelShowtime |
| API-CS-INT-01 | cinema | GET | /internal/v1/showtimes/{showtimeId}/booking-context | getBookingContext |
| API-CS-INT-02 | cinema | POST | /internal/v1/showtimes/{showtimeId}/booking-operations | submitBookingOperation |
| API-CS-INT-03 | cinema | GET | /internal/v1/coordination-operations/{operationId} | getCoordinationOperation |
| API-BK-AUTH-01 | booking | GET | /api/v1/showtimes/{showtimeId}/seats | getShowtimeSeats |
| API-BK-AUTH-02 | booking | POST | /api/v1/booking-orders | createBookingOrder |
| API-BK-AUTH-03 | booking | GET | /api/v1/booking-orders | getPersonalBookingOrders |
| API-BK-AUTH-04 | booking | GET | /api/v1/booking-orders/{orderId} | getBookingOrderDetail |
| API-BK-AUTH-05 | booking | POST | /api/v1/booking-orders/{orderId}/cancel | cancelBookingOrder |
| API-BK-AUTH-06 | booking | GET | /api/v1/booking-orders/{orderId}/ticket | getBookingTicket |
| API-BK-AUTH-07 | booking | POST | /api/v1/booking-orders/{orderId}/payments | initiatePayment |
| API-BK-ADM-01 | booking | GET | /api/v1/admin/booking-orders | getAdminBookingOrders |
| API-BK-ADM-02 | booking | GET | /api/v1/admin/booking-orders/{orderId} | getAdminBookingOrderDetail |
| API-BK-ADM-03 | booking | GET | /api/v1/admin/showtimes/{showtimeId}/confirmed-orders | getConfirmedOrdersForShowtime |
| API-BK-INT-01 | booking | POST | /internal/v1/showtimes/{showtimeId}/booking-operations | executeBookingOperation |
| API-BK-INT-02 | booking | POST | /internal/v1/showtimes/{showtimeId}/mutation-blocks | establishMutationBlock |
| API-BK-INT-03 | booking | POST | /internal/v1/showtimes/{showtimeId}/schedule-sync | synchronizeShowtimeSchedule |
| API-BK-INT-04 | booking | POST | /internal/v1/showtimes/{showtimeId}/mutation-completion | completeShowtimeMutation |
| API-BK-INT-05 | booking | POST | /internal/v1/showtimes/{showtimeId}/cancellation-blocks | establishCancellationBlock |
| API-BK-INT-06 | booking | POST | /internal/v1/showtimes/{showtimeId}/cancellation-processing | processShowtimeCancellation |
| API-BK-INT-07 | booking | POST | /internal/v1/showtimes/{showtimeId}/cancellation-completion | completeShowtimeCancellation |
| API-BK-INT-08 | booking | GET | /internal/v1/coordination-operations/{operationId} | getBookingCoordinationOperation |
| API-BK-INT-09 | booking | POST | /internal/v1/coordination-operations/{operationId}/abort | abortBookingCoordinationOperation |
| API-PS-AUTH-01 | payment | GET | /api/v1/payment-transactions/{transactionId} | getPersonalPaymentTransaction |
| API-PS-ADM-01 | payment | GET | /api/v1/admin/payment-transactions | getAdminPaymentTransactions |
| API-PS-ADM-02 | payment | GET | /api/v1/admin/payment-transactions/{transactionId} | getAdminPaymentTransaction |
| API-PS-INT-01 | payment | POST | /internal/v1/payment-transactions | executePayment |
| API-PS-INT-02 | payment | GET | /internal/v1/payment-transactions/by-attempt/{paymentAttemptId} | getPaymentByAttempt |
## AM-07A exact access matrix
| Service | Method | Path | operationId | Access |
|---|---|---|---|---|---|
| booking | GET | /api/v1/showtimes/{showtimeId}/seats | getShowtimeSeats | AUTHENTICATED/PERSONAL |
| booking | POST | /api/v1/booking-orders | createBookingOrder | AUTHENTICATED/PERSONAL |
| booking | GET | /api/v1/booking-orders | getPersonalBookingOrders | AUTHENTICATED/PERSONAL |
| booking | GET | /api/v1/booking-orders/{orderId} | getBookingOrderDetail | AUTHENTICATED/PERSONAL |
| booking | POST | /api/v1/booking-orders/{orderId}/cancel | cancelBookingOrder | AUTHENTICATED/PERSONAL |
| booking | GET | /api/v1/booking-orders/{orderId}/ticket | getBookingTicket | AUTHENTICATED/PERSONAL |
| booking | POST | /api/v1/booking-orders/{orderId}/payments | initiatePayment | AUTHENTICATED/PERSONAL |
| booking | GET | /api/v1/admin/booking-orders | getAdminBookingOrders | ADMIN |
| booking | GET | /api/v1/admin/booking-orders/{orderId} | getAdminBookingOrderDetail | ADMIN |
| booking | GET | /api/v1/admin/showtimes/{showtimeId}/confirmed-orders | getConfirmedOrdersForShowtime | ADMIN |
| booking | POST | /internal/v1/showtimes/{showtimeId}/booking-operations | executeBookingOperation | SVC-C02 |
| booking | POST | /internal/v1/showtimes/{showtimeId}/mutation-blocks | establishMutationBlock | SVC-C02 |
| booking | POST | /internal/v1/showtimes/{showtimeId}/schedule-sync | synchronizeShowtimeSchedule | SVC-C02 |
| booking | POST | /internal/v1/showtimes/{showtimeId}/mutation-completion | completeShowtimeMutation | SVC-C02 |
| booking | POST | /internal/v1/showtimes/{showtimeId}/cancellation-blocks | establishCancellationBlock | SVC-C02 |
| booking | POST | /internal/v1/showtimes/{showtimeId}/cancellation-processing | processShowtimeCancellation | SVC-C02 |
| booking | POST | /internal/v1/showtimes/{showtimeId}/cancellation-completion | completeShowtimeCancellation | SVC-C02 |
| booking | GET | /internal/v1/coordination-operations/{operationId} | getBookingCoordinationOperation | SVC-C02 |
| booking | POST | /internal/v1/coordination-operations/{operationId}/abort | abortBookingCoordinationOperation | SVC-C02 |
| cinema | GET | /api/v1/movies | getPublicMovies | PUBLIC |
| cinema | GET | /api/v1/movies/{movieId} | getPublicMovie | PUBLIC |
| cinema | POST | /api/v1/admin/movies | createMovie | ADMIN |
| cinema | GET | /api/v1/admin/movies | getAdminMovies | ADMIN |
| cinema | PUT | /api/v1/admin/movies/{movieId} | updateMovie | ADMIN |
| cinema | GET | /api/v1/admin/movies/{movieId} | getAdminMovie | ADMIN |
| cinema | POST | /api/v1/admin/movies/{movieId}/hide | hideMovie | ADMIN |
| cinema | GET | /api/v1/admin/genres | getAdminGenres | ADMIN |
| cinema | POST | /api/v1/admin/genres | createGenre | ADMIN |
| cinema | PUT | /api/v1/admin/genres/{genreId} | updateGenre | ADMIN |
| cinema | DELETE | /api/v1/admin/genres/{genreId} | deleteGenre | ADMIN |
| cinema | POST | /api/v1/admin/rooms | createRoom | ADMIN |
| cinema | GET | /api/v1/admin/rooms | getAdminRooms | ADMIN |
| cinema | PUT | /api/v1/admin/rooms/{roomId} | updateRoom | ADMIN |
| cinema | GET | /api/v1/admin/rooms/{roomId}/seats | getRoomPhysicalSeats | ADMIN |
| cinema | GET | /api/v1/showtimes | getPublicShowtimes | PUBLIC |
| cinema | POST | /api/v1/admin/showtimes | createShowtime | ADMIN |
| cinema | GET | /api/v1/admin/showtimes | getAdminShowtimes | ADMIN |
| cinema | PUT | /api/v1/admin/showtimes/{showtimeId} | updateShowtime | ADMIN |
| cinema | POST | /api/v1/admin/showtimes/{showtimeId}/publish | publishShowtime | ADMIN |
| cinema | POST | /api/v1/admin/showtimes/{showtimeId}/cancel | cancelShowtime | ADMIN |
| cinema | GET | /internal/v1/showtimes/{showtimeId}/booking-context | getBookingContext | SVC-C01 |
| cinema | POST | /internal/v1/showtimes/{showtimeId}/booking-operations | submitBookingOperation | SVC-C01 |
| cinema | GET | /internal/v1/coordination-operations/{operationId} | getCoordinationOperation | SVC-C01 |
| payment | GET | /api/v1/payment-transactions/{transactionId} | getPersonalPaymentTransaction | AUTHENTICATED/PERSONAL |
| payment | GET | /api/v1/admin/payment-transactions | getAdminPaymentTransactions | ADMIN |
| payment | GET | /api/v1/admin/payment-transactions/{transactionId} | getAdminPaymentTransaction | ADMIN |
| payment | POST | /internal/v1/payment-transactions | executePayment | SVC-C03 |
| payment | GET | /internal/v1/payment-transactions/by-attempt/{paymentAttemptId} | getPaymentByAttempt | SVC-C03 |
| user | POST | /api/v1/auth/register | registerUser | PUBLIC |
| user | POST | /api/v1/auth/login | loginUser | PUBLIC |
| user | GET | /api/v1/users/me | getCurrentUserProfile | AUTHENTICATED/PERSONAL |
| user | PUT | /api/v1/users/me | updateCurrentUserProfile | AUTHENTICATED/PERSONAL |
| user | GET | /api/v1/admin/users | listUsers | ADMIN |


---

# Phần 3 — 06_requirements_traceability.md (nguồn gốc)

# Requirements Traceability Matrix — 6.11.7
Source: 03 SRS FR catalog; 6.3 §14 mapping. Inventory-level only; no acceptance tests executed. Deferred decisions override historical mapping.
| FR | Name | Priority | API / mechanism | Status |
|---|---|---|---|---|
| FR-US-01 | Đăng ký tài khoản | M | US-PUB-01 | Mapped — Not Executed |
| FR-US-02 | Đăng nhập | M | US-PUB-02 | Mapped — Not Executed |
| FR-US-03 | Xác thực người dùng | M | JWT Validation | Mapped — Not Executed |
| FR-US-04 | Phân quyền | M | RBAC, Ownership | Mapped — Not Executed |
| FR-US-05 | Xem hồ sơ cá nhân | M | US-AUTH-01 | Mapped — Not Executed |
| FR-US-06 | Cập nhật hồ sơ | S | US-AUTH-02 | Optional / conditional |
| FR-US-07 | Xem danh sách người dùng | M | US-ADM-01 | Mapped — Not Executed |
| FR-US-08 | Khóa/mở khóa tài khoản | S | Deferred | Deferred |
| FR-US-09 | Đổi mật khẩu | S | US-AUTH-03 (not in active YAML) | Deferred |
| FR-US-10 | Khôi phục mật khẩu | C | Deferred — Could | Deferred |
| FR-CS-01 | Thêm phim | M | CS-ADM-01 | Mapped — Not Executed |
| FR-CS-02 | Cập nhật phim | M | CS-ADM-02 | Mapped — Not Executed |
| FR-CS-03 | Ngừng hiển thị phim | M | CS-ADM-03 | Mapped — Not Executed |
| FR-CS-04 | Danh sách phim | M | CS-PUB-01, CS-ADM-04 | Mapped — Not Executed |
| FR-CS-05 | Chi tiết phim | M | CS-PUB-02, CS-ADM-05 | Mapped — Not Executed |
| FR-CS-06 | Tìm kiếm phim | M | Keyword filter | Mapped — Not Executed |
| FR-CS-07 | Quản lý thể loại | M | CS-ADM-06–09 | Mapped — Not Executed |
| FR-CS-08 | Phân loại phim | M | CS-PUB-01, derived classification | Mapped — Not Executed |
| FR-CS-09 | Lọc phim theo thể loại | S | Genre filter — Should | Optional / conditional |
| FR-CS-10 | Trailer phim | C | Deferred — Could | Deferred |
| FR-CS-12 | Tạo phòng chiếu | M | CS-ADM-10 | Mapped — Not Executed |
| FR-CS-13 | Cập nhật phòng | M | CS-ADM-11 | Mapped — Not Executed |
| FR-CS-14 | Danh sách phòng | M | CS-ADM-12 | Mapped — Not Executed |
| FR-CS-15 | Tạo sơ đồ ghế | M | CS-ADM-10/11, BL | Mapped — Not Executed |
| FR-CS-16 | Xem sơ đồ ghế | M | CS-ADM-13 | Mapped — Not Executed |
| FR-CS-17 | Trạng thái hoạt động phòng | S | Deferred | Deferred |
| FR-CS-21 | Tạo suất chiếu | M | CS-ADM-14/16 | Mapped — Not Executed |
| FR-CS-22 | Cập nhật suất chiếu | M | CS-ADM-15, Coordination | Mapped — Not Executed |
| FR-CS-23 | Hủy suất chiếu | M | CS-ADM-17, Coordination, BK-ADM-03 | Mapped — Not Executed |
| FR-CS-24 | Danh sách suất chiếu | M | CS-PUB-03, CS-ADM-18 | Mapped — Not Executed |
| FR-CS-25 | Kiểm tra xung đột lịch | M | Transaction Validation | Mapped — Not Executed |
| FR-CS-26 | Quản lý giá vé | M | CS-ADM-14/15/16 | Mapped — Not Executed |
| FR-CS-27 | Tra cứu suất chiếu | M | CS-PUB-03, query filters | Mapped — Not Executed |
| FR-CS-28 | Lọc lịch theo phòng | S | CS-ADM-18, room filter | Optional / conditional |
| FR-CS-29 | Lịch dạng Calendar | C | CS-ADM-18, Calendar UI | Optional / conditional |
| FR-BS-01 | Xem tình trạng ghế | M | BK-AUTH-01 | Mapped — Not Executed |
| FR-BS-02 | Chọn ghế | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-03 | Kiểm tra suất | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-04 | Kiểm tra ghế | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-05 | Chống đặt trùng | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-06 | Giữ ghế | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-07 | Tính tổng tiền | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-08 | Tạo đơn | M | BK-AUTH-02, Cinema Coordination | Mapped — Not Executed |
| FR-BS-09 | Xác nhận đơn | M | Payment Result Application | Mapped — Not Executed |
| FR-BS-10 | Hủy đơn | M | BK-AUTH-05 | Mapped — Not Executed |
| FR-BS-11 | Xử lý hết hạn | M | WRK-01 | Mapped — Not Executed |
| FR-BS-12 | Giải phóng ghế | M | BK-AUTH-05, WRK-01/02, Cancellation Processing | Mapped — Not Executed |
| FR-BS-13 | Lịch sử đặt vé | M | BK-AUTH-03 | Mapped — Not Executed |
| FR-BS-14 | Chi tiết đơn | M | BK-AUTH-04, BK-ADM-02 | Mapped — Not Executed |
| FR-BS-15 | Vé điện tử | M | Ticket Creation, BK-AUTH-06 | Mapped — Not Executed |
| FR-BS-16 | Quản lý đơn | M | BK-ADM-01 | Mapped — Not Executed |
| FR-BS-17 | Lọc đơn theo trạng thái | S | Status filter | Optional / conditional |
| FR-BS-19 | Gửi vé qua email | C | Deferred — Could | Deferred |
| FR-PS-01 | Tiếp nhận thanh toán | M | BK-AUTH-07 | Mapped — Not Executed |
| FR-PS-02 | Kiểm tra đơn | M | Booking Acceptance Validation | Mapped — Not Executed |
| FR-PS-03 | Kiểm tra số tiền | M | Booking/Payment Context Validation | Mapped — Not Executed |
| FR-PS-04 | Tạo giao dịch | M | PS-INT-01 | Mapped — Not Executed |
| FR-PS-05 | Mô phỏng thành công | M | PS-INT-01, WRK-04 | Mapped — Not Executed |
| FR-PS-06 | Mô phỏng thất bại | M | PS-INT-01, WRK-04 | Mapped — Not Executed |
| FR-PS-07 | Trạng thái giao dịch | M | PS-INT-02, PS-AUTH-01 | Mapped — Not Executed |
| FR-PS-08 | Cung cấp kết quả | M | PS-INT-01/02, WRK-02 | Mapped — Not Executed |
| FR-PS-09 | Chống thanh toán trùng | M | Idempotency, Unique Constraint | Mapped — Not Executed |
| FR-PS-10 | Thử lại thanh toán | M | BK-AUTH-07, Eligibility Validation | Mapped — Not Executed |
| FR-PS-11 | Chi tiết giao dịch | M | PS-AUTH-01, PS-ADM-02 | Mapped — Not Executed |
| FR-PS-12 | Quản lý giao dịch | M | PS-ADM-01 | Mapped — Not Executed |
| FR-PS-13 | Lịch sử thanh toán | S | PS-AUTH-02 (not in active YAML) | Deferred |
| FR-PS-14 | Thống kê doanh thu | C | PS-ADM-03 (not in active YAML) | Deferred |
| FR-SYS-01 | Khởi tạo ADMIN | M | ADMIN Initialization | Mapped — Not Executed |
| FR-SYS-02 | Đối chiếu thanh toán | M | WRK-02/04, Payment Internal API | Mapped — Not Executed |
| FR-SYS-03 | Bảo vệ tính nhất quán | M | Transactions, Constraints, Coordination, Recovery | Mapped — Not Executed |
| FR-SYS-04 | Thông báo lỗi nghiệp vụ | M | APIS-10–12, Error Handling | Mapped — Not Executed |
| FR-SYS-05 | Customer Portal | M | Customer Portal | Mapped — Not Executed |
| FR-SYS-06 | Admin Portal | M | Admin Portal | Mapped — Not Executed |
| FR-SYS-07 | Dashboard | C | Deferred Dashboard — Could | Deferred |


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.
BR-DEC01–08, VER-DEC01–06: retain 16 blockers, 74 FR (60/8/6), 4 services/DB,16 tables,36 TX,53 active API (39/14),3 deferred,4 CB/worker. Reuse 107 acceptance criteria, IRA-SV01–14/RV01–16, TC-CO-V01–49 and room V01–32. Read-only OAS validator separate from historical review.py; fingerprint input/output, no mutation. Semantic RTM FR→rule→API/mechanism→TX→criterion→evidence; missing links explicit, no invented historical IDs. Deduplicate execution not criteria. SIC01–10/IRA-DEP01–22 scoped prerequisites; runtime after authorized implementation. Evidence version/environment/expected/actual/status; no inherited automatic PASS. G7-01 controlled planning only; full gate not passed; Codex not granted.

Semantic audit pending: existing 74 rows retained; no unverified per-FR links added.


## Targeted semantic RTM extension — partial, not audited

| FR | Decision authority | TX/mechanism | Verification groups | Status |
|---|---|---|---|---|
| FR-US-03 | GW-DEC04 | JWT validation | IRA-RV12 | Not Executed; semantic audit pending |
| FR-US-04 | GW-DEC03–06 | RBAC/ownership | IRA-RV12/13 | Not Executed; semantic audit pending |
| FR-CS-13 | DB-AM-ROOM-01 | CS05 | IRA-RV05 | Not Executed; semantic audit pending |
| FR-CS-22 | MUT-DEC01–08 | CS08–12/BK08/09/13/15 | IRA-RV06/08 | Not Executed; semantic audit pending |
| FR-BS-05 | TC-CO-DEC20–24 | BK02 | IRA-RV03/04 | Not Executed; semantic audit pending |
| FR-BS-06 | CUT-DEC01–06 | BK02 | IRA-RV04/07 | Not Executed; semantic audit pending |
| FR-BS-14 | PAY-DEC01–03; CMP-DEC04 | Local projection | IRA-SV09/RV16 | Not Executed; semantic audit pending |
| FR-SYS-02 | REC-DEC01–08 | WRK02/04 | IRA-RV10/11 | Not Executed; semantic audit pending |
| FR-SYS-03 | TC-CO-DEC01–24 | Coordination | IRA-RV03/08 | Not Executed; semantic audit pending |

All other original FR rows retained; rule-level and criterion-level audit remains pending. No historical criterion IDs reconstructed.

## SRS acceptance input — all 74 FR (not semantic audit PASS)

| FR | SRS acceptance condition | Verification |
|---|---|---|
| FR-US-01 | Đăng ký hợp lệ tạo đúng một tài khoản CUSTOMER; email trùng hoặc dữ liệu không hợp lệ bị từ chối; không thể tự cấp quyền ADMIN. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-02 | Thông tin hợp lệ cho phép đăng nhập; thông tin sai bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-03 | Yêu cầu chưa xác thực hoặc xác thực không còn hợp lệ không thể thực hiện chức năng được bảo vệ. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-04 | CUSTOMER không thể thực hiện chức năng quản trị; người dùng không thể sửa hoặc giao dịch trên đơn của người khác. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-05 | Người dùng xem được hồ sơ của mình; không trả về mật khẩu. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-06 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-07 | ADMIN xem được danh sách người dùng; CUSTOMER và Guest bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-08 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-09 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-US-10 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-01 | Phim hợp lệ được tạo thành công; dữ liệu không hợp lệ hoặc truy cập trái quyền bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-02 | Thay đổi hợp lệ được lưu; thay đổi thời lượng gây sai lệch lịch chiếu bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-03 | Phim đủ điều kiện không còn xuất hiện trong danh sách công khai; phim còn suất tương lai chưa xử lý không được ẩn. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-04 | Guest và Customer xem được phim công khai; ADMIN truy xuất được thông tin cần thiết để quản lý. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-05 | Hiển thị đúng phim được chọn; không trả về phim trái quyền truy cập. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-06 | Trả về phim phù hợp với từ khóa; không có kết quả thì hiển thị danh sách rỗng. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-07 | Quản lý được thể loại; không xóa thể loại đang được phim sử dụng. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-08 | Phim được phân nhóm đúng theo quy tắc đang chiếu/sắp chiếu sẽ được chốt tại bước 3.5. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-09 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-10 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-12 | Phòng và sơ đồ ghế được tạo đầy đủ; không tồn tại phòng tạo dở dang do lỗi tạo ghế. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-13 | Thay đổi hợp lệ được lưu; sửa cấu trúc ghế của phòng đã từng có suất bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-14 | ADMIN xem được danh sách phòng và thông tin sức chứa. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-15 | Phòng có R hàng và C cột phải tạo đúng R × C ghế, không trùng mã ghế trong phòng. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-16 | Hiển thị đúng cấu trúc ghế của phòng được chọn. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-17 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-21 | Suất có phim, phòng, thời gian và giá hợp lệ được tạo thành công. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-22 | Suất chưa có đơn được cập nhật nếu hợp lệ; suất đã từng phát sinh đơn không được sửa. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-23 | Suất đủ điều kiện được hủy kể cả có đơn; vé mất hiệu lực và ADMIN xem được danh sách cần hoàn tiền. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-24 | Người dùng xem được các suất thuộc phạm vi quyền hạn của mình. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-25 | Suất chồng lấn cùng phòng bị từ chối, kể cả khi có nhiều yêu cầu tạo hoặc cập nhật đồng thời. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-26 | Các ghế thường thuộc cùng suất sử dụng chung một mức giá. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-27 | Kết quả tra cứu phù hợp với phim và ngày được chọn. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-28 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-CS-29 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-01 | Hiển thị đúng trạng thái ghế của suất được chọn; không mặc định ghế khả dụng khi không xác minh được dữ liệu. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-02 | Chấp nhận 1–6 ghế; từ chối yêu cầu có 0 hoặc hơn 6 ghế. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-03 | Từ chối tạo đơn nếu suất không hợp lệ hoặc không thể xác minh. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-04 | Từ chối ghế không thuộc phòng, ghế trùng trong yêu cầu hoặc ghế không khả dụng. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-05 | Nhiều yêu cầu đồng thời cho cùng ghế không thể cùng thành công. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-06 | Ghế được giữ với thời hạn thông thường đúng 5 phút kể từ khi tạo đơn thành công. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-07 | Tổng tiền được xác định từ giá vé chính thức, không phụ thuộc giá do người dùng tự cung cấp. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-08 | Tạo thành công toàn bộ đơn và ghế hoặc không tạo đơn, không giữ ghế dở dang. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-09 | Chỉ kết quả thanh toán thành công hợp lệ mới xác nhận được đơn; xử lý lặp kết quả không tạo thêm vé. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-10 | Chủ sở hữu hủy được đơn đủ điều kiện; đơn đã thanh toán hoặc chưa rõ kết quả không được hủy. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-11 | Đơn hết hạn không được bắt đầu giao dịch thanh toán mới. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-12 | Ghế được giải phóng đúng điều kiện; không giải phóng ghế BOOKED hoặc ghế đang cần bảo vệ do thanh toán chưa rõ. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-13 | Người dùng xem được các đơn thuộc tài khoản của mình. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-14 | Chi tiết đơn chính xác và được kiểm tra quyền truy cập. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-15 | Mỗi đơn xác nhận có một mã vé; đơn chưa xác nhận hoặc suất bị hủy/chặn hủy không có vé hợp lệ. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-16 | ADMIN xem được danh sách toàn bộ đơn; người không có quyền bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-17 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-BS-19 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-01 | Chủ sở hữu gửi được yêu cầu thanh toán; yêu cầu thanh toán thay tài khoản khác bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-02 | Đơn đã hủy, hết hạn hoặc không đủ điều kiện không được bắt đầu giao dịch mới. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-03 | Số tiền không khớp với tổng tiền chính thức bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-04 | Mỗi lần thanh toán mới được chấp nhận có thông tin giao dịch định danh riêng. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-05 | Kết quả thành công được ghi nhận và có thể được xác minh lại. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-06 | Kết quả thất bại được ghi nhận; không dẫn đến xác nhận đơn hoặc phát hành vé. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-07 | Lỗi giao tiếp không bị coi mặc định là giao dịch thất bại. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-08 | Booking có thể nhận hoặc xác minh kết quả thanh toán hợp lệ, kể cả sau lỗi giao tiếp. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-09 | Không tồn tại hai giao dịch thành công cho cùng một đơn. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-10 | Chỉ thử lại khi lần trước thất bại xác định và đơn còn hợp lệ; thời hạn giữ ghế không được đặt lại. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-11 | Chủ sở hữu và ADMIN được xem chi tiết giao dịch theo quyền hạn. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-12 | ADMIN xem được toàn bộ giao dịch; người không có quyền bị từ chối. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-13 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-PS-14 | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-01 | Có thể sử dụng tài khoản ADMIN hợp lệ sau khi khởi tạo hệ thống. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-02 | Sau khi dịch vụ phụ thuộc phục hồi và kết quả giao dịch có thể được xác minh, đơn được xử lý đúng với kết quả đó. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-03 | Lỗi dịch vụ không dẫn đến đặt trùng ghế, thanh toán thành công trùng hoặc phát hành vé sai. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-04 | Người dùng nhận được thông báo phù hợp khi yêu cầu thành công, không hợp lệ hoặc không thể hoàn thành. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-05 | Customer Portal hỗ trợ các chức năng bắt buộc của Guest và nghiệp vụ đặt vé cá nhân. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-06 | Admin Portal hỗ trợ các chức năng quản trị bắt buộc và cho phép ADMIN truy cập nghiệp vụ đặt vé cá nhân. | Not Executed; rule/TX/criterion links subject to VAL-R02 |
| FR-SYS-07 | Nếu được triển khai, số liệu Dashboard phản ánh đúng dữ liệu nghiệp vụ tương ứng. | Not Executed; rule/TX/criterion links subject to VAL-R02 |

## R4 semantic candidate links (non-normative audit inputs; review pending)

Existing inventory and acceptance inputs remain authoritative; these links are candidate audit inputs from SRS BR catalog and 05 section 6, not a completed VAL-R02 audit. Group references are not individual acceptance IDs.

| FR | BR | TX/mechanism | Verification group |
|---|---|---|---|
| FR-US-01 | BR-US-02/03/11–14/17 | US01 | IRA-RV03/12/16 |
| FR-US-02 | BR-US-01/18 | JWT authentication (read) | IRA-RV12/16 |
| FR-US-05 | BR-US-05/06 | Owner profile read | IRA-RV12/16 |
| FR-US-06 | BR-US-10/13/14 | US02 | IRA-RV12/16 |
| FR-US-07 | BR-US-09 | Admin read | IRA-RV12/16 |
| FR-CS-01 | BR-MOV-01–06 | CS01 | IRA-RV03/16 |
| FR-CS-02 | BR-MOV-01–06/09 | CS02 | IRA-RV03/06 |
| FR-CS-03 | BR-MOV-01/10–12 | CS02 (movie update boundary; exact hide mapping review) | IRA-RV06/16 |
| FR-CS-07 | BR-MOV-07/08 | CS03 | IRA-RV03/16 |
| FR-CS-08 | BR-MOV-13–16 | Derived read | IRA-RV16 |
| FR-CS-12 | BR-ROOM-02–08/11 | CS04 | IRA-RV03/05 |
| FR-CS-15 | BR-ROOM-04–09/11 | CS04/05 | IRA-RV03/05 |
| FR-CS-21 | BR-SHOW-01–08/12/16/17/20 | CS06/07 | IRA-RV06 |
| FR-CS-23 | BR-SHOW-10/11/14/19; BR-TKT-01; BR-PAY-11 | CS08/09/11/12; BK10–12 | IRA-RV07/08/16 |
| FR-CS-25 | BR-SHOW-05/06/15/20 | CS06/07/10 | IRA-RV06 |
| FR-CS-26 | BR-SHOW-07/08 | CS06/07/10 | IRA-RV16 |
| FR-BS-01 | BR-ROOM-10; BR-SYS-03 | BK01; local projection | IRA-RV03/16 |
| FR-BS-02 | BR-BK-02/04 | BK02 | IRA-RV04/16 |
| FR-BS-03 | BR-BK-11; BR-SHOW-21/23 | CS08; BK02 | IRA-RV07/08 |
| FR-BS-04 | BR-BK-03–06 | BK02 | IRA-RV04 |
| FR-BS-07 | BR-BK-09/10 | BK02 | IRA-RV03/16 |
| FR-BS-08 | BR-BK-07 | BK02 | IRA-RV03 |
| FR-BS-09 | BR-BK-21; BR-PAY-25/26 | BK06 | IRA-RV03/09/10 |
| FR-BS-10 | BR-BK-26–30 | BK03 | IRA-RV03/07 |
| FR-BS-11 | BR-BK-14/18 | BK04/05 | IRA-RV07/11 |
| FR-BS-12 | BR-BK-15–17/22/23 | BK03/04/07/11 | IRA-RV03/10/11 |
| FR-BS-15 | BR-TKT-01–05/08 | BK06; ticket projection | IRA-RV09/16 |
| FR-PS-01 | BR-PAY-02; BR-US-07 | BK05 | IRA-RV12 |
| FR-PS-02 | BR-PAY-03; BR-BK-14/18 | BK05 | IRA-RV07 |
| FR-PS-03 | BR-PAY-04/27 | BK05; PS01 | IRA-RV03/09 |
| FR-PS-04 | BR-PAY-05/13/17 | PS01 | IRA-RV09 |
| FR-PS-05 | BR-PAY-14/16/25 | PS02; BK06 | IRA-RV09/10 |
| FR-PS-06 | BR-PAY-15/16; BR-BK-22/23 | PS02; BK07 | IRA-RV10 |
| FR-PS-07 | BR-PAY-18/21; BR-SYS-02 | BK14; CB03/04 | IRA-RV10/14 |
| FR-PS-08 | BR-PAY-20/22/23/25/27 | BK06/07/14; PS01/02/03 | IRA-RV10/11 |
| FR-PS-09 | BR-PAY-08/12/26 | BK05/06; PS01/02 | IRA-RV09 |
| FR-PS-10 | BR-PAY-09/10/17; BR-BK-13 | BK05 | IRA-RV07/09 |
| FR-SYS-01 | BR-US-04 | US04 | IRA-RV16 |

## R5 traceability disposition
IRA-RV01–16 are verification groups, not individual acceptance criteria. Their original definitions are in 07_implementation_readiness.md (phần 2). Candidate mappings above must not be treated as verified coverage. Read-only mechanisms may use TX N/A with explicit rationale; do not assign a write TX merely to fill a cell. Deferred FR retain deferred status. Evidence remains Not Executed. VAL-R02 semantic audit remains pending; no claim of full semantic coverage.

## Source crosswalk supplement
See 07A_blocker_resolution.md (phần 6): 74 FR, 59 with literal BR references, 19 with literal AC references; ranges and semantic links remain incomplete. No VAL-R02 PASS.
