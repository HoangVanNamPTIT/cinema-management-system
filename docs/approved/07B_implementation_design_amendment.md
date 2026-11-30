# 07B — Implementation Design Amendment

Status: Approved by owner, 2026-11-27. Decisions FIX-DEC01–11. Applies to INC01 and subsequent affected slices. This is targeted supersession of missing implementation details, not recovery of historical §7.2.7 or §5.9. Preserve all existing FR, API, DB, TX, ADR, AM-07A, WBS and acceptance identifiers and unaffected constraints. Sources: 05_database_design.md §§2, 5.9 references and migration guidance; 07_technology_foundation.md repository layout and §7.2.7 gap; 07A_blocker_resolution.md AM-07A-11/12; 07_wbs_scheduling.md dependency register and delivery views; 07_codex_implementation_handoff.md SIC01–10. Controlled prior baseline 8d58b51279627310a59c72c05a802cbed315e723; reviewed foundation 65cf5a0; remote handoff checkpoint e6f23fa; reported local checkpoint d41784e (not independently reviewed).

## FIX-01 — Package naming

**FIX-DEC01 (Approved).** Keep Maven group cms. Base packages and entry points:

| Module | Package | Entry point |
|---|---|---|
| api-gateway | cms.gateway | ApiGatewayApplication |
| user-service | cms.user | UserServiceApplication |
| cinema-service | cms.cinema | CinemaServiceApplication |
| booking-service | cms.booking | BookingServiceApplication |
| payment-service | cms.payment | PaymentServiceApplication |

**FIX-DEC02 (Approved).** Package by feature, with technical subpackages as needed (controller, service, repository, entity, dto); service-local config/security/exception packages where useful. No empty scaffolding requirement, shared business module or cross-service imports. Verify entry point/component scanning and dependency boundaries in affected slices.

## FIX-02 — Database rules

**FIX-DEC03 (Approved).** Default character set utf8mb4; default collation utf8mb4_0900_ai_ci for descriptive text, movie titles, full names and other text. Email, genre and room names use utf8mb4_0900_as_ci; retain existing normalization and uniqueness rules. UUID, enum/status, seat code and password hash use CHARACTER SET ascii COLLATE ascii_bin. Idempotency key uses ascii_bin only if approved contract restricts it to ASCII; otherwise its comparison rule remains a scoped blocker, not permission to narrow the contract. Validate canonical formats and trailing spaces independently of collation. Preserve existing field-specific rules; report conflicts before affected work.

**FIX-DEC04 (Approved).** Keep existing mappings: numeric IDs and VND Long/BIGINT; UUID/CHAR(36); Integer/INT; Instant/DATETIME(6) UTC; LocalDate/DATE; Boolean/BOOLEAN; enum string/VARCHAR; typed structured context/JSON. Preserve nullability, lengths, signedness, generated columns, local FK and transaction constraints. InnoDB, READ COMMITTED, Flyway, Hibernate validate; no cross-DB access or HTTP under locks.

**FIX-DEC05 (Approved).** Use approved DB/API limits without inventing missing historical values. Unicode length by code points, checked arithmetic, required strings nonblank, reject excess durable timestamp precision and out-of-range input; no silent truncation. Confirmed DB widths: email254, full_name150, phone20, movie title255, genre/room name100, seat code20, poster URL1024, idempotency key128. Registration password minimum8 and maximum72 UTF-8 bytes; 1–6 seats; hold300 seconds. The approved proposal also listed ticket price 1–10,000,000 VND and order total max60,000,000 VND as existing limits; their historical provenance was not verified in the inspected DB/API sources. Do not introduce these caps as historical requirements or new constraints without resolving that discrepancy with owner. Missing room dimensions, duration, pagination and phone format limits remain scoped blockers when required. Physical column capacity is not automatically an API validation rule.

**FIX-DEC06 (Approved).** Per-service src/main/resources/db/migration/V1__create_initial_schema.sql, subsequent V<n>__<description>.sql. Independent version sequences; no editing applied migrations or automatic clean/repair/baseline. DB-AM-ROOM-01 fresh/legacy distinction remains; no inferred legacy history.

**FIX-DEC07 (Approved).** Verify affected schema on actual MySQL 8.4 using Flyway, metadata and targeted tests for types, lengths, collations, PK/FK/UQ/CHECK/generated columns. Hibernate validate required but insufficient alone. No H2 substitution. Preserve native evidence and scoped PASS/FAIL/Blocked/Not Executed.

## FIX-03 — Accounts and privileges

**FIX-DEC08 (Approved).** Keep approved DB names:

| Database | Runtime | Migration |
|---|---|---|
| user_db | cms_user_app | cms_user_migration |
| cinema_db | cms_cinema_app | cms_cinema_migration |
| booking_db | cms_booking_app | cms_booking_migration |
| payment_db | cms_payment_app | cms_payment_migration |

**FIX-DEC09 (Approved).** Runtime SELECT/INSERT/UPDATE and DELETE only as required by owned business operations. Migration SELECT/INSERT/UPDATE, CREATE/ALTER and DELETE/DROP/INDEX/REFERENCES only as required by approved migrations, including Flyway metadata. Scope to owned DB; no global administration, CREATE USER, GRANT OPTION or cross-DB access. Provision accounts using separate administrative setup, not service credentials. Verify positive and negative access, including runtime DDL denial. Exact grants must reflect actual approved migration/operation needs; do not broaden to resolve a failed test.

**FIX-DEC10 (Approved).** External configuration for separate Flyway and runtime datasource credentials; no real secrets in Git/logs/frontend, no Gateway DB credentials. Preserve existing MySQL80 and host port 3306. Isolated approved MySQL container verification only under existing authorization. No new secret-management infrastructure.

## FIX-04 — Execution ordering

**FIX-DEC11 (Approved).** Delivery views are not dependency barriers. Complete eligible INC01 work, record remaining blocked tasks and review a Partial — Dependency Blocked checkpoint if necessary. Separately authorize required INC02 predecessor work, including USR03-T02 and its prerequisites, then return to XSP03-T01 (XSP-IP03-T01 in r2 handoff). Preserve dependency; no mock JWT PASS, no automatic cross-increment authorization, no false Completed. Push/PR at the authorized INC01 review checkpoint, including a partial checkpoint if owner explicitly permits; no merge without owner approval.

## Activation and residual gates

These decisions resolve the named design gaps only to the extent specified. Apply SIC01–09 per slice and existing conditional SIC10 boundaries; no blanket authorization, no blanket closure of 16 inherited blockers. Missing historical criteria, provenance, exact API limits, idempotency comparison if unresolved, legacy migration, security and release gates remain applicable. Do not rerun valid evidence; verify changed behavior and affected dependencies. Maintain ACTIVE_HANDOFF.md and EXECUTION_STATE.md; no redundant handoff files. Report source conflicts and stop affected work while continuing independent eligible work. No runtime PASS or owner acceptance of d41784e is asserted by this amendment.

## FIX-05 ? MVP input limits (approved 2026-11-28)

- **FIX-DEC12.** Pagination size defaults to 20 and has an inclusive maximum of 100. Preserve each approved endpoint's existing page minimum, sort and other semantics.
- **FIX-DEC13.** Room layouts may have at most 26 rows and 30 columns, with at most 500 seats in total. Enforce the axis limits and the product independently. DB-AM-ROOM-01 history protections and legacy restrictions remain in force.
- **FIX-DEC14.** Ticket price has an inclusive maximum of 10,000,000 VND. Order total, and its matching payment amount, have an inclusive maximum of 60,000,000 VND. Keep positive signed int64 values and checked arithmetic.

These decisions supersede FIX-DEC05's open pagination, room-capacity and monetary-limit clauses only. Existing physical types, unrelated limits and unresolved historical details remain in force.

**FIX-DEC15 (Owner approved).** APID-452 / CS07: initial DRAFT-to-PUBLISHED preserves scheduleVersion; repeated PUBLISHED with idle guard is a no-op preserving version and timestamps. Actual schedule edits retain approved versioning. C01 exposes the current authoritative version.

## FIX-DEC16 — CREATE-only absent-operation safe abort

Following an inconclusive initial C02 CREATE dispatch (including a dispatch that never started), WRK03 first queries the same operation. Only a validated Booking 404 BK_COORDINATION_OPERATION_NOT_FOUND, while Cinema still owns the matching IN_PROGRESS CREATE guard, triggers a separate CS09 transaction to write intent. 404 itself authorizes neither release nor terminal classification. A timeout, malformed reply, auth failure, protocol conflict or pending result does not trigger intent. Before C02 abort, commit controlMetadata.abortIntent as the write-once object {requestedAt: DB UTC RFC3339 with at most six fractional digits, causeErrorCode: null}. The Cinema businessContext and operation identity stay unchanged. No client field or new schema column.

On restart WRK03 retains the same identity and queries Booking first. A matching durable terminal result is applied through CS12. With durable abort intent and a validated absence, WRK03 may send the same authenticated C02 abort once in the cycle within DD01. Pending, unknown or mismatched results leave the guard held. Never redispatch CREATE after intent. UPDATE/CANCEL rules remain gated.

BK13 validates the exact CREATE request schema and authenticates Cinema. Under the shared control lock validate identity/context, replay existing terminal result first, then apply fencing. Absent F<W returns 409 BK_STALE_FENCING_TOKEN, F=W returns 409 BK_COORDINATION_BLOCK_CONFLICT, identity/context mismatch returns 409 BK_COORDINATION_CONTEXT_MISMATCH. Incompatible control returns 409 BK_COORDINATION_ABORT_NOT_ALLOWED. A valid F>W absent CREATE commits ABORTED/CO_SAFE_ABORTED and watermark atomically, using the approved minimal OPEN control only if absent. No seat, inventory or order writes. A first-insert race rolls back and rereads the same identity. Matching terminal outcomes return internal HTTP 200, including a winning CREATE. Ambiguous response leaves the guard held. For future public CREATE, an authoritative ABORTED maps to 409 SYS_OPERATION_ABORTED, durable pending to 202, and unknown outcome to 503 SYS_OPERATION_OUTCOME_UNKNOWN per ERR. This decision grants no POST CREATE activation.

Owner disposition 2026-11-29: BLK-C01 closed for CREATE-only under FIX-DEC16 at b267ae0. UPDATE/CANCEL restrictions and POST CREATE activation gate remain in force.

FIX-DEC17 (owner approved 2026-11-29). API-CS-INT-02 checks the persisted CREATE owner before immutable context comparison and replay. A different owner receives CS_SHOWTIME_NOT_FOUND 404, mapped by Booking to BK_SHOWTIME_NOT_FOUND 404, with no owner details. Same-owner context mismatch remains CS_COORDINATION_CONTEXT_MISMATCH 409. The concealment response is not evidence of operation absence and cannot trigger abort. Existing fences, terminal replay and recovery remain in force.

FIX-DEC18 (owner approved). API-CS-INT-02 successful submit includes admissionDisposition NEW or REPLAY from committed CS08. Status reads omit it. Booking maps validated BOOKING_CREATED to 201 for NEW and 200 for REPLAY, with durable known pending 202 and uncertain results 503. Absence, retry and timeout never establish NEW.

**FIX-DEC19 (owner approved 2026-11-29).** API-CS-PUB-01 and API-CS-ADM-04 title keyword is limited to 100 Unicode code points after trimming. Blank means no filter. Match a literal case-insensitive and accent-insensitive substring. This resolves the pending keyword limit and matching semantics only.

**FIX-DEC20 (owner approved 2026-11-29).** Movie duration on create and update is an integer from 1 through 600 minutes inclusive. This resolves the duration limit retained by FIX-DEC05 and supersedes the affected request bounds in the Cinema contract snapshot. DBD-140 remains applicable.

**FIX-DEC21 (owner approved 2026-11-29).** CS03 locks the target genre before checking references or mutating. Movie writes retain movie-before-genre ordering. No movie lock follows a genre lock. Assignment and removal serialize on the same genre rows. Reject deletion of referenced genres.

**FIX-DEC22 (owner approved 2026-11-29).** CS05 rename-only locks the room and changes only name and updated_at. A no-op preserves the timestamp. Seat IDs, dimensions and history are preserved, and existing conflict contracts apply. Layout regeneration remains outside this approval.

**FIX-DEC23 (owner approved 2026-11-29, CANCEL only).** After ambiguous BK10, WRK03 queries the same operation. Validated absence permits bounded BK10 resend using the identical operation ID, fence and immutable context under the matching Cinema guard. BK10 validates context and replays existing results before new-admission fence checks. Existing version, control and deadline rules apply. No safe abort. After block commit, recovery proceeds forward. Unknown or mismatched results retain the guard. CS12 releases only on matching durable rejection or BK12-confirmed completion.

**FIX-DEC24 (owner approved).** The first CS11 CANCEL commit increments the showtime schedule version once and sets cancelledAt and updatedAt from the Cinema database UTC clock. It preserves other schedule fields. Replay changes nothing. The CS08 admission version remains immutable in operation identity and C02 commands.

**FIX-DEC25 (owner approved).** BK11 processes at most 20 eligible PENDING_PAYMENT orders per transaction in ascending ID order. Revalidate under lock, preserve unresolved payment protection, and allow replay to process the next batch. BK12 finalizes only when eligible processing is complete.

**FIX-DEC26 (owner approved).** AM-07A-03 supersedes the older BK-INT-04 no-op restriction. Actual UPDATE requires BK09 synchronization before BK15. No-op skips BK09. BK15 requires matching durable Cinema LOCAL_COMMITTED evidence, base version, fence and owned block, with no contradictory sync for a no-op.

**FIX-DEC27 (owner approved).** After ambiguous BK08, WRK03 queries first. Validated absence permits a bounded resend of the same BK08 operation under the matching Cinema guard, immutable context and fence. A 404 alone never releases the guard. A matching durable rejection permits CS12 release before CS10. After CS10 recovery is forward-only.

**FIX-DEC28 (owner approved).** CS08 persists immutable UPDATE targetVersion and target snapshot (movieId, roomId, startTime, ticketPrice, derived endTime) in Cinema operation_context without new columns. CS10 revalidates the target, guard, fence, version, references, overlap and history before committing. Replay preserves the context.

**FIX-DEC29 (owner approved).** BK09 preserves same-room seat identities. For a cross-room change, an uninitialized inventory receives the snapshot and version without seats. An initialized inventory with no order history replaces seats atomically from validated layout. History or uncertainty prevents replacement. Sync replay is idempotent. Failure rolls back and retains the block.

**FIX-DEC30 (owner approved).** Cinema operation_context is the durable BK09 replay source. CS08 preserves its immutable target. Actual CS10 commits the complete synchronization payload, including movie title, room name and deterministic validated layout, atomically and write-once with LOCAL_COMMITTED. WRK03 uses only this payload for BK09. Missing or mismatching payload retains the guard. No-op skips BK09; actual UPDATE preserves BK09→BK15→CS12.
