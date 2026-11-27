# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 07_implementation_readiness_assessment.md (nguồn gốc)

# CMS-IRA-001 — Implementation Readiness Assessment v1.0

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

Approved with Conditions — 2026-11-27. User approved IRA-DEC01–56 and final corrections. 7.1 Completed with Conditions. G7-01 Passed for controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted; inherited validation Partial PASS. 7.2 Not Started. This is a consolidated assessment, not a new design specification. Read with CMS-IRM-001 and CMS-SR-001.

## 1. Authority and scope
Approved 00–06, inventory, RTM, four YAML, approved amendments and recovery decisions remain authoritative; supersession only for explicitly affected content. Historical retrieval targeted only. Proposed/TBD not implementation authority. Integrated 05 currently readable, approved archive byte identity unverified. VAL-R04 applies before affected work. No new services, tables, endpoints, states, workers or refund. Retain 4 services/4 private DB/16 tables/36 canonical TX/4 CB/4 workers/56 inventory entries (39 external,14 internal active,3 deferred),83 schemas,74 FR (60 Must,8 Should,6 Could). Source report sections 1–8 retain full technical handoff and original issue references.

## 2. Readiness rules
Four levels: design approval, planning readiness, implementation readiness, release readiness. Authorization independent. Five statuses: Ready for Planning (planning only), Conditional (planning with conditions), Blocked (resolution planning only for affected scope), Verification Pending (design defined, evidence lacking), Deferred (outside MVP). IR-RULE01 component/flow assessment; 02 scoped propagation; 03 missing essential design is Blocked; 04 missing runtime evidence not automatically planning Blocked; 05 planning not authorization; 06 no automatic blocker closure; 07 retain secondary conditions. IR-C01–12 respectively source authority, scope completeness, architecture, database, API, transaction consistency, security, resilience, traceability, dependency, verification, restrictions. Criterion outcomes Satisfied/Partially Satisfied/Not Satisfied/Not Verified/N/A. No average score gate. VR-PRE resolution, VR-STATIC, VR-RUNTIME, VR-ACCEPT retained.

## 3. Functional and technical assessment
See CMS-IRM-001 for 27 functional and 31 technical rows and final distributions. User, Cinema, Booking, Payment and portals overall Conditional; integrated CREATE/UPDATE/CANCEL Blocked; internal authentication and affected coordination recovery Blocked. Independent local functions retain planning readiness. JWT/RBAC, payment reconciliation, workers, gateway, CB, deployment conditional. No service-wide coding permission. Earlier detailed IRA-US/CS/BK/PS/TEC assessments are retained; aggregate rows do not override independent branches. Group A local planning, B conditional planning, C resolution planning. Risks IRA-RISK01–10: coordination inconsistency, Safe Abort, uncertain payment release, internal auth (critical); cutoff, DB/API mismatch, gateway RBAC, workers, runtime evidence (high); resources/deadline unknown.

## 4. Database and architecture issues
Retain DB-ISSUE register including partial 42, DBH01–16 (original details incomplete), TD01–04, GAP01–06, IMP-FIND01–04 and all earlier findings. Do not reconstruct missing individual issue dispositions. Canonical DB-TX-F catalog in CMS-SR-001 supersedes historical numbering for planning. MySQL8.4 LTS InnoDB, private DB/accounts, no cross DB access, local transactions, READ COMMITTED, pessimistic locks, Flyway, Hibernate validate. Physical schema/constraints conditional VAL-R03. Lock order and atomicity require runtime evidence; no HTTP under locks. DB-AM-ROOM-01 D01–15 approved, V01–32 not executed: monotonic has_showtime_history, CS04 initializes, CS05 locks/checks, CS06/10 set true atomically; never reset. Existing DB history unknown blocks affected migration; fresh DB and legacy paths distinct; no guessing legacy flag. Preserve DBD-140 movie duration rule and Decision Time under Lock; D38 conditional, RG-02 not extended. Payment uniqueness and durable outcomes require verification. Architecture: four service boundaries retained; exact dependency versions at 7.2; gateway/security/CB/worker conditions retained; GAP-06 instructor/resources/deadline pending. TD01 locking/fencing, TD02 durable payment/replay, TD03 semantic audit, TD04 compatibility/runtime evidence. No issue closed by assessment.

## 5. Blocker resolution acceptance
Source status and affected scope in CMS-IRM-001 and CMS-SR-001 §4. The following are assessment acceptance requirements, not completed contracts. Each requires applicable static consistency and runtime evidence before acceptance of implementation; runtime evidence is not prerequisite to planning.

| Blocker | Readiness | Acceptance requirements (IRA-AC family) |
|---|---|---|
| C01 | Blocked | Immutable context; present/absent operation semantics; tombstone/fence late race; CS12 release; prohibited commit boundary; contract consistency; concurrency/replay/unknown tests |
| C02 | Conditional | No-op detection; admission; version; block/sync; terminal replay/completion; persistent contract consistency |
| C03 | Conditional | Lock set; DB time; strict cutoff; decision/commit/rollback; durable rejection/replay; unknown same ID; no RG-02 extension |
| C04 | Blocked | Exact context; result; abort intent; immutable validation compatibility; TX mapping; ownership/state; serialization/replay/recovery |
| C05 | Conditional | Error code/status; business vs technical; durable rejection; timeout/invalid response/CB OPEN; same ID; final contract alignment |
| P01 | Verification Pending | Five approved aliases; HTTP 409; static mapping; runtime mapping/no new codes |
| P02 | Conditional | Observation enum; batch/scheduling; query first max one query plus conditional replay; no invalid auth/context fallback; NOT_FOUND not FAILED; no new unresolved attempt; BK06/07 invariants |
| P03 | Conditional | Local projection fields; selection/tie-break; ownership; lost-key behavior; unresolved vs FAILED; eligibility; reload/lost response tests |
| S01 | Blocked | 14 internal APIs; caller identity/credentials; permission matrix; invalid credentials; no worker user JWT; internal isolation; security tests |
| S02 | Conditional | 39 exact method/path; confirmed-orders precedence; public/auth/ADMIN; default deny; no internal/deferred exposure; owner even ADMIN; route tests |
| S03 | Conditional | Four CB config; timeout budget; exception classification; state; no auto retry; no durable failure inference; observability tests |
| V01 | Verification Pending | Full OAS validator; four YAML; reproducible; read-only; SRC-FIN-F09 coupling; report; input fingerprint |
| V02 | Conditional | 74 FR/priorities; FR→Rule→API→TX→Test; N/A; missing links; semantic mismatch; designed vs implemented vs verified; deferred |
| V03 | Conditional | Types/range/length/nullability/format; enum/state/result; timestamp; collation; money; boundary tests; mismatch approval |
| V04 | Conditional | Manifest; approval; supersession; archive fingerprint; integrated DB/amendment; unverified provenance; no old/unapproved reconstruction |
| V05 | Verification Pending | Test groups; traceability; environment/data; expected evidence; plan vs executed; historical evidence retained; no runtime release PASS |

0 fully resolved, 1 design resolved, 15 other unresolved. 16 deliverables approved as work items only. Acceptance criterion count correction: prior 103 was arithmetic error; original enumerated groups total 107 (7+6+7+7+6+4+7+7+7+7+7+7+7+7+7+7). This table summarizes rather than reproduces each original criterion verbatim.

## 6. Verification and dependency classification
VC01 source, VC02 design, VC03 static, VC04 runtime, VC05 project confirmation. VT01 planning prerequisite, VT02 implementation prerequisite, VT03 implementation verification, VT04 integration prerequisite, VT05 release prerequisite, VT06 deferred. CRB01–05, PWR02/03, GSR01–03, VAL03: design/static/runtime; PWR01 and VAL02/05: static/runtime; VAL01 static; VAL04 source. VC05 GAP06 separately. VAL05 plan before affected implementation; runtime evidence after. DEP01 hard, DEP02 conditional, DEP03 integration, DEP04 verification. Canonical IRA-DEP01–22 in matrix (7.1.6 numbering; earlier preliminary 7.1.4 numbering not used as canonical). CRB-R01→R02→R03; VAL-R03→R01→R02; VAL-R04 before affected work; CRB-R05 aligns final contracts. Cutoff/payment/security analysis parallel when sources suffice. No WBS or duration established. Verification lifecycle Not Executed→Executed→PASS/FAIL/Blocked→Reviewed; record ID, requirement/decision, artifact version, preconditions, expected/actual, evidence, status, finding. SV01–14/RV01–16 in matrix. Inherited evidence CMS-SR-001 §6 only; full OAS not executed, semantic RTM and compatibility partial; all runtime groups not executed.

## 7. Restrictions and authorization
All SRE-IR01–16 and CO/PW/GSR-IR01–12 retained (CMS-SR-001 §5). SIC01–10: approved MVP scope; verified relevant source; sufficient business/technical contracts; hard dependencies complete; relevant conditional dependencies resolved; DB/API and TX consistent; security/resilience defined; acceptance criteria and verification plan; restrictions in handoff; explicit user authorization. No implementation, migration or runtime test authorized here. G7-01 is not a coding gate. Scoped implementation eligibility is not a new formal gate.

## 8. Final review and gate
IRA-FIN-F01 counts verified from rows (earlier claim of service distribution mismatch withdrawn); F02 F13 CANCEL corrected to Blocked, F06/F08 aggregate conditions preserved; F03 coverage supplement in matrix; F04 semantic RTM remains open; F05 provenance remains partial. Final matrix 58 rows: 10 Ready,29 Conditional,8 Blocked,10 Verification Pending,1 Deferred. Counts not progress percentages.

| Gate condition | Final disposition |
|---|---|
| C01 Source Authority | Satisfied for controlled planning: hierarchy and usable source boundaries established; archive identity not verified; VAL-R04 retained |
| C02 Blocker Assessment | Satisfied, 16 assessed |
| C03 Deliverable Assessment | Satisfied, 16 assessed |
| C04 DB/Architecture Assessment | Satisfied at assessment level; issues retained |
| C05 Pre-implementation Conditions | Satisfied, prerequisites classified |
| C06 Verification Classification | Satisfied, evidence gaps retained |
| C07 Restrictions Mapping | Satisfied, restrictions retained |
| C08 Final Readiness Matrix | Satisfied, user approved corrections |
| C09 Planning Conflict Review | Satisfied for bounded planning: unresolved scopes excluded from unconditional implementation; no known global planning blocker |
| C10 Final User Approval | Satisfied, explicit approval IRA-DEC49–56 and controlled planning |

G7-01 Passed for controlled planning only. No waiver of unresolved conditions. 7.1 Completed with Conditions. Full Release Gate Not Passed; Codex Not Granted. PG01 contract resolution, PG02 compatibility/refinement, PG03 verification/evidence; parallel subject to dependencies. GAP06 prevents definitive resource/schedule baseline. No change to phases 1–6 approval status.

## 9. Approved decision register
All IRA-DEC01–56 approved in eight groups (01–08 through 49–56). Summary by ID, not verbatim historical transcript.
- IRA-DEC01: Four readiness levels — Approved.
- IRA-DEC02: Five statuses and IR-RULE01–07 — Approved.
- IRA-DEC03: IR-C01–12 — Approved.
- IRA-DEC04: Component assessment/no average — Approved.
- IRA-DEC05: G7-01 controlled planning — Approved.
- IRA-DEC06: Ten gate conditions — Approved.
- IRA-DEC07: Four verification groups — Approved.
- IRA-DEC08: Separate gate/authorization/release — Approved.
- IRA-DEC09: User assessment — Approved.
- IRA-DEC10: Cinema assessment — Approved.
- IRA-DEC11: Booking assessment — Approved.
- IRA-DEC12: Payment assessment — Approved.
- IRA-DEC13: Eight technical groups — Approved.
- IRA-DEC14: Planning groups A/B/C — Approved.
- IRA-DEC15: Risk register — Approved.
- IRA-DEC16: No service-wide authorization — Approved.
- IRA-DEC17: Coordination blockers — Approved.
- IRA-DEC18: Payment blockers — Approved.
- IRA-DEC19: Security blockers — Approved.
- IRA-DEC20: Validation blockers — Approved.
- IRA-DEC21: Acceptance criteria — Approved.
- IRA-DEC22: Dependencies — Approved.
- IRA-DEC23: Restrictions and pre/post classification — Approved.
- IRA-DEC24: Blocker matrix/no authorization — Approved.

- IRA-DEC25–32: Database and architecture assessment decisions IRA-DEC25–32 (approved as group; exact individual wording not reproduced in available context)
- IRA-DEC33: VC01–05 — Approved.
- IRA-DEC34: VT01–06 — Approved.
- IRA-DEC35: 16 deliverable classifications — Approved.
- IRA-DEC36: DEP01–04 and IRA-DEP01–22 — Approved.
- IRA-DEC37: SV01–14 and inherited evidence — Approved.
- IRA-DEC38: RV01–16 and evidence lifecycle — Approved.
- IRA-DEC39: Restriction mapping — Approved.
- IRA-DEC40: Scoped eligibility SIC01–10 — Approved.
- IRA-DEC41: Matrix structure and IRM-R01–06 — Approved.
- IRA-DEC42: 27 functional rows — Approved.
- IRA-DEC43: 31 technical rows — Approved.
- IRA-DEC44: 16 blocker mapping — Approved.
- IRA-DEC45: Dependency/blocked scope matrix — Approved.
- IRA-DEC46: Verification and IRM-AC01–08 — Approved.
- IRA-DEC47: Restrictions/authorization — Approved.
- IRA-DEC48: Dashboard and baseline preservation — Approved.
- IRA-DEC49: Final review findings — Approved.
- IRA-DEC50: F13 correction and coverage supplement — Approved.
- IRA-DEC51: Gate assessment — Approved.
- IRA-DEC52: Scoped blockers/planning boundaries — Approved.
- IRA-DEC53: Controlled planning disposition — Approved.
- IRA-DEC54: Retain blockers/deliverables/gaps — Approved.
- IRA-DEC55: No coding/full release — Approved.
- IRA-DEC56: Official documents and handoff — Approved.

## 10. Handoff
7.2 Technology & Project Foundation Planning only on explicit request; 7.3 service/cross-service, 7.4 WBS/scheduling, 7.5 testing/integration/deployment planning, 7.6 Codex handoff all Not Started; phase 8 Not Started. No new source validation or runtime tests. Consolidation limitations: exact individual IRA-DEC25–32 wording and some earlier detailed acceptance/issue registers are not reproduced; retrieve targeted original approval records when required, do not infer. Project Sources not modified by this export.


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.

### AM-07A-12
BR-DEC01–08, VER-DEC01–06: retain 16 blockers, 74 FR (60/8/6), 4 services/DB,16 tables,36 TX,53 active API (39/14),3 deferred,4 CB/worker. Reuse 107 acceptance criteria, IRA-SV01–14/RV01–16, TC-CO-V01–49 and room V01–32. Read-only OAS validator separate from historical review.py; fingerprint input/output, no mutation. Semantic RTM FR→rule→API/mechanism→TX→criterion→evidence; missing links explicit, no invented historical IDs. Deduplicate execution not criteria. SIC01–10/IRA-DEP01–22 scoped prerequisites; runtime after authorized implementation. Evidence version/environment/expected/actual/status; no inherited automatic PASS. G7-01 controlled planning only; full gate not passed; Codex not granted.


---

# Phần 2 — 07_implementation_readiness_matrix.md (nguồn gốc)

# CMS-IRM-001 — Implementation Readiness Matrix v1.0

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

Approved with Conditions — 2026-11-27. IRA-DEC41–56 approved. G7-01 Passed (controlled planning only); all coding authorization Not Granted. Read with CMS-IRA-001 and CMS-SR-001.

## Functional matrix (27 rows)
| ID | Area | Scope | Readiness | TX | Conditions |
| --- | --- | --- | --- | --- | --- |
| IRM-F01 | User | Registration & Login | Ready for Planning | US01 | VAL-R03; GSR-R02 |
| IRM-F02 | User | Personal Profile | Ready for Planning | US02 | VAL-R03; GSR-R02 |
| IRM-F03 | User | Admin User Monitoring / ADMIN seed | Ready for Planning | US04; read-only | GSR-R02; FR-SYS01 |
| IRM-F04 | User | Password Change / Reset | Deferred | US03/05 | Deferred |
| IRM-F05 | Cinema | Public Movie Catalog | Ready for Planning | Read-only | VAL-R03; GSR-R02 |
| IRM-F06 | Cinema | Movie Administration | Conditional | CS01/02 | DBD-140; VAL-R03 |
| IRM-F07 | Cinema | Genre Management | Ready for Planning | CS03 | VAL-R03 |
| IRM-F08 | Cinema | Room Creation | Verification Pending | CS04 | DB-AM-ROOM-01 |
| IRM-F09 | Cinema | Physical Seat Layout | Conditional | CS05 | DB-AM-ROOM-01; VAL-R03 |
| IRM-F10 | Cinema | Showtime Draft & Publication | Verification Pending | CS06/07 | GAP-04; DB-AM-ROOM-01 |
| IRM-F11 | Cinema | Public Showtime Discovery | Ready for Planning | Read-only | VAL-R03; GSR-R02 |
| IRM-F12 | Cinema | Showtime UPDATE | Blocked | CS08/09/10/12; BK08/09/15 | CRB-R01–03/R05 |
| IRM-F13 | Cinema | Showtime CANCEL | Blocked | CS08/09/11/12; BK10/11/12 | CRB-R01/R02/R05 |
| IRM-F14 | Booking | Seat Inventory & Availability | Conditional | BK01 | VAL-R03; GSR-R01/R03 |
| IRM-F15 | Booking | Create Booking Order | Blocked | BK02 | CRB-R04/R05; CRB-R01/R02 for integrated recovery |
| IRM-F16 | Booking | Personal Order Query | Conditional | Read-only | PWR-R03; VAL-R03 |
| IRM-F17 | Booking | Personal Order Cancellation | Verification Pending | BK03 | VAL-R05 |
| IRM-F18 | Booking | Order Expiration | Verification Pending | BK04; WRK01 | VAL-R05 |
| IRM-F19 | Booking | Payment Initiation | Conditional | BK05 | PWR-R01/R02; GSR-R01/R03 |
| IRM-F20 | Booking | Payment Outcome Application | Verification Pending | BK06/07 | VAL-R05; PWR-R02 recovery |
| IRM-F21 | Booking | Ticket Retrieval & Validity | Verification Pending | BK06; read-only | VAL-R05 |
| IRM-F22 | Booking | Admin Booking Monitoring | Conditional | Read-only | VAL-R03; GSR-R02 |
| IRM-F23 | Payment | Payment Execution | Conditional | PS01/02 | PWR-R01/R02; GSR-R01/R03 |
| IRM-F24 | Payment | Personal Transaction Query | Ready for Planning | Read-only | GSR-R02; VAL-R03 |
| IRM-F25 | Payment | Admin Transaction Monitoring | Ready for Planning | Read-only | GSR-R02; VAL-R03 |
| IRM-F26 | Frontend | Customer Portal | Conditional | Multiple | PWR-R03; GSR-R02; CRB-R04 |
| IRM-F27 | Frontend | Admin Portal | Conditional | Multiple | CRB-R01–03/R05; GSR-R02 |

## Technical matrix (31 rows)
| ID | Area | Scope | Readiness | Conditions |
| --- | --- | --- | --- | --- |
| IRM-T01 | Foundation | Technology Stack | Conditional | IRA-DEP18; SV14 |
| IRM-T02 | Foundation | Service Boundaries | Ready for Planning | 4 business services |
| IRM-T03 | Database | Private Data Ownership | Ready for Planning | RV02 |
| IRM-T04 | Database | Physical Schema | Conditional | VAL-R03 |
| IRM-T05 | Database | Flyway & Migration | Conditional | RV01; fresh/existing DB |
| IRM-T06 | Database | Room History Amendment | Conditional | DB-AM-ROOM-01 D01–15 V01–32 |
| IRM-T07 | Database | Canonical Transaction Catalog | Conditional | VAL-R02/R04 |
| IRM-T08 | Database | Locking & Atomicity | Verification Pending | RV03/04/06 |
| IRM-T09 | Database | Deadline Semantics | Conditional | CRB-R04; D38; RG-02 |
| IRM-T10 | Coordination | Persistent Operation Contract | Blocked | CRB-R01 |
| IRM-T11 | Coordination | Safe Abort & Fencing | Blocked | CRB-R01/R02 |
| IRM-T12 | Coordination | UPDATE No-op | Blocked | CRB-R03 |
| IRM-T13 | Coordination | Cross-service Error Translation | Conditional | CRB-R05 |
| IRM-T14 | Payment | Payment Uniqueness | Verification Pending | RV09 |
| IRM-T15 | Payment | Payment Recovery Contract | Conditional | PWR-R02 |
| IRM-T16 | Payment | Latest Attempt Projection | Conditional | PWR-R03 |
| IRM-T17 | Security | JWT / RBAC / Ownership | Conditional | GSR-R02; RV12 |
| IRM-T18 | Security | Internal Service Authentication | Blocked | GSR-R01 |
| IRM-T19 | Gateway | API Gateway Routing | Conditional | GSR-R02 |
| IRM-T20 | Resilience | Circuit Breaker Configuration | Conditional | GSR-R03 |
| IRM-T21 | Workers | WRK01 Expiry | Verification Pending | BK04; RV11 |
| IRM-T22 | Workers | WRK02 Booking Reconciliation | Conditional | PWR-R02; BK14 |
| IRM-T23 | Workers | WRK03 Cinema Coordination | Blocked | CRB-R01/R02; CS13 |
| IRM-T24 | Workers | WRK04 Payment Pending | Conditional | PWR-R02; PS03 |
| IRM-T25 | Observability | Logging & Metrics | Conditional | GSR-R03 |
| IRM-T26 | Validation | OpenAPI Validation | Conditional | VAL-R01 |
| IRM-T27 | Validation | Semantic Traceability | Conditional | VAL-R02 |
| IRM-T28 | Validation | Source Authority | Conditional | VAL-R04 |
| IRM-T29 | Validation | Runtime Verification | Verification Pending | VAL-R05; RV01–16 |
| IRM-T30 | Deployment | Deployment Foundation | Conditional | GAP-06 |
| IRM-T31 | Project | Project Feasibility | Conditional | GAP-06; DEP21 |

## Distribution
| Status | Functional | Technical | Total |
| --- | --- | --- | --- |
| Ready for Planning | 8 | 2 | 10 |
| Conditional | 9 | 20 | 29 |
| Blocked | 3 | 5 | 8 |
| Verification Pending | 6 | 4 | 10 |
| Deferred | 1 | 0 | 1 |

## Coverage supplements (not additional matrix rows)
FR-SYS01→F03; 02→F19/20,T15/22/24; 03→F12/13/15/20,T08/10/11/14; 04→T13/17/19,F26/27; 05→F26; 06→F27; 07 dashboard Could, conditional selection only. User lock/unlock, email, password change/reset, deferred payment history/revenue remain outside MVP per approved scope. Cinema trailer/room status deferred; calendar Could subject to selection. No automatic inclusion of Could. F06 conditional for duration changes; independent movie operations retain earlier readiness. F13 corrected to Blocked integrated workflow. F08 retains verification pending at aggregate level, independent creation design ready for planning. Lost-key branch F16/26 blocked pending PWR-R03. Internal calls blocked pending GSR-R01. All 74 FR retained; semantic mapping VAL-R02 remains open.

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

## Verification mapping
| Area | SV | RV |
| --- | --- | --- |
| User/security | 05/10/11 | 12/13 |
| Movie/genre | 05/06 | 03/16 |
| Room | 05/13 | 01/05/06 |
| Showtime | 05/07/13 | 06/07 |
| Coordination | 07/08 | 03/08 |
| Booking CREATE | 05/08 | 04/07 |
| Payment | 05/09 | 09/10 |
| Workers | 08/09/12 | 10/11 |
| Gateway | 10/11 | 12/13 |
| CB | 12 | 14 |
| DB | 05/07/13 | 01/02/03 |
| Foundation | 14 | Build/integration |
| Acceptance | 06 | 16 |

## Restrictions and acceptance
All SRE-IR01–16 and CO/PW/GSR-IR01–12 apply; mapping is nonexclusive. IRM-AC01–08: preserve scope; functional status/conditions; technical assessment; all 16 blockers linked; dependencies retained; static/runtime separated; blocked scope restrictions; authorization separate. No unconditional implementation of any row. Blocked rows permit resolution planning only. Conditional rows retain prerequisites. Evidence is inherited Partial PASS, not new tests. API coverage User 5 external/0 internal/1 deferred; Cinema 21/3/0; Booking 10/9/0; Payment 3/2/2.


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.

### AM-07A-12
BR-DEC01–08, VER-DEC01–06: retain 16 blockers, 74 FR (60/8/6), 4 services/DB,16 tables,36 TX,53 active API (39/14),3 deferred,4 CB/worker. Reuse 107 acceptance criteria, IRA-SV01–14/RV01–16, TC-CO-V01–49 and room V01–32. Read-only OAS validator separate from historical review.py; fingerprint input/output, no mutation. Semantic RTM FR→rule→API/mechanism→TX→criterion→evidence; missing links explicit, no invented historical IDs. Deduplicate execution not criteria. SIC01–10/IRA-DEP01–22 scoped prerequisites; runtime after authorized implementation. Evidence version/environment/expected/actual/status; no inherited automatic PASS. G7-01 controlled planning only; full gate not passed; Codex not granted.
