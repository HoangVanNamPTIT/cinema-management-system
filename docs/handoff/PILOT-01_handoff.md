# PILOT-01 — Account Registration

Approved by user — 2026-11-27. Planning Completed with Conditions. No implementation authorization. Latest status in 00_project_status.md; approved technical contracts and scoped amendments remain normative.

## Identity and scope
Content Approved with Conditions; executable handoff not established. USR-IP02 (registration validation; persistence/password hashing; registration API), FR-US-01, UC-US-01, API-US-PUB-01, TBL-US-01/ENT-01, DB-TX-F-US01 (YAML spelling DB-TX-F-US-01; verify exact canonical reference), applicable USR-IP06 persistence/TX and registration verification. Sources: 03_business_requirements.md, 04_system_architecture.md, 05_database_design.md, 06_api_design.md, user-service.yaml, 07A, technology/readiness/planning/WBS/TID. YAML metadata says Pending approval; preserve provenance gap, do not silently promote it. Exact repository/source revisions TBD.

## Contract and deliverables
POST /api/v1/auth/register, public; supplied invalid/expired JWT rejected; server assigns CUSTOMER; no automatic login. RegisterRequest requires email/password/fullName, optional nullable phoneNumber, additionalProperties false. Trim/lowercase email before validation, max254, preserve dots/plus aliases. Password min8, max72 UTF-8 bytes, no trim/normalization/truncation; BCrypt cost10 subject to benchmark. Full name nonblank max150; phone max20. Unicode length semantics, phone format and exact collation unresolved. User table id BIGINT PK, unique email VARCHAR254, password_hash VARCHAR255, full_name VARCHAR150, phone_number VARCHAR20 nullable, role VARCHAR20 CUSTOMER/ADMIN, UTC timestamps DATETIME(6). Preserve exact schema/constraints and approved transaction. No account status/version or refresh/session table in MVP. 201 UserResponse; use exact YAML status/error mappings only after source/contract verification. Never expose password/hash. No invented validation or error behavior.

Deliverables: scoped validation, persistence/hash and registration API; applicable tests and result/evidence. Exclude login/JWT issuance, profile, admin seed, frontend, other services and full integration unless separately authorized. Supplied JWT behavior must be resolved and applicable security prerequisite assessed; do not bypass it or claim full API compliance from local tests.

## Prerequisites and restrictions
XSP-IP01 and USR-IP01 applicable foundation complete before dependent implementation; IRA-DEP18 compatibility, IRA-DEP03/16 provenance and field compatibility, IRA-DEP20 runtime evidence; VAL-R01–05 applicability, BLK-V01–05, GSR-R02/BLK-S02 for affected gateway behavior. Resolve relevant DBC before code, PPR before dependent work; VAC during/after authorized work. Other blockers retained, assess applicability rather than blanket closure. Recover individual acceptance criteria and exact WBS completion details. No new fields, endpoints, dependency versions or business rules. Exact file boundary TBD until workspace inspection.

## Candidate verification (not executed)
- Valid registration creates exactly one CUSTOMER; response matches approved contract, no password/hash/token.
- Invalid inputs, extra role field, duplicate normalized email rejected per verified contract; no partial write.
- Real MySQL migration/schema, unique index and concurrent duplicate registration; exactly one committed account for same normalized email. Verify BCrypt match and no plaintext.
- Boundary tests for email/name/phone/password after resolving Unicode/format/collation; supplied invalid/expired JWT behavior at applicable boundary.
- Applicable USR-IP06 and FR-US-01 criteria; AC-MVP-05 is group-level and not fully satisfied by registration alone. Recover exact individual criteria; no fabricated test IDs. ENV01/02 targeted, real MySQL; no H2 proof. Record command, revision, environment, expected/actual and evidence.

## SIC assessment (planning only)
SIC01 Satisfied; SIC02/03 Pending; SIC04 Not Satisfied; SIC05–09 Pending; SIC10 Not Granted. Eligibility Not Established. Implementation Not Started; verification Not Executed. No executable authorization or permission to create files.

## Measurement
Record human preparation/implementation/review/rework/verification effort, automated time, elapsed time, environment and measurement limitations. USR-IP02 PERT 3.17 PH is whole-package reference only; USR-IP01 3.17 PH, USR-IP06 4.17 PH, XSP-IP01 7.33 PH retained, not pilot-only estimates. Compare like scope; no direct extrapolation to distributed workflows. Unknown remains Unknown. Use result template and stop for review.
