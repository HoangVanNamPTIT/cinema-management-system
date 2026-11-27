# CMS WBS & Scheduling Baseline v1.0

Approved by user — 2026-11-27. 7.4 Planning Completed with Conditions; 7.4.7 closed. WBS-DEC01–110 approved. This is a condensed official handoff, not a verbatim transcript. Missing historical details are explicitly retained as limitations; no reconstructed graph is represented as original evidence.

## 1. Authority and baseline
Read 00_project_status.md first, then 01–06, 07_implementation_readiness.md, 07_technology_foundation.md, 07_implementation_planning.md, 07A_blocker_resolution.md and four YAML contracts as applicable. Latest approved amendments supersede only affected clauses. IP-DEC01–110, FPR01–06 retained. No new application code, authorization, runtime PASS or release approval.

74 FR (60 Must/8 Should/6 Could), 4 services/private databases, 16 tables, 36 TX, 53 active APIs (39 external/14 internal), 3 deferred, 83 schemas, 4 CB, 4 workers. Full Approved Scope means inventory of 74 FR; active/conditional workload means 65 FR (60 MVP + 5 optional), 9 deferred retained but not estimated for execution. Deadline 2026-12-01 hour TBD; one developer, Codex assistance, RAM16 GB, C free 10 GB and other drive 146 GB reported; CPU/virtualization, Docker/MySQL and actual availability unverified. GAP-06 partial; Critical Schedule Risk active.

## 2. WBS foundation
7.4.1 Completed; 7.4.2–7.4.7 Completed with Conditions. Four levels: CMS / WS / package / task. WS01 technical prerequisites, WS02 User, WS03 Cinema, WS04 Booking, WS05 Payment, WS06 cross-service. 45 packages, 133 tasks (15/25/35/15/43), 85 supporting units (84 contract packages + CRB-R01). No double count. WBS-R01–10: full scope; preserve IDs; no duplicate effort; deliverable/completion; lean granularity; blocker trace; verification trace; no invented decisions; MVP First not reduction; planning not authorization.
Dictionary fields: ID/name, objective, FR/rule/IRM and contracts, tasks, deliverables, priority, DBC/PPR/VAC, dependencies, restrictions, completion, O/M/P, resource, authorization, evidence, source status. Task types SRC/DES/FND/IMP/INT/VER/FIX/DOC. Source status Verified/Partial/Missing; distinguish inherited/derived/proposed/unverified. Priorities P prerequisite, M Must, O optional, M/O mixed, D deferred. All packages Planning Approved, eligibility not fully demonstrated, authorization Not Granted, execution Not Started. Ready requires eligibility and explicit authorization. Execution: Not Started → Ready → In Progress → Implemented → Under Verification → Completed; Blocked as applicable; non-code skips Implemented. DoD: mandatory tasks, deliverables, contracts, acceptance, evidence, no blocking issue, traceable handoff. Config: build/startup; migration: schema evidence; business: rules/TX; API: method/path/schema/status/error/security; coordination: durable context/fence/idempotency; UI: backend authoritative; integration: evidence; verification: expected/actual; documentation: traceable.

## 3. WBS dictionary and effort
Each semicolon-separated task is indexed T01 onward under the package ID. Task title identifies deliverable; apply category completion rules above and exact approved contracts. All effort PH includes human review/test/fix; supporting work separately only when not counted in owner. Detailed original task-specific completion wording is not fully recoverable here; verify before handoff.

| Package | Approved title | Tasks in ID order | O/M/P | PERT |
|---|---|---|---|---:|
| USR-IP01 | Persistence & Service Foundation | service configuration; migration/persistence mapping | 2/3/5 | 3.17 |
| USR-IP02 | Account Registration | registration validation; account persistence/password hashing; registration API | 2/3/5 | 3.17 |
| USR-IP03 | Authentication & JWT | credential auth; JWT signing/claims; login API | 3/5/8 | 5.17 |
| USR-IP04 | Personal Profile | profile retrieval; profile update | 1/2/4 | 2.17 |
| USR-IP05 | Administration & ADMIN Seed | ADMIN seed; user admin query | 1/2/4 | 2.17 |
| USR-IP06 | User Service Verification | persistence/TX tests; registration/profile tests; auth tests | 2/4/7 | 4.17 |
| CIN-IP01 | Persistence & Service Foundation | service config; migration/mapping | 2/4/7 | 4.17 |
| CIN-IP02 | Movie & Genre Administration | movie management; genre management; admin query APIs | 3/5/8 | 5.17 |
| CIN-IP03 | Room & Physical Seat Management | room management; physical seat layout; persistent room history enforcement | 3/5/9 | 5.33 |
| CIN-IP04 | Showtime Draft & Publication | draft creation/validation; publication workflow; admin showtime query | 4/7/12 | 7.33 |
| CIN-IP05 | Public Catalog & Discovery | public movie list/detail; public showtime discovery | 2/3/5 | 3.17 |
| CIN-IP06 | Coordination Foundation | coordination persistence; guard/fencing/context; internal coordination endpoints | 5/9/16 | 9.50 |
| CIN-IP07 | Showtime Mutation & Cancellation | mutation admission/classification; update workflow; cancellation workflow | 5/9/16 | 9.50 |
| CIN-IP08 | Coordination Recovery & Resilience | WRK03 recovery; abort/terminal reconciliation; recovery metadata | 4/7/13 | 7.50 |
| CIN-IP09 | Cinema Service Verification | catalog/room tests; showtime concurrency tests; coordination/recovery tests | 4/7/12 | 7.33 |
| BKG-IP01 | Persistence & Service Foundation | service config; migration/mapping | 2/4/7 | 4.17 |
| BKG-IP02 | Seat Inventory & Availability | inventory initialization; seat availability query | 2/4/7 | 4.17 |
| BKG-IP03 | Coordination Foundation | coordination persistence; fencing/tombstone/abort guard; internal operation/query/abort handling | 5/9/16 | 9.50 |
| BKG-IP04 | Booking Order Creation | admission/cutoff; atomic seat allocation; order creation API | 5/9/16 | 9.50 |
| BKG-IP05 | Order Cancellation & Expiration | customer cancellation; expiration TX; WRK01 | 3/5/9 | 5.33 |
| BKG-IP06 | Payment Admission | payment eligibility; payment attempt/idempotency; initiation API | 3/6/10 | 6.17 |
| BKG-IP07 | Payment Outcome & Ticket Issuance | SUCCESS application; FAILED application; ticket issuance | 4/7/12 | 7.33 |
| BKG-IP08 | Payment Reconciliation | recovery metadata; query-first reconciliation; WRK02 | 4/7/13 | 7.50 |
| BKG-IP09 | Showtime Mutation Participation | mutation block; schedule/version sync; mutation completion | 4/7/12 | 7.33 |
| BKG-IP10 | Showtime Cancellation Participation | cancellation block; cancellation processing; cancellation completion | 4/7/12 | 7.33 |
| BKG-IP11 | Order, Ticket & Admin Read APIs | personal order queries; ticket retrieval; admin queries/latest-attempt projection | 3/5/9 | 5.33 |
| BKG-IP12 | Booking Service Verification | inventory/order concurrency tests; deadline/cancellation tests; payment/ticket tests; coordination/recovery tests | 6/10/18 | 10.67 |
| PAY-IP01 | Persistence & Service Foundation | service config; migration/mapping | 2/3/5 | 3.17 |
| PAY-IP02 | Payment Admission & Idempotency | request validation; durable payment acceptance; internal execution endpoint | 3/5/9 | 5.33 |
| PAY-IP03 | Payment Outcome Processing | approved payment simulation; terminal outcome persistence | 2/4/7 | 4.17 |
| PAY-IP04 | Pending Recovery & Internal Query | internal query; recovery metadata; WRK04 | 3/6/11 | 6.33 |
| PAY-IP05 | Personal & Admin Transaction Query | personal transaction query; admin list/detail | 2/3/5 | 3.17 |
| PAY-IP06 | Payment Service Verification | admission/idempotency tests; outcome/recovery tests; query/security tests | 3/5/9 | 5.33 |
| XSP-IP01 | Shared Project Foundation | repo/Maven; dependency compatibility; config/dev environment | 4/7/12 | 7.33 |
| XSP-IP02 | API Gateway | reactive gateway foundation; exact route config; precedence/exposure | 2/4/7 | 4.17 |
| XSP-IP03 | External Authentication & Authorization | JWT validation; RBAC/ownership integration; security boundary config | 3/5/9 | 5.33 |
| XSP-IP04 | Internal Service Communication & Security | REST client foundation; directional credentials; internal auth/endpoint authorization | 3/6/10 | 6.17 |
| XSP-IP05 | Circuit Breaker & Workflow Budget | four CB; timeout/budget; failure classification/fallback | 3/6/11 | 6.33 |
| XSP-IP06 | Cinema–Booking Coordination Integration | publication/inventory integration; booking admission coordination; mutation/cancellation integration; error/abort/recovery integration | 6/11/20 | 11.67 |
| XSP-IP07 | Booking–Payment Integration | payment execution integration; outcome application integration; query/replay/reconciliation integration | 4/8/14 | 8.33 |
| XSP-IP08 | Background Worker & Recovery Integration | worker scheduling/config integration; recovery communication integration; cross-worker consistency verification | 3/6/11 | 6.33 |
| XSP-IP09 | Customer Frontend | SPA foundation/auth UI; catalog/showtime UI; seat selection/booking UI; payment/recovery UI; personal orders/tickets/profile UI | 8/14/24 | 14.67 |
| XSP-IP10 | Administration Frontend | admin navigation/access guards; movie/genre/room UI; showtime admin UI; user/order/payment admin UI; approved supplementary UI | 7/12/21 | 12.67 |
| XSP-IP11 | Deployment & Observability Foundation | Compose/MySQL provisioning; frontend/NGINX deployment; health/logs/metrics/config | 4/7/13 | 7.50 |
| XSP-IP12 | Cross-service Verification & Evidence | E2E functional tests; security/gateway tests; concurrency/recovery/resilience tests; performance/acceptance tests; evidence consolidation | 7/13/23 | 13.67 |

All IP01 prerequisite; USR04/CIN04/CIN05/BKG11/XSP09/XSP10 mixed; XSP11 prerequisite/Must; other packages Must. Optional: FR-US06 profile update USR04-T02; CS09 genre filter CIN05-T01; CS28 room filter CIN04-T03; CS29 calendar XSP10-T05; BS17 status filter BKG11-T03. Deferred US08/09/10, CS10/17, BS19, PS13/14, SYS07. Deferred APIs US-AUTH03, PS-AUTH02, PS-ADM03.

### Primary traceability index (inventory, not semantic audit)
FR family prefixes omitted within each group:
- US01 USR02; US02 USR03; US03/04 USR03/XSP03; US05/06 USR04; US07 USR05.
- CS01–03 CIN02; CS04/05 CIN02/05; CS06 CIN05; CS07 CIN02; CS08/09 CIN05; CS12–16 CIN03; CS21 CIN04/XSP06; CS22 CIN07/BKG09/XSP06; CS23 CIN07/BKG10/11/XSP06; CS24 CIN04/05; CS25/26 CIN04/07; CS27 CIN05; CS28 CIN04; CS29 XSP10.
- BS01 BKG02; BS02–08 BKG04/XSP06/09; BS09 BKG07/XSP07; BS10/11 BKG05; BS12 BKG05/07/08/10; BS13/14 BKG11; BS15 BKG07/11; BS16/17 BKG11.
- PS01/02 BKG06; PS03 BKG06/PAY02; PS04 PAY02; PS05/06 PAY03/04; PS07 PAY04/05; PS08 PAY02/04 BKG08 XSP07; PS09 BKG06/PAY02; PS10 BKG06 XSP07/09; PS11/12 PAY05.
- SYS01 USR05; SYS02 BKG08 PAY04 XSP07/08; SYS03 relevant TX XSP05–08/12; SYS04 service errors XSP02/05–07/09/10; SYS05 XSP09; SYS06 XSP10.
Primary API ownership (API- prefix): USR02 US-PUB01; USR03 US-PUB02; USR04 US-AUTH01/02; USR05 US-ADM01. CIN02 CS-ADM01–09; CIN03 CS-ADM10–13; CIN04 CS-ADM14/16/18; CIN05 CS-PUB01–03; CIN06 CS-INT01–03; CIN07 CS-ADM15/17. BKG02 BK-AUTH01; BKG03 BK-INT01/08/09; BKG04 BK-AUTH02; BKG05 BK-AUTH05; BKG06 BK-AUTH07; BKG09 BK-INT02–04; BKG10 BK-INT05–07; BKG11 BK-AUTH03/04/06 BK-ADM01–03. PAY02 PS-INT01; PAY04 PS-INT02; PAY05 PS-AUTH01 PS-ADM01/02.
Primary TX (DB-TX-F-): USR02 US01; USR04 US02; USR05 US04; US03/05 deferred. CIN02 CS01–03; CIN03 CS04/05; CIN04 CS06/07; CIN06 CS08/09/12; CIN07 CS10/11; CIN08 CS13. BKG02 BK01; BKG03 BK13; BKG04 BK02; BKG05 BK03/04; BKG06 BK05; BKG07 BK06/07; BKG08 BK14; BKG09 BK08/09/15; BKG10 BK10–12. PAY02 PS01; PAY03 PS02; PAY04 PS03. 34 nondeferred +2 deferred.

## 4. Supporting contracts and ownership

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

Ownership shorthand (IP omitted; sequential numbers refer to contract package IDs):
- CRB-R01 CIN06/BKG03; CO01/02 CIN06/BKG03,03 BKG03,04 CIN06/08 BKG03,05 XSP04/06,06 CIN08 XSP06/08.
- MUT01 CIN07,02 BKG09,03 CIN07,04 BKG09,05 CIN07/BKG09,06 CIN08/XSP06. CUT01–03 BKG04,04 BKG03/04,05 BKG04/XSP06.
- ERR01 CIN06/BKG03,02/03 XSP06,04 XSP02/05/06,05 CIN08/XSP06,06 WS01/XSP12. PAY-ERR01 WS01,02 BKG06/PAY02,03 WS01/XSP12.
- REC01 WS01,02 BKG08/XSP07,03 BKG08,04 PAY04,05 BKG07,06 XSP07/08/12. PRJ01/02 BKG11,03 XSP09,04 BKG11/XSP09,05 BKG06/07/11 XSP07/09,06 BKG12/XSP12.
- SEC01–04 XSP04,05 XSP04/08,06 XSP12. GW01/02 XSP02,03 XSP03,04 XSP03/service owners,05 XSP02/03,06 XSP12. RES01 XSP05,02 XSP04/05,03 XSP05/06/07,04 XSP05,05 XSP05/06/07/08,06 XSP11/12.
- VAL-R01–04 WS01 static; boundary checks service verification/XSP12; VAL-R05 links existing evidence.
Shared ownership: XSP01 Maven/compatibility; service IP01 migrations; USR03 JWT signing; XSP03 validation/RBAC; XSP04 internal auth; XSP05 CB; CIN06 CS12; BKG03 safe abort; BKG07 ticket; BKG11 projection; BKG05 WRK01, BKG08 WRK02, CIN08 WRK03, PAY04 WRK04; XSP08 worker integration; XSP09 shared SPA; XSP11 deployment; XSP12 integrated evidence. Count each execution once.

## 5. Dependencies and eligibility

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

15 HD, 4 CD, 1 ID, 2 VD. RC separate. Scoped predecessor summary (not exhaustive): USR01 XSP01 compatibility/schema; USR02–05 USR01 + applicable contracts; USR06 relevant local work/env. CIN01 XSP01/schema/room amendment; CIN02/03 CIN01; CIN04 CIN01/02/03; CIN05 CIN01/02/04 read models; CIN06 CIN01 CRB01/02; CIN07 CIN06/04 CRB03/05; CIN08 CIN06/07; CIN09 relevant local work/env. BKG01 XSP01/schema; BKG02 BKG01; BKG03 BKG01 CRB01/02; BKG04 BKG02/03 CRB04; BKG05 BKG04; BKG06 BKG04 PWR01; BKG07 BKG06; BKG08 BKG06/07 PWR02; BKG09 BKG02/03 CRB03; BKG10 BKG02/03/04; BKG11 BKG04/07 PWR03; BKG12 relevant local work/env. PAY01 XSP01/schema; PAY02 PAY01 PWR01; PAY03 PAY02; PAY04 PAY02/03 PWR02; PAY05 PAY01/02 read models/auth; PAY06 relevant local work/env.
XSP01-T02 before T01 then T03; XSP02/03/04/05/11 XSP01; XSP03-T01 USR03-T02; XSP05-T02 XSP04-T01. XSP06 T01 CIN04-T02 BKG02-T01; T02 BKG04-T03 and coordination; T03 CIN07 BKG09/10; T04 CIN08 BKG03. XSP07 T01 BKG06-T03 PAY02-T03; T02 PAY03-T02 BKG07; T03 BKG08 PAY04. XSP08 local workers then relevant integration and consistency verification. XSP04/05 before affected integration. XSP09 T01 SPA/auth contract; T02 CIN05; T03 BKG02/04 XSP06; T04 BKG06–08 XSP07; T05 USR04 BKG11. XSP10 T01 XSP09-T01; T02 CIN02/03; T03 CIN04/07; T04 USR05 BKG11 PAY05; T05 optional APIs. XSP02/03 before affected frontend integration. XSP11 GAP06; XSP12 relevant implementation/integration/env then evidence. Incremental verification; no blanket CRB03→04 or PWR02→03.
Candidate DAG 303 nodes (133 tasks +85 design +85 verification), 774 edges, recorded topological sort successful; not exhaustive or CPM-ready. Phase nodes not additional effort. FPR06 partially addressed retained.
SIC01–10 preliminary vector for all 45: Conditional, Partial, Conditional, Not Demonstrated, Partial, Partial, Conditional, Partial, Partial, Not Granted. Scoped N/A requires reason. Remaining scope needs applicable approval, not automatic SIC01 pass.

## Conditions and handoff
DBC design-before-code; PPR package prerequisites; VAC verification-after-code. SIC01–10: approved MVP scope; verified relevant source; sufficient contracts; hard dependencies complete; relevant conditional dependencies resolved; DB/API/TX consistent; security/resilience defined; acceptance criteria and verification plan; restrictions in handoff; explicit user authorization. N/A requires reason. No new gate. Foundation before dependent local logic; independent local participants under shared contracts; integration requires relevant participants, not all services. XSP04/05 before affected XSP06/07 integration; XSP02/03 and relevant APIs before frontend integration; XSP12 requires implementation/environment. Handoff fields: ID/name, FR/rule/IRM, contract, deliverables, DBC/PPR, restrictions, verification, completion, authorization, evidence.
All SRE-IR01–16, CO/PW/GSR-IR01–12, TD01–04, GAP01–06, DBH01–16, API-ISSUE01–68, historical restrictions and room amendment retained by reference to readiness and 07A. 107 acceptance criteria, TC-CO-V01–49 and room V01–32 retained; V18 split actual/no-op. Deduplicate execution not criteria. No new PASS.

### Execution waves (not strict barriers)
EW01 prerequisites WS01/XSP01; EW02 core foundations service IP01/XSP02–05; EW03 account/catalog USR02–06 CIN02/03/05; EW04 showtime/booking CIN04/06 BKG02–05 XSP06; EW05 payment/ticket BKG06–08 PAY02–06 XSP07; EW06 mutation/cancellation/recovery CIN07–09 BKG09–12 XSP06/08; EW07 frontend/remaining XSP09/10; EW08 deployment/acceptance XSP11/12 VAL05. Independent eligible work and early environment/UI/verification permitted; no parallel human resources assumed.

## 6. Effort and resources
| Independent support | O/M/P PH |
|---|---|
| SE01 CRB01–05 | 6/12/24 |
| SE02 PWR01–03 | 3/6/12 |
| SE03 GSR01–03 | 3/6/12 |
| SE04 VAL01 | 2/4/8 |
| SE05 VAL02 | 4/8/16 |
| SE06 VAL03 | 4/8/16 |
| SE07 VAL04 | 2/4/10 |
| SE08 VAL05 extra evidence management | 1/3/6 |
Packages 157/280/493, PERT295; support 25/51/104, PERT55.5; total 182/331/597, PERT350.5. MVP 174/315/569, PERT334.5; remaining 8/16/28, PERT16 (aggregate reconciliation; detailed optional allocation original unavailable). PERT=(O+4M+P)/6. Human effort pre+implementation+review+test+fix; no arbitrary AI multiplier. Reference capacity 4 days ×5 PH/day ×0.8 −4 other PH=12 PH. 20% reserve on capacity only; actual availability TBD. Hybrid local, targeted integration, full Compose demo; one main package and bounded Codex batch. Java21, candidate Boot4.1.3/Cloud2025.1.5 compatibility unverified; MySQL8.4, real MySQL Testcontainers, React/TS/Vite/AntD; exact tech baseline controls. Reestimate after source/contract/environment resolution, actual pilot, integration variance or approved changes.

## 7. Milestones and scheduling
MS01 Development Foundation Available; MS02 Core Service Foundations Completed; MS03 MVP Local Business Functions Completed; MS04 Core Cross-service Workflows Integrated; MS05 Gateway Security & Resilience Integrated; MS06 MVP End-to-End Available; MS07 Remaining Approved Scope Completed; MS08 Deployment & Acceptance Evidence Ready. No new gates.
Recorded candidate scheduling network 54 nodes/136 edges; CPM 109.83 activity-hours, resource-levelled 350.5 active hours (one developer); reference working-day equivalents MVP84/full88 at 4 net PH/day, excluding other work/waiting. SB01–12 analytical blocks retained by reference; original block rows, critical path node sequence, float values, edge list and conditional Gantt dates not available in accessible context. Do not invent or claim reproduced CPM. Targeted recovery/refinement required before execution. CPM uses forward/backward pass and zero float; resource leveling distinct from technical CPM. Deadline unchanged, start TBD. SCH-F02 vertical slice; F03 applicable static validation; F04 security/transport foundation; F05 environment vs final deployment; F06 optional aggregate not individual eligibility.

## 8. Risk response
Favorable: gross30, reserve10%, other2, net25, MVP174/full182, deficits149/157. Reference: gross20, reserve20%, other4, net12, MVP334.5/full350.5, deficits322.5/338.5. Adverse: gross6, reserve30%, other4, net0.2, MVP569/full597, deficits568.8/596.8. All infeasible under assumptions, not absolute technical impossibility. Reference coverage 3.42% full. No confirmed deadline extension or incremental academic submission.
Risk score P×I, 1–4 Low,5–9 Medium,10–16 High,17–25 Critical. All Open—Response Planned. R01 deadline also active issue.
| SFR risk | P/I | Response / evidence |
|---|---|---|
| R01 deadline |5/5| escalate; feasible forecast/confirmed delivery |
| R02 authorization |5/5| scoped SIC and explicit authorization |
| R03 coordination |4/5| CRB01–05 approval/evidence |
| R04 payment recovery |4/5| PWR01–03 durable outcomes |
| R05 security/resilience |4/5| GSR01–03 verification |
| R06 source/static |4/4| provenance/OAS/RTM/compatibility |
| R07 runtime |5/4| incremental RV evidence |
| R08 compatibility/env |4/4| preflight evidence |
| R09 hardware |3/4| hybrid mode/measurements |
| R10 Codex deviation |4/4| bounded batches/contract review |
| R11 integration/rework |4/4| vertical slices/integration evidence |
| R12 productivity |5/4| pilot/actual ETC |
| R13 report/presentation |4/3| separate capacity |
| R14 network gaps |4/4| scoped dependency refinement |
7 Critical, 7 High. Developer monitors; Project Owner decides; instructor confirms academic arrangements. PA01 extension contingent; PA02 resources not standalone; PA03 Codex supporting; PA04 MVP First retained; PA05 incremental selected; PA06 reduction not selected.
Controlled Incremental Delivery with Evidence-based Replanning. INC01 foundation EW01–02; INC02 account/catalog EW02–03; INC03 showtime/booking EW04; INC04 payment/ticket EW05; INC05 coordination/recovery EW06; INC06 integrated MVP EW07; INC07 remaining/acceptance EW07–08. Delivery views not barriers; no additional effort. PILOT-01 Account Registration USR-IP02, XSP-IP01/USR-IP01, FR-US-01, API-US-PUB-01, DB-TX-F-US01, applicable USR-IP06 verification; not authorized or fully assessed. Measure human effort, review/rework, environment and compliance; no extrapolation to distributed workflows without evidence.
Tracking fields batch/package, planned/actual/ETC, status, blocker, evidence, next action. EAC=AE+ETC; net=max(0,gross×(1−reserve)−other); gap=ETC−net. SCT01 SIC unmet stop; SCT02 actual exceeds planned by 25% review (PE>0 comparable scope); SCT03 contract deviation stop/review; SCT04 verification failure fix/reverify; SCT05 ETC>capacity replan/escalate; SCT06 environment mismatch resolve; SCT07 approved change impact/approval; SCT08 batch end record evidence/effort. No new gate. At deadline report actual verified deliverables and gaps; no skipping tests or unapproved reduction. Risk closure requires actual capacity/productivity, refined schedule, confirmed delivery and remaining effort.

## 9. Verification and inherited blockers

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

Static ownership SV01/02 VAL04; 03/04 VAL01; 05 VAL03; 06/07 VAL02; 08 CRB01–05; 09 PWR01–03; 10 GSR01; 11 GSR02; 12 GSR03; 13 CIN03 room amendment; 14 XSP01. RV01 local verification; 02 XSP12; 03 local; 04 BKG12; 05 CIN09; 06 CIN09/XSP12; 07 BKG12/XSP12; 08 CIN09/BKG12/XSP12; 09/10 BKG12/PAY06/XSP12; 11 XSP08/12; 12 local/XSP12; 13–16 XSP12. 107 acceptance criteria, TC-CO-V01–49, room V01–32 retained; deduplicate execution not criteria. No new PASS. G7-01 controlled planning only; full gate Not Passed; Codex Not Granted.

## 10. Residual conditions and final findings
WDS-RC01 historical deps incomplete; 02 exact support deps incomplete; 03 graph redundant edges refine; 04 evidence-based SIC; 05 FPR06; 06 conditional deps/GAP06. EEA-RC01–08 and SCH-RC01–08 retained in full by approval; exact individual wording unavailable in accessible context. Known limitations: unmeasured effort/productivity, actual capacity/start/deadline hour, environment/compatibility, shared effort reconciliation, conditional scope allocation, other work and reserve, source/dependency refinement, analytical schedule not executable. Do not assign guessed individual meanings to missing IDs; recover original checkpoint text before affected work.
SFR-RC01 critical risk unresolved; 02 actual availability/start TBD; 03 academic incremental submission unconfirmed; 04 extension unconfirmed; 05 pilot eligibility/auth/evidence absent; 06 ratings need reassessment; 07 reporting workload/reserve consumption TBD; 08 executable schedule depends on WDS/EEA/SCH. 30 management conditions retained, not new blockers.
FRV-F01 scope terminology; F02 precedence contracts/restrictions → scoped dependencies/SIC → packages/tasks → waves → milestones/increments → blocks/Gantt; F03 analytical schedule restrictions; F04 synchronize sources; F05 missing reproducible graph artifacts. All approved. TC-CO-DEC20–24 pending; AM-07A-01–12, TD01–04, GAP01–06, DBH01–16, API-ISSUE01–68, SRE-IR01–16, CO/PW/GSR-IR01–12, room amendment and historical restrictions retained.

## 11. Decision register (condensed)
All WBS-DEC01–110 Approved. Sequential entries below map to IDs in order; missing exact wording explicitly marked.

- WBS-DEC01: Package-based WBS
- WBS-DEC02: Four-level hierarchy
- WBS-DEC03: Full Scope/100% Rule
- WBS-DEC04: Preserve IDs
- WBS-DEC05: Lean decomposition
- WBS-DEC06: Deliverable/completion
- WBS-DEC07: No double count
- WBS-DEC08: Technical trace
- WBS-DEC09: DBC/PPR/VAC
- WBS-DEC10: Canonical deps
- WBS-DEC11: Scoped eligibility
- WBS-DEC12: PH
- WBS-DEC13: Three-point/PERT
- WBS-DEC14: Single developer
- WBS-DEC15: CPM/resource leveling
- WBS-DEC16: Conditional scheduling
- WBS-DEC17: MVP/full scope
- WBS-DEC18: Targeted source recovery
- WBS-DEC19: Evidence completion
- WBS-DEC20: Planning/auth separation

- WBS-DEC21: 45 packages/133 tasks
- WBS-DEC22: 85 supporting units
- WBS-DEC23: Inherited dictionary
- WBS-DEC24: 60 Must/5 optional/9 deferred
- WBS-DEC25: Primary ownership 53 APIs/34 nondeferred TX
- WBS-DEC26: Rule-family/IRM mapping semantic audit VAL02
- WBS-DEC27: Shared ownership
- WBS-DEC28: Static/runtime allocation no new PASS
- WBS-DEC29: WBD-O01–07 dispositions
- WBS-DEC30: Conditional closure

- WBS-DEC31: Preserve canonical
- WBS-DEC32: Scoped task/deliverable
- WBS-DEC33: Technical vs resource
- WBS-DEC34: Shared contracts avoid artificial cycles
- WBS-DEC35: Independent local participants
- WBS-DEC36: Design/static vs runtime
- WBS-DEC37: Incremental vertical slice
- WBS-DEC38: EW01–08
- WBS-DEC39: Sparse register/inherited SIC
- WBS-DEC40: Retain FPR06
- WBS-DEC41: Phase nodes no duplicate work
- WBS-DEC42: Candidate DAG scope only
- WBS-DEC43: 45-package SIC without auth
- WBS-DEC44: Retain WDS-RC01–06/refine scheduling deps
- WBS-DEC45: Conditional closure

- WBS-DEC46: PH
- WBS-DEC47: Three-point/PERT
- WBS-DEC48: Package-level
- WBS-DEC49: Independent support
- WBS-DEC50: No double count
- WBS-DEC51: No unverified Codex multiplier
- WBS-DEC52: One developer bounded batches
- WBS-DEC53: Hybrid/targeted
- WBS-DEC54: Gross/net/reserve
- WBS-DEC55: Critical risk and reestimate

- WBS-DEC86: Three-scenario assessment
- WBS-DEC87: Retain infeasibility
- WBS-DEC88: Qualitative P×I
- WBS-DEC89: Retain 14 risks
- WBS-DEC90: Preserve scope
- WBS-DEC91: No unverified AI multiplier
- WBS-DEC92: Controlled Incremental Delivery with Evidence-based Replanning
- WBS-DEC93: Deadline change requires external confirmation/approval
- WBS-DEC94: Incremental delivery not scope reduction
- WBS-DEC95: Evidence-based pilot
- WBS-DEC96: Batch effort tracking
- WBS-DEC97: SCT01–08
- WBS-DEC98: Evidence-based forecast revision
- WBS-DEC99: Critical risk active
- WBS-DEC100: Management approval separate from auth
- WBS-DEC101: INC01–07 delivery views
- WBS-DEC102: PILOT-01 Account Registration
- WBS-DEC103: Current deadline and conditional external options
- WBS-DEC104: SFR-RC01–08 and contingency
- WBS-DEC105: Conditional closure

- WBS-DEC106: Approve consolidated baseline
- WBS-DEC107: Approve FRV-F01–05
- WBS-DEC108: Approve WBS-AC01–15 conditional disposition
- WBS-DEC109: Publish official documents
- WBS-DEC110: Close with Conditions no automatic authorization/progression

WBS-DEC56–65 (effort consolidation) and 66–85 (scheduling) approved; exact individual wording not accessible. Preserve aggregate approved outcomes in sections 6–7 and recover original text when needed; do not fabricate individual decision mappings.

## 12. Acceptance and closure
| ID | Criterion | Disposition |
|---|---|---|
| WBS-AC01 | 45 packages | Satisfied |
| WBS-AC02 | Supporting contracts | Satisfied |
| WBS-AC03 | Tasks/deliverables/completion | Satisfied |
| WBS-AC04 | Dependencies/SIC | Satisfied with Conditions |
| WBS-AC05 | DBC/PPR/VAC | Satisfied |
| WBS-AC06 | Graph/sequence | Satisfied with Conditions |
| WBS-AC07 | Effort/resources | Satisfied with Conditions |
| WBS-AC08 | Milestones/CPM/schedule | Satisfied with Conditions |
| WBS-AC09 | Feasibility | Satisfied |
| WBS-AC10 | Risk response | Satisfied |
| WBS-AC11 | Retain restrictions/gates | Satisfied |
| WBS-AC12 | Disclose gaps/assumptions | Satisfied |
| WBS-AC13 | Preserve scope | Satisfied |
| WBS-AC14 | No automatic auth | Satisfied |
| WBS-AC15 | Explicit approval | Satisfied |
11 satisfied, 4 conditional, 0 pending. These are approved planning dispositions, not independent revalidation of all historical artifacts. 7.4 closed Planning Completed with Conditions. 7.5 Testing, Integration & Deployment Planning and 7.6 Codex Handoff Not Started; phase 8 Not Started. Phase 7 In Progress. No automatic progression. This handoff preserves known approved content; exact missing historical detail, task-specific dictionary wording, detailed optional effort allocation, graph/CPM/Gantt artifacts and individual EEA/SCH conditions must be recovered as applicable. No application implementation authorized.
