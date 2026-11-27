# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 05_database_design.md (nguồn gốc)

# Database Design — CMS-DB-001 v1.0 + DB-AM-ROOM-01

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

**Closed — Approved with Conditions — 2026-11-26.** Các bước 5.1–5.10 đã được người dùng duyệt. Release Gate đầy đủ chưa PASS. Đây là bản hợp nhất từ nội dung truy xuất được; các chi tiết không truy xuất đủ được đánh dấu TBD, không coi là thay đổi quyết định đã duyệt. Không phải DDL hay mã nguồn. Nguồn: 00–04 và quyết định giai đoạn 5.

## 1. Principles and requirements
MySQL 8.4 LTS, InnoDB, một server bốn database và bốn tài khoản riêng; không cross-database FK/join, shared table, XA. Java Long cho BIGINT signed, UUID CHAR(36), Instant UTC DATETIME(6), tiền VND BIGINT nguyên dương. READ COMMITTED, pessimistic write lock, Flyway quản lý schema, Hibernate validate, không auto-update schema. Enum String, không ordinal. DBP-01–15: private ownership, authoritative source, simplicity, MVP first, integrity, local FK, local atomicity, concurrency, explicit states, idempotency, recovery, history, security, query-driven indexes, traceability. Không thêm refund, job queue, broker, Redis.

| DBR | Coverage |
|---|---|
|01–06|Ownership, local ACID, stable IDs, constraints, migrations|
|07–11|User identity, unique normalized email, BCrypt, role, owner ID|
|12–19|Movie/genre, room/seat, atomic layout, immutable used layout, show schedule, overlap, lifecycle|
|20–29|Inventory, exclusive hold, 1–6 seats, atomic order, snapshots, deadline, state, release, confirmation, ticket validity|
|30–36|Payment context, amount, uniqueness, terminal state, replay, no refund|
|37–44|Durable guard, fencing, cancellation, acceptance, UNKNOWN, reconciliation, four workers|
|45–50|Durability, queries, concurrency, recovery indexes, security, maintainability|

## 2. Physical dictionary
Notation: L=BIGINT, I=INT, T=DATETIME(6), U=CHAR(36) UUID, Vn=VARCHAR(n), B=BOOLEAN, J=JSON. Fields NN unless `?`; PK numeric id auto increment unless otherwise stated. All FK local RESTRICT. UTC timestamps; created_at/updated_at where listed. Technical limits approved at 5.9 but exact numeric values beyond field sizes below not fully retrievable: retain as TBD verification, do not invent. Collations approved utf8mb4_0900_ai_ci/as_ci and ascii_bin; exact per-column assignment needs original 5.9. Validate canonical UUID/enums/keys and trailing spaces. Generated keys STORED, unmapped or read-only.

### User — user_db
**TBL-US-01 / ENT-01 users**: id L PK; email V254 UQ; password_hash V255; full_name V150; phone_number V20?; role V20 default CUSTOMER; created_at T; updated_at T. Role CUSTOMER/ADMIN only; email trim lowercase unique, nonblank name/email; BCrypt cost10 benchmark, min8 max72 UTF8 bytes. No account status/version in MVP (SIM-04), no session/refresh table. Seed ADMIN idempotently, no reset/promotion on restart, reject collision CUSTOMER. PK and unique email index. US-08 deferred; if implemented retain ADR-037.

### Cinema — cinema_db
**TBL-CS-01 / ENT-02 movies**: id L PK; title V255; description TEXT?; duration_minutes I; release_date DATE; poster_url V1024?; is_visible B default true; created_at T; updated_at T. Nonblank title, positive duration; no unique title. NOW_SHOWING/COMING_SOON derived. DBD-140 reject duration change while any noncancelled unfinished show exists; movie lock; no historical recalculation.

**TBL-CS-02 / ENT-03 genres**: id L PK; name V100 UQ; created_at T; updated_at T. Nonblank normalized name. **TBL-CS-03 movie_genres**: movie_id L FK movies, genre_id L FK genres; composite PK. At least one genre per movie enforced in transaction; no delete used genre.

**TBL-CS-04 / ENT-04 screening_rooms**: id L PK; name V100 UQ; row_count I; column_count I; has_showtime_history B default false CHECK (has_showtime_history IN (0,1)); created_at T; updated_at T. Positive dimensions, nonblank name. Total derived; CS-17 optional inactive status deferred. **TBL-CS-05 / ENT-05 physical_seats**: id L PK; room_id L FK; row_number I; column_number I; seat_code V20. UQ(room_id,seat_code), UQ(room_id,row_number,column_number); positive coordinates. A1, AA1 convention. Create room and seats atomically; layout immutable once any show ever exists.

**TBL-CS-06 / ENT-06,13 showtimes**: id L PK; movie_id L FK; room_id L FK; start_time T; end_time T; ticket_price L; status V20 default DRAFT; schedule_version L default 1; guard_state V30 default IDLE; fencing_token L default 0; active_operation_id U? logical pointer; published_at T?; cancelled_at T?; created_at T; updated_at T. end>start, positive price, version>=1, fence>=0; DRAFT/PUBLISHED/CANCELLED; guard IDLE/BOOKING_IN_PROGRESS/MUTATION_IN_PROGRESS; IDLE iff no active op. PUBLISHED requires published_at; CANCELLED iff cancelled_at present. No FINISHED state. End=start+duration at creation/edit. Room lock protects overlap [start,end); DRAFT/PUBLISHED occupy, CANCELLED excluded. Edit only before start, not canceled, never any order. Publish revalidates. Guard and operation pointer consistency enforced atomically, no extra FK.

**TBL-CS-07 / ENT-14 coordination_operations**: id U PK; showtime_id L FK; operation_type V30; owner_service V20; schedule_version L; fencing_token L; operation_state V30; operation_context J; terminal_result J?; booking_blocked_at T?; next_recovery_at T?; recovery_count I default 0; last_recovery_at T?; last_observation V30?; created_at T; updated_at T; completed_at T?. Types CREATE_BOOKING/UPDATE_SHOWTIME/CANCEL_SHOWTIME; owner CINEMA/BOOKING; UQ(showtime_id,fencing_token); version>=1 fence>0; states IN_PROGRESS/BLOCK_ESTABLISHED/LOCAL_COMMITTED/COMPLETED/REJECTED/ABORTED; terminal result and completed_at required for terminal. Exact per-operation transition/context contract needs API review. Keep tombstones. booking_blocked_at is Booking evidence, not commit timestamp.

Indexes IDX-CS01–07: movies(is_visible,release_date), movies(title), movie_genres(genre_id,movie_id), showtimes(room_id,status,start_time,end_time), showtimes(movie_id,status,start_time), showtimes(status,start_time), coordination_operations(operation_state,next_recovery_at). Include PK/UQ/FK supporting indexes; title index not useful for arbitrary contains search.

### Booking — booking_db
**TBL-BK-01 / ENT-15 showtime_booking_controls**: showtime_id L PK logical Cinema ID; schedule_version L; room_id L?; start_time T?; end_time T?; inventory_initialized B default false; control_state V30 default OPEN; highest_fencing_token L default 0; active_operation_id U?; cancellation_operation_id U?; cancellation_blocked_at T?; cancellation_finalized_at T?; created_at T; updated_at T. OPEN/MUTATION_BLOCKED/CANCELLATION_BLOCKED/CANCELLED; initialized requires room/time; cancellation states require operation and block time; CANCELLED requires finalized time. OPEN alone insufficient eligibility. Cancellation block irreversible.

**TBL-BK-02 / ENT-07 showtime_seats**: id L PK; showtime_id L FK control; physical_seat_id L logical; seat_code V20; row_number I; column_number I; status V20 default AVAILABLE; current_order_id L?; created_at T; updated_at T. UQ(showtime_id,physical_seat_id), UQ(showtime_id,seat_code), UQ(id,showtime_id); composite FK(current_order_id,showtime_id) to booking_orders(id,showtime_id). AVAILABLE iff owner null; HELD/BOOKED require owner; positive position. No seat-level expiry. BOOKED retained even canceled show.

**TBL-BK-03 / ENT-08 booking_orders**: id L PK; user_id L logical; showtime_id L FK control; schedule_version L; creation_operation_id U UQ; status V30 default PENDING_PAYMENT; seat_count I; unit_price L; total_amount L; movie_id L; movie_title V255; room_id L; room_name V100; showtime_start T; showtime_end T; created_at T; expires_at T; confirmed_at T?; cancelled_at T?; expired_at T?; cancellation_reason V30?; updated_at T. UQ(id,showtime_id); 1–6 seats; total=seat_count*unit_price, positive amounts; expires=created+300s; end>start; state-specific timestamps; reason USER_CANCELLED/SHOWTIME_CANCELLED. States PENDING_PAYMENT/PAYMENT_PROCESSING/CONFIRMED/CANCELLED/EXPIRED. Last three terminal. Owner and snapshots immutable.

**TBL-BK-04 / ENT-09 booking_items**: id L PK; order_id L; showtime_id L; showtime_seat_id L; physical_seat_id L; seat_code V20; row_number I; column_number I. Composite FK(order_id,showtime_id) to orders, FK(showtime_seat_id,showtime_id) to seats; UQ(order_id,showtime_seat_id). Positive coordinates/nonblank code. History retained; actual count matches order in local tx. No unique seat alone.

**TBL-BK-05 / ENT-10 tickets**: id L PK; order_id L FK UQ; ticket_code U UQ; issued_at T. One code per whole order. Validity derived from existence, CONFIRMED, authoritative local control not cancellation blocked/canceled; consistent read, fail closed if cannot establish validity. No is_valid or scan state.

**TBL-BK-06 / ENT-11 payment_attempts**: id U PK; order_id L FK; idempotency_key V128; amount L; simulation_outcome V20; status V20 default PROCESSING; payment_transaction_id U? UQ logical; accepted_at T; resolved_at T?; next_reconciliation_at T?; last_checked_at T?; last_observation V30?; reconciliation_count I default 0; created_at T; updated_at T. UQ(order_id,idempotency_key); STORED reserved_order_key L? = order_id when PROCESSING or SUCCESS else NULL, UQ (DBD-49-R1 replaces two keys). PROCESSING/SUCCESS/FAILED; outcome SUCCESS/FAILED; positive amount, terminal requires transaction ID and resolved_at; nonnegative count. Observation NOT_FOUND/TIMEOUT/PENDING/etc not status. Context immutable, user from order. Authorize owner before key lookup; same key/context returns existing even after deadline; mismatch reject; new key only eligible after definite FAILED.

**TBL-BK-07 booking_coordination_operations**: operation_id U PK logical Cinema; showtime_id L FK control; operation_type V30; schedule_version L; fencing_token L; operation_state V30 default IN_PROGRESS; operation_context J; terminal_result J?; blocked_at T?; created_at T; updated_at T; completed_at T?. UQ(showtime_id,fencing_token); version>=1 fence>0; states IN_PROGRESS/BLOCK_ESTABLISHED/COMPLETED/REJECTED/ABORTED; terminal requires result and completed_at. Keep tombstones.

IDX-BK01–11: orders(user_id,created_at), orders(status,expires_at), orders(showtime_id,status,id), orders(created_at), seats(showtime_id,status), seats(current_order_id,showtime_id), items(showtime_seat_id,showtime_id), attempts(status,next_reconciliation_at), attempts(order_id,accepted_at), ops(showtime_id,operation_state), ops(operation_state,updated_at). Initialize full inventory atomically from authoritative Cinema version; no overwrite HELD/BOOKED; rebuild only verified never order under coordination. No cross DB FK.

### Payment — payment_db
**TBL-PS-01 / ENT-12 payment_transactions**: id U PK; payment_attempt_id U UQ logical; order_id L; user_id L; amount L; simulation_outcome V20; status V20 default PENDING; booking_accepted_at T; accepted_at T; completed_at T?; next_processing_at T?; last_processing_at T?; processing_count I default 0; created_at T; updated_at T. STORED reserved_order_key L? = order_id when PENDING or SUCCESS else NULL, UQ. Positive amount, outcome SUCCESS/FAILED, status PENDING/SUCCESS/FAILED, count>=0; PENDING completed null and due nonnull; terminal completed nonnull and due null, terminal equals outcome. No cross-service timestamp CHECK. Terminal immutable. IDX-PS01–04: (order_id,accepted_at), (status,next_processing_at), (accepted_at,id), (user_id,accepted_at) last subject to query review. No client key or refund. 

## 3. ERD (local relations only)
```mermaid
erDiagram
 MOVIES ||--|{ MOVIE_GENRES : has
 GENRES ||--o{ MOVIE_GENRES : classifies
 SCREENING_ROOMS ||--|{ PHYSICAL_SEATS : contains
 MOVIES ||--o{ SHOWTIMES : screens
 SCREENING_ROOMS ||--o{ SHOWTIMES : hosts
 SHOWTIMES ||--o{ COORDINATION_OPERATIONS : coordinates
 SHOWTIME_BOOKING_CONTROLS ||--o{ SHOWTIME_SEATS : inventory
 SHOWTIME_BOOKING_CONTROLS ||--o{ BOOKING_ORDERS : accepts
 BOOKING_ORDERS o|--o{ SHOWTIME_SEATS : current_owner
 BOOKING_ORDERS ||--|{ BOOKING_ITEMS : history
 SHOWTIME_SEATS ||--o{ BOOKING_ITEMS : historical_seat
 BOOKING_ORDERS ||--o| TICKETS : issues
 BOOKING_ORDERS ||--o{ PAYMENT_ATTEMPTS : attempts
 SHOWTIME_BOOKING_CONTROLS ||--o{ BOOKING_COORDINATION_OPERATIONS : records
 USERS { bigint id PK }
 PAYMENT_TRANSACTIONS { char id PK }
```
14 local FK relationships (6 Cinema, 8 Booking). Logical refs XREL-01–08: order→user/showtime; seat→physical seat; control→showtime; transaction→attempt/order/user; control→coordination operation. Attempt to transaction 1:0..1. SNP-01–06 movie, room, show/time, price, seat, immutable payment context. No customer snapshot; admin customer lookup unresolved.

## 4. Consistency protocols
DCC-01–12: exclusive seats, all-or-nothing, concurrent payment, pay/cancel/expire, duplicate transaction, duplicate result, ticket uniqueness, schedule overlap, create vs edit, cancel vs pay, RG-02, history. Lock order Cinema movie→rooms sorted→showtime→operation; Booking control→existing orders sorted→attempt→seats sorted→ticket/ledger. New order: control→seats→insert order/items→update seats (FK). Payment locks transaction. No HTTP under DB lock. Rollback all on deadlock/timeout; retry only known safe. Per-show serialization approved; distinct shows concurrent. 

Create order: authoritative permission/version/fence, control lock, check cutoff strictly before start−5min, all 1–6 distinct seats AVAILABLE, create order/items and HELD atomically, persist operation result before reporting. Admitted business rejection commits ledger and watermark atomically without order/hold effects. A failed transaction rolls back entirely; reconcile before any fresh admission. Payment acceptance: lock control/order, authorize owner, replay existing key first, new only eligible pending before expiry/start, all seats HELD owned, insert attempt PROCESSING and order PAYMENT_PROCESSING atomically before HTTP. Payment acceptance commits PENDING once per attempt; completion separate tx locks row and applies deterministic outcome. Unique conflict rollback then reread in new tx; same attempt/context return existing, changed context reject, different attempt reserved order conflict not FAILED. Booking applies SUCCESS atomically attempt SUCCESS/order CONFIRMED/seats BOOKED/one ticket; validate immutable identity/amount/context, duplicate no-op. FAILED: blocked→CANCELLED release; else expired→EXPIRED release; else PENDING_PAYMENT retain hold without extension. UNKNOWN never release/retry new attempt. Personal cancel/expiry same control/order locks and eligible pending only.

Decision Time under Lock (DB-ISSUE-21/30 approved): database time after acquiring all locks at final check strictly before deadline; transaction must commit, may finish after deadline. Payment deadline ExpiresAt and StartTime; RG-02 StartTime. Rollback not accepted; unknown commit reconcile same ID. Replay exempt; BK02 uses the same under-lock decision-time principle with strict start minus 300 seconds under CUT-DEC01–06.

Coordination: Cinema acquire durable guard and operation atomically, commit before HTTP; Booking validates authenticated permission, version and fence, records result atomically with effect. Replay terminal first after context validation; stale fence no new effects; higher fence alone not permission. Safe Abort only coordination, same control lock; return committed if already executed, otherwise durable ABORTED tombstone prevents late effects. NOT_FOUND not abort. Guard released only known safe terminal result. Edit requires no historical order and own block. Actual mutation commits base+1 and synchronizes before release; coordinated no-op retains base and skips BK09 under MUT-DEC02. Publish must not race mutation; revalidate schedule and guard. Cancellation: acquire guard, Booking establish block under RG-02, commit, Cinema verify and commit CANCELLED, Booking batch pending orders cancel/release; processing retain/reconcile, confirmed retain BOOKED and invalid historical ticket, terminal unchanged. Cancellation block irreversible; no new order/attempt. Separate cancellation coordination completion from payment reconciliation completion (DB-ISSUE-22); final refund list may grow as late SUCCESS arrives. No refund tracking.

## 5. Recovery
WRK-01/DB-REC-01 Booking Expiration scans due pending orders, lock/recheck and release eligible only. WRK-02/DB-REC-02 Booking Reconciliation scans PROCESSING due, query/replay same attempt and immutable context after NOT_FOUND, apply canonical result; no new attempt or timeout FAILED. WRK-03/DB-REC-03 Cinema Coordination Recovery scans nonterminal due operations, reconcile same ID, resume create/edit/cancel, trigger idempotent Booking batches, retain guard on uncertainty. WRK-04/DB-REC-04 Payment Recovery scans PENDING due, lock/recheck and complete deterministic outcome. Initial fixed delay 5s, bounded backoff 5–30s; adjust after benchmark. One instance/service, no extra job queue or distributed lease. Due metadata committed with state, restart scan, short tx, HTTP outside lock, worker internal credentials not user JWT. No max retry converting unknown to failure. Terminal data/tombstones retained MVP. Exact batch sizes and observation enum are supplied by approved REC-DEC01–08 targeted supersession, not historical recovery.

## 6. Canonical transaction catalog (Approved)
| Prefix DB-TX-F | Number → boundary |
|---|---|
|US|01 register; 02 profile; 03 password change; 04 seed admin; 05 reset if implemented|
|CS|01 create movie; 02 update movie; 03 genre; 04 create room; 05 layout; 06 draft; 07 publish; 08 acquire guard; 09 progress; 10 commit edit; 11 commit cancel; 12 terminal/release; 13 recovery metadata|
|BK|01 init inventory; 02 create order; 03 personal cancel; 04 expire; 05 acceptance; 06 SUCCESS; 07 FAILED; 08 mutation block; 09 sync version; 10 cancellation block; 11 cancel batch; 12 finalize cancel; 13 safe abort; 14 reconciliation metadata; 15 finish mutation block|
|PS|01 acceptance; 02 completion; 03 recovery metadata|
36 logical boundaries. Historical mappings by step (old number→final number): 5.4 CS 01–08 same, 09→10,10→11,11→12; 5.5 BK 01–07 same,08→08/10,09→09,10→11,11→12/15; 5.6 PS same. 5.7 CS 01→06,02→10,03→07,04→08,05→12,06→11,07→02; BK 01→02,02→05,03→03,04→04,05→06,06→07,07→10,08→11,09→13,10→01; US01→01,02→04; PS same. Historical IDs ambiguous without step/name. DB-ISSUE-42 remains partially resolved until all 5.8/5.9 references verified.

## 7. Traceability and verification
| INV | Design protection |
|---|---|
|01|seat owner, unique inventory, lock|
|02|1–6 CHECK and actual item count|
|03|owner/show NN and composite FK|
|04|Payment reserved_order_key unique|
|05|validated SUCCESS atomic apply|
|06|unique order ticket and atomic creation|
|07|derived validity, cancellation control|
|08|atomic BOOKED and confirmation|
|09|protected PROCESSING and reconciliation|
|10|room lock and overlap check|
|11|immutable price and total CHECK|
|12|JWT/RBAC and owner check, not DB alone|
50 DBR and 12 INV mapped at design level only. All DBV-US/CS/BK/PS/CON and AC-MVP Not Executed. Tests: 50 requests one seat, multi-seat rollback, concurrent pay/cancel/expire, duplicate keys/attempt/results, lost response, crash before/after commits, NOT_FOUND replay after deadline, late SUCCESS/FAILED after cancellation, stale fence, safe abort race, RG-02 decision before/at/after deadline with late commit/rollback, overlap and publish/edit, restart workers, authorization, CB recovery. Targets P95 ordinary<=1s/create<=2s/payment<=3s; 20 VU technical errors<1%; eligible expiration release<=30s normal; reconciliation resumes<=60s when dependency available. No measured results. DBH-01–16 detailed original not verified; full UC/FR/BR/BF/RTM audit incomplete.

## 8. Physical implementation guidance
Flyway per DB; separate credentials and grants, no cross DB access; secure admin seed. Create controls/orders before seat FK, items after seats; add cyclic dependencies in migration order as needed. Composite FK referenced unique pairs. JPA explicit scalar IDs for cross service refs; local associations only; avoid cascade REMOVE; generated columns read-only; enum string; reject excess durable context precision; persist canonical UTC Instant at microsecond precision; JSON mapping verify Hibernate. Check MySQL DDL compatibility (CHECK/FK/generated columns), schema metadata and integration tests beyond Hibernate validate. Exact migration naming and numeric input limits not recovered from 5.9; verify original before implementation. Do not infer omitted limits or relax constraints.

## 9. Decision register and unresolved issues
Approved ranges DBD-01–132 (with DBD-49-R1 superseding 49), DBD-133–142 per final review. 01–10 conceptual model; 11–19 User; 20–35 Cinema; 36–57 Booking; 58–72 Payment; 73–92 concurrency; 93–110 recovery; 111–132 physical. Exact individual text of 93–132 not fully retrievable; preserve IDs, do not reconstruct as new approved decisions. 133 canonical TX;134 historical mapping;135 deadline synchronization;136 coverage vs verification;137 16 tables/14 FK;138 schema verification;139 microsecond normalization;140 duration restriction;141 retain debt/GAP;142 conditional close.

| Issue | Status / action |
|---|---|
|01–03|Resolved historical phase/cancel/payment Safe Abort conflicts|
|04|Open DBH original details|
|05|Resolved US-08 deferred|
|06|Open semantic audit|
|07|Open customer info external refund, no new service/path assumed|
|08|Design addressed lazy init, verify|
|09|Approved per-show serialization|
|10|Approved room limits; exact values need original|
|11/33|Approved A duration policy|
|12|Per-operation states/transition contract verify|
|13|JSON mapping verify|
|14|Approved logical active pointer|
|15|Decision time approved, test|
|16|Approved limits/collation; exact values verify|
|17/18|Approved composite FK/generated mapping; test|
|19|Key normalization/context API contract pending|
|20|Approved identifiers/money|
|21/30|Approved decision time semantics|
|22|Approved separate completion|
|23|Fencing/tombstone verify|
|24|Approved retention MVP|
|25|Approved DBD-49-R1|
|26–29|Handler/worker lock, unique conflict, clock/context, recovery metadata; design addressed, verify|
|31|Terminal result/tombstone completeness verify|
|32|Open throughput/deadlock benchmark|
|34|Approved three Cinema recovery metadata fields|
|35|Original issue text not recovered; retain unresolved pending source review|
|36|JSON/observation contract partial|
|37|Targeted source amendment prepared; full synchronization audit open|
|38–41|Physical implementation verification open; exact original issue descriptions need retrieval|
|42|Canonical catalog approved; complete historical mapping pending|
|43|ascii_bin trailing spaces validation|
|44|CHECK/FK DDL compatibility|
|45|Schema metadata tests beyond Hibernate validate|
|46|Instant microsecond precision|

TD-01 coordination/fencing/RG02 and TD-02 durable payment/idempotency design addressed, API/test pending; TD-03 semantic audit partial; TD-04 compatibility/concurrency/fault/performance open. GAP-01 uncertainty, GAP-02 coordination, GAP-03 unapplied SUCCESS design addressed not verified; GAP-04 publication validation and GAP-05 late valid SUCCESS approved test pending; GAP-06 instructor approval/resources/deadline open. No issue closed merely by omission. Missing exact 5.8/5.9 decision, constraint IDs, test IDs and limits are documentation blockers; recover original approved text before treating this as complete implementation specification. No code/API/migration generated.

## 10. Approved amendment DB-AM-ROOM-01

Approved with Conditions — 2026-11-26, explicit user approval. Parent CMS-DB-001 v1.0. All 15 decisions approved; all 32 verification criteria Not Executed. Room API approval remains separate.

## Context and scope
DEC-24, BR-ROOM-09, FR-CS-13 require immutable layout after any committed showtime assignment, including DRAFT. Current showtimes.room_id cannot prove historical usage after transfer. A persistent Boolean is sufficient; no history table, trigger, new index, service, API or worker. 16 tables, 14 local FK, 36 transaction boundaries unchanged.

## Approved decisions
| ID | Decision |
|---|---|
| DB-AM-ROOM-D01 | Add has_showtime_history to TBL-CS-04 screening_rooms. |
| DB-AM-ROOM-D02 | BOOLEAN NOT NULL DEFAULT FALSE; CHECK (has_showtime_history IN (0,1)). |
| DB-AM-ROOM-D03 | Monotonic FALSE to TRUE only. |
| DB-AM-ROOM-D04 | CS-04 initializes FALSE atomically with room and seats. |
| DB-AM-ROOM-D05 | CS-05 checks history under Room Lock before layout mutation. |
| DB-AM-ROOM-D06 | CS-06 sets TRUE atomically with committed draft creation. |
| DB-AM-ROOM-D07 | CS-10 sets destination TRUE atomically with committed transfer. |
| DB-AM-ROOM-D08 | Never reset on cancellation, completion or transfer out. |
| DB-AM-ROOM-D09 | Preserve Movie → Rooms sorted → Showtime → Operation; revalidate at local commit. |
| DB-AM-ROOM-D10 | Prevent stale entity overwrite; detect inconsistent flag. |
| DB-AM-ROOM-D11 | No additional index, trigger or history table. |
| DB-AM-ROOM-D12 | Never infer unknown legacy history as FALSE. |
| DB-AM-ROOM-D13 | External DTO and inventory unchanged. |
| DB-AM-ROOM-D14 | Internal flag update need not change Room updated_at; auditing verification pending. |
| DB-AM-ROOM-D15 | Runtime and migration gates remain pending. |

## Physical and transaction contract
Java boolean hasShowtimeHistory, persisted, server-controlled, not exposed in request/response. MySQL BOOLEAN alias TINYINT(1); named CHECK chk_cs_room_showtime_history. CHECK protects domain, not monotonicity. All write paths must enforce protocol; direct writes restricted. No new enum. TRUE iff previously committed assignment for verified complete history.

CS-04: insert room FALSE and all R*C seats in one local transaction. CS-05: lock room, fresh read, detect actual dimension change; TRUE rejects entire layout request with 409 CS_ROOM_LAYOUT_CHANGE_BLOCKED. FALSE plus current reference is integrity failure (500 SYS_INTERNAL_ERROR), no auto repair. FALSE with trusted history permits regeneration subject to validation. Rename/no-op preserves flag; exact rename-only TX mapping pending. CS-06: movie then room lock, validate, insert DRAFT and set TRUE in same transaction. CS-10: lock movie, source/destination rooms in ascending ID, showtime, operation as applicable; revalidate guard/fence/version and current data, commit room assignment/version/operation state and destination TRUE atomically. Source remains TRUE; source FALSE with current reference is integrity failure. No flag change at guard acquisition or Booking block; precommit abort/rollback preserves prior flags; after LOCAL_COMMITTED retain TRUE even before sync. WRK-03 uses same commit protocol. CS-07/08/09/11/12/13 never reset flag. No HTTP under locks. Rollback all on deadlock/timeout; unknown commit not presumed rollback. Prevent stale managed/detached entity overwrite, DTO mass assignment and reset setter; verify generated SQL. DynamicUpdate alone insufficient.

## Migration (proposed SQL illustration, not executable release migration)
```sql
ALTER TABLE screening_rooms
 ADD COLUMN has_showtime_history BOOLEAN NOT NULL DEFAULT FALSE,
 ADD CONSTRAINT chk_cs_room_showtime_history CHECK (has_showtime_history IN (0,1));
```
Fresh DB: default FALSE. Existing DB: preflight complete historical evidence before migration; stop all affected writers including recovery, backup, migrate, backfill TRUE for all current references and verified historical assignments, validate, deploy compatible app, resume only after gate. Unknown history blocks release; neither TRUE nor FALSE assigned by assumption. MySQL DDL implicit commit; no assumption of atomic DDL plus backfill. Do not edit applied Flyway migrations; version pending codebase inspection. Do not drop flag or resume old writers on rollback; maintain maintenance, fix forward or controlled restore with data-loss assessment.
```sql
UPDATE screening_rooms r SET r.has_showtime_history = TRUE
WHERE EXISTS (SELECT 1 FROM showtimes s WHERE s.room_id = r.id);
SELECT DISTINCT r.id FROM screening_rooms r JOIN showtimes s ON s.room_id=r.id
WHERE r.has_showtime_history=FALSE;
```
First query only partial backfill; second must return zero rows but cannot prove historical completeness. Existing database state unknown.

## Verification register — all Not Executed
- DB-AM-ROOM-V-01: Column name correct.
- DB-AM-ROOM-V-02: NOT NULL and DEFAULT FALSE.
- DB-AM-ROOM-V-03: CHECK rejects values outside 0/1.
- DB-AM-ROOM-V-04: Hibernate schema validation.
- DB-AM-ROOM-V-05: Existing FK and UNIQUE unchanged.
- DB-AM-ROOM-V-06: No client-writable flag DTO.
- DB-AM-ROOM-V-07: Create Room initializes FALSE.
- DB-AM-ROOM-V-08: Create Showtime commit sets TRUE.
- DB-AM-ROOM-V-09: Create Showtime rollback preserves flag.
- DB-AM-ROOM-V-10: Additional show preserves TRUE.
- DB-AM-ROOM-V-11: Transfer commit sets destination TRUE.
- DB-AM-ROOM-V-12: Source remains TRUE after all shows moved.
- DB-AM-ROOM-V-13: Transfer rollback preserves both flags.
- DB-AM-ROOM-V-14: Precommit safe abort creates no false history.
- DB-AM-ROOM-V-15: LOCAL_COMMITTED before sync preserves TRUE.
- DB-AM-ROOM-V-16: Cancel preserves flag.
- DB-AM-ROOM-V-17: End preserves flag.
- DB-AM-ROOM-V-18: Rename preserves flag.
- DB-AM-ROOM-V-19: Valid layout mutation preserves FALSE.
- DB-AM-ROOM-V-20: TRUE layout mutation returns 409.
- DB-AM-ROOM-V-21: FALSE with current reference detected and blocked.
- DB-AM-ROOM-V-22: Concurrent create/layout protects BR-ROOM-09.
- DB-AM-ROOM-V-23: Concurrent transfer/layout protects BR-ROOM-09.
- DB-AM-ROOM-V-24: Room locks ascending ID.
- DB-AM-ROOM-V-25: Stale JPA entity cannot reset TRUE.
- DB-AM-ROOM-V-26: Deadlock/timeout rolls back all changes.
- DB-AM-ROOM-V-27: Restart/recovery preserves history.
- DB-AM-ROOM-V-28: Unknown commit not presumed rollback.
- DB-AM-ROOM-V-29: Fresh migration succeeds.
- DB-AM-ROOM-V-30: Backfill covers verified current and historical references.
- DB-AM-ROOM-V-31: Unknown history not defaulted FALSE.
- DB-AM-ROOM-V-32: Old application cannot violate invariant after migration.

## Traceability and conditions
DEC-24/BR-ROOM-09/FR-CS-13 → CS-05/06/10 → V-08/11/12/19–24; BR-ROOM-08/FR-CS-12/15 → CS-04 → V-07; FR-CS-21/22 → CS-06/10 → V-08–15; ADR-044/LKP-03 → V-22–24; APID-411/417–419 pending separate Room approval. Existing DBH, 5.8/5.9, rename-only mapping, auditing, migration and runtime blockers retained. All API-ISSUE-01–68, DB-ISSUE, TD and GAP retained. Design resolved only; no implementation or migration executed.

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

### AM-07A-11
CMP-DEC01–08: UTC Instant/DATETIME(6), RFC3339 Z max six fractional digits for durable context; reject excess precision, canonical lowercase UUID, checked signed int64 VND arithmetic, lossless frontend integers. Align Booking seat row/column max int32, seatCode max20 pattern ^[A-Z]+[1-9][0-9]*$, movieTitle255 roomName100; ProblemDetail status400–599. Payment terminal status equals simulationOutcome. Historical 5.9 limits, exact collation, archive identity, DBH/APID missing originals remain restrictions. Targeted supersession not historical recovery.


## Recovery metadata clarification
07A-DD02: BK14/PS03 only update unresolved rows under local lock; count saturates at 2147483647, next due from DB clock using 5/10/20/30s backoff (count after increment: 1→5, 2→10, 3→20, >=4→30). Terminal race no-op; PS03 has no observation column. No new columns.


---

# Phần 2 — db_amendment_room_history.md (nguồn gốc)

# DB-AM-ROOM-01 — Persistent Room Usage Flag

Approved with Conditions — 2026-11-26, explicit user approval. Parent CMS-DB-001 v1.0. All 15 decisions approved; all 32 verification criteria Not Executed. Room API approval remains separate.

## Context and scope
DEC-24, BR-ROOM-09, FR-CS-13 require immutable layout after any committed showtime assignment, including DRAFT. Current showtimes.room_id cannot prove historical usage after transfer. A persistent Boolean is sufficient; no history table, trigger, new index, service, API or worker. 16 tables, 14 local FK, 36 transaction boundaries unchanged.

## Approved decisions
| ID | Decision |
|---|---|
| DB-AM-ROOM-D01 | Add has_showtime_history to TBL-CS-04 screening_rooms. |
| DB-AM-ROOM-D02 | BOOLEAN NOT NULL DEFAULT FALSE; CHECK (has_showtime_history IN (0,1)). |
| DB-AM-ROOM-D03 | Monotonic FALSE to TRUE only. |
| DB-AM-ROOM-D04 | CS-04 initializes FALSE atomically with room and seats. |
| DB-AM-ROOM-D05 | CS-05 checks history under Room Lock before layout mutation. |
| DB-AM-ROOM-D06 | CS-06 sets TRUE atomically with committed draft creation. |
| DB-AM-ROOM-D07 | CS-10 sets destination TRUE atomically with committed transfer. |
| DB-AM-ROOM-D08 | Never reset on cancellation, completion or transfer out. |
| DB-AM-ROOM-D09 | Preserve Movie → Rooms sorted → Showtime → Operation; revalidate at local commit. |
| DB-AM-ROOM-D10 | Prevent stale entity overwrite; detect inconsistent flag. |
| DB-AM-ROOM-D11 | No additional index, trigger or history table. |
| DB-AM-ROOM-D12 | Never infer unknown legacy history as FALSE. |
| DB-AM-ROOM-D13 | External DTO and inventory unchanged. |
| DB-AM-ROOM-D14 | Internal flag update need not change Room updated_at; auditing verification pending. |
| DB-AM-ROOM-D15 | Runtime and migration gates remain pending. |

## Physical and transaction contract
Java boolean hasShowtimeHistory, persisted, server-controlled, not exposed in request/response. MySQL BOOLEAN alias TINYINT(1); named CHECK chk_cs_room_showtime_history. CHECK protects domain, not monotonicity. All write paths must enforce protocol; direct writes restricted. No new enum. TRUE iff previously committed assignment for verified complete history.

CS-04: insert room FALSE and all R*C seats in one local transaction. CS-05: lock room, fresh read, detect actual dimension change; TRUE rejects entire layout request with 409 CS_ROOM_LAYOUT_CHANGE_BLOCKED. FALSE plus current reference is integrity failure (500 SYS_INTERNAL_ERROR), no auto repair. FALSE with trusted history permits regeneration subject to validation. Rename/no-op preserves flag; exact rename-only TX mapping pending. CS-06: movie then room lock, validate, insert DRAFT and set TRUE in same transaction. CS-10: lock movie, source/destination rooms in ascending ID, showtime, operation as applicable; revalidate guard/fence/version and current data, commit room assignment/version/operation state and destination TRUE atomically. Source remains TRUE; source FALSE with current reference is integrity failure. No flag change at guard acquisition or Booking block; precommit abort/rollback preserves prior flags; after LOCAL_COMMITTED retain TRUE even before sync. WRK-03 uses same commit protocol. CS-07/08/09/11/12/13 never reset flag. No HTTP under locks. Rollback all on deadlock/timeout; unknown commit not presumed rollback. Prevent stale managed/detached entity overwrite, DTO mass assignment and reset setter; verify generated SQL. DynamicUpdate alone insufficient.

## Migration (proposed SQL illustration, not executable release migration)
```sql
ALTER TABLE screening_rooms
 ADD COLUMN has_showtime_history BOOLEAN NOT NULL DEFAULT FALSE,
 ADD CONSTRAINT chk_cs_room_showtime_history CHECK (has_showtime_history IN (0,1));
```
Fresh DB: default FALSE. Existing DB: preflight complete historical evidence before migration; stop all affected writers including recovery, backup, migrate, backfill TRUE for all current references and verified historical assignments, validate, deploy compatible app, resume only after gate. Unknown history blocks release; neither TRUE nor FALSE assigned by assumption. MySQL DDL implicit commit; no assumption of atomic DDL plus backfill. Do not edit applied Flyway migrations; version pending codebase inspection. Do not drop flag or resume old writers on rollback; maintain maintenance, fix forward or controlled restore with data-loss assessment.
```sql
UPDATE screening_rooms r SET r.has_showtime_history = TRUE
WHERE EXISTS (SELECT 1 FROM showtimes s WHERE s.room_id = r.id);
SELECT DISTINCT r.id FROM screening_rooms r JOIN showtimes s ON s.room_id=r.id
WHERE r.has_showtime_history=FALSE;
```
First query only partial backfill; second must return zero rows but cannot prove historical completeness. Existing database state unknown.

## Verification register — all Not Executed
- DB-AM-ROOM-V-01: Column name correct.
- DB-AM-ROOM-V-02: NOT NULL and DEFAULT FALSE.
- DB-AM-ROOM-V-03: CHECK rejects values outside 0/1.
- DB-AM-ROOM-V-04: Hibernate schema validation.
- DB-AM-ROOM-V-05: Existing FK and UNIQUE unchanged.
- DB-AM-ROOM-V-06: No client-writable flag DTO.
- DB-AM-ROOM-V-07: Create Room initializes FALSE.
- DB-AM-ROOM-V-08: Create Showtime commit sets TRUE.
- DB-AM-ROOM-V-09: Create Showtime rollback preserves flag.
- DB-AM-ROOM-V-10: Additional show preserves TRUE.
- DB-AM-ROOM-V-11: Transfer commit sets destination TRUE.
- DB-AM-ROOM-V-12: Source remains TRUE after all shows moved.
- DB-AM-ROOM-V-13: Transfer rollback preserves both flags.
- DB-AM-ROOM-V-14: Precommit safe abort creates no false history.
- DB-AM-ROOM-V-15: LOCAL_COMMITTED before sync preserves TRUE.
- DB-AM-ROOM-V-16: Cancel preserves flag.
- DB-AM-ROOM-V-17: End preserves flag.
- DB-AM-ROOM-V-18: Rename preserves flag.
- DB-AM-ROOM-V-19: Valid layout mutation preserves FALSE.
- DB-AM-ROOM-V-20: TRUE layout mutation returns 409.
- DB-AM-ROOM-V-21: FALSE with current reference detected and blocked.
- DB-AM-ROOM-V-22: Concurrent create/layout protects BR-ROOM-09.
- DB-AM-ROOM-V-23: Concurrent transfer/layout protects BR-ROOM-09.
- DB-AM-ROOM-V-24: Room locks ascending ID.
- DB-AM-ROOM-V-25: Stale JPA entity cannot reset TRUE.
- DB-AM-ROOM-V-26: Deadlock/timeout rolls back all changes.
- DB-AM-ROOM-V-27: Restart/recovery preserves history.
- DB-AM-ROOM-V-28: Unknown commit not presumed rollback.
- DB-AM-ROOM-V-29: Fresh migration succeeds.
- DB-AM-ROOM-V-30: Backfill covers verified current and historical references.
- DB-AM-ROOM-V-31: Unknown history not defaulted FALSE.
- DB-AM-ROOM-V-32: Old application cannot violate invariant after migration.

## Traceability and conditions
DEC-24/BR-ROOM-09/FR-CS-13 → CS-05/06/10 → V-08/11/12/19–24; BR-ROOM-08/FR-CS-12/15 → CS-04 → V-07; FR-CS-21/22 → CS-06/10 → V-08–15; ADR-044/LKP-03 → V-22–24; APID-411/417–419 pending separate Room approval. Existing DBH, 5.8/5.9, rename-only mapping, auditing, migration and runtime blockers retained. All API-ISSUE-01–68, DB-ISSUE, TD and GAP retained. Design resolved only; no implementation or migration executed.