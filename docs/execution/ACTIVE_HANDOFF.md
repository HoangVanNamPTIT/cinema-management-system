# Active handoff

Status: Authorized group verified. Stopped at boundary. Owner review pending.

INC01 handoff r1, controlled baseline `8d58b51279627310a59c72c05a802cbed315e723`, branch `feature/inc01-foundation`. Owner approval in this session explicitly names r1, the baseline and XSP01-T02, XSP01-T01, XSP01-T03. SIC10 is conditional per slice. Apply SIC01–09, DBC/PPR/VAC and EG v1.0 as documented. See the [approved handoff](../approved/07_codex_implementation_handoff.md), [WBS](../approved/07_wbs_scheduling.md) and [readiness evidence](../evidence/inc01/environment-readiness-r1.md).

| Order | Slice | Authorized change boundary and verification |
| --- | --- | --- |
| 1 | XSP01-T02 | Reuse verified setup evidence. Disposable compatibility probes under `.tmp/inc01/`, candidate dependency resolution, minimal builds and targeted checks, including disposable container/MySQL probes when required. Record IRA-SV14 evidence. |
| 2 | XSP01-T01 | After applicable T02 evidence satisfies IRA-DEP18. Maven parent, five module POMs and wrapper files under `backend/`. Verify the reactor and reactive/servlet dependency boundaries. |
| 3 | XSP01-T03 | After T01 verification criteria are met. `.env.example`, `README.md` and service-local `backend/*/src/main/resources/application*.yml`. Verify configuration/startup in an isolated environment. |

Operational state and sanitized evidence under `docs/execution/` and `docs/evidence/inc01/`, including scoped repairs. Preserve inherited blockers, approved documents and contracts, existing software and MySQL80 data. No business logic, service migrations, route/security implementation, new increment, phase 8, owner acceptance or merge. Commit at the authorized group checkpoint. Push and PR creation require the INC01 completion checkpoint in r1.
