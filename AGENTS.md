# AGENTS.md — CMS

## Project Context
Microservices-Based Cinema Management System. ChatGPT prepares design, planning and review; developer approves; Codex implements and verifies only explicitly authorized slices or enumerated groups under EG v1.0.

## Authoritative Sources
Read docs/approved/00_project_status.md first, then applicable approved documents, docs/contracts/*.yaml and docs/handoff/ handoff. Project Sources are authoritative; repository copies are controlled snapshots. Latest disposition supersedes historical progress only; approved amendments supersede affected clauses only. Do not overwrite approved documents or YAML with generated output. Report missing/partial/conflicting sources; recover exact relevant details before affected work. Do not invent requirements or historical IDs.

## Implementation Authorization
Require explicit slice ID, handoff revision, source baseline, SIC01–09 assessment, SIC10 user authorization, allowed actions/files, deliverables, restrictions and verification scope. DBC before affected code; PPR before dependent work; VAC during/after authorized implementation. Without authorization, only explicitly requested read-only inspection is allowed. Continue only eligible enumerated slices under valid conditional SIC10; no automatic unauthorized next slice. Authorization for code does not imply installation, dependency changes, build, container startup, migration, commit, push or merge.

## Architectural Constraints
Monorepo; five independent Java apps (Gateway and four business services), React SPA. Gateway reactive only; business apps MVC. Private service-owned data, DTOs, migrations and tests; no cross-service imports, shared business module or cross-database access. Preserve approved APIs, transactions, security and resilience. Use approved candidate stack subject to compatibility evidence; no arbitrary version changes or compatibility bypass.

## Implementation Discipline
Inspect working tree; preserve developer changes. Small scoped changes; no unrelated refactoring, destructive Git operations, scope expansion or silent contract changes. Do not edit applied migrations, bypass constraints/security, expose secrets or real personal data. No H2 as proof of MySQL behavior. No HTTP under DB locks. Do not disable tests to obtain PASS.

## Verification and Evidence
Use applicable VAC and lowest sufficient verification level. Record criterion, source/code revision, environment, command, expected/actual result, timestamp and artifact. PASS/FAIL/Blocked/Not Executed; no PASS without evidence. Separate implementation from verification. Reverify affected criteria after changes. Sanitize evidence.

## Stop Conditions
Stop affected work on missing authorization, sources, prerequisites, contract gaps/conflicts, incompatibility, critical defects, resource exhaustion or scope changes. Report failure and impact. Independent work only if separately eligible and authorized. Deadline is not a waiver.

## Completion and Reporting
Use docs/handoff/implementation_result_template.md. Report scope, diff, tests, evidence, defects, residual conditions and actual human effort separately from automated time. Unknown measurements remain Unknown. Do not self-accept, close blockers, change baselines or authorize another slice. Stop at authorized group boundary or affected blocker; report per-slice evidence and consolidated results.

## Approved Execution Governance v1.0 — 2026-11-27
EG-DEC01–12 Approved by user. This scoped amendment supersedes conflicting operational clauses only (CIH-DEC04,06,13,14,17,19–21,23,25,26); historical text and technical baselines remain normative otherwise. No implementation authorization granted.

| ID | Approved policy |
|---|---|
| EG-DEC01 | Controlled Increment-based Agentic Execution (CIAE) |
| EG-DEC02 | Owner authorizes and accepts; ChatGPT prepares/reviews; Codex executes |
| EG-DEC03 | Explicit enumerated slices within one increment or subset; no blanket authorization |
| EG-DEC04 | SIC01–09 evidence per slice; SIC10 conditional advance authorization tied to exact handoff revision and baseline, effective only when SIC01–09 satisfied |
| EG-DEC05 | Sequential eligible tasks may continue within valid authorized boundary; no new dependency barriers |
| EG-DEC06 | GitHub handoff and feedback; authorized synchronization only |
| EG-DEC07 | Feature branch and PR review; commit/push/PR only if expressly permitted |
| EG-DEC08 | One active increment and one executing slice; maximum three repair attempts per same defect; then stop affected work and report |
| EG-DEC09 | Reuse verified context, targeted reads/tests, concise evidence; no weakening gates |
| EG-DEC10 | Owner acceptance and merge approval; no self-acceptance or auto-merge |
| EG-DEC11 | Preserve technical baseline, WBS, DBC/PPR/VAC, all blockers and risk/effort/schedule |
| EG-DEC12 | No custom orchestrator; human triggers Codex and ChatGPT review |

Handoff must enumerate slice IDs, WBS, exact source revisions, permitted action categories/files, deliverables, acceptance, verification, restrictions and owner approval reference. Installation/downloads/dependency resolution/build/container/migration/test/Git permissions remain explicit. Codex records SIC01–09 and conditional SIC10 applicability before each slice; missing evidence blocks affected work. No self-acceptance: where a prerequisite requires accepted/verified work, stop until that requirement is actually met. Independent eligible authorized work may continue. Report per-slice status and evidence, consolidated at boundary or blocker; retain original evidence schema and actual effort. Review feedback may trigger bounded in-scope repair under still-valid authorization, otherwise request approval. No force push. Reassess changed baseline/contracts/prerequisites; stop on critical defects, incompatibility, resource exhaustion or scope expansion. No next unauthorized slice/increment. No automatic phase 8. Token budget TBD. GitHub cannot trigger local Codex by itself.

## Execution Efficiency
- Reuse verified context when the baseline is unchanged. Avoid redundant reads, searches and checks.
- Load only task-relevant documents, sections and code. Expand context only when required for correctness or traceability.
- Prefer targeted searches and bounded file reads over full repository scans.
- Batch independent tool calls where practical. Avoid redundant commands and excessive log output.
- Prefer the simplest compliant implementation. Reuse existing code; avoid speculative abstractions and over-engineering.
- Run targeted verification first. Expand only when required by dependencies, risk or acceptance criteria.
- Keep plans and reports concise. Reference files, diffs and evidence instead of reproducing full content.
- Efficiency must not weaken authorization, approved contracts, security, traceability or verification requirements.

## Context Engineering v1.0 — Approved

CE-DEC01–08 approved by user on 2026-11-27. Apply lean, four-layer context routing: agent instructions; project status and authorized handoff; task-specific approved knowledge; affected code, tests and evidence. Use progressive loading and baseline-aware reuse. Keep prompts short and reference the handoff. No RAG, vector database, custom indexing or separate context document.

- Start with project status and the authorized handoff. Reuse verified context while the baseline remains valid.
- Resolve task IDs through WBS and load only applicable requirements, architecture, database, API, technology, blockers and verification sections.
- Use exact requirement, API, transaction, dependency and task IDs for targeted searches.
- Read only affected source files, tests and dependencies. Expand context when required for correctness or traceability.
- Do not duplicate approved documents in prompts or generated summaries. Reference authoritative paths and IDs.
- Preserve execution state and evidence across sessions. Revalidate affected context after baseline changes.
- Missing or conflicting context blocks affected work. Context efficiency never overrides authorization, prerequisites or verification.

## Task & State Management v1.0 — Approved (2026-11-27)
TSM-DEC01 file-based management; TSM-DEC02 WBS authoritative for tasks/dependencies; TSM-DEC03 one active handoff; TSM-DEC04 persistent execution state; TSM-DEC05 select eligible authorized work; TSM-DEC06 preserve WBS lifecycle/DoD; TSM-DEC07 checkpoint updates; TSM-DEC08 authorized GitHub synchronization; TSM-DEC09 no duplicated WBS or separate task system; TSM-DEC10 separate assignment, execution and acceptance.

- Read `docs/execution/ACTIVE_HANDOFF.md` and `docs/execution/EXECUTION_STATE.md` before execution or resume. Validate authorization, baseline, dependencies and SIC per slice. State is not authorization; never self-edit the handoff to expand permissions.
- Use WBS IDs and lifecycle: Not Started, Ready, In Progress, Implemented, Under Verification, Completed; Blocked as applicable; non-code tasks skip Implemented. Preserve DoD and distinguish implementation, verification and owner acceptance.
- Track only activated or changed tasks. Record slice/task IDs, status, dependencies/blockers, evidence paths, revisions/PR, review, repair attempts and next eligible candidate. Update at slice start/end, blocker, session end and review; batch task updates at checkpoints. State changes require authorized file scope; commit/push only when expressly authorized.
- Resume only after reconciling state with actual working tree, evidence and valid handoff. Stop affected work on discrepancies; independent eligible authorized work may continue. No automatic next increment or self-acceptance. Operational files stay in repository, not Project Sources.

## Automated Verification v1.0 — Approved (2026-11-27)
AV-DEC01 Lean Automated Verification; AV-DEC02 reuse VAC, DoD and approved testing plans; AV-DEC03 targeted verification first; AV-DEC04 impact-based regression; AV-DEC05 authorized scoped repair; AV-DEC06 maximum three repair attempts per defect (EG-DEC08); AV-DEC07 native test artifacts; AV-DEC08 concise traceable evidence; AV-DEC09 Minimal Output Mode; AV-DEC10 separate verification and acceptance; AV-DEC11 local automated verification, no GitHub Actions CI in current scope; AV-DEC12 no new framework or orchestrator.

- Follow applicable VAC, DoD and approved testing plans. Run only authorized verification. Prefer targeted tests first; expand according to impact, dependencies, risk and acceptance criteria.
- Reuse approved candidate tools subject to compatibility evidence and native reports. No unapproved dependencies, GitHub Actions CI or custom test orchestrator.
- Diagnose failures and apply scoped corrections under valid authorization; maximum three repair attempts per same defect. Never weaken contracts, assertions, constraints or security to obtain PASS.
- Record concise traceable evidence using the existing result template and mandatory evidence fields. Preserve failed, blocked and unexecuted criteria; reverify affected criteria after changes. Retain sanitized necessary artifacts under docs/evidence/; do not commit entire target directories or large logs.
- Stop affected work on critical defects, contract gaps, incompatibility, missing prerequisites or repair-limit exhaustion. Successful tests do not imply owner acceptance.

## Minimal Output Mode
- Avoid routine narration, progress commentary and redundant explanations. Do not reproduce code, diffs, logs or evidence in chat.
- Record required state and evidence using concise repository references and native test artifacts.
- Final response: DONE, PARTIAL: reason, BLOCKED: reason, or APPROVAL REQUIRED: reason. Use DONE only when required deliverables and evidence are recorded; it does not imply acceptance.
- Explain details only when requested or needed for an approval decision. Output minimization must not weaken authorization, traceability, verification or evidence requirements.
