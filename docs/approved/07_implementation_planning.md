# Implementation Planning v1.0 — CMS
Approved 2026-11-27. 7.3.1–7.3.6 Planning Completed with Conditions. IP-DEC01–110 Approved. No coding authorization.

## Baseline
74 FR (60/8/6), 4 services/private DB, 16 tables, 36 TX, 53 active APIs (39 external/14 internal), 3 deferred, 83 schemas, 4 CB, 4 workers. Full Approved Scope, MVP First, Lean Planning, Codex-assisted. One developer, RAM 16 GB, deadline 2026-12-01 time TBD; critical schedule risk. All approved sources 01–06, readiness, technology, 07A and YAML remain normative. TC-CO-DEC20–24 Pending Approval unchanged; 01–19 Approved. AM-07A-01–12 retained within approved scope.

## Technical Contract Packages
CRB-R01 Design Approved with Conditions; all remaining groups Planning Completed with Conditions. Each semicolon-separated title below maps sequentially to the indicated ID range. These are contract work, not additional application modules.

| Decision range | Contract | Package IDs | Titles in ID order |
|---|---|---|---|
| IP-DEC01–05 | CRB-R02 | CO-IP01–06 | Coordination persistence; Fencing management; Minimal control/tombstone; Abort intent/guard; Internal communication; Recovery |
| IP-DEC06–10 | CRB-R03 | MUT-IP01–06 | Admission & Classification; Mutation Block; Local Mutation; Inventory Sync; Completion; Abort & Recovery |
| IP-DEC11–15 | CRB-R04 | CUT-IP01–05 | Database Decision Clock; Cutoff Admission Validation; Durable Cutoff Rejection; Absent Control Integration; Idempotency & Recovery Integration |
| IP-DEC16–20 | CRB-R05 | ERR-IP01–06 | Durable Result Compatibility; Internal HTTP Outcome Mapping; Cross-service Business Error Translation; External Technical Error Mapping; Safe Abort & Recovery Outcome Integration; Error Applicability & Contract Verification |
| IP-DEC21–25 | PWR-R01 | PAY-ERR-IP01–03 | Canonical Error Mapping; Payment Admission Error Integration; Static & Runtime Contract Verification |
| IP-DEC26–30 | PWR-R02 | REC-IP01–06 | Recovery Observation Contract; Query-first & Conditional Replay; Booking Reconciliation Metadata; Payment Pending Processing; Terminal Outcome Application; Recovery Integration & Verification |
| IP-DEC31–35 | PWR-R03 | PRJ-IP01–06 | Latest Attempt Selection; Consistent Local Read Projection; Client Payment Context Persistence; Lost-key Recovery Workflow; Payment Retry & Ticket Validity Integration; Projection & Recovery Verification |
| IP-DEC36–40 | GSR-R01 | SEC-IP01–06 | Directional Credential Configuration; Internal Authentication Filter Chain; Endpoint Authorization Allowlist; Outbound Service Authentication; Worker & Business Security Integration; Internal Security Verification |
| IP-DEC41–45 | GSR-R02 | GW-IP01–06 | External Route Inventory & Routing; Route Precedence & Exposure Control; JWT Validation & RBAC; Resource Ownership Enforcement; Security Boundary Configuration; Routing & Access Control Verification |
| IP-DEC46–50 | GSR-R03 | RES-IP01–06 | Circuit Breaker Configuration; Transport Client & Timeout; Workflow Budget Propagation; Failure Classification; Recovery & Fallback Integration; Observability & Resilience Verification |
| IP-DEC51–55 | VAL-R01 | OAS-IP01–05 | Validation Input & Baseline Management; Full OpenAPI Specification Validation; Project-specific Contract Validation; Reproducible Evidence Reporting; Validation Gate Integration |
| IP-DEC56–60 | VAL-R02 | RTM-IP01–05 | Requirement & Contract Inventory; Semantic Requirement Mapping; Canonical Transaction Audit; Acceptance & Verification Mapping; Traceability Findings & Gate Integration |
| IP-DEC61–65 | VAL-R03 | CMP-IP01–06 | Database/API Field Inventory; Type, Range & Length Compatibility; Timestamp, UUID & Monetary Compatibility; State, Result & Nullability Compatibility; Collation & Physical Constraint Audit; Boundary Verification & Gate Integration |
| IP-DEC66–70 | VAL-R04 | SRC-IP01–05 | Authoritative Source Inventory; Artifact Manifest & Fingerprint; Targeted Historical Recovery; Approval & Supersession Audit; Provenance Restrictions & Gate Integration |
| IP-DEC71–75 | VAL-R05 | RV-IP01–07 | Runtime Environment & Test Foundation; Database & Transaction Verification; Concurrency & Deadline Verification; Coordination & Payment Recovery Verification; Security & Resilience Verification; Performance & MVP Acceptance; Evidence Consolidation & Gate Integration |

Normative references: CRB-R01/02 AM01–02; R03 AM03; R04 AM04; R05 AM05; PWR-R01/R03 AM06; R02 AM07/DD02; GSR-R01/02/03 AM08/09/10 and DD01; VAL-R03 AM11; other VAL AM12. See exact AM-07A clauses in 07A and status. No HTTP under locks, fake terminal outcome, forced FAILED, implicit retry or guard release without evidence.

## 45 Implementation Packages
All Planning Approved; none Authorized. Titles below are indexed in order; scope references are navigation, not new normative mappings.

### USR-IP
- USR-IP01: Persistence & Service Foundation
- USR-IP02: Account Registration
- USR-IP03: Authentication & JWT
- USR-IP04: Personal Profile
- USR-IP05: Administration & ADMIN Seed
- USR-IP06: User Service Verification

### CIN-IP
- CIN-IP01: Persistence & Service Foundation
- CIN-IP02: Movie & Genre Administration
- CIN-IP03: Room & Physical Seat Management
- CIN-IP04: Showtime Draft & Publication
- CIN-IP05: Public Catalog & Discovery
- CIN-IP06: Coordination Foundation
- CIN-IP07: Showtime Mutation & Cancellation
- CIN-IP08: Coordination Recovery & Resilience
- CIN-IP09: Cinema Service Verification

### BKG-IP
- BKG-IP01: Persistence & Service Foundation
- BKG-IP02: Seat Inventory & Availability
- BKG-IP03: Coordination Foundation
- BKG-IP04: Booking Order Creation
- BKG-IP05: Order Cancellation & Expiration
- BKG-IP06: Payment Admission
- BKG-IP07: Payment Outcome & Ticket Issuance
- BKG-IP08: Payment Reconciliation
- BKG-IP09: Showtime Mutation Participation
- BKG-IP10: Showtime Cancellation Participation
- BKG-IP11: Order, Ticket & Admin Read APIs
- BKG-IP12: Booking Service Verification

### PAY-IP
- PAY-IP01: Persistence & Service Foundation
- PAY-IP02: Payment Admission & Idempotency
- PAY-IP03: Payment Outcome Processing
- PAY-IP04: Pending Recovery & Internal Query
- PAY-IP05: Personal & Admin Transaction Query
- PAY-IP06: Payment Service Verification

### XSP-IP
- XSP-IP01: Shared Project Foundation
- XSP-IP02: API Gateway
- XSP-IP03: External Authentication & Authorization
- XSP-IP04: Internal Service Communication & Security
- XSP-IP05: Circuit Breaker & Workflow Budget
- XSP-IP06: Cinema–Booking Coordination Integration
- XSP-IP07: Booking–Payment Integration
- XSP-IP08: Background Worker & Recovery Integration
- XSP-IP09: Customer Frontend
- XSP-IP10: Administration Frontend
- XSP-IP11: Deployment & Observability Foundation
- XSP-IP12: Cross-service Verification & Evidence

## Decision index (condensed, not verbatim)
IP-DEC01–75: each five-decision group in technical table approves inherited contract, package allocation, reuse, restrictions/gates and conditional closure. IP-DEC76–80: User packages and SIP-R01 closure; 81–85 Cinema packages, DBD140/room history/coordination and SIP-R02 closure; 86–90 Booking packages and SIP-R03 closure; 91–95 Payment packages and 7.3.3 closure; 96–100 cross-service packages and 7.3.4 closure. Exact individual wording 86–100 unavailable; do not invent.
- IP-DEC101: DBC/PPR/VAC classification — Approved
- IP-DEC102: Canonical dependencies and consolidated structure — Approved
- IP-DEC103: Scoped SIC eligibility, no new gate — Approved
- IP-DEC104: Retain blockers/restrictions/gates and unified handoff — Approved
- IP-DEC105: 7.3.5 conditional closure — Approved
- IP-DEC106: Final review FPR01–06 — Approved
- IP-DEC107: Retain 105 decisions, 45 packages, dependencies/SIC — Approved
- IP-DEC108: Retain pending TC decisions and all gates; no authorization — Approved
- IP-DEC109: Official planning and status files — Approved
- IP-DEC110: 7.3 conditional closure; no automatic 7.4 — Approved

## Canonical blockers, dependencies and verification
## Blocker register — inherited source status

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


## Blocker links
| BLK | IRM scope (F/T prefixes) | IRA verification | SRE-IR |
| --- | --- | --- | --- |
| C01 | T10/11/23; F12/13 | SV08; RV08 | 05/06/08 |
| C02 | T12; F12 | SV08; RV08 | 02/06 |
| C03 | T09; F15 | SV08; RV07 | 10 |
| C04 | T10/23; F12/13 | SV08; RV03/08 | 06 |
| C05 | T13; F12/13/15 | SV08; RV08 | 07/08 |
| P01 | F19/23 | SV09; RV09 | 02 |
| P02 | T15/22/24; F19/23 | SV09; RV10/11 | 07/08/09 |
| P03 | T16; F16/26 | SV09; RV10/16 | 02/06 |
| S01 | T18; 14 internal APIs | SV10; RV12 | 12 |
| S02 | T17/19; 39 external APIs | SV11; RV12/13 | 11/12 |
| S03 | T20/25; four CB | SV12; RV14 | 13 |
| V01 | T26 | SV03/04 | 15 |
| V02 | T27 | SV06/07; RV16 | 15 |
| V03 | T04/07/09 | SV05; RV01/03 | 14 |
| V04 | T28 | SV01/02 | 02 |
| V05 | T29 | RV01–16 | 15/16 |

## Dependency register (7.1.6/7.1.7 canonical numbering)
| ID | Predecessor | Successor | Type |
| --- | --- | --- | --- |
| IRA-DEP01 | CRB-R01 | CRB-R02 | Hard |
| IRA-DEP02 | CRB-R02 | CRB-R03 | Hard |
| IRA-DEP03 | VAL-R04 | Affected baseline work | Conditional |
| IRA-DEP04 | VAL-R03 | VAL-R01 | Hard |
| IRA-DEP05 | VAL-R01 | VAL-R02 | Hard |
| IRA-DEP06 | CRB-R01–04 relevant | CRB-R05 final alignment | Conditional |
| IRA-DEP07 | CRB-R01/R02 | BK13, CS12, WRK03 affected paths | Hard |
| IRA-DEP08 | CRB-R03 | UPDATE no-op | Hard |
| IRA-DEP09 | CRB-R04 | BK02 CREATE | Hard |
| IRA-DEP10 | PWR-R01 | Payment error mapping | Hard |
| IRA-DEP11 | PWR-R02 | WRK02/04, BK14, PS03 | Hard |
| IRA-DEP12 | PWR-R03 | Latest attempt/lost-key | Hard |
| IRA-DEP13 | GSR-R01 | Internal authentication | Hard |
| IRA-DEP14 | GSR-R02 | Gateway exposure | Hard |
| IRA-DEP15 | GSR-R03 | CB-protected calls | Hard |
| IRA-DEP16 | VAL-R03 | Affected schema/API fields | Conditional |
| IRA-DEP17 | DB-AM-ROOM-01 | Room migration/layout | Hard |
| IRA-DEP18 | Dependency compatibility | Application foundation | Hard |
| IRA-DEP19 | Service implementations | Cross-service integration | Integration |
| IRA-DEP20 | Implementation/test environment | Runtime evidence | Verification |
| IRA-DEP21 | GAP-06 | Resource allocation/schedule | Conditional |
| IRA-DEP22 | Acceptance evidence | Full Release Gate | Verification |

## Verification register
| ID | Static group | Status |
| --- | --- | --- |
| IRA-SV01 | Approved artifact identity | Partial |
| IRA-SV02 | Historical decision provenance | Partial |
| IRA-SV03 | Full OAS validation | Not Executed |
| IRA-SV04 | Reproducible read-only validation | Pending |
| IRA-SV05 | DB/API compatibility | Partial |
| IRA-SV06 | Semantic RTM | Partial |
| IRA-SV07 | Canonical TX audit | Partial |
| IRA-SV08 | Coordination contract consistency | Pending |
| IRA-SV09 | Payment contract consistency | Pending |
| IRA-SV10 | Internal permission matrix | Pending |
| IRA-SV11 | Gateway allowlist/precedence | Pending |
| IRA-SV12 | CB config/timeout budget | Pending |
| IRA-SV13 | Room amendment synchronization | Pending |
| IRA-SV14 | Technology dependency compatibility | Pending |
| ID | Runtime group | Status |
| --- | --- | --- |
| IRA-RV01 | Database migration | Not Executed |
| IRA-RV02 | Database isolation | Not Executed |
| IRA-RV03 | Transaction atomicity | Not Executed |
| IRA-RV04 | Booking concurrency | Not Executed |
| IRA-RV05 | Room History V01–32 | Not Executed |
| IRA-RV06 | Scheduling concurrency | Not Executed |
| IRA-RV07 | Deadline semantics | Not Executed |
| IRA-RV08 | Coordination consistency | Not Executed |
| IRA-RV09 | Payment idempotency | Not Executed |
| IRA-RV10 | Payment reconciliation | Not Executed |
| IRA-RV11 | Background workers | Not Executed |
| IRA-RV12 | Security | Not Executed |
| IRA-RV13 | Gateway isolation | Not Executed |
| IRA-RV14 | Circuit Breaker | Not Executed |
| IRA-RV15 | Performance | Not Executed |
| IRA-RV16 | MVP acceptance | Not Executed |

## Conditions and handoff
DBC design-before-code; PPR package prerequisites; VAC verification-after-code. SIC01–10: approved MVP scope; verified relevant source; sufficient contracts; hard dependencies complete; relevant conditional dependencies resolved; DB/API/TX consistent; security/resilience defined; acceptance criteria and verification plan; restrictions in handoff; explicit user authorization. N/A requires reason. No new gate. Foundation before dependent local logic; independent local participants under shared contracts; integration requires relevant participants, not all services. XSP04/05 before affected XSP06/07 integration; XSP02/03 and relevant APIs before frontend integration; XSP12 requires implementation/environment. Handoff fields: ID/name, FR/rule/IRM, contract, deliverables, DBC/PPR, restrictions, verification, completion, authorization, evidence.
All SRE-IR01–16, CO/PW/GSR-IR01–12, TD01–04, GAP01–06, DBH01–16, API-ISSUE01–68, historical restrictions and room amendment retained by reference to readiness and 07A. 107 acceptance criteria, TC-CO-V01–49 and room V01–32 retained; V18 split actual/no-op. Deduplicate execution not criteria. No new PASS.

## Final review and limitations
FPR01 canonical dependency rows control over summary counts; FPR02 PUT /api/v1/users/me; FPR03 remove unsupported TPF range; FPR04 SV13 room amendment synchronization; FPR05 API counts User 5, Cinema 24, Booking 19, Payment 5; FPR06 exhaustive package graph/SIC assessment pending. Detailed package scopes/dependencies and individual decision wording not fully recovered; this is a condensed register, not a verbatim reconstruction. Reopen relevant approved sources before affected work. Full OAS not executed, semantic RTM/DB audit partial, runtime not executed. All 16 blockers retained, zero fully resolved, P01 design resolved only. G7-01 Passed Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. 07.A Closed with Conditional Handoff. 7.4–7.6 and phase 8 Not Started. No code, WBS or scheduling.
