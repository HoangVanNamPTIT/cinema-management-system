# Project Sources — Consolidated edition

## Automated Verification v1.0 — Approved (2026-11-27)
AV-DEC01 Lean Automated Verification; AV-DEC02 reuse VAC, DoD and approved testing plans; AV-DEC03 targeted verification first; AV-DEC04 impact-based regression; AV-DEC05 authorized scoped repair; AV-DEC06 maximum three repair attempts per defect (EG-DEC08); AV-DEC07 native test artifacts; AV-DEC08 concise traceable evidence; AV-DEC09 Minimal Output Mode; AV-DEC10 separate verification and acceptance; AV-DEC11 local automated verification, no GitHub Actions CI in current scope; AV-DEC12 no new framework or orchestrator.
TSM-SYNC: GitHub main d26bb9d4d56ba5d17145afb146b9934ea2d5b76d and exact four-file diff verified. Step 4 Completed with Conditions; local working tree, Project Sources byte equality and session recovery remain unverified. Step 5 approved; three-file amendment prepared, synchronization and operational validation pending. No CI workflow, new dependency, test execution or technical PASS. Token savings unmeasured. ENV-PREFLIGHT-01 not executed; separate authorization required. Implementation and phase 8 Not Started; 0/45 packages authorized. All inherited blockers and technical baselines retained. Next: verify AV synchronization, then seek approval for Review & Feedback.

## Task & State Management v1.0 — Approved (2026-11-27)
TSM-DEC01–10 approved; see AGENTS.md for the ten policies. Two repository-only operational files initialized: docs/execution/ACTIVE_HANDOFF.md and docs/execution/EXECUTION_STATE.md. No active handoff, no execution authorization. CE-SYNC: GitHub main 208e2b6bc21ad7b7f4e094dc532c2b9b7e3f5fcb and two-document diff verified; step 3 Completed with Conditions. Project Sources byte equality and local working tree remain unverified. Step 4 amendment prepared; synchronization and operational validation pending. No new technical PASS; all inherited conditions retained. Next: verify TSM synchronization, then seek approval for Automated Verification. ENV-PREFLIGHT-01 remains a separately authorized read-only candidate. Implementation and phase 8 Not Started; 0/45 packages authorized.

## Context Engineering v1.0 — Approved (2026-11-27)
CE-DEC01 Lean Context Engineering; CE-DEC02 four context layers; CE-DEC03 task/contract ID routing; CE-DEC04 progressive loading; CE-DEC05 baseline-aware reuse; CE-DEC06 short handoff-referencing prompts; CE-DEC07 no RAG/vector database/custom indexing; CE-DEC08 use AGENTS.md, no separate context document. Operational rules in AGENTS.md.

EG-SYNC-01: GitHub main commit 7a081056bc84dccb6110b3b056108f50c76183fc and five-document diff verified; Project Sources replacement user-confirmed, byte equality and local working tree not independently verified. Step 2 Completed with Conditions. Step 3 approved; two-document amendment prepared, synchronization pending. No implementation authorization, no new technical PASS, ENV-PREFLIGHT-01 not executed. Token savings not measured. All inherited blockers, conditions and baselines retained. Next: verify CE synchronization, then seek approval for Task & State Management.

## EG v1.0 amendment — Approved
See 07_codex_implementation_handoff.md, Approved Execution Governance v1.0. Conflicting single-slice stop/authorization wording below is superseded only for explicitly enumerated conditionally authorized groups. Preserve per-slice criteria and evidence.

EG-DEC01–12 approved 2026-11-27; BOOTSTRAP-01 accepted on reported evidence; GitHub read access and main baseline b4139c46327b024720768d3c676d642ed99d4a57 confirmed before amendment. Governance only; 0/45 authorized, implementation and phase 8 Not Started. ENV-PREFLIGHT-01 not executed. Project Sources replacement and repository synchronization require verification; no claim of completed sync. Next: verify governance sync, then separately authorized read-only preflight. All inherited conditions retained.


Expected inventory: 22 files after manual replacement/addition. Latest authoritative disposition supersedes historical progress only; approved technical contracts remain normative. Evidence archive CMS_source_archive.zip unavailable.

## Latest authoritative disposition — 7.6 / phase 7 closure (2026-11-27)
User approved CIH-DEC01–32, CIH-AC01–15 (13 Satisfied, 2 Conditional: 09/10), CIH-RC01–10. Six-file packaging completed. 7.6.1–7.6.5, 7.6 and phase 7 Planning Completed with Conditions. See 07_codex_implementation_handoff.md, AGENTS.md and three handoff files. 7.1/7.2 Completed with Conditions; 7.3–7.5 Planning Completed with Conditions; 07.A Closed with Conditional Handoff. Phases 1–6 dispositions unchanged. Implementation Execution Not Started; phase 8 Not Started. All 45 packages Planning Approved, eligibility not established, 0/45 authorized; PILOT-01 Not Authorized. G7-01 Passed Controlled Planning Only; Full Release Gate Not Passed; no code, migration, runtime or new PASS. IRA-SV01–14 5 Partial/8 Pending/1 Not Executed; IRA-RV0/16, AC-MVP0/23. All 16 inherited blockers retained, zero fully resolved; TC-CO-DEC20–24 Pending Approval. Preserve IP-DEC01–110, WBS-DEC01–110, TID-DEC01–96, TID-AC01–15 (13 Satisfied/2 Conditional), TID-F07–11, TID-RC01–11, FPR01–06, IRA-DEP01–22, SIC01–10, DBC/PPR/VAC, INC01–07, EW01–08, MS01–08, all inherited conditions and technical contracts. 45 packages/133 tasks/85 supporting units. Full Approved Scope 74 FR (60 MVP/5 optional conditional/9 deferred). 350.5 PH active/conditional,334.5 MVP,16 optional; reference capacity12 PH, reserve20%, deficit338.5 PH; CPM109.83 activity-hours/resource-levelled350.5 hours analytical only. One developer, deadline2026-12-01 hour TBD, availability/productivity unconfirmed; RAM16GB, Docker/MySQL compatibility unverified. Critical Schedule Risk Active Unresolved. No scope/effort/schedule/risk change. Historical source limitations and contract gaps retained. Manual transfer pending.

## Current expected source inventory
- 00_project_status.md
- 01_project_overview.md
- 02_project_scope.md
- 03_business_requirements.md
- 04_system_architecture.md
- 05_database_design.md
- 06_api_design.md
- 07A_blocker_resolution.md
- 07_codex_implementation_handoff.md
- 07_implementation_planning.md
- 07_implementation_readiness.md
- 07_technology_foundation.md
- 07_testing_integration_deployment_planning.md
- 07_wbs_scheduling.md
- AGENTS.md
- PILOT-01_handoff.md
- booking-service.yaml
- cinema-service.yaml
- implementation_handoff_template.md
- implementation_result_template.md
- payment-service.yaml
- user-service.yaml

## Resume
CMS — Implementation Execution & Review only on explicit instruction. Read latest status and 07_codex_implementation_handoff.md first, then relevant approved sources. Confirm manual document transfer and workspace; explicitly requested read-only preflight first. Return evidence for scoped XSP01-T02 preparation; no automatic execution. Preserve all SIC/DBC/PPR/VAC and restrictions. No phase 8 until explicitly authorized. Historical status/resume below is archival, not current instruction.

---
# Historical 7.5 and earlier dispositions (preserved verbatim)

# Project Sources — Consolidated edition

Expected inventory: 17 files after manual replacement/addition. Latest authoritative disposition supersedes historical progress only; approved technical contracts remain normative. Evidence archive CMS_source_archive.zip unavailable.

## Latest authoritative disposition — 7.5 closure (2026-11-27)
User approved TID-DEC01–96, TID-AC01–15 (13 Satisfied, 2 Conditional: 04/05), corrections TID-F07–11, retained TID-RC01–11. 7.5.1–7.5.10 and 7.5 Planning Completed with Conditions. See 07_testing_integration_deployment_planning.md. Group-level verification plan; individual 107 AC, TC-CO-V01–49, Room V01–32 and historical task/decision details partially unavailable. Targeted recovery before affected work; no fabricated criteria. IRA-SV01–14: 5 Partial,8 Pending,1 Not Executed; IRA-RV01–16 and AC-MVP01–23 Not Executed. No new runtime PASS. Preserve 16 blockers, zero fully resolved, TC-CO-DEC20–24 Pending Approval; 07.A Closed with Conditional Handoff. G7-01 Passed Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted (0/45, including PILOT-01). No application code. Preserve all IP/WBS decisions, dependencies, SIC, conditions, scope, effort and scheduling baselines below. Critical Schedule Risk Active Unresolved. 7.1/7.2 Completed with Conditions; 7.3–7.5 Planning Completed with Conditions; phase 7 In Progress. 7.6 Codex Implementation Handoff and phase 8 Not Started. Next 7.6 only on explicit instruction; planning handoff does not authorize execution.

## Current source inventory
- 00_project_status.md
- 01_project_overview.md
- 02_project_scope.md
- 03_business_requirements.md
- 04_system_architecture.md
- 05_database_design.md
- 06_api_design.md
- 07A_blocker_resolution.md
- 07_implementation_planning.md
- 07_implementation_readiness.md
- 07_technology_foundation.md
- booking-service.yaml
- cinema-service.yaml
- payment-service.yaml
- user-service.yaml
- 07_wbs_scheduling.md
- 07_testing_integration_deployment_planning.md

## Resume
7.6 — Codex Implementation Handoff only on explicit instruction. Read latest status, 07_testing_integration_deployment_planning.md, WBS, implementation planning/readiness, technology, 07A and applicable design/YAML sources. Lean scoped handoff, assess environment prerequisites and PILOT-01 eligibility; preserve DBC/PPR/VAC, SIC and all restrictions. No automatic implementation authorization or phase 8.

---

# Historical 7.4 disposition

## Latest authoritative disposition — 7.4 closure (2026-11-27)
User approved CMS WBS & Scheduling Baseline v1.0, WBS-DEC01–110, FRV-F01–05 and WBS-AC01–15. 7.4.1 Completed; 7.4.2–7.4.7 Completed with Conditions; 7.4 Planning Completed with Conditions. 11 acceptance criteria satisfied, 4 conditional (04/06/07/08). See 07_wbs_scheduling.md. 45 packages/133 tasks/85 supporting units; 22 canonical dependencies, 10 SIC; 8 milestones, 8 waves, 7 increments. Full Approved Scope 74 FR retained (60 MVP,5 optional/conditional,9 deferred). Active/conditional expected effort 350.5 PH, MVP334.5, remaining16; reference capacity12 PH, reserve20%, deficit338.5 PH. Candidate CPM109.83 activity-hours, resource-levelled350.5 hours; analytical only. Deadline 2026-12-01 hour TBD, actual availability/start unverified. Critical Schedule Risk active; Controlled Incremental Delivery with Evidence-based Replanning approved; PILOT-01 not authorized. 14 risks (7 Critical/7 High). WDS-RC01–06, EEA-RC01–08, SCH-RC01–08, SCH-F02–06, SFR-RC01–08 retained. Exact historical decision/condition wording and graph/Gantt artifacts partially unavailable; targeted recovery required, no fabricated evidence.
IP-DEC01–110, FPR01–06 retained; FPR06 partially addressed. 16 blockers retained, zero fully resolved; TC-CO-DEC20–24 pending. 07.A Closed with Conditional Handoff. G7-01 Passed Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted (0/45). No new runtime PASS or application code. 7.1/7.2 Completed with Conditions; 7.3/7.4 Planning Completed with Conditions; phase 7 In Progress. 7.5 Testing, Integration & Deployment Planning, 7.6 Codex Handoff and phase 8 Not Started. Next 7.5 only on explicit instruction. Earlier status/resume statements archival.

---

# Historical status archive (through 7.3)

# Project Sources — Consolidated edition

User approved consolidation into 14 files historically; current inventory 15 files. This is a packaging change only. Current status: 7.3 Planning Completed with Conditions.

The latest authoritative disposition in each source supersedes earlier progress statements. Historical upload lists and resume prompts reproduced below are archival, not current instructions. Use the current 15-file list here instead. Evidence files are in CMS_source_archive.zip, not Project Sources. Historical source names in section labels identify provenance. Existing technical contradictions and missing historical evidence are not resolved by consolidation.

## Latest authoritative disposition — 7.3 closure (2026-11-27)

IP-DEC01–110 and FPR01–06 Approved. 7.3.1–7.3.6 Planning Completed with Conditions. 45 packages Planning Approved, zero Authorized. See 07_implementation_planning.md (condensed register; detailed package dependencies and individual decision wording partially unavailable). All 16 blockers, IRA-DEP01–22, SIC01–10, restrictions and gates retained; zero fully resolved. TC-CO-DEC20–24 Pending Approval unchanged. 07.A Closed with Conditional Handoff. G7-01 Passed Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No new PASS, code, WBS or scheduling. Critical Schedule Risk retained. 7.4–7.6 and phase 8 Not Started. Next checkpoint 7.4 only on explicit user instruction. Earlier status/resume statements historical.

## Current source inventory
- 00_project_status.md
- 01_project_overview.md
- 02_project_scope.md
- 03_business_requirements.md
- 04_system_architecture.md
- 05_database_design.md
- 06_api_design.md
- 07_implementation_readiness.md
- 07_implementation_planning.md
- 07_technology_foundation.md
- 07A_blocker_resolution.md
- booking-service.yaml
- cinema-service.yaml
- payment-service.yaml
- user-service.yaml

## Resume
7.4 — WBS & Scheduling only on explicit instruction. Read planning and relevant sources.


---

# Phần 1 — 00_project_status.md (nguồn gốc)

# Project Status — CMS

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; conditional handoff approved.

## Trạng thái chuyển giao

| Giai đoạn | Trạng thái |
|---|---|
| 1. Lựa chọn đề tài | Approved |
| 2. Xác định phạm vi | Approved — Scope v1.2 |
| 3. Phân tích yêu cầu | Approved — SRS v1.1 |
| 4. Thiết kế kiến trúc | Closed — Approved with Conditions, v1.1 |
| 5. Thiết kế cơ sở dữ liệu | Closed — Approved with Conditions, v1.0 + DB-AM-ROOM-01 |
| 6. Thiết kế API | Closed — Approved with Conditions, CMS-API-001 v1.0 |
| 7. Lập kế hoạch triển khai | In Progress — Source Recovery, 7.1 and 7.2 Completed with Conditions; 7.3 In Progress — 7.3.2 Ready to Resume |
| 8. Kiểm thử và đánh giá | Not Started |

Người dùng đã xác nhận chốt giai đoạn 4 có điều kiện. Không đồng nghĩa Release Gate đầy đủ đã PASS. Giai đoạn 5 đã chốt có điều kiện; không tự bắt đầu giai đoạn 6.

## Tài liệu chuyển giao

00–05 là bộ tài liệu làm việc có điều kiện. adr_history.md chỉ lưu lịch sử, audit_report.md ghi kết quả audit trước khi chốt có điều kiện. Không dùng lịch sử để ghi đè quyết định hiện hành. Giữ bản gốc 4.1–4.12 ngoài bộ nguồn hiện hành để đối chiếu.

## Quy tắc liên kết hủy suất và thanh toán (Approved: SIM-01-R2, SIM-02, CR-01–03)

ADMIN được sửa suất chưa bắt đầu, chưa hủy và chưa từng có đơn; được hủy suất chưa bắt đầu, chưa hủy kể cả đã có đơn. Không nhận đơn hoặc attempt mới sau khi Booking chặn suất. Hủy đơn cá nhân vẫn chỉ dành cho chủ sở hữu đủ điều kiện. Hủy suất là nghiệp vụ quản trị riêng.

Khi suất bị hủy: PENDING_PAYMENT → CANCELLED và giải phóng ghế; PAYMENT_PROCESSING giữ ghế và đối chiếu; FAILED → CANCELLED và giải phóng; SUCCESS → CONFIRMED, BOOKED và đúng một mã vé lịch sử không có hiệu lực. CONFIRMED giữ nguyên lịch sử và ghế BOOKED, vé mất hiệu lực; CANCELLED/EXPIRED giữ nguyên. ADMIN xem danh sách đơn CONFIRMED thuộc suất hủy, số tiền và thông tin khách hàng để hoàn tiền bên ngoài; không theo dõi đã hoàn tiền, không Refund API/Transaction/Service. Không thay đổi SUCCESS. Không hiển thị vé của suất đang bị chặn hủy là có hiệu lực.

Booking Acceptance ghi bền vững attempt và bảo vệ ghế theo Decision Time under Lock: quyết định trước deadline, transaction commit thành công, có thể commit sau deadline. Recovery được replay đúng attempt và context bất biến kể cả sau deadline hoặc khi suất bị hủy; không phải lần thanh toán mới. Payment Acceptance tạo đúng một transaction PENDING, Payment Recovery Worker hoàn tất SUCCESS/FAILED. NOT_FOUND hoặc timeout không phải FAILED; Booking query/replay cùng attempt, không giải phóng ghế hoặc tạo attempt mới khi UNKNOWN. Chỉ thử lại bằng attempt mới sau FAILED xác định nếu đơn và suất còn đủ điều kiện. Không dùng Safe Abort cho payment trong luồng replay này; không loại bỏ fencing/safe abort của coordination Cinema–Booking.

Nguồn lịch sử: baseline v1.0 và 4.1–4.12 lưu riêng; không dùng các quy tắc bị thay thế để triển khai.

## Quy tắc hủy sát giờ chiếu

**RG-02 (Approved):** Booking phải quyết định chặn suất dưới lock trước StartTime và transaction phải commit thành công; commit có thể hoàn tất sau StartTime. Recovery tiếp tục thao tác đã xác lập kể cả sau StartTime. Nếu decision time tại hoặc sau StartTime, không tiếp nhận hủy mới; nếu chưa rõ kết quả, đối chiếu cùng operation ID, không suy diễn hoặc tự mở khóa vì timeout.

## Điều kiện và công việc tồn đọng

- TD-01 (giai đoạn 5–6): kiểm tra transaction/locking, fencing, kết quả terminal cho yêu cầu chặn đến muộn theo RG-02; không cho xác lập hủy mới sau StartTime.
- TD-02 (giai đoạn 5–6): kiểm tra idempotency, durable attempt, PENDING và replay cùng attempt; không giải phóng ghế khi chưa rõ kết quả.
- TD-03 (giai đoạn 5–7): rà soát các UC/FR/BR/INV/BF/RTM và đặc tả kiến trúc liên quan trước khi dùng; chưa audit ngữ nghĩa toàn bộ. Không coi đoạn trích nguồn hay ADR lịch sử là chỉ thị hiện hành nếu mâu thuẫn.
- TD-04 (giai đoạn 7–8): chốt phiên bản tương thích, kiểm thử concurrency, fault recovery và hiệu năng. AC-MVP Not Executed; GAP-01–03 chưa kiểm chứng triển khai.
- GAP-06: xác nhận giảng viên về bốn service, nguồn lực và thời hạn.

Các mã TD là mã theo dõi công việc tồn đọng, không phải yêu cầu nghiệp vụ mới.

## Quy trình

ChatGPT phân tích, thiết kế, lập kế hoạch; Codex triển khai và kiểm thử. MVP First, không mở rộng phạm vi, không tự chuyển giai đoạn. Khi được yêu cầu bắt đầu giai đoạn 6 đọc 00–05, trình bày kế hoạch và xử lý mâu thuẫn ảnh hưởng trực tiếp trước khi thiết kế phần tương ứng. Chưa cập nhật Project Sources.

## Chuyển giao giai đoạn 5
CMS-DB-001 v1.0: 16 bảng, 4 DB, 4 worker; DB-TX-F là catalog chính thức. Giữ TD-01–04, GAP-01–06 và toàn bộ issue trong 05. DBH chi tiết và semantic audit chưa đầy đủ; mọi kiểm thử Not Executed. Giai đoạn 6 đã được người dùng cho phép bắt đầu; xem cập nhật bên dưới. Bản tải về cần người dùng thay thế Project Sources.

## Amendment DB-2026-11-26 — Approved
Decision Time under Lock (Approved tại 5.7): đối với Booking Payment Acceptance mới và RG-02, đọc thời gian database sau khi lấy đủ lock và kiểm tra cuối cùng; decision time phải nhỏ hơn deadline áp dụng (với payment: ExpiresAt và StartTime; với RG-02: StartTime). Quyết định chỉ có hiệu lực nếu transaction commit thành công; commit có thể hoàn tất sau deadline. Rollback không xác lập quyết định. Kết quả commit chưa rõ phải đối chiếu cùng ID; không suy diễn từ timeout. Replay thao tác đã xác lập không phải tiếp nhận mới. Không thay đổi cutoff tạo đơn.

DBD-140 (Approved tại 5.10): từ chối thay đổi thời lượng phim nếu còn bất kỳ suất chưa hủy và chưa kết thúc; giữ nguyên lịch sử suất đã kết thúc, không tính lại hàng loạt. Kiểm tra dưới movie lock, phối hợp với tạo/sửa suất.

Quy tắc này ưu tiên hơn cách diễn đạt cũ mâu thuẫn trong tài liệu. Đây là đồng bộ có mục tiêu, chưa phải semantic audit toàn bộ. Xem 05_database_design.md.

## Cập nhật giai đoạn 6 — 2026-11-26
6.1–6.10 previously Approved with Conditions; 6.5 reopened to reconstruct missing contracts. Movie APID-358–377/MOV-V-01–44 and Genre APID-378–397/GEN-V-01–50 approved with conditions. Room APID-398–427 and ROOM-V-01–65 pending separate approval. 6.11.1–2 approved with conditions; 6.11.3 suspended; 6.11.4–8 and 6.12 not started. Showtime group not started in reopened 6.5. Preserve APID-69–94, D4–D7, API-ISSUE-01–68 and all blockers.

DB-AM-ROOM-01 approved with conditions by user: D01–15, V01–32 (Not Executed). TBL-CS-04 adds persistent monotonic history flag; CS-04/05/06/10 amended. Room Assignment History Design Resolved — Implementation & Migration Verification Pending. See 05_database_design.md (phần 2) and section 10 of 05_database_design.md. No schema migration executed. Existing DB state, DBH/5.9 limits/collation, rename-only mapping, auditing and runtime remain pending. No other issue closed. Replace 00 and 05 and add amendment in Project Sources manually; no direct source update performed.

## Latest authoritative progress — 6.5 final approval

Supersedes earlier progress paragraphs only. 6.5 Approved with Conditions by user; 24/24 contracts approved, APID-358–513, D36–38, 284 verification criteria Not Executed. See 6.5.md (approval record and partial consolidation). D36 visible detail nullable classification; D37 retains APID-450 blocker; D38 cutoff revalidation conditional BK-02. 6.1–6.10 Approved with Conditions; 6.11 In Progress; 6.11.1–2 Approved with Conditions; 6.11.3 resumed at SV-01 Source Blocked; 6.11.4–8 and 6.12 Not Started. Exact Genre/Showtime contracts and Room correction, full error/test registers, Booking completion, DBH/5.9 and D26 source remain missing. No cinema-service.yaml generated. All previous blockers retained; no migration/runtime executed. Next: recover exact approved source or explicitly approve targeted reconstruction, then SV-02–06. Project Sources not modified; manually add/replace supplied files.


## Latest update — 6.11.3
APID-514–539 and REC-V-01–20 approved with conditions. 6.5 remains Approved with Conditions. 6.11.3 draft generated, partial static validation passed, pending approval. 6.11.4–8 and 6.12 Not Started. All blockers retained. Project Sources not modified.

## Latest update — 6.11.3 corrective release
APID-540–553 approved with conditions. rc2 generated; DTR-V-01–20 static checks passed within tested scope. Overall Partial PASS; final approval pending. 6.5 remains Approved with Conditions; 6.11.4–8 and 6.12 Not Started. All blockers retained; Project Sources not modified.

## Current authoritative progress — 6.11.3 final approval
User approved rc2, APID-540–553, 24 operations, 33 schemas, 27 application errors and recorded DTR-V-01–20 static PASS; overall Partial PASS. 6.1–6.10 and 6.11.1–3 Approved with Conditions. 6.11.4 started at SV-01, Source Blocked: exact 6.6 and 6.9 and original 6.8 contracts unavailable in current mounted sources. 6.11.5–8 and 6.12 Not Started. All blockers retained. Earlier progress statements are historical. YAML unchanged byte-for-byte; approval recorded externally. Project Sources not modified.

## Current update — Booking recovery approved; Payment recovery in review
6.6 v0.6.2 Approved with Conditions: 60 recovery decisions, 120 verification criteria Not Executed, 10 external contracts approved; nine internal contracts remain source-blocked pending exact 6.8 verification. 6.7 historical approval retained; v0.7.1 recovery candidate pending user approval. 6.9 exact source still missing. 6.11.4 remains Source Blocked; 6.11.5–8 and 6.12 Not Started. All API-ISSUE-01–68, TD/GAP, DBH, 5.9 and D38 conditions retained. No Project Sources update or runtime tests.

## Latest authoritative update — Payment recovery approved
6.7 v0.7.1 Approved with Conditions; REC-PS-01–14 and PS-REC-V01–44 approved, tests Not Executed. APID-127–160 and D13–15 retained. 6.8 refinement source present (multiple refinement exports; byte identity not established); original APID-161–196 and nine exact Booking internal contracts not recovered. 6.9 exact source absent from mounted files. Targeted recovery candidate pending approval; 6.11.4 remains Source Blocked, 6.11.5 not started. All prior blockers retained. No Project Sources mutation.

## Latest authoritative update — 6.8 approval and 6.11.4–5 candidates
6.8 v0.8.1 Approved with Conditions; REC-CO-01–30 and REC-CO-V01–40 approved, Not Executed. 6.9 refinement now available; historical missing originals retained. Booking 19 and Payment 5 operations generated as candidates; YAML parse, local refs and unique operationId/count checks passed. BK-INT-09 absent-operation context remains blocked. 6.11.4–5 pending review, not approved; 6.11.6–8 and 6.12 not started. All prior blockers retained. No Project Sources update. Earlier progress entries historical.

## Latest authoritative update — Phase 6 final review candidate
User accepted Booking/Payment candidates for review. 6.11.6–8 and 6.12 reviewed at partial static/inventory level; final approval pending. 53 active operations match inventory, 83 schemas, 538 refs, 285 existing examples checked; 60/60 Must FR mapped at inventory level. Booking/Payment rc2 conditional nullability correction proposed. Full OAS, semantic cross-service validation and runtime not complete. All blockers retained; BK-INT-09 absent-operation context blocked, D37/D38 conditional. Phase 6 In Progress — Final Approval Pending; phases 7–8 Not Started. See 06_api_design.md and validation_results.json. Earlier progress entries historical. Project Sources not modified.


## Current authoritative handoff — 2026-11-27
Supersedes earlier progress and pending approval statements, not technical conditions. Phase 6 closed on 2026-11-26: user approved CMS-API-001 v1.0, four OAS contracts, error reconciliation, RTM and Partial PASS. All 6.1–6.12 closed at conditional design level. Phase 7 authorized; SR-A completed; SR-B/C/D/E Completed with Conditions. SRE-DEC01–08 approved. See 07A_blocker_resolution.md (phần 7) (CMS-SR-001 v1.0). G7-01 Not Passed; Codex Authorization Not Granted; phase 8 Not Started. Next task 7.1 Implementation Readiness Assessment only on explicit request. Preserve all blockers, scope and approved amendments. No implementation, migration or runtime tests.

Source replacement: replace 00 and 06 with supplied files; use original approved 05_database_design(1).md renamed 05_database_design.md and original 05_database_design.md (phần 2) from Library. Raw export unavailable in this session; do not substitute old 05. Add 07A_blocker_resolution.md (phần 7). Retain 01–04, inventory, RTM and four YAML unchanged. Project Sources not modified.

## Current authoritative handoff — 7.1 final approval (2026-11-27)
Supersedes earlier progress statements only. User approved IRA-DEC01–56, final matrix corrections and Controlled Planning. 7.1 Completed with Conditions; G7-01 Passed for controlled planning only (C01/C09 satisfied within bounded planning, C02–08 assessment satisfied, C10 approved). See CMS-IRA-001 v1.0 (`07_implementation_readiness.md (phần 1)`) and CMS-IRM-001 v1.0 (`07_implementation_readiness.md (phần 2)`). 58 matrix rows (27 functional/31 technical): 10 Ready for Planning,29 Conditional,8 Blocked,10 Verification Pending,1 Deferred. IRM-F13 CANCEL Blocked. 16 blockers retained (0 fully resolved,1 design resolved,15 other unresolved),16 resolution deliverables,22 canonical dependencies,14 static and16 runtime verification groups. Overall inherited Partial PASS; Full Release Gate Not Passed; Codex Authorization Not Granted. No new validation, implementation or migration. VAL-R04 archive identity/provenance remains partial; integrated 05 currently readable but byte identity not established. Preserve all source recovery restrictions, DB-AM-ROOM-01, D26/D37/D38, DBH/TD/GAP issues, full OAS/semantic RTM/DB API gaps and all runtime evidence gaps. No scope expansion. Phase 7 In Progress; 7.2–7.6 Not Started; phase 8 Not Started. Next 7.2 Technology & Project Foundation Planning only on explicit user request. Replace this 00 and add the two 7.1 documents; retain existing baseline and recovery report. Project Sources not modified by export. Historical exact decision wording not reconstructed where unavailable.


## Current authoritative handoff — 7.2 final approval (2026-11-27)
Supersedes earlier progress statements only. User approved TPF-DEC-01–272, 7.2.1–7.2.10, Full Approved Scope, MVP First, Codex-assisted Implementation and Lean Planning. 7.2 Completed with Conditions at planning level. See `07_technology_foundation.md (phần 1)` (CMS-TPF-001 v1.0) and `07_technology_foundation.md (phần 2)`. Exact versions/images/operational budgets remain candidates; reported L1 evidence not independently revalidated, L2–4 not executed. Consolidated exports are not verbatim registers; exact individual 7.2.7–8 decisions and some compatibility/verification rows unavailable, retrieve original approval records before affected work; no invented mappings. TPF-SRC namespace collision retained with context. JUnit6 amendment TPF-DEC-20 approved. GAP-06 Partially Resolved: instructor approved four services, one developer, deadline 2026-12-01, RAM16GB, C10GB free, other drives146GB total, CPU/virtualization TBD, Docker/MySQL setup pending, intermediate Spring Boot self-reported. Critical Schedule Risk; no scope reduction, no deadline guarantee. Preserve all 74 FR, four services, 16 blockers (0 fully resolved,1 design resolved,15 other unresolved),16 deliverables, IRA-DEP01–22, SIC01–10 and all source/DB/API/security/runtime restrictions. IRA-SV14/DEP18/TD04 pending. G7-01 Passed — Controlled Planning Only; inherited Partial PASS; Full Release Gate Not Passed; Codex Authorization Not Granted. Phase 7 In Progress; 7.3–7.6 Not Started; phase 8 Not Started. Next 7.3 Service & Cross-service Implementation Planning only on explicit request. Replace 00 and add two 7.2 documents manually; retain all other approved sources. Project Sources not modified.


## Current authoritative progress — 7.3 checkpoint (2026-11-27)
Supersedes earlier progress statements only. 7.3.1 Completed with Conditions; 7.3.2 In Progress at CRB-R02. TC-CO-DEC01–19 approved in conversation; DEC20–24 pending. CRB-R01 Design Approved with Conditions; CRB-R02 incomplete; SA-GAP-02/03 unresolved. TC-CO-V01–49 Not Executed. See 00_project_status.md (phần 2) (CMS-CP-073-01). All 16 blockers retained (0 fully resolved, 1 design resolved, 15 other unresolved). User requested separate branch 07.A — Implementation Blocker Resolution; pause 7.3 at checkpoint, review and approve targeted amendments before resuming. No approved DB/API source changed, no new validation, no implementation authorization. 7.3.3–6, 7.4–7.6 and phase 8 not started. G7-01 controlled planning only; Full Release Gate Not Passed; Codex Authorization Not Granted. Add checkpoint and replace this status manually in Project Sources.


## Approved targeted amendment AM-07A (2026-11-27)

The following clauses supersede conflicting earlier text only within their stated scope. Earlier text is retained for provenance, not an alternative implementation contract. Unspecified or incompletely recovered details remain restricted. Amendment application authorized; consistency review pending.

### AM-07A-12
BR-DEC01–08, VER-DEC01–06: retain 16 blockers, 74 FR (60/8/6), 4 services/DB,16 tables,36 TX,53 active API (39/14),3 deferred,4 CB/worker. Reuse 107 acceptance criteria, IRA-SV01–14/RV01–16, TC-CO-V01–49 and room V01–32. Read-only OAS validator separate from historical review.py; fingerprint input/output, no mutation. Semantic RTM FR→rule→API/mechanism→TX→criterion→evidence; missing links explicit, no invented historical IDs. Deduplicate execution not criteria. SIC01–10/IRA-DEP01–22 scoped prerequisites; runtime after authorized implementation. Evidence version/environment/expected/actual/status; no inherited automatic PASS. G7-01 controlled planning only; full gate not passed; Codex not granted.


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

# Phần 2 — 07_3_checkpoint.md (nguồn gốc)

# CMS — 7.3 Checkpoint & Amendment Handoff

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; conditional handoff approved.

ID: CMS-CP-073-01 | 2026-11-27 | Recorded conversation approvals; conditional planning only.

## 1. Position and authority
Phases 1–3 Approved; 4–6 Closed Approved with Conditions; source recovery, 7.1 and 7.2 Completed with Conditions. 7.3.1 Completed with Conditions (user requested continuation); 7.3.2 In Progress at CRB-R02 before approval of DEC20–24. CRB-R01 Design Approved with Conditions; CRB-R03 onward not started. 7.3.3–6, 7.4–7.6 and phase 8 not started. G7-01 Passed for Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No implementation, migration, new validation or runtime evidence.

This checkpoint records the conversation, not a replacement for approved DB/API sources. Read 00, 01–06, four YAML, inventory, RTM, room amendment, recovery report, readiness assessment/matrix and technology foundation/matrix. If a conflict is found, stop affected work and obtain explicit amendment approval. Historical source gaps are not resolved by this checkpoint.

Baseline: 74 FR (60 Must, 8 Should, 6 Could); 4 business services, 4 private DB, 16 tables, 36 canonical TX, 4 CB, 4 workers, 53 active APIs (39 external,14 internal), 3 deferred, 83 schemas. No scope reduction or expansion. MVP First, Lean Planning, Codex-assisted. One developer, deadline 2026-12-01 (hour TBD), RAM16GB, Docker/MySQL setup pending, critical schedule risk. Preserve IRA-DEP01–22, SIC01–10, SV01–14, RV01–16, all inherited TD/GAP/DBH/API issues and room history amendment.

## 2. Approved decisions (19)
| ID (TC-CO-) | Decision | Recorded content |
|---|---|---|
| DEC01 | Typed context | Separate typed DTO by operation type. |
| DEC02 | Context persistence | Identity in existing columns, no redundant JSON identity. |
| DEC03 | Progressive UPDATE | Write-once context established by step. |
| DEC04 | State–result | Nonterminal null result; terminal compatible result and completion time; immutable terminal result. |
| DEC05 | Abort intent storage | Existing JSON, no new column/state. |
| DEC06 | Envelope | businessContext separate from controlMetadata. |
| DEC07 | CREATE/CANCEL | Persist existing API business fields; replay stored context. |
| DEC08 | UPDATE persistence | BK08 target version, BK09 snapshot/layout, BK15 no overwrite; D37 retained. |
| DEC09 | Intent schema | Nullable abortIntent with write-once requestedAt from DB clock. |
| DEC10 | Intent transaction | CS09 persists intent before HTTP; no new canonical TX. |
| DEC11 | Recovery | Read intent, reconcile, retain guard when UNKNOWN; do not infer abort. |
| DEC12 | Equality | Typed semantic equality; seat set sorted/distinct; control metadata excluded; layout/time precision pending. |
| DEC13 | Present abort | Validate identity/context; return stored terminal result; abort only eligible nonterminal. |
| DEC14 | Mutual exclusion | Cinema lock excludes incompatible CS09 intent and CS10 commit. |
| DEC15 | API amendment | Add typed businessContext to AbortCoordinationOperationRequest; D37/compatibility retained. Approval of design, YAML not edited. |
| DEC16 | Tombstone | BK13 persists ABORTED in existing TBL-BK-07. |
| DEC17 | Fencing | Terminal replay after context validation before stale-fence effect checks; higher fence not permission. |
| DEC18 | Guard release | CS12 only with safe durable outcome and completed workflow. |
| DEC19 | Recovery | WRK03 uses same identity/context, retains guard when unknown, no replacement operation. |

## 3. Pending decisions (NOT approved)
| ID (TC-CO-) | Proposal |
|---|---|
| DEC20 | Monotonic watermark; unique showtime/token association. |
| DEC21 | Fence matrix: terminal replay, stale fence, ownership and new admission distinguished. |
| DEC22 | Atomic watermark update with valid durable admission/tombstone; rejection conditions retained. |
| DEC23 | Temporary restriction: no absent stale-fence ABORTED tombstone without complete contract. |
| DEC24 | Temporary restriction: no implicit control creation in BK13, no FK removal, no guard release without durable evidence. |
DEC23/24 protect safety but may block liveness indefinitely; branch must analyze definitive resolution or explicitly retain restriction. Do not assume these five approved.

## 4. Technical contract register (TC-CO-01–30)
01 identity: operationId UUID, showtimeId, operationType, scheduleVersion, fencingToken; CREATE ID from Idempotency-Key. 02 typed context. 03 CREATE userId, distinct sorted 1–6 showtimeSeatIds, scheduleSnapshot. 04 UPDATE progressive context. 05 CANCEL startTime. 06 terminal result types BOOKING_CREATED(orderId), SHOWTIME_UPDATED(targetScheduleVersion), SHOWTIME_CANCELLED, REJECTED(errorCode), ABORTED(reasonCode); verify exact schemas/codes. 07 state/result consistency; LOCAL_COMMITTED Cinema only. 08 atomic persistence under canonical TX; durable rejection separate from rolled-back effects where contract permits. 09 durable intent gap addressed conditionally by 14–16. 10 envelope. 11 CREATE stored snapshot. 12 UPDATE write-once target version/snapshot/layout; Cinema target context D37 pending. 13 CANCEL context. 14 abortIntent {requestedAt} nullable. 15 CS09 intent. 16 abort-aware recovery. 17 semantic equality. 18 Safe Abort preconditions. 19 present-operation abort. 20 CS09/CS10 mutual exclusion. 21 typed abort API extension (required businessContext proposed; exact schema review pending). 22 durable tombstone. 23 fence validation. 24 terminal release. 25 recovery. 26 watermark invariants, 27 fence decision matrix, 28 watermark updates, 29 stale-fence restriction, 30 missing-control restriction: proposals pending DEC20–24.

Context example shape: Cinema {businessContext: {...}, controlMetadata: {abortIntent: null or {requestedAt: UTC timestamp}}}; Booking {businessContext: {...}}. CREATE snapshot fields movieId/movieTitle/roomId/roomName/startTime/endTime/ticketPrice. UPDATE initial targetScheduleVersion then scheduleSnapshot/roomLayout; no arbitrary merge. CANCEL startTime; block times in existing columns. Exact types and normalization require VAL-R03. Examples from conversation are illustrative, not validated API payloads.

TX mapping: CS08 guard/context; CS09 progress/intent; CS10 update commit; CS11 cancel commit; CS12 terminal/release; CS13 recovery metadata. BK02 create; BK08 mutation block; BK09 sync; BK10 cancellation block; BK11 batch; BK12 cancel finalize; BK13 safe abort; BK15 mutation completion. No HTTP under locks. CREATE commit wins → return stored order; abort wins → durable tombstone blocks late effect. UPDATE no abort after CS10; CANCEL no abort after BK10. No TTL release, no rollback of committed business effect. RG-02 decision under lock before start, commit may be later; D38 cutoff separate. Payment UNKNOWN not FAILED, no new attempt/release while unresolved; no refund expansion.

## 5. CRB-R02 residual gaps
SA-GAP-01 D37 no-op/target version → CRB-R03; 02 watermark admission/rejection/stale absent rules → partial proposal; 03 missing control → open, restriction proposed; 04 UPDATE abort mutation block release → CRB-R03; 05 error/reason mapping → CRB-R05; 06 internal auth → GSR-R01; 07 compatibility/provenance → VAL-R03/04; 08 runtime evidence → VAL-R05. TBL-BK-07 FK to TBL-BK-01 and UQ(showtime_id,fencing_token) confirmed in current 05. Missing control means no parent or common row lock. Analyze BK01 admission, whether minimal control permissible, concurrent creation and liveness; no fake parent or automatic schema change. Watermark proposed monotonic, max(W,F) only with valid durable admission, no update for invalid auth/schema/context/stale/replay; exact durable rejection and stale absent handling pending. Existing nonterminal with inconsistent watermark requires integrity review, not automatic repair.

## 6. All 16 blockers retained
| Blocker | Deliverable | Remaining work |
|---|---|---|
| BLK-C01 | CRB-R02 | Safe Abort/fence/absent context, missing control, race; blocked |
| BLK-C02 | CRB-R03 | D37 no-op, version, block/sync/completion |
| BLK-C03 | CRB-R04 | D38 cutoff under lock, durable rejection/replay |
| BLK-C04 | CRB-R01 | Context/result/intent partial approved design, compatibility and dependent gaps |
| BLK-C05 | CRB-R05 | Business/technical error mapping |
| BLK-P01 | PWR-R01 | Design resolved; five aliases HTTP409 static/runtime verification |
| BLK-P02 | PWR-R02 | Recovery observation/batch/query/replay |
| BLK-P03 | PWR-R03 | Latest attempt selection/tie-break/lost key |
| BLK-S01 | GSR-R01 | 14 internal caller permissions/credentials |
| BLK-S02 | GSR-R02 | 39 external routes, precedence/RBAC/isolation |
| BLK-S03 | GSR-R03 | Four CB timeout/budget/classification/observability |
| BLK-V01 | VAL-R01 | Full reproducible OAS validation |
| BLK-V02 | VAL-R02 | Semantic FR→Rule→API→TX→Test |
| BLK-V03 | VAL-R03 | DB/API compatibility |
| BLK-V04 | VAL-R04 | Provenance/manifest/archive identity |
| BLK-V05 | VAL-R05 | Verification plan and evidence |
0 fully resolved, 1 design resolved, 15 other unresolved. Preserve original 107 IRA acceptance criteria and verification registers. VAL-R04 before affected work; CRB-R01→02→03; VAL-R03→01→02; CRB-R05 aligns final contracts. Independent work may be planned subject to restrictions.

## 7. Verification register (TC-CO-V01–49, all Not Executed)
- TC-CO-V01: identity preservation.
- TC-CO-V02: same-context replay no duplicate effect.
- TC-CO-V03: context mismatch rejected.
- TC-CO-V04: CREATE seat normalization.
- TC-CO-V05: UPDATE no overwrite.
- TC-CO-V06: state/result compatibility.
- TC-CO-V07: canonical atomic persistence.
- TC-CO-V08: lost response after commit.
- TC-CO-V09: restart preserves abort intent.
- TC-CO-V10: no incomplete tombstone.
- TC-CO-V11: prohibited boundary.
- TC-CO-V12: terminal result immutable.
- TC-CO-V13: context survives restart.
- TC-CO-V14: metadata excluded from equality.
- TC-CO-V15: crash before CS09 commit.
- TC-CO-V16: crash after CS09 commit.
- TC-CO-V17: BK09 replay no overwrite.
- TC-CO-V18: BK15 requires sync.
- TC-CO-V19: intent not ABORTED.
- TC-CO-V20: recover prior committed result.
- TC-CO-V21: abort completed operation.
- TC-CO-V22: replay ABORTED.
- TC-CO-V23: valid absent tombstone.
- TC-CO-V24: absent missing context.
- TC-CO-V25: abort context mismatch.
- TC-CO-V26: abort wins race.
- TC-CO-V27: execute wins race.
- TC-CO-V28: stale fence no effect.
- TC-CO-V29: higher fence unauthorized.
- TC-CO-V30: same fence different ID.
- TC-CO-V31: intent versus CS10.
- TC-CO-V32: abort after cancellation block.
- TC-CO-V33: lost BK13 response.
- TC-CO-V34: restart tombstone replay.
- TC-CO-V35: UNKNOWN retains guard.
- TC-CO-V36: missing control.
- TC-CO-V37: watermark monotonic after completion.
- TC-CO-V38: restart watermark.
- TC-CO-V39: invalid request no advance.
- TC-CO-V40: ledger/watermark rollback.
- TC-CO-V41: old terminal replay.
- TC-CO-V42: same token competing operations.
- TC-CO-V43: durable rejection consistency.
- TC-CO-V44: absent abort watermark.
- TC-CO-V45: stale absent no false terminal.
- TC-CO-V46: missing control FK.
- TC-CO-V47: uninitialized control not ready.
- TC-CO-V48: missing control no guard release.
- TC-CO-V49: missing control recovery.

## 8. Source limitations and next work
Exact D26, D37/D38 conditional details, APID161–196/API-V-CO01–40, DBH01–16, partial DB-ISSUE42, exact individual 7.2.7–8 decisions and compatibility rows remain incomplete. Integrated 05 readable; approved archive byte identity not established. Historical L1 not independently revalidated; L2–4 not executed. Inherited static Partial PASS only. This checkpoint consolidates conversation, not a verbatim reconstruction of missing sources. Reopen exact sources before affected amendments.

Branch 07.A — Implementation Blocker Resolution: classify all 16 by design-before-code, package/integration prerequisite, verification-after-code. Prioritize C01/C04/C02 and affected C03, resolve SA-GAP-02/03 or retain explicit blocked package. Analyze dependencies and impact on 01–06, YAML, inventory/RTM, 07; no silent supersession. Propose minimal amendments, obtain approval, export revised affected files and amendment log with old/new rules, IDs, compatibility evidence, residual restrictions and return checkpoint. Do not start implementation, WBS or phase 8. Return to 7.3.2 with updated sources and resume remaining deliverables; then 7.3.3 service packages, 7.3.4 cross-service packages, 7.3.5 dependencies/conditions, 7.3.6 final review. Package-level authorization is only a proposal until explicitly approved.

Project Sources not modified by export. User must add checkpoint and replace status manually; branch does not merge automatically.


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


## Latest authoritative disposition — 7.3 closure (2026-11-27)

IP-DEC01–110 and FPR01–06 Approved. 7.3.1–7.3.6 Planning Completed with Conditions. 45 packages Planning Approved, zero Authorized. See 07_implementation_planning.md (condensed register; detailed package dependencies and individual decision wording partially unavailable). All 16 blockers, IRA-DEP01–22, SIC01–10, restrictions and gates retained; zero fully resolved. TC-CO-DEC20–24 Pending Approval unchanged. 07.A Closed with Conditional Handoff. G7-01 Passed Controlled Planning Only; Full Release Gate Not Passed; Codex Authorization Not Granted. No new PASS, code, WBS or scheduling. Critical Schedule Risk retained. 7.4–7.6 and phase 8 Not Started. Next checkpoint 7.4 only on explicit user instruction. Earlier status/resume statements historical.


## 07B implementation design amendment — Approved (2026-11-28)

The owner approved FIX-DEC01–11 and authorized their integration into the existing INC01 r2 execution. See [07B implementation design amendment](07B_implementation_design_amendment.md). The amendment supplies scoped Java entry points and packages, database mapping and collation rules, migration conventions, separate database accounts and privileges, and dependency-blocked review ordering. Retain historical source limitations, unresolved field/contract rules, and all unaffected governance and technical clauses. The prior source baseline remains 8d58b51279627310a59c72c05a802cbed315e723, with 07B applied as an overlay. Resume from d41784e under per-slice SIC01–10. Review may occur at a partial dependency-blocked checkpoint. INC02 and merge require separate owner authorization. Approval of the amendment does not itself supply runtime verification or accept d41784e.

## FIX-DEC12?14 ? Approved (2026-11-28)

The owner approved pagination default 20/max 100, room limits 26 rows/30 columns/500 seats, and VND caps of 10,000,000 per ticket and 60,000,000 per order with checked signed int64 arithmetic. See [07B FIX-05](07B_implementation_design_amendment.md#fix-05--mvp-input-limits-approved-2026-11-28). The owner resumed the existing autonomous INC01?INC06 MVP authorization. No merge, extra scope or acceptance is implied.

**FIX-DEC15 (Owner approved).** APID-452 / CS07: initial DRAFT-to-PUBLISHED preserves scheduleVersion; repeated PUBLISHED with idle guard is a no-op preserving version and timestamps. Actual schedule edits retain approved versioning. C01 exposes the current authoritative version.

FIX-DEC16 owner approved the CREATE-only absent-operation abort under TC-CO/BK13/CS09/CS12/WRK03. Exact protocol in 07B. Runtime gates and POST CREATE activation remain pending. UPDATE/CANCEL restrictions retained.

Owner disposition 2026-11-29: BLK-C01 closed for CREATE-only under FIX-DEC16 at b267ae0. UPDATE/CANCEL restrictions and POST CREATE activation gate remain in force.

FIX-DEC17 (owner approved 2026-11-29). API-CS-INT-02 checks the persisted CREATE owner before immutable context comparison and replay. A different owner receives CS_SHOWTIME_NOT_FOUND 404, mapped by Booking to BK_SHOWTIME_NOT_FOUND 404, with no owner details. Same-owner context mismatch remains CS_COORDINATION_CONTEXT_MISMATCH 409. The concealment response is not evidence of operation absence and cannot trigger abort. Existing fences, terminal replay and recovery remain in force.

FIX-DEC18 (owner approved). API-CS-INT-02 successful submit includes admissionDisposition NEW or REPLAY from committed CS08. Status reads omit it. Booking maps validated BOOKING_CREATED to 201 for NEW and 200 for REPLAY, with durable known pending 202 and uncertain results 503. Absence, retry and timeout never establish NEW.
