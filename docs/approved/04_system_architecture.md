# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 04_system_architecture.md (nguồn gốc)

# System Architecture Design — CMS-ARCH-001 v1.1

**Current amendment notice:** AM-07A approved clauses at end supersede conflicting historical status and contract text. 07.A.5.2 partial application; review pending.

> **Trạng thái chuyển giao: Approved with Conditions.** Người dùng chốt giai đoạn 4 có điều kiện. Release Gate đầy đủ chưa đạt; nội dung chưa audit không được coi là đặc tả đã kiểm chứng. Các quyết định SIM-01-R2, SIM-02, SIM-03-R1, SIM-04, SIM-05, CR-01–03 và RG-02 đã duyệt có ưu tiên đối với quy định cũ mâu thuẫn. Nếu phát hiện mâu thuẫn ảnh hưởng thiết kế, báo cáo và xử lý trước phần việc bị ảnh hưởng; không tự thay đổi nghiệp vụ. Xem 00_project_status.md.

Approved decisions: SIM-01-R2, SIM-02, SIM-03-R1, SIM-04, SIM-05, CR-01–03. Scope v1.2; SRS v1.1. Bản tinh gọn; chưa kiểm chứng triển khai.

## Quy tắc liên kết hủy suất và thanh toán (Approved: SIM-01-R2, SIM-02, CR-01–03)

ADMIN được sửa suất chưa bắt đầu, chưa hủy và chưa từng có đơn; được hủy suất chưa bắt đầu, chưa hủy kể cả đã có đơn. Không nhận đơn hoặc attempt mới sau khi Booking chặn suất. Hủy đơn cá nhân vẫn chỉ dành cho chủ sở hữu đủ điều kiện. Hủy suất là nghiệp vụ quản trị riêng.

Khi suất bị hủy: PENDING_PAYMENT → CANCELLED và giải phóng ghế; PAYMENT_PROCESSING giữ ghế và đối chiếu; FAILED → CANCELLED và giải phóng; SUCCESS → CONFIRMED, BOOKED và đúng một mã vé lịch sử không có hiệu lực. CONFIRMED giữ nguyên lịch sử và ghế BOOKED, vé mất hiệu lực; CANCELLED/EXPIRED giữ nguyên. ADMIN xem danh sách đơn CONFIRMED thuộc suất hủy, số tiền và thông tin khách hàng để hoàn tiền bên ngoài; không theo dõi đã hoàn tiền, không Refund API/Transaction/Service. Không thay đổi SUCCESS. Không hiển thị vé của suất đang bị chặn hủy là có hiệu lực.

Booking Acceptance ghi bền vững attempt và bảo vệ ghế theo Decision Time under Lock: quyết định trước deadline, transaction commit thành công, có thể commit sau deadline. Recovery được replay đúng attempt và context bất biến kể cả sau deadline hoặc khi suất bị hủy; không phải lần thanh toán mới. Payment Acceptance tạo đúng một transaction PENDING, Payment Recovery Worker hoàn tất SUCCESS/FAILED. NOT_FOUND hoặc timeout không phải FAILED; Booking query/replay cùng attempt, không giải phóng ghế hoặc tạo attempt mới khi UNKNOWN. Chỉ thử lại bằng attempt mới sau FAILED xác định nếu đơn và suất còn đủ điều kiện. Không dùng Safe Abort cho payment trong luồng replay này; không loại bỏ fencing/safe abort của coordination Cinema–Booking.

## 2. Kiến trúc và stack

```mermaid
flowchart TD
 F[React SPA: Customer / Admin] --> G[Spring Cloud Gateway]
 G --> U[User Service]
 G --> C[Cinema Service]
 G --> B[Booking Service]
 G --> P[Payment Service]
 B -->|CB-01: show data / coordination| C
 C -->|CB-02: history / coordination| B
 B -->|CB-03 execute / CB-04 query| P
 U --> UD[(User DB)]
 C --> CD[(Cinema DB)]
 B --> BD[(Booking DB)]
 P --> PD[(Payment DB)]
```

Java 21 LTS, Spring Boot MVC, Maven Wrapper, Spring Cloud Gateway WebFlux, REST/JSON RestClient, Resilience4j, MySQL 8.4 LTS InnoDB, JPA/Hibernate/Flyway, Spring Security JWT RS256/BCrypt, React TypeScript Vite Ant Design, React Router/Axios/Hooks/Context, Spring Scheduling, SLF4J/Logback/MDC/Actuator/Micrometer. Docker Compose/NGINX cho demo; JUnit5, Mockito, Spring Boot Test, Testcontainers MySQL, WireMock, JMeter, Postman. Phiên bản dependency chốt giai đoạn 7. Một MySQL server, bốn DB và tài khoản riêng, không cross-DB FK hoặc truy cập trực tiếp. Không Kafka, Redis, Eureka, Kubernetes, XA, CQRS, BFF hay service mới.

## 3. Service boundaries / DOWM-01

| Service | Trách nhiệm | Nhóm dữ liệu |
|---|---|---|
| User | Đăng ký, login, role, profile, admin account | DO-01–04 |
| Cinema | Phim, thể loại, phòng, ghế vật lý, lịch, giá | DO-05–10 |
| Booking | Ghế theo suất, order, hold, ticket, payment orchestration/recovery | DO-11–17 |
| Payment | Giao dịch mô phỏng, số tiền, canonical result, attempt identity | DO-18–21 |

Gateway routing/auth/error, không nghiệp vụ. Frontend không quyết định giá hoặc trạng thái. Booking lưu snapshot giá, phim/phòng/suất/ghế cho lịch sử. Payment không gọi ngược Booking: nhận context có thẩm quyền từ Booking qua internal API. Không gọi vòng lặp.


## 4. Coordination, booking và payment

Cinema giữ persistent guard và fencing theo REV-ARCH-02: operation ID, version, owner, terminal tombstone; không mở khóa bằng TTL. Tạo đơn và sửa/hủy loại trừ nhau. Hủy suất: Cinema ghi operation bền vững và chiếm guard → Booking ghi cờ chặn dưới khóa cục bộ dùng chung với tạo đơn/accept payment → Cinema commit CANCELLED → Booking xử lý batch idempotent. Không giữ DB lock qua HTTP. Recovery Cinema tiếp tục cùng operation; Booking xử lý đơn/vé, không báo hoàn tất khi chưa xác nhận chặn. Sau khi chặn, thao tác hủy phải tiến tới hoàn tất, không tự rollback vì timeout. Đây là diễn giải kỹ thuật cần kiểm chứng khi triển khai.

Booking giữ 1–6 ghế atomically, order lock, snapshot, 300s hold, cutoff 5 phút. Payment lưu PENDING bền vững và context bất biến; worker hoàn tất kết quả. Booking query/replay cùng attempt khi NOT_FOUND, áp dụng kết quả một lần bằng local transaction. Bỏ payment Safe Abort gate trong luồng này (ADR-051/REV-ARCH-03 được thay thế); giữ safe abort của coordination.

Bốn worker: Booking Expiration và Payment Reconciliation; Cinema Coordination Recovery; Payment Recovery. Spring Scheduling, một instance/service, không broker/lease phân tán.

CB-01 Booking→Cinema; CB-02 Cinema→Booking; CB-03 Booking→Payment execute/replay; CB-04 Booking→Payment query. Timeout frontend 8s, gateway 5s, workflow 4s, connect nội bộ 300ms, coordination/read 1s, execute 2s; giới hạn theo ngân sách còn lại. COUNT_BASED 10, min5, failure50%, OPEN10s, HALF_OPEN3; slow threshold100%, 800ms read/coordination, 1500ms execute. Không blind retry write.

## 9. Security và frontend

JWT RS256 RSA≥2048, User giữ private key, gateway/services validate local signature/iss/aud/exp/algorithm, TTL30min, skew30s, sub/role/jti/iat. BCrypt cost10 (benchmark), min8 ký tự max72 UTF8 bytes. Role CUSTOMER/ADMIN, guest public; ownership kiểm tra tại service, ADMIN chỉ book/pay/cancel đơn của mình, monitor không override. Internal API pairwise credentials, không public, worker không phụ thuộc JWT, HTTPS khi mạng không tin cậy. JWT memory-only, reload login lại; không refresh token. US-08 Should trì hoãn; nếu làm phải giữ ADR-037. React một SPA hai portal, route guard chỉ UX, backend authoritative. Seat polling10s, payment polling5s tối đa30s mỗi đợt, không WebSocket; hiển thị trạng thái chưa rõ và cho xem lại order. Không optimistic hold. SessionStorage chỉ key không bí mật nếu cần khôi phục request, không JWT. Không thêm Redux/Next.

## 10. Kiểm chứng và handover

Giữ INV-01–12, TR-01–16 và NFR gốc, với quy tắc CR-01–03 đã duyệt. Kiểm thử tối thiểu: 50 request tranh một ghế; all-or-nothing; concurrent pay/cancel/expire; duplicate attempt; crash trước/sau Payment commit; mất SUCCESS response; NOT_FOUND rồi replay sau deadline; duplicate result một ticket; PUBLISHED sửa khi chưa có đơn; hủy kể cả có đơn, publish vs mutation; lịch chồng lấn; JWT/ownership; CB OPEN/HALF_OPEN/recovery; restart và worker; E2E hai portal. NFR P95 ordinary≤1s/create≤2s/payment≤3s, 20 VU technical error<1%, chưa đo. 23 AC-MVP Not Executed; AC-MVP-07 bao gồm hủy có đơn. GAP-01/02/03: thiết kế sửa đổi, chưa verified. DBH-01–11,13–16 giữ; DBH-12 giữ coordination và fencing. Giai đoạn 5 chỉ bắt đầu sau phê duyệt và đồng bộ SRS/Scope.

## 11. Thứ tự triển khai tham khảo (không phải kế hoạch giai đoạn 7)

Skeleton → User → Cinema → Booking → Payment/ticket → recovery/CB → frontend hoàn chỉnh → integration/demo. Mỗi mốc build/run/test trước khi tiếp tục. Không giao toàn bộ archive cho Codex; chỉ giao section liên quan và yêu cầu/test tương ứng. Core chưa hoàn tất nếu thiếu concurrency/recovery bắt buộc. Chưa ước lượng thời gian vì thiếu số thành viên và deadline.


## 12. ADR register — truy xuất lịch sử

Các quyết định v1.0 dưới đây được giữ để truy xuất, không phải chỉ thị triển khai song song. Các dòng có SIM là quyết định sửa đổi đã duyệt; phần trên mô tả thiết kế hiện hành. Các ADR không bị ảnh hưởng giữ hiệu lực v1.0. Bản gốc lưu riêng, không xóa lịch sử.

| ADR | Decision v1.0 (trích) | Disposition hiện hành |
|---|---|---|
| ADR-001 | Xem ADR gốc | Retain |
| ADR-002 | Sử dụng kiến trúc Microservices gồm Presentation Layer, API Access Layer, Business Service Layer và Data Persistence Layer. | Retain |
| ADR-003 | Áp dụng Database per Service ở mức quyền sở hữu logic. Không cho phép truy cập trực tiếp dữ liệu nghiệp vụ của service khác. | Retain |
| ADR-004 | Client truy cập API qua Gateway. Giao tiếp nội bộ giữa các service không bắt buộc đi qua Gateway dành cho client. | Retain |
| ADR-005 | Sử dụng một Web Frontend Application gồm Customer Portal và Admin Portal. | Retain |
| ADR-006 | Xem ADR gốc | Retain |
| ADR-007 | Xem ADR gốc | Retain |
| ADR-008 | Xem ADR gốc | Retain |
| ADR-009 | Xem ADR gốc | Retain |
| ADR-010 | Java 21 LTS, Spring Boot, Spring MVC và Maven. | Retain |
| ADR-011 | Spring Cloud Gateway Server WebFlux. | Retain |
| ADR-012 | REST/HTTP, JSON, RestClient và địa chỉ service qua cấu hình. | Retain |
| ADR-013 | Resilience4j và Spring Cloud CircuitBreaker. | Retain |
| ADR-014 | MySQL 8.4 LTS/InnoDB, Connector/J, JPA/Hibernate, Flyway (Revised). | Retain |
| ADR-015 | Spring Security, JWT, BCrypt và Jakarta Validation. | Retain |
| ADR-016 | React, TypeScript, Vite, Ant Design, React Router và Axios. | Retain |
| ADR-017 | Spring Scheduling kết hợp trạng thái nghiệp vụ lưu bền vững. | SIM-03-R1 |
| ADR-018 | OpenAPI, Springdoc, JUnit, Mockito, Testcontainers, WireMock, JMeter và Postman. | Retain |
| ADR-019 | Docker Compose, Actuator, Logback, MDC, Micrometer; Git/GitHub. | Retain |
| ADR-020 | Service sở hữu nghiệp vụ chủ trì workflow. Booking chủ trì đặt vé và phối hợp thanh toán. Cinema chủ trì quản lý suất. | Retain |
| ADR-021 | Booking tiếp nhận workflow thanh toán, bảo vệ đơn và cung cấp thông tin lần thanh toán hợp lệ cho Payment. Payment xác minh yêu cầu nội bộ và cung cấp kết quả có thẩm quyền. | SIM-02 |
| ADR-022 | Booking Worker chủ động truy xuất kết quả thanh toán qua Internal REST API, kết hợp trạng thái phục hồi được lưu bền vững. | SIM-02 |
| ADR-023 | Client chỉ sử dụng Public API qua Gateway. Internal API phục vụ giao tiếp service-to-service và phải được kiểm soát truy cập. | Retain |
| ADR-024 | Áp dụng CP-01–12, phân biệt Business Rejection, Technical Failure và Unknown Outcome; không tạo chuỗi gọi đồng bộ vòng lặp hoặc Retry không an toàn. | SIM-02 |
| ADR-025 | Sử dụng Gateway nhẹ, thực hiện routing, security filtering, CORS, correlation, timeout và xử lý lỗi Gateway. | Retain |
| ADR-026 | Triển khai CB-01–04 tại các Business Service thực hiện lời gọi phụ thuộc. Không bật Circuit Breaker tại Gateway trong baseline. | SIM-01-R2 |
| ADR-027 | Áp dụng TO-01–09, COUNT_BASED Sliding Window, Failure Rate 50%, Minimum Calls 5, OPEN Wait 10 giây và 3 lời gọi HALF_OPEN. | SIM-01-R2 |
| ADR-028 | Không bật Retry tự động đại trà. Chỉ cho phép bổ sung Retry giới hạn đối với thao tác đọc an toàn. Payment Recovery sử dụng đối chiếu nghiệp vụ. | SIM-02 |
| ADR-029 | Áp dụng FC-01–13 và FB-01–11. Không xác nhận, giải phóng ghế hoặc sửa dữ liệu khi chưa có căn cứ nghiệp vụ hợp lệ. | SIM-01-R2/02 |
| ADR-030 | Sử dụng Actuator, Resilience4j Events, Micrometer và correlated logging. Kiểm chứng bằng DEMO-RES-01–08. | Retain |
| ADR-031 | User Service phát hành JWT; Spring Security thực hiện xác minh tại Gateway và Business Service. | Retain |
| ADR-032 | RS256; Private Key thuộc User Service, Public Key được cấp cho các thành phần xác minh. | Retain |
| ADR-033 | Access Token 30 phút, lưu trong bộ nhớ frontend, không Refresh Token trong MVP. | Retain |
| ADR-034 | BCrypt với work factor ban đầu 10; externalized secret configuration; không lưu plaintext password. | Retain |
| ADR-035 | Gateway và Business Service xác minh quyền; service sở hữu tài nguyên kiểm tra Ownership và Business Rules. | Retain |
| ADR-036 | Service Credentials riêng theo quan hệ gọi; phân biệt User Context và System Context. | Retain |
| ADR-037 | Khi triển khai US-08, kiểm tra trạng thái tài khoản và Authentication Version tại User Service. Fail Closed khi không xác minh được. | Conditional — SIM-04 |
| ADR-038 | Background Worker sử dụng danh tính service và trạng thái nghiệp vụ đã lưu bền vững, không phụ thuộc JWT của người dùng. | Retain |
| ADR-039 | Sử dụng Local ACID Transactions, Application-level Coordination và Persistent Recovery State thay cho XA/2PC. | SIM-01-R2/02 |
| ADR-040 | MySQL/InnoDB, READ COMMITTED kết hợp Explicit Locking; áp dụng TX-US, TX-CS, TX-BS và TX-PS. | Retain |
| ADR-041 | Pessimistic Write Lock trên trạng thái ghế, All-or-Nothing và Database Constraints; Lazy Initialization có kiểm soát. | SIM-01-R2 |
| ADR-042 | Các thao tác thanh toán, hủy, hết hạn và xác nhận cùng sử dụng Order Lock và kiểm tra trạng thái có điều kiện. | Retain |
| ADR-043 | Backend Time, UTC Storage, Asia/Ho_Chi_Minh Display, Expiration Worker chu kỳ ban đầu 5 giây. | SIM-03-R1 |
| ADR-044 | Khóa tài nguyên điều phối lịch theo phòng trước khi kiểm tra và thay đổi suất. | Retain |
| ADR-045 | Cinema sở hữu Persistent Guard; tạo đơn và sửa/hủy suất sử dụng quyền phối hợp loại trừ nhau. Recovery sử dụng kết quả thao tác bền vững và Safe Abort. | Revised CR-02 |
| ADR-046 | Xác nhận đơn, BOOKED toàn bộ ghế và tạo vé trong một Local Transaction; lưu Historical Snapshot. | Retain |
| ADR-047 | Lock theo thứ tự cố định, giới hạn chờ, transaction ngắn và rollback an toàn khi gặp lỗi concurrency. | Retain |
| ADR-048 | Điều phối thanh toán bằng các Local Transaction, Persistent State và REST; Booking quản lý vòng đời đơn, Payment xác lập kết quả giao dịch. | SIM-02 |
| ADR-049 | Phân biệt Order ID, Idempotency Key, Payment Attempt ID và Transaction ID; lưu bền vững ngữ cảnh từng lần thanh toán. | SIM-02 |
| ADR-050 | Bảo vệ idempotency tại Request, Execution và Result Application. | SIM-02 |
| ADR-051 | Payment lưu PENDING duy nhất theo attempt; replay cùng attempt, không payment Safe Abort gate. | Revised CR-03 |
| ADR-052 | Booking sử dụng Spring Scheduling, Persistent Recovery State và bounded backoff để đối chiếu Attempt chưa kết thúc. | SIM-02/03-R1 |
| ADR-053 | Payment lưu ngữ cảnh mô phỏng bền vững và phục hồi giao dịch PENDING sau restart. | Revised CR-03 |
| ADR-054 | Áp dụng SUCCESS có thẩm quyền bằng Atomic Confirmation Transaction, kết thúc Attempt trong cùng transaction. | Retain |
| ADR-055 | Không tự động kết thúc UNKNOWN theo timeout hoặc số lần đối chiếu; sử dụng backoff, worker concurrency control, logging và cảnh báo. | SIM-02/03-R1 |
| ADR-056 | Một ứng dụng React SPA, hai Portal, Feature-based Architecture và Shared Infrastructure. | Retain |
| ADR-057 | Customer Layout, Admin Layout và Route Guards dùng chung cơ chế xác thực. | Retain |
| ADR-058 | React Hooks, Context, Feature Hooks và Server-authoritative State; không dùng Redux trong baseline. | Retain |
| ADR-059 | Shared Axios Client, Feature API Adapter và Centralized Error Handling thông qua Gateway. | Retain |
| ADR-060 | SELECTED là trạng thái cục bộ; trạng thái giữ ghế chỉ được xác nhận bởi Booking Service. | Retain |
| ADR-061 | Duy trì Idempotency Key, hiển thị deadline từ backend và phản ánh chính xác trạng thái đơn, giao dịch, vé. | Retain |
| ADR-062 | Sử dụng polling có giới hạn cho Seat Availability và Payment Processing; không dùng WebSocket trong baseline. | Retain |
| ADR-063 | Tái sử dụng thành phần quản trị Ant Design, ưu tiên chức năng M và giữ Dashboard ở mức C. | Retain |
| ADR-064 | Triển khai demo bằng Docker Compose trên một máy, với bảy deployment units; hỗ trợ chạy trực tiếp khi phát triển. | Retain |
| ADR-065 | Sử dụng NGINX phục vụ React production build và reverse proxy API đến Gateway. | Retain |
| ADR-066 | Một MySQL 8.4 LTS server, bốn logical database, tài khoản riêng, migration riêng và persistent volume. | Retain |
| ADR-067 | Sử dụng Edge, Application và Database Network; Docker DNS cho service discovery; hạn chế publish port. | Retain |
| ADR-068 | Development, Test và Demo environments; Spring Profiles, externalized configuration và local secrets không commit. | Retain |
| ADR-069 | Health checks, readiness/liveness separation, restart policy và khởi động độc lập; không phụ thuộc tất cả service cùng UP. | SIM-03-R1 |
| ADR-070 | SLF4J, Logback, MDC, correlation ID, business identifiers, container logs và log rotation. | Retain |
| ADR-071 | Actuator, Micrometer, Circuit Breaker events và business recovery logs; management endpoints được bảo vệ. | SIM-05 |
| ADR-072 | Một Git repository, các service build độc lập, deployment configuration tập trung và CI tùy chọn. | Retain |
| ADR-073 | Hợp nhất quyết định đã phê duyệt sau Release Gate; thay đổi tiếp theo cần impact analysis và phê duyệt; truy xuất ASR-01–15, AP-12, RISK-11. | SIM-01-R2/02/03-R1/04/05 |



## Release status

Các quyết định đã Approved; kiểm tra đồng bộ chi tiết và kiểm chứng protocol chưa hoàn tất. Không coi đây là release gate đã pass. GAP-06 còn mở. Không bắt đầu giai đoạn 5.

## Quy tắc hủy sát giờ chiếu

**RG-02 (Approved):** Booking phải quyết định chặn suất dưới lock trước StartTime và transaction phải commit thành công; commit có thể hoàn tất sau StartTime. Recovery tiếp tục thao tác đã xác lập kể cả sau StartTime. Nếu decision time tại hoặc sau StartTime, không tiếp nhận hủy mới; nếu chưa rõ kết quả, đối chiếu cùng operation ID, không suy diễn hoặc tự mở khóa vì timeout.


## Đặc tả kỹ thuật kế thừa — bản đối chiếu

Các đoạn dưới đây phục hồi chi tiết nguồn để rà soát. Chưa được chứng nhận đồng bộ ngữ nghĩa; khi mâu thuẫn, quy tắc SIM/CR/RG ở trên được ưu tiên. Không dùng riêng phần này làm chỉ thị Codex.

### Nguồn 4.1, dòng 131–244

## **3. Architecturally Significant Requirements (ASRs)**

ASR là những yêu cầu có ảnh hưởng đáng kể đến các quyết định kiến trúc. Chúng có thể xuất phát từ FR, BR, INV, NFR hoặc các ràng buộc kỹ thuật.

Tôi đề xuất xác định 15 nhóm ASR cho CMS.

### **3.1. Nhóm cấu trúc hệ thống**

| ID     | Yêu cầu có ảnh hưởng đến kiến trúc                               | Nguồn truy xuất                 |
| ------ | ---------------------------------------------------------------- | ------------------------------- |
| ASR-01 | Bốn Microservice nghiệp vụ có thể khởi chạy độc lập.             | DEC-02–04, TR-01–02, NFR-DEP-01 |
| ASR-02 | Client truy cập hệ thống thông qua API Gateway.                  | DEC-05, TR-03, AC-MVP-02        |
| ASR-03 | Có giao tiếp liên dịch vụ thực tế và quyền sở hữu dữ liệu riêng. | TR-05–06, NFR-MNT-01–02         |
| ASR-04 | Cô lập lỗi phụ thuộc bằng Circuit Breaker và fallback an toàn.   | TR-04, NFR-AVL-01–05            |

### **3.2. Nhóm tính đúng đắn nghiệp vụ**

| ID     | Yêu cầu có ảnh hưởng đến kiến trúc                                | Nguồn truy xuất                           |
| ------ | ----------------------------------------------------------------- | ----------------------------------------- |
| ASR-05 | Chống giữ và đặt trùng ghế khi nhiều yêu cầu đồng thời.           | INV-01, BR-BK-05–06, NFR-CON-01           |
| ASR-06 | Tạo đơn và giữ toàn bộ ghế theo nguyên tắc All-or-Nothing.        | DEC-27, BR-BK-07, NFR-CON-02              |
| ASR-07 | Chống thanh toán trùng và xử lý lặp kết quả an toàn.              | INV-04–07, NFR-CON-03–04, NFR-REL-03      |
| ASR-08 | Kiểm soát xung đột giữa thanh toán, hết hạn và hủy đơn.           | BF-12.3–12.4, NFR-CON-05–06               |
| ASR-09 | Bảo đảm nhất quán giữa quản lý suất chiếu và tạo đơn.             | GAP-02, BF-12.5, NFR-CON-07               |
| ASR-10 | Bảo vệ ghế và phục hồi khi chưa xác minh được kết quả thanh toán. | GAP-01, GAP-03, INV-09, BF-11, NFR-REL-04 |
| ASR-11 | Bảo toàn dữ liệu nghiệp vụ và thông tin vé đã phát hành.          | BR-TKT-08, NFR-REL-01, 05                 |

### **3.3. Nhóm chất lượng và vận hành**

| ID     | Yêu cầu có ảnh hưởng đến kiến trúc                         | Nguồn truy xuất                        |
| ------ | ---------------------------------------------------------- | -------------------------------------- |
| ASR-12 | Xác thực, phân quyền và kiểm soát quyền sở hữu tài nguyên. | TR-07, INV-12, NFR-SEC-01–08           |
| ASR-13 | Đáp ứng chỉ tiêu hiệu năng và thời hạn nghiệp vụ.          | NFR-PERF-01–05, NFR-CON-08, NFR-AVL-06 |
| ASR-14 | Cung cấp Customer Portal và Admin Portal.                  | TR-12, FR-SYS-05–06, NFR-USA           |
| ASR-15 | Hỗ trợ triển khai, quan sát, bảo trì và kiểm thử hệ thống. | NFR-MNT, NFR-OBS, NFR-DEP, NFR-TST     |

Các ASR này sẽ được sử dụng làm đầu vào cho Architecture Decision Records (ADR) và Architecture Traceability Matrix ở các bước tiếp theo.

## **4. Architecture Constraints — Ràng buộc kiến trúc**

Ràng buộc kiến trúc là những điều kiện mà giải pháp thiết kế phải tuân thủ. Chúng không phải những lựa chọn công nghệ có thể tự do thay đổi.

### **4.1. Ràng buộc kỹ thuật bắt buộc**

| ID     | Ràng buộc                                                                                        | Căn cứ            |
| ------ | ------------------------------------------------------------------------------------------------ | ----------------- |
| ARC-01 | Sử dụng kiến trúc Microservices.                                                                 | DEC-02            |
| ARC-02 | Backend sử dụng Java Spring Boot.                                                                | DEC-03, TR-01     |
| ARC-03 | Có đúng bốn service nghiệp vụ theo phạm vi hiện hành.                                            | DEC-04, TR-02     |
| ARC-04 | Có API Gateway.                                                                                  | DEC-05, TR-03     |
| ARC-05 | Áp dụng Circuit Breaker thực tế.                                                                 | DEC-05, TR-04     |
| ARC-06 | Các service giao tiếp liên dịch vụ.                                                              | TR-05             |
| ARC-07 | Mỗi service sở hữu dữ liệu nghiệp vụ riêng; không truy cập trực tiếp dữ liệu thuộc service khác. | TR-06, NFR-MNT-02 |
| ARC-08 | Hệ thống có xác thực và phân quyền.                                                              | TR-07             |
| ARC-09 | Có giao diện web.                                                                                | TR-12             |
| ARC-10 | Quản lý mã nguồn bằng Git/GitHub.                                                                | TR-13             |
| ARC-11 | Hỗ trợ kiểm thử chức năng và tích hợp.                                                           | TR-11             |

Lưu ý: ARC-07 xác định **quyền sở hữu dữ liệu**, chưa quyết định số lượng database server, database instance hoặc công nghệ cơ sở dữ liệu.

### **4.2. Ràng buộc nghiệp vụ**

| ID     | Ràng buộc                                                                   | Căn cứ               |
| ------ | --------------------------------------------------------------------------- | -------------------- |
| ARC-12 | Một rạp có nhiều phòng chiếu.                                               | DEC-06               |
| ARC-13 | Hai vai trò CUSTOMER và ADMIN.                                              | DEC-09               |
| ARC-14 | Chỉ sử dụng ghế thường, giá cố định theo suất.                              | DEC-10, BC-07        |
| ARC-15 | Một đơn thuộc một suất, có từ 1–6 ghế.                                      | INV-02–03            |
| ARC-16 | Thời hạn giữ ghế thông thường là 300 giây.                                  | DEC-11, BR-BK-18     |
| ARC-17 | Ngừng nhận đơn mới trước giờ chiếu 5 phút.                                  | BRP-06               |
| ARC-18 | Chỉ thanh toán mô phỏng.                                                    | DEC-08               |
| ARC-19 | Không hủy vé đã thanh toán, đổi ghế hoặc hoàn tiền.                         | DEC-13–14, BC-17     |
| ARC-20 | Mỗi đơn xác nhận có đúng một mã vé.                                         | DEC-22, INV-06       |
| ARC-21 | Sử dụng múi giờ nghiệp vụ Asia/Ho_Chi_Minh.                                 | BR-SHOW-13           |
| ARC-22 | Tuân thủ toàn bộ Business Invariants và quy tắc chuyển trạng thái đã duyệt. | INV-01–12, SRS mục 9 |

### **4.3. Ràng buộc nguồn lực và hạ tầng**

| Điều kiện                                   | Trạng thái                       |
| ------------------------------------------- | -------------------------------- |
| Phù hợp quy mô bài tập lớn                  | Approved                         |
| Ưu tiên hoàn thiện MVP                      | Approved                         |
| Môi trường phát triển và demo cục bộ        | Approved — môi trường tham chiếu |
| Không bắt buộc Kubernetes                   | Approved                         |
| Không bắt buộc HA Cluster                   | Approved                         |
| Không yêu cầu SLA thương mại                | Approved                         |
| Không bắt buộc monitoring stack chuyên dụng | Approved                         |
| Số thành viên                               | TBD                              |
| Thời gian thực hiện                         | TBD                              |
| Cấu hình máy thực tế                        | TBD                              |
| Giảng viên chấp thuận bốn service           | TBD                              |

Các giới hạn hạ tầng được kế thừa từ NFRP-10.

### **4.4. Phân biệt công nghệ bắt buộc và công nghệ chưa quyết định**

| Thành phần              | Trạng thái    |
| ----------------------- | ------------- |
| Java Spring Boot        | Approved      |
| Microservices           | Approved      |
| API Gateway Pattern     | Approved      |
| Circuit Breaker Pattern | Approved      |
| Spring Cloud Gateway    | Chưa lựa chọn |
| Resilience4j            | Chưa lựa chọn |
| PostgreSQL / MySQL      | Chưa lựa chọn |
| REST / Messaging        | Chưa lựa chọn |
| JWT                     | Chưa lựa chọn |
| Eureka / Static Routing | Chưa lựa chọn |
| React / Vue             | Chưa lựa chọn |
| Docker                  | Should Have   |
| CI/CD                   | Could Have    |

Điều này tránh tình trạng một công nghệ từng được đề xuất ở giai đoạn trước bị hiểu nhầm thành quyết định chính thức.


### Nguồn 4.1, dòng 364–501

## **6. Quality Attribute Scenarios (QAS)**

Quality Attribute Scenario cụ thể hóa thuộc tính chất lượng thành tình huống có thể đánh giá được.

Một QAS thường gồm sáu thành phần:

Dưới đây là các kịch bản trọng yếu được tổng hợp từ SRS. Đây chưa phải Test Case chi tiết.

### **6.1. QAS-01 — Concurrent Seat Booking**

Consistency & ConcurrencyMinh họa một kết quả hợp lệ, không mặc định ưu tiên Customer A.

| Thành phần       | Đặc tả                                          |
| ---------------- | ----------------------------------------------- |
| Source           | Nhiều khách hàng                                |
| Stimulus         | Yêu cầu đặt cùng một ghế trong một suất         |
| Environment      | Các yêu cầu xảy ra đồng thời                    |
| Artifact         | Booking Service                                 |
| Response         | Tối đa một đơn xác lập thành công quyền giữ ghế |
| Response Measure | 50 yêu cầu cạnh tranh, không vi phạm INV-01     |

**Truy xuất:** BF-12.1, NFR-PERF-05, NFR-CON-01–02.

### **6.2. QAS-02 — Payment Result Recovery**

Reliability & Data Consistency

1. Người dùng bắt đầu thanh toán hợp lệ.
2. Payment ghi nhận kết quả SUCCESS.
3. Phản hồi bị gián đoạn trước khi Booking xác nhận đơn.
4. Booking tiếp tục bảo vệ ghế và duy trì PAYMENT_PROCESSING.
5. Hệ thống đối chiếu kết quả khi điều kiện phục hồi khả dụng.
6. Đơn được CONFIRMED và phát hành đúng một mã vé.

Tiêu chí đo lường

# **≤ 60 giây**

Bắt đầu hoặc tiếp tục đối chiếu kể từ khi điều kiện đối chiếu khả dụng trở lại.

**Truy xuất:** GAP-01, GAP-03, BF-11, NFR-AVL-06, NFR-REL-03–04.

Mốc 60 giây không phải cam kết hoàn tất toàn bộ quá trình phục hồi thanh toán.

### **6.3. Các kịch bản chất lượng còn lại**

| ID     | Tình huống                              | Phản ứng bắt buộc                                                    | Tiêu chí đánh giá                                         |
| ------ | --------------------------------------- | -------------------------------------------------------------------- | --------------------------------------------------------- |
| QAS-03 | Cinema Service không khả dụng           | Không tạo đơn thiếu căn cứ; chức năng không phụ thuộc vẫn hoạt động. | Không có đơn sai; quan sát được Circuit Breaker.          |
| QAS-04 | Hủy suất đồng thời với tạo đơn          | Chỉ chấp nhận kết quả phù hợp với thứ tự nghiệp vụ hợp lệ.           | Không tạo đơn cho suất đã hủy.                            |
| QAS-05 | Nhiều yêu cầu thanh toán cùng một đơn   | Kiểm soát lần thanh toán đang xử lý và kết quả thành công.           | Tối đa một lần đang xử lý và một SUCCESS.                 |
| QAS-06 | Đơn đến hạn giữ ghế                     | Từ chối thanh toán mới; giải phóng nếu đủ điều kiện.                 | Giải phóng trong 30 giây ở điều kiện bình thường.         |
| QAS-07 | CUSTOMER truy cập tài nguyên trái quyền | Từ chối truy cập hoặc thao tác.                                      | Không tiết lộ dữ liệu hoặc thay đổi trái phép.            |
| QAS-08 | Service khởi động lại                   | Bảo toàn dữ liệu và tiếp tục nghiệp vụ cần phục hồi.                 | Không mất dữ liệu đã lưu thành công.                      |
| QAS-09 | Tải sử dụng thông thường                | Xử lý yêu cầu qua Gateway.                                           | Đáp ứng NFR-PERF-01–04.                                   |
| QAS-10 | Nhận lặp kết quả SUCCESS                | Không xác nhận hoặc phát hành vé trùng.                              | Đúng một mã vé cho mỗi đơn CONFIRMED.                     |
| QAS-11 | Khởi chạy hoặc dừng một service         | Hỗ trợ vận hành độc lập.                                             | Bốn service có thể khởi chạy và dừng riêng biệt.          |
| QAS-12 | Phát sinh lỗi liên dịch vụ              | Ghi nhận và liên kết thông tin xử lý.                                | Truy xuất được theo mã đơn, giao dịch hoặc mã tham chiếu. |

## **7. Performance & Timing Constraints**

### **7.1. Chỉ tiêu hiệu năng**

Thời gian phản hồi P95 qua API Gateway

Tra cứu phim, suất chiếu, ghế

**≤ 1 giây**

Tạo đơn đặt vé

**≤ 2 giây**

Thanh toán mô phỏng

**≤ 3 giây**

0s1s2s3s

Tải thông thường

# **20**

Người dùng ảo đồng thời

Kiểm thử cạnh tranh

# **50**

Yêu cầu đồng thời

Tỷ lệ lỗi kỹ thuật

# **< 1%**

Thời gian kiểm thử tải

# **60s**

Sau giai đoạn làm nóng

Các chỉ tiêu trên được phê duyệt trong NFR-PERF và NFRP-02–06. Đây là mục tiêu nghiệm thu, chưa phải kết quả đo thực tế.

Việc từ chối đặt ghế đã có người giữ, thanh toán mô phỏng FAILED hoặc từ chối truy cập trái quyền không được tính là lỗi kỹ thuật.

### **7.2. Môi trường kiểm thử tham chiếu**

| Thông số           | Giá trị         |
| ------------------ | --------------- |
| CPU                | Từ 4 nhân logic |
| RAM                | Từ 8 GB         |
| Phòng chiếu        | 3               |
| Ghế mỗi phòng      | 40–80           |
| Phim               | 15              |
| Suất chiếu         | 30              |
| Tài khoản kiểm thử | 50              |

Đây không phải giới hạn dung lượng tối đa của hệ thống.

### **7.3. Ràng buộc thời gian nghiệp vụ**

| Thông số                            | Giá trị   | Phân loại     |
| ----------------------------------- | --------- | ------------- |
| Thời hạn giữ ghế thông thường       | 300 giây  | Business Rule |
| Ngừng nhận đơn trước giờ chiếu      | 300 giây  | Business Rule |
| Giải phóng ghế đủ điều kiện         | ≤ 30 giây | NFR           |
| Tiếp tục đối chiếu khi đủ điều kiện | ≤ 60 giây | NFR           |

**Ví dụ: Vòng đời giữ ghế thông thường**

Thời hạn nghiệp vụ

Độ trễ giải phóng ghế đủ điều kiện

**Ngoại lệ quan trọng:** Nếu đơn đang có lần thanh toán hợp lệ chưa xác minh được kết quả, hệ thống phải tiếp tục bảo vệ ghế, kể cả khi đã vượt quá thời hạn 300 giây.

Không được thiết kế cơ chế tự động giải phóng mọi ghế sau đúng 5 phút mà bỏ qua trạng thái thanh toán.


### Nguồn 4.1, dòng 564–637

## **9. Architecture Principles — Nguyên tắc thiết kế**

Tôi đề xuất sử dụng 12 nguyên tắc sau xuyên suốt giai đoạn 4.

| ID    | Nguyên tắc                 | Định hướng áp dụng                                                        |
| ----- | -------------------------- | ------------------------------------------------------------------------- |
| AP-01 | Simplicity First           | Ưu tiên giải pháp đơn giản nhất đáp ứng đầy đủ yêu cầu.                   |
| AP-02 | MVP First                  | Ưu tiên Must Have trước Should Have và Could Have.                        |
| AP-03 | Single Responsibility      | Mỗi service có trách nhiệm nghiệp vụ rõ ràng.                             |
| AP-04 | Independent Deployability  | Các service có khả năng triển khai và vận hành độc lập.                   |
| AP-05 | Data Ownership             | Mỗi loại dữ liệu nghiệp vụ có service chịu trách nhiệm chính.             |
| AP-06 | Loose Coupling             | Hạn chế phụ thuộc không cần thiết giữa các service.                       |
| AP-07 | Business Consistency First | Không đánh đổi tính đúng đắn nghiệp vụ để trả về kết quả thành công.      |
| AP-08 | Failure Awareness          | Thiết kế với giả định lỗi giao tiếp và mất phản hồi có thể xảy ra.        |
| AP-09 | Security by Design         | Tích hợp xác thực, phân quyền và kiểm soát dữ liệu ngay từ thiết kế.      |
| AP-10 | Testability by Design      | Các cơ chế quan trọng phải có khả năng kiểm chứng.                        |
| AP-11 | Minimal Infrastructure     | Không bổ sung hạ tầng nếu chưa chứng minh được sự cần thiết.              |
| AP-12 | Requirements Traceability  | Mọi quyết định quan trọng phải truy xuất được đến yêu cầu hoặc ràng buộc. |

### **9.1. Thứ tự ưu tiên khi có đánh đổi kiến trúc**

1\. Tính đúng đắn nghiệp vụ và bảo mật

2\. Độ tin cậy và khả năng phục hồi

3\. Tính đơn giản và khả thi

4\. Hiệu năng và khả năng vận hành

5\. Khả năng mở rộng bổ sung

Thứ tự ưu tiên đề xuất khi so sánh các phương án kiến trúc.

Thứ tự này không cho phép loại bỏ các NFR bắt buộc. Nó chỉ hỗ trợ lựa chọn giữa những phương án có khả năng đáp ứng yêu cầu.

Ví dụ, khi Payment Service không khả dụng, hệ thống nên duy trì trạng thái chưa xác minh thay vì trả kết quả thành công giả nhằm cải thiện thời gian phản hồi.

### **9.2. Kiểm soát Over-engineering**

Với quy mô CMS hiện tại, không mặc định đưa các thành phần sau vào kiến trúc:

| Thành phần                          | Định hướng đề xuất                                          |
| ----------------------------------- | ----------------------------------------------------------- |
| Kubernetes                          | Không cần thiết cho phạm vi demo hiện tại.                  |
| Kafka / RabbitMQ                    | Chỉ xem xét nếu có nhu cầu giao tiếp hoặc phục hồi rõ ràng. |
| Redis                               | Chỉ xem xét nếu giải quyết được yêu cầu cụ thể.             |
| Service Mesh                        | Không mặc định sử dụng.                                     |
| CQRS                                | Không mặc định áp dụng.                                     |
| Event Sourcing                      | Không mặc định áp dụng.                                     |
| Distributed Transaction Coordinator | Chỉ xem xét khi có căn cứ kỹ thuật.                         |
| Monitoring Stack chuyên dụng        | Không bắt buộc.                                             |

Đây là định hướng kiểm soát độ phức tạp, chưa phải quyết định loại bỏ vĩnh viễn bất kỳ công nghệ nào.

## **10. Architecture Traceability — Truy xuất kiến trúc sơ bộ**

Ma trận dưới đây xác định các nhóm ASR sẽ được phân tích tại những bước nào của giai đoạn 4.

| **Architecture Step**               | **ASR liên quan**      |
| ----------------------------------- | ---------------------- |
| 4.2. High-Level Architecture        | ASR-01, 02, 03, 04, 14 |
| 4.3. Service Boundaries             | ASR-01, 03, 05–12      |
| 4.4. Technology Stack               | ASR-01–15              |
| 4.5. Inter-service Communication    | ASR-03, 04, 07–10, 13  |
| 4.6. Gateway & Resilience           | ASR-02, 04, 10, 13, 15 |
| 4.7. Authentication & Authorization | ASR-02, 12             |
| 4.8. Consistency & Concurrency      | ASR-05–09, 11, 13      |
| 4.9. Payment & Recovery             | ASR-07, 08, 10, 11, 13 |
| 4.10. Frontend Architecture         | ASR-12, 13, 14         |
| 4.11. Deployment & Observability    | ASR-01, 04, 13, 15     |
| 4.12. Architecture Review           | ASR-01–15              |

Đây là ma trận phân bổ công việc thiết kế, chưa phải ma trận xác nhận các yêu cầu đã được đáp ứng.


### Nguồn 4.2, dòng 120–194

## **4. High-Level Architecture — Kiến trúc phân tầng tổng thể**

Tôi đề xuất tổ chức CMS thành bốn lớp kiến trúc logic.

**System Actors**

Guest · Customer · Administrator

Layer 1 — Presentation Layer

Web Frontend

**Customer Portal**

**Admin Portal**

Layer 2 — API Access Layer

**API Gateway**

Unified API Entry Point · Routing

Layer 3 — Business Service Layer

**User Service**

Identity & Access

**Cinema Service**

Cinema Management

**Booking Service**

Booking & Ticketing

**Payment Service**

Simulated Payment

Inter-service Communication

Circuit Breaker · Failure Handling · Recovery

Layer 4 — Data Persistence Layer

**User Data**

**Cinema Data**

**Booking Data**

**Payment Data**

Independent Data Ownership

Cross-cutting Concerns

Security · Logging · Configuration · Observability · Testing

ARCH-DGM-02 — Logical Layered Architecture (Proposed)

### **4.1. Trách nhiệm của từng lớp**

| Layer            | Trách nhiệm                                                 | Không chịu trách nhiệm                          |
| ---------------- | ----------------------------------------------------------- | ----------------------------------------------- |
| Presentation     | Hiển thị dữ liệu, tương tác người dùng, quản lý giao diện.  | Quyết định tính hợp lệ cuối cùng của nghiệp vụ. |
| API Access       | Tiếp nhận và định tuyến yêu cầu API.                        | Sở hữu đơn đặt vé, giao dịch hoặc dữ liệu phim. |
| Business Service | Xử lý nghiệp vụ, kiểm tra điều kiện, phối hợp liên dịch vụ. | Truy cập trực tiếp dữ liệu thuộc service khác.  |
| Data Persistence | Lưu trữ và truy xuất dữ liệu bền vững.                      | Giao tiếp trực tiếp với frontend.               |

Đây là phân tầng ở cấp hệ thống. Nó không có nghĩa là bốn Microservice phải chia sẻ chung một lớp Business Logic hoặc một lớp Repository.

Mỗi Microservice vẫn là một ứng dụng backend độc lập.


### Nguồn 4.2, dòng 383–458

## **8. Kiến trúc sở hữu dữ liệu tổng thể**

### **8.1. Database per Service Pattern**

Tôi đề xuất áp dụng Database per Service ở mức quyền sở hữu dữ liệu logic.

**User Service**

**User Data Store**

Account & Identity

Private ownership

**Cinema Service**

**Cinema Data Store**

Movie & Showtime

Private ownership

**Booking Service**

**Booking Data Store**

Order, Seat & Ticket

Private ownership

**Payment Service**

**Payment Data Store**

Payment Transaction

Private ownership

Mỗi service chỉ truy cập trực tiếp vùng dữ liệu do chính nó sở hữu.

Nguyên tắc này kế thừa TR-06, NFR-MNT-01 và NFR-MNT-02.

Ví dụ, Booking cần thông tin suất chiếu từ Cinema thì phải sử dụng giao diện liên dịch vụ phù hợp, không được truy vấn trực tiếp bảng suất chiếu trong vùng dữ liệu của Cinema.

### **8.2. So sánh các mô hình lưu trữ**

**Phương án A — Shared Database, Shared Tables**

Không phù hợp với baseline.

Vi phạm quyền sở hữu dữ liệu nếu các service cùng đọc và ghi trực tiếp bảng nghiệp vụ của nhau.

**Phương án B — Shared Database Server, Private Data Stores**

Ứng viên phù hợp với môi trường demo.

Sử dụng chung hạ tầng database nhưng tách quyền truy cập và quyền sở hữu dữ liệu. Giảm tài nguyên vận hành.

**Phương án C — Separate Database Servers**

Phù hợp nhưng tăng chi phí vận hành.

Tách biệt hạ tầng lưu trữ tốt hơn, đổi lại cần nhiều tài nguyên và cấu hình hơn.

| Tiêu chí            | A                 | B                    | C              |
| ------------------- | ----------------- | -------------------- | -------------- |
| Data Ownership      | Không đạt         | Đạt nếu cô lập quyền | Đạt            |
| Độ phức tạp         | Thấp              | Thấp–trung bình      | Cao hơn        |
| Tài nguyên          | Thấp              | Thấp                 | Cao hơn        |
| Cô lập lỗi database | Thấp              | Hạn chế              | Tốt hơn        |
| Phù hợp bài tập lớn | Không đạt yêu cầu | Cao                  | Có thể dư thừa |

Ở bước 4.2, tôi chỉ đề nghị phê duyệt nguyên tắc **Private Data Ownership**. Phương án B là ứng viên ưu tiên, chưa chốt phương án triển khai vật lý.

Quyết định cụ thể sẽ được xem xét tại bước 4.4, 4.11 và giai đoạn 5.


### Nguồn 4.5, dòng 144–199

## **5. Communication Matrix**

### **5.1. Giao tiếp từ bên ngoài hệ thống**

| ID     | Caller       | Receiver    | Mục đích                                       |
| ------ | ------------ | ----------- | ---------------------------------------------- |
| COM-01 | Web Frontend | API Gateway | Truy cập toàn bộ API công khai.                |
| COM-02 | API Gateway  | User        | Đăng ký, đăng nhập, tài khoản.                 |
| COM-03 | API Gateway  | Cinema      | Tra cứu và quản lý tài nguyên rạp.             |
| COM-04 | API Gateway  | Booking     | Đặt vé, yêu cầu thanh toán, tra cứu đơn và vé. |
| COM-05 | API Gateway  | Payment     | Tra cứu và giám sát giao dịch theo quyền.      |

Tất cả sử dụng REST/HTTP, JSON.

Đề xuất định tuyến yêu cầu **bắt đầu hoặc thử lại thanh toán đến Booking Service**, còn các API tra cứu giao dịch được định tuyến đến Payment Service.

Đây là quyết định về điểm tiếp nhận workflow, không chuyển quyền sở hữu giao dịch từ Payment sang Booking.

### **5.2. Giao tiếp nội bộ giữa các service**

| ID     | Caller         | Receiver | Mục đích                                                     | Kiểu giao tiếp  |
| ------ | -------------- | -------- | ------------------------------------------------------------ | --------------- |
| COM-06 | Booking        | Cinema   | Lấy thông tin suất và sơ đồ ghế.                             | Sync REST       |
| COM-07 | Booking        | Cinema   | Xác minh điều kiện đặt vé và phối hợp bảo vệ nhất quán suất. | Sync REST       |
| COM-08 | Cinema         | Booking  | Xác minh lịch sử đơn và phối hợp điều kiện sửa/hủy suất.     | Sync REST       |
| COM-09 | Booking        | Payment  | Yêu cầu thực hiện lần thanh toán đã được tiếp nhận hợp lệ.   | Sync REST       |
| COM-10 | Booking        | Payment  | Truy xuất kết quả giao dịch.                                 | Sync REST       |
| COM-11 | Booking Worker | Payment  | Đối chiếu kết quả chưa xác định.                             | Background REST |

COM-07 và COM-08 mới xác định trách nhiệm và hướng giao tiếp cần thiết. Cơ chế phối hợp chính xác có thể được điều chỉnh tại bước 4.8 để giải quyết GAP-02.

### **5.3. Giao tiếp liên quan đến xác thực**

| ID     | Thành phần                     | Nhu cầu                                     |
| ------ | ------------------------------ | ------------------------------------------- |
| COM-12 | API Gateway                    | Xác minh thông tin xác thực của request.    |
| COM-13 | Business Services              | Xác minh danh tính, role và quyền truy cập. |
| COM-14 | Internal Service Communication | Xác thực bên gọi và phạm vi quyền nội bộ.   |

COM-12–14 chưa xác định giao thức xác thực chi tiết.

Không mặc định Gateway hoặc các service phải gọi User Service trên mỗi request. Kiến trúc JWT và xác thực service-to-service sẽ được hoàn thiện tại bước 4.7.

### **5.4. Phân biệt Public API và Internal API**

| Đặc điểm              | Public API                     | Internal API           |
| --------------------- | ------------------------------ | ---------------------- |
| Đối tượng sử dụng     | Web Frontend                   | Business Microservices |
| Đường truy cập        | API Gateway                    | Mạng nội bộ            |
| Mục đích              | Thực hiện chức năng người dùng | Phối hợp nghiệp vụ     |
| Kiểm tra quyền        | Bắt buộc                       | Bắt buộc               |
| Công khai qua Gateway | Có chọn lọc                    | Không mặc định         |
| API Contract          | Giai đoạn 6                    | Giai đoạn 6            |

Các thao tác nội bộ như yêu cầu Payment thực hiện một lần thanh toán đã được Booking tiếp nhận không được công khai trực tiếp cho frontend.


### Nguồn 4.5, dòng 447–496

## **11. Communication Policies**

Tôi đề xuất 12 chính sách giao tiếp làm ràng buộc cho các bước thiết kế tiếp theo.

| ID    | Policy                        | Nội dung                                                         |
| ----- | ----------------------------- | ---------------------------------------------------------------- |
| CP-01 | Unified External Access       | Client truy cập backend thông qua Gateway.                       |
| CP-02 | Direct Internal Communication | Service giao tiếp trực tiếp qua Internal REST API.               |
| CP-03 | Explicit API Boundary         | Phân biệt Public API và Internal API.                            |
| CP-04 | Data Ownership                | Không đọc hoặc ghi trực tiếp database của service khác.          |
| CP-05 | Externalized Addressing       | Địa chỉ service được cung cấp qua cấu hình.                      |
| CP-06 | Bounded Communication         | Mọi lời gọi mạng cần có giới hạn thời gian chờ.                  |
| CP-07 | Failure Classification        | Phân biệt lỗi nghiệp vụ, lỗi kỹ thuật và kết quả chưa xác định.  |
| CP-08 | Safe Retry                    | Không tự động thử lại thao tác ghi nếu chưa bảo đảm idempotency. |
| CP-09 | No Nested Circular Calls      | Không tạo chuỗi lời gọi đồng bộ vòng lặp.                        |
| CP-10 | Correlation                   | Có thông tin tương quan để theo dõi request, đơn và giao dịch.   |
| CP-11 | Persistent Recovery           | Không chỉ lưu trạng thái cần phục hồi trong bộ nhớ.              |
| CP-12 | Trusted Internal Access       | Xác thực và kiểm soát quyền đối với giao tiếp nội bộ.            |

### **11.1. Quản lý địa chỉ service**

Theo ADR-012, không sử dụng Eureka trong baseline.

| Môi trường          | Cách xác định địa chỉ                    |
| ------------------- | ---------------------------------------- |
| Local Development   | Host và port thông qua cấu hình.         |
| Docker Compose      | Tên service và port nội bộ.              |
| Integration Testing | Địa chỉ test container hoặc mock server. |

Không chốt port cụ thể ở bước này.

### **11.2. Correlation và định danh nghiệp vụ**

Các service cần phân biệt những loại định danh sau:

| Định danh logic           | Mục đích                                         |
| ------------------------- | ------------------------------------------------ |
| Correlation ID            | Liên kết các lời gọi thuộc cùng một luồng xử lý. |
| User Reference            | Xác định người dùng liên quan.                   |
| Showtime Reference        | Xác định suất chiếu.                             |
| Order Reference           | Xác định đơn đặt vé.                             |
| Payment Attempt Reference | Xác định một lần thanh toán nghiệp vụ.           |
| Transaction Reference     | Xác định giao dịch do Payment quản lý.           |

Correlation ID không thay thế Payment Attempt Reference hoặc cơ chế idempotency.

Một request được gửi lại có thể có Correlation ID khác nhưng vẫn liên quan đến cùng một lần thanh toán. Ngược lại, một lần thử lại thanh toán hợp lệ sau thất bại xác định phải được phân biệt với việc gửi lặp request cũ.

Tên trường, kiểu dữ liệu và cách sinh các định danh sẽ được xác định ở các bước sau.


### Nguồn 4.6, dòng 82–258

## **3. Kiến trúc API Gateway**

### **3.1. Gateway Pattern trong CMS**

ARCH-DGM-16 — API Gateway Architecture

API Gateway là một ứng dụng Spring Boot triển khai độc lập, đóng vai trò Single Entry Point cho Web Frontend.

Gateway không sở hữu dữ liệu nghiệp vụ và không cần database riêng trong kiến trúc hiện tại.

### **3.2. Gateway Responsibility Matrix**

| ID     | Trách nhiệm              | Phạm vi                                               |
| ------ | ------------------------ | ----------------------------------------------------- |
| GW-R01 | Request Routing          | Định tuyến request đến đúng service.                  |
| GW-R02 | Authentication Filtering | Kiểm tra thông tin xác thực theo chính sách bước 4.7. |
| GW-R03 | Access Filtering         | Kiểm soát truy cập sơ bộ đối với API được bảo vệ.     |
| GW-R04 | CORS Management          | Kiểm soát truy cập từ Web Frontend.                   |
| GW-R05 | Correlation              | Tiếp nhận hoặc tạo thông tin tương quan request.      |
| GW-R06 | Request Logging          | Ghi nhận thông tin xử lý và lỗi giao tiếp.            |
| GW-R07 | Timeout Control          | Giới hạn thời gian chờ backend.                       |
| GW-R08 | Error Handling           | Chuẩn hóa lỗi do chính Gateway phát sinh.             |
| GW-R09 | API Exposure             | Chỉ công khai các nhóm Public API được phép.          |

### **3.3. Những trách nhiệm không thuộc Gateway**

Gateway không thực hiện:

- Kiểm tra ghế còn trống hoặc giữ ghế.
- Tính giá trị đơn đặt vé.
- Điều phối thanh toán hoặc đối chiếu giao dịch.
- Phát hành vé điện tử.
- Truy cập database của các Business Service.
- Thay thế cơ chế kiểm tra quyền sở hữu tài nguyên tại service.

Điều này bảo đảm Gateway không trở thành một Monolithic Business Layer nằm trước các Microservice.

## **4. Gateway Routing Design**

### **4.1. Gateway Routing Matrix**

Ở bước kiến trúc, chỉ xác định nhóm chức năng và service đích. URL và HTTP Method cụ thể sẽ được thiết kế tại giai đoạn 6.

| Route ID | Nhóm chức năng              | Destination     | Đối tượng              |
| -------- | --------------------------- | --------------- | ---------------------- |
| GW-01    | Đăng ký, đăng nhập          | User Service    | Guest                  |
| GW-02    | Hồ sơ, tài khoản cá nhân    | User Service    | Customer, Admin        |
| GW-03    | Quản lý người dùng          | User Service    | Admin                  |
| GW-04    | Tra cứu phim, suất chiếu    | Cinema Service  | Guest, Customer, Admin |
| GW-05    | Quản lý phim, thể loại      | Cinema Service  | Admin                  |
| GW-06    | Quản lý phòng, ghế vật lý   | Cinema Service  | Admin                  |
| GW-07    | Quản lý suất chiếu          | Cinema Service  | Admin                  |
| GW-08    | Tra cứu tình trạng đặt ghế  | Booking Service | Theo quyền trong SRS   |
| GW-09    | Tạo, hủy đơn đặt vé         | Booking Service | Customer, Admin        |
| GW-10    | Bắt đầu, thử lại thanh toán | Booking Service | Chủ sở hữu đơn         |
| GW-11    | Tra cứu đơn và vé cá nhân   | Booking Service | Chủ sở hữu đơn         |
| GW-12    | Giám sát đơn đặt vé         | Booking Service | Admin                  |
| GW-13    | Tra cứu giao dịch cá nhân   | Payment Service | Chủ sở hữu giao dịch   |
| GW-14    | Giám sát giao dịch          | Payment Service | Admin                  |

GW-10 kế thừa ADR-021 đã phê duyệt: Booking tiếp nhận workflow thanh toán, Payment thực hiện giao dịch và sở hữu kết quả.

Bảng trên không nâng mức ưu tiên của các chức năng Should/Could thành Must Have. Các chức năng bổ sung chỉ được định tuyến nếu được triển khai theo Scope.

### **4.2. Public API và Internal API**

ARCH-DGM-17 — API Exposure Boundary

Đề xuất sử dụng **Explicit Route Allowlist**: Gateway chỉ định tuyến những nhóm API công khai được khai báo rõ ràng.

Không tự động công khai toàn bộ API của service, đặc biệt là các thao tác thực hiện giao dịch nội bộ, xác minh lịch sử đơn và endpoint quản trị hệ thống.

Việc không công khai Internal API qua Gateway chỉ là một lớp bảo vệ. Các Internal API vẫn phải tự kiểm soát quyền truy cập.

### **4.3. Gateway Processing Pipeline**


Đây là pipeline logic. Thứ tự filter thực tế, xử lý CORS preflight và xác thực chi tiết sẽ được xác định khi thiết kế Security Architecture và triển khai.

# **Phần B — Circuit Breaker Architecture**

## **5. Xác định vị trí Circuit Breaker**

### **5.1. Các phương án**

| Phương án                          | Ưu điểm                                          | Hạn chế                                             |
| ---------------------------------- | ------------------------------------------------ | --------------------------------------------------- |
| Chỉ tại Gateway                    | Dễ quản lý tập trung                             | Không trực tiếp bảo vệ giao tiếp nội bộ.            |
| Tại Business Service gọi phụ thuộc | Hiểu ngữ cảnh nghiệp vụ và lỗi của từng thao tác | Cần cấu hình tại từng caller.                       |
| Tại Gateway và Business Service    | Bảo vệ nhiều tầng                                | Có thể tạo cơ chế ngắt lồng nhau, tăng độ phức tạp. |

**Đề xuất: Circuit Breaker tại Business Service thực hiện lời gọi phụ thuộc.**

Gateway sử dụng timeout và xử lý lỗi định tuyến trong baseline. Circuit Breaker tại Gateway chưa bắt buộc bổ sung.

Lý do là các lời gọi cần bảo vệ nhất của CMS nằm giữa Booking, Cinema và Payment. Circuit Breaker chỉ đặt tại Gateway không đủ để kiểm soát các phụ thuộc này.

### **5.2. Circuit Breaker Placement**

ARCH-DGM-18 — Circuit Breaker Placement. Circuit Breaker nằm bên trong caller, không phải service độc lập.

### **5.3. Circuit Breaker Register**

| ID    | Caller  | Protected Dependency                     | Communication ID |
| ----- | ------- | ---------------------------------------- | ---------------- |
| CB-01 | Booking | Cinema — thông tin và xác minh suất      | COM-06–07        |
| CB-02 | Cinema  | Booking — lịch sử đơn và phối hợp suất   | COM-08           |
| CB-03 | Booking | Payment — thực hiện giao dịch            | COM-09           |
| CB-04 | Booking | Payment — truy xuất và đối chiếu kết quả | COM-10–11        |

Tổng cộng đề xuất bốn Circuit Breaker instance logic.

CB-03 và CB-04 được tách riêng dù cùng gọi Payment Service. Một lỗi trong luồng thực hiện giao dịch không nên tự động ngắt khả năng truy xuất kết quả thanh toán nếu API truy xuất vẫn hoạt động.

Trong trường hợp toàn bộ Payment Service ngừng hoạt động, cả hai Circuit Breaker có thể chuyển OPEN độc lập.

Đối với CB-01 và CB-02, phạm vi cuối cùng cần được rà soát lại sau khi hoàn thiện giao thức nhất quán Cinema–Booking ở bước 4.8.

## **6. Circuit Breaker State Machine**

Circuit Breaker sử dụng ba trạng thái chính: CLOSED, OPEN và HALF_OPEN.

CLOSEDOPENHALF_OPEN

**Hoạt động bình thường**

Cho phép thực hiện lời gọi và ghi nhận kết quả trong Sliding Window.

ARCH-DGM-19 — Circuit Breaker State Machine

Lưu ý: trạng thái CLOSED không có nghĩa service chắc chắn đang hoạt động tốt. Circuit Breaker chỉ đánh giá dựa trên kết quả của các lời gọi đã được quan sát.

## **7. Circuit Breaker Configuration**

SRS xác định NFR-TBD-02 — Timeout và ngưỡng Circuit Breaker phải được giải quyết tại giai đoạn 4. Vì vậy, bước này cần đề xuất giá trị cấu hình ban đầu, thay vì chỉ mô tả nguyên lý.

### **7.1. Baseline Configuration**

| Configuration                | Giá trị đề xuất | Ý nghĩa                                     |
| ---------------------------- | --------------- | ------------------------------------------- |
| Sliding Window Type          | COUNT_BASED     | Đánh giá theo số lượng lời gọi.             |
| Sliding Window Size          | 10              | Theo dõi 10 lời gọi gần nhất.               |
| Minimum Number of Calls      | 5               | Tối thiểu 5 lời gọi trước khi đánh giá.     |
| Failure Rate Threshold       | 50%             | Ngưỡng tỷ lệ lỗi để chuyển OPEN.            |
| Wait Duration in OPEN State  | 10 giây         | Thời gian chờ trước khi thử phục hồi.       |
| Permitted Calls in HALF_OPEN | 3               | Số lời gọi thử nghiệm được phép.            |
| Automatic Transition         | Enabled         | Tự chuyển sang HALF_OPEN sau thời gian chờ. |
| Slow Call Rate Threshold     | 100%            | Ngưỡng đánh giá tỷ lệ lời gọi chậm.         |
| Slow Call Duration Threshold | Theo từng CB    | Phân biệt thao tác truy vấn và thanh toán.  |

Đề xuất sử dụng cấu hình chung cho bốn Circuit Breaker để giảm khối lượng triển khai ban đầu. Ngưỡng lời gọi chậm được điều chỉnh theo từng nhóm thao tác.

### **7.2. Mô phỏng Failure Rate Threshold**

### **Circuit Breaker Threshold Simulator**

Số lời gọi được ghi nhận

**10**

Số lời gọi thất bại

**5**

Failure Rate

# **50.0%**

Trạng thái dự kiến

# **OPEN**

Tỷ lệ lỗi đạt hoặc vượt 50%. Circuit Breaker chuyển OPEN.Mô phỏng điều kiện Failure Rate khi đang CLOSED, không xét Slow Call Rate, lời gọi đồng thời hoặc lịch sử chuyển trạng thái.

Các giá trị trên được lựa chọn để dễ quan sát trong môi trường demo có lưu lượng thấp. Chúng không phải cấu hình đã được tối ưu bằng benchmark.


### Nguồn 4.6, dòng 259–384

## **8. Failure Classification**

Circuit Breaker phải phân biệt lỗi kỹ thuật với kết quả nghiệp vụ hợp lệ.

| ID    | Tình huống                                   | Tính vào Failure Rate?                      |
| ----- | -------------------------------------------- | ------------------------------------------- |
| FC-01 | Connection refused                           | Có                                          |
| FC-02 | Connection timeout                           | Có                                          |
| FC-03 | Read timeout                                 | Có                                          |
| FC-04 | HTTP 500, 502, 503, 504 do lỗi kỹ thuật      | Có                                          |
| FC-05 | Phản hồi sai cấu trúc hoặc không thể xử lý   | Có                                          |
| FC-06 | Dữ liệu đầu vào không hợp lệ                 | Không                                       |
| FC-07 | Suất chiếu không tồn tại                     | Không                                       |
| FC-08 | Ghế đã được giữ hoặc đặt                     | Không                                       |
| FC-09 | Đơn đã hết hạn                               | Không                                       |
| FC-10 | Thanh toán mô phỏng trả FAILED hợp lệ        | Không                                       |
| FC-11 | Không có quyền truy cập                      | Không                                       |
| FC-12 | Giao dịch đang PENDING                       | Không                                       |
| FC-13 | Circuit Breaker đang OPEN và từ chối lời gọi | Không ghi nhận như một lời gọi thất bại mới |

Đối với lỗi xác thực giữa các service, hệ thống phải ghi log và xử lý an toàn. Đây có thể là lỗi cấu hình hoặc phân quyền nội bộ, không phải căn cứ để tự động thử lại.

Việc phân loại dựa trên ngữ nghĩa của kết quả và loại exception, không chỉ dựa trên HTTP Status Code.

**Ví dụ:** Payment trả FAILED do người dùng chọn mô phỏng thanh toán thất bại. Đây là kết quả nghiệp vụ bình thường, không phải Payment Service gặp sự cố.

# **Phần C — Timeout, Retry & Fallback**

## **9. Timeout Architecture**

### **9.1. Phân tầng Timeout**

ARCH-DGM-20 — Proposed Timeout Budget. Các tầng bên ngoài có ngân sách chờ lớn hơn tầng xử lý bên trong.

Nguyên tắc:

\\[ T\_{client}>T\_{gateway}>T\_{service} \\]

Đối với một workflow có nhiều lời gọi tuần tự:

\\[ \sum\_{i=1}^{n}T\_{call_i}+T\_{local}\leq T\_{service} \\]

Trong đó \\(T\_{local}\\) là ngân sách dành cho xử lý nghiệp vụ, truy cập database và các thao tác cục bộ.

### **9.2. Timeout Policy Matrix**

| ID    | Phạm vi                      | Timeout đề xuất                 |
| ----- | ---------------------------- | ------------------------------- |
| TO-01 | Frontend HTTP Request        | 8.000 ms                        |
| TO-02 | Gateway Connection Timeout   | 500 ms                          |
| TO-03 | Gateway Response Timeout     | 5.000 ms                        |
| TO-04 | Business Workflow Budget     | 4.000 ms                        |
| TO-05 | Internal Connection Timeout  | 300 ms                          |
| TO-06 | Booking → Cinema             | 1.000 ms tổng ngân sách/lời gọi |
| TO-07 | Cinema → Booking             | 1.000 ms tổng ngân sách/lời gọi |
| TO-08 | Booking → Payment: thực hiện | 2.000 ms tổng ngân sách/lời gọi |
| TO-09 | Booking → Payment: truy xuất | 1.000 ms tổng ngân sách/lời gọi |

Các ngân sách lời gọi nội bộ bao gồm thời gian kết nối, chờ phản hồi và các chi phí liên quan; không được hiểu là chỉ cấu hình read timeout với cùng giá trị rồi mặc định tổng thời gian luôn được bảo đảm.

Business Workflow Budget là ngân sách thiết kế, cần được thực thi bằng cơ chế deadline và timeout phù hợp. Nó không phải một thuộc tính Spring Boot tự động giới hạn mọi nghiệp vụ.

### **9.3. Quan hệ với Performance Requirements**

| Nghiệp vụ             | P95 theo SRS | Ngân sách workflow tối đa |
| --------------------- | ------------ | ------------------------- |
| Truy vấn thông thường | 1 giây       | 4 giây                    |
| Tạo đơn               | 2 giây       | 4 giây                    |
| Thanh toán            | 3 giây       | 4 giây                    |

Ngân sách tối đa lớn hơn mục tiêu P95 nhằm cho phép hệ thống xử lý các request chậm bất thường mà không chờ vô thời hạn.

Timeout không bảo đảm đạt P95. Điều này phải được kiểm chứng bằng JMeter tại giai đoạn kiểm thử.

Đặc biệt, việc Gateway hoặc frontend hết thời gian chờ không chứng minh transaction tại backend đã rollback.

## **10. Retry Architecture**

### **10.1. Phân loại thao tác**

| Thao tác                     | Automatic Retry | Lý do                                      |
| ---------------------------- | --------------- | ------------------------------------------ |
| Tra cứu phim, suất chiếu     | Có điều kiện    | Thao tác chỉ đọc.                          |
| Tra cứu lịch sử đơn          | Có điều kiện    | Thao tác chỉ đọc.                          |
| Truy xuất kết quả thanh toán | Có điều kiện    | Không tạo giao dịch mới.                   |
| Tạo đơn đặt vé               | Không           | Có thể đơn đã được tạo nhưng mất phản hồi. |
| Giữ ghế                      | Không           | Có thể gây xung đột hoặc thao tác trùng.   |
| Thực hiện thanh toán         | Không           | Có thể giao dịch đã SUCCESS.               |
| Hủy đơn                      | Không           | Cần xác minh trạng thái thực tế.           |
| Sửa/hủy suất chiếu           | Không           | Có thể đã ghi nhận thay đổi.               |
| Thao tác phối hợp nhất quán  | TBD             | Phụ thuộc giao thức tại bước 4.8.          |

### **10.2. Baseline Retry Policy**

Tôi đề xuất không bật Automatic Retry đại trà trong phiên bản MVP.

| ID     | Policy                 | Quyết định đề xuất                                 |
| ------ | ---------------------- | -------------------------------------------------- |
| RTY-01 | Gateway Retry          | Disabled                                           |
| RTY-02 | Internal Write Retry   | Disabled                                           |
| RTY-03 | Internal Read Retry    | Disabled mặc định                                  |
| RTY-04 | Optional Read Retry    | Tối đa một lần bổ sung nếu còn ngân sách thời gian |
| RTY-05 | Retry Backoff          | 200 ms nếu RTY-04 được sử dụng                     |
| RTY-06 | Payment Reconciliation | Thực hiện qua Background Worker                    |
| RTY-07 | Retry on OPEN          | Không                                              |

RTY-04 chỉ được sử dụng khi thao tác thực sự chỉ đọc, lỗi thuộc nhóm có thể phục hồi, Circuit Breaker cho phép và tổng thời gian vẫn nằm trong deadline.

Không bật Retry đồng thời ở nhiều tầng vì có thể làm số lượng lời gọi tăng theo cấp số nhân.

### **10.3. Phân biệt các loại Retry**

**Technical Retry**

Gửi lại cùng một yêu cầu mạng do lỗi giao tiếp. Không mặc định tạo một lần thanh toán mới.

**Business Payment Retry**

Người dùng thực hiện lần thanh toán mới sau khi lần trước được xác định thất bại và đơn vẫn đủ điều kiện.

**Payment Reconciliation**

Booking chủ động xác minh kết quả của lần thanh toán đã tồn tại. Không đồng nghĩa với tạo giao dịch mới.

Ba cơ chế này phải được phân biệt rõ trong tài liệu kỹ thuật và mã nguồn.


### Nguồn 4.6, dòng 585–728

## **17. Circuit Breaker Observability**

SRS yêu cầu phải quan sát được ba trạng thái của Circuit Breaker trong quá trình demo.

### **17.1. Thông tin cần quan sát**

| ID      | Thông tin                                       |
| ------- | ----------------------------------------------- |
| ROBS-01 | Tên Circuit Breaker instance.                   |
| ROBS-02 | Service gọi và service phụ thuộc.               |
| ROBS-03 | Trạng thái hiện tại.                            |
| ROBS-04 | Sự kiện chuyển trạng thái.                      |
| ROBS-05 | Failure Rate và Slow Call Rate.                 |
| ROBS-06 | Số lời gọi thành công, thất bại và bị từ chối.  |
| ROBS-07 | Thời gian phản hồi.                             |
| ROBS-08 | Correlation ID và tham chiếu nghiệp vụ phù hợp. |

### **17.2. Công nghệ hỗ trợ**

- Spring Boot Actuator: cung cấp thông tin vận hành.
- Resilience4j Events: ghi nhận sự kiện Circuit Breaker.
- Micrometer: thu thập metrics.
- SLF4J, Logback và MDC: ghi log và liên kết các lời gọi.

### **Resilience Monitoring**

Dữ liệu minh họa

**CB-01**

Booking → Cinema

CLOSED

Failure Rate: 0%

**CB-02**

Cinema → Booking

CLOSED

Failure Rate: 10%

**CB-03**

Booking → Payment Write

OPEN

Failure Rate: 80%

**CB-04**

Booking → Payment Read

HALF_OPEN

Đang thu thập kết quả lời gọi thử nghiệm

Không cần xây dựng một Monitoring Dashboard riêng để đáp ứng MVP. Log và các thông tin Actuator/Metrics được bảo vệ phù hợp có thể đủ để trình diễn.

Không đánh đồng Circuit Breaker OPEN với việc caller Service đã ngừng hoạt động. Liveness của caller cần được đánh giá độc lập để tránh restart không cần thiết.

## **18. Kịch bản demo API Gateway và Circuit Breaker**

Đây là các kịch bản kiểm chứng ở cấp kiến trúc, chưa phải Test Case chi tiết của giai đoạn 8.

### **DEMO-RES-01 — API Gateway Routing**

| Thuộc tính        | Nội dung                                             |
| ----------------- | ---------------------------------------------------- |
| Mục tiêu          | Chứng minh Client truy cập qua một điểm thống nhất.  |
| Thao tác          | Đăng nhập, tra cứu phim, tạo đơn, tra cứu giao dịch. |
| Kết quả mong muốn | Gateway định tuyến đúng service tương ứng.           |
| Bằng chứng        | Request log, response và correlation information.    |
| Traceability      | TR-03, AC-MVP-02.                                    |

### **DEMO-RES-02 — Cinema Service Failure**

| Thuộc tính        | Nội dung                                                |
| ----------------- | ------------------------------------------------------- |
| Mục tiêu          | Chứng minh Circuit Breaker ngắt lời gọi khi Cinema lỗi. |
| Thao tác          | Dừng Cinema, gửi các yêu cầu xác minh suất từ Booking.  |
| Kết quả mong muốn | CB-01 chuyển OPEN khi đủ điều kiện.                     |
| Business Safety   | Không tạo đơn thiếu xác minh.                           |
| Traceability      | TR-04, NFR-AVL-03–04.                                   |

### **DEMO-RES-03 — Fail Fast**

| Thuộc tính        | Nội dung                                          |
| ----------------- | ------------------------------------------------- |
| Tiền điều kiện    | CB-01 đang OPEN.                                  |
| Thao tác          | Tiếp tục gửi yêu cầu đặt vé trong thời gian OPEN. |
| Kết quả mong muốn | Lời gọi bị từ chối nhanh, không gửi đến Cinema.   |
| Bằng chứng        | Log từ chối và thời gian phản hồi.                |

### **DEMO-RES-04 — Automatic Recovery**

| Thuộc tính        | Nội dung                                                                          |
| ----------------- | --------------------------------------------------------------------------------- |
| Thao tác          | Khởi động lại Cinema và gửi lời gọi sau thời gian OPEN.                           |
| Kết quả mong muốn | CB-01 chuyển HALF_OPEN, thực hiện lời gọi thử nghiệm rồi CLOSED nếu đủ điều kiện. |
| Business Safety   | Chỉ tạo đơn khi mọi điều kiện nghiệp vụ được xác minh.                            |
| Traceability      | AC-MVP-04, NFR-AVL-05.                                                            |

### **DEMO-RES-05 — Payment Service Failure**

| Thuộc tính        | Nội dung                                                                     |
| ----------------- | ---------------------------------------------------------------------------- |
| Mục tiêu          | Chứng minh Fallback an toàn đối với thanh toán.                              |
| Thao tác          | Mô phỏng lỗi giao tiếp với Payment sau khi Booking tiếp nhận lần thanh toán. |
| Kết quả mong muốn | Không xác nhận đơn khi chưa có SUCCESS hợp lệ.                               |
| Business Safety   | Duy trì bảo vệ ghế khi kết quả chưa rõ.                                      |
| Traceability      | FR-SYS-03, INV-09.                                                           |

### **DEMO-RES-06 — Lost Payment Response**

| Thuộc tính        | Nội dung                                                   |
| ----------------- | ---------------------------------------------------------- |
| Mục tiêu          | Chứng minh khả năng phục hồi nghiệp vụ liên dịch vụ.       |
| Thao tác          | Payment ghi nhận SUCCESS nhưng phản hồi không đến Booking. |
| Kết quả mong muốn | Booking đối chiếu và xác nhận đơn đúng một lần.            |
| Bằng chứng        | Trạng thái đơn, giao dịch, ghế, vé và log.                 |
| Traceability      | GAP-03, AC-MVP-19.                                         |

### **DEMO-RES-07 — Failure Isolation**

| Thuộc tính        | Nội dung                                                  |
| ----------------- | --------------------------------------------------------- |
| Thao tác          | Dừng Payment, tiếp tục tra cứu phim và suất chiếu.        |
| Kết quả mong muốn | Các chức năng không phụ thuộc Payment tiếp tục hoạt động. |
| Traceability      | NFR-AVL-01.                                               |

### **DEMO-RES-08 — Business Failure Classification**

| Thuộc tính        | Nội dung                                                       |
| ----------------- | -------------------------------------------------------------- |
| Thao tác          | Gửi các yêu cầu thanh toán mô phỏng FAILED hợp lệ.             |
| Kết quả mong muốn | Không làm tăng Failure Rate do riêng kết quả nghiệp vụ FAILED. |
| Traceability      | FC-10, NFR-AVL-03–04.                                          |

# **Phần F — Architecture Decision Records**


### Nguồn 4.7, dòng 112–493

## **5. Password Security**

### **5.1. Password Hashing**

Đề xuất sử dụng `BCryptPasswordEncoder` của Spring Security.

ARCH-DGM-23 — Password Protection

| Policy ID | Chính sách đề xuất                                                         |
| --------- | -------------------------------------------------------------------------- |
| PWD-01    | Không lưu mật khẩu plaintext.                                              |
| PWD-02    | Sử dụng BCrypt với salt tự động.                                           |
| PWD-03    | Work factor ban đầu là 10, hiệu chỉnh theo benchmark.                      |
| PWD-04    | Mật khẩu tối thiểu 8 ký tự theo BR-US-12.                                  |
| PWD-05    | Kiểm tra giới hạn đầu vào BCrypt là 72 byte UTF-8; không cắt ngắn âm thầm. |
| PWD-06    | Không trả password hash trong API Response.                                |
| PWD-07    | Không ghi mật khẩu vào log.                                                |
| PWD-08    | Đổi mật khẩu phải xác minh mật khẩu hiện tại nếu triển khai US-09.         |

BCrypt là hàm băm mật khẩu một chiều, không phải thuật toán mã hóa để giải mã lại mật khẩu ban đầu.

Giới hạn 72 byte là ràng buộc kỹ thuật mới do lựa chọn BCrypt, không phải giới hạn đã được xác định trong SRS. Cần thông báo rõ cho người dùng khi đầu vào vượt giới hạn.

## **6. Registration Architecture**


*ARCH-DGM-24 — Registration Sequence Diagram.*

User Service phải tự xác định role CUSTOMER khi đăng ký. Không sử dụng role hoặc trạng thái tài khoản do client cung cấp.

Tính duy nhất của email phải được bảo đảm ngay cả khi hai request đăng ký diễn ra đồng thời. Cơ chế ràng buộc dữ liệu cụ thể sẽ được thiết kế tại giai đoạn 5.

## **7. Login Architecture**


*ARCH-DGM-25 — Login Sequence Diagram.*

Sau khi đăng nhập thành công, frontend nhận Access Token và sử dụng token cho các request yêu cầu xác thực.

User Service là thành phần duy nhất được phép phát hành JWT đại diện cho người dùng.

# **Phần C — JWT Architecture**

## **8. JWT Signing Strategy**

### **8.1. So sánh HS256 và RS256**

| Tiêu chí                              | HS256                | RS256                       |
| ------------------------------------- | -------------------- | --------------------------- |
| Loại thuật toán                       | Đối xứng             | Bất đối xứng                |
| Khóa ký                               | Shared Secret        | Private Key                 |
| Khóa xác minh                         | Shared Secret        | Public Key                  |
| Service xác minh có khả năng ký token | Có nếu sở hữu secret | Không nếu chỉ có Public Key |
| Phân tách quyền phát hành token       | Hạn chế              | Tốt                         |
| Độ phức tạp cấu hình                  | Thấp                 | Trung bình                  |

**Đề xuất sử dụng RS256 với cặp khóa RSA tối thiểu 2048 bit.**

Lý do chính là phân tách quyền phát hành và quyền xác minh token trong kiến trúc Microservices.

ARCH-DGM-26 — Asymmetric JWT Signing. User Service cũng sử dụng Public Key để xác minh token tại các API được bảo vệ của chính nó.

Private Key chỉ được cấp cho User Service. Gateway, Cinema, Booking và Payment chỉ cần Public Key tương ứng để xác minh JWT người dùng.

Không cần gọi User Service chỉ để kiểm tra chữ ký JWT.

## **9. JWT Claims**

Ở cấp kiến trúc, token cần chứa các nhóm thông tin logic sau:

| Claim  | Ý nghĩa                            |
| ------ | ---------------------------------- |
| `sub`  | Định danh ổn định của tài khoản.   |
| `iss`  | Thành phần phát hành token.        |
| `aud`  | Đối tượng được phép sử dụng token. |
| `iat`  | Thời điểm phát hành.               |
| `exp`  | Thời điểm hết hạn.                 |
| `jti`  | Định danh duy nhất của token.      |
| `role` | CUSTOMER hoặc ADMIN.               |

### **JWT Structure**

Header

Algorithm

Payload

Identity & Claims

Signature

Integrity

JWT được ký để bảo vệ tính toàn vẹn, không mặc định mã hóa nội dung Payload.

Không đưa mật khẩu, password hash, thông tin thanh toán, private key hoặc thông tin cá nhân không cần thiết vào JWT.

Các giá trị claim cụ thể, định dạng response và quy ước truyền token sẽ được chuẩn hóa tại giai đoạn 6.

## **10. JWT Lifecycle Management**

### **10.1. Token Policy**

| Policy ID | Chính sách đề xuất                               |
| --------- | ------------------------------------------------ |
| JWT-01    | Sử dụng Access Token.                            |
| JWT-02    | Thời hạn Access Token: 30 phút.                  |
| JWT-03    | Thuật toán ký: RS256.                            |
| JWT-04    | Xác minh chữ ký, issuer, audience và thời hạn.   |
| JWT-05    | Chỉ chấp nhận thuật toán đã cấu hình.            |
| JWT-06    | Clock Skew tối đa đề xuất: 30 giây.              |
| JWT-07    | Không triển khai Refresh Token trong MVP.        |
| JWT-08    | Không lưu token vào database trong baseline.     |
| JWT-09    | Token hết hạn yêu cầu đăng nhập lại.             |
| JWT-10    | Frontend lưu Access Token trong bộ nhớ ứng dụng. |

### **10.2. Lựa chọn thời hạn token**

### **Access Token Lifetime — So sánh phương án**

15 phút — Thời gian hiệu lực ngắn

30 phút — Baseline đề xuất

60 phút — Ít phải đăng nhập lại hơn

Thời gian hiệu lực danh nghĩa kể từ lúc phát hành

# **30 phút**

Cân bằng thời gian sử dụng và mức độ phức tạp, phù hợp với luồng demo đặt vé.

Thao tác lựa chọn ở đây chỉ dùng để so sánh, không tự thay đổi ADR.

Thời hạn JWT và thời hạn giữ ghế 5 phút là hai khái niệm độc lập.

Nếu JWT hết hạn khi người dùng đang đặt vé, người dùng cần đăng nhập lại. Việc đăng nhập lại không gia hạn thời gian giữ ghế và không thay đổi trạng thái thanh toán.

### **10.3. Token Storage tại Frontend**

| Phương án       | Đặc điểm                                                           | Quyết định |
| --------------- | ------------------------------------------------------------------ | ---------- |
| localStorage    | Tồn tại sau khi đóng hoặc tải lại trang; có thể bị JavaScript đọc  | Không chọn |
| sessionStorage  | Giới hạn theo phiên tab; vẫn có thể bị JavaScript đọc              | Không chọn |
| In-memory       | Không lưu token bền vững; tải lại trang có thể mất phiên đăng nhập | Chọn       |
| HttpOnly Cookie | Hạn chế JavaScript đọc token; cần thiết kế cookie và CSRF phù hợp  | Chưa chọn  |

In-memory Token Storage giúp đơn giản hóa quản lý token và giảm nguy cơ token tồn tại lâu trong browser storage. Tuy nhiên, không loại bỏ hoàn toàn rủi ro XSS.

### **10.4. Logout**

Trong baseline, đăng xuất thực hiện bằng cách xóa Access Token và trạng thái xác thực khỏi frontend.

Cần phân biệt:

- Logout phía frontend kết thúc phiên sử dụng trên giao diện.
- JWT đã phát hành vẫn có thể còn hiệu lực đến khi hết hạn nếu không có cơ chế thu hồi phía server.

Không tuyên bố logout có khả năng thu hồi JWT tức thời trong MVP.

# **Phần D — Authorization Architecture**

## **11. Role-Based Access Control**

### **11.1. Role Model**

**Guest**

Anonymous

Chức năng công khai

**CUSTOMER**

Authenticated Role

Đặt vé cá nhân

**ADMIN**

Authenticated Role

Quản trị và đặt vé cá nhân

Không tạo thêm role STAFF, MANAGER hoặc SUPER_ADMIN.

### **11.2. Authorization Matrix**

Ma trận dưới đây kế thừa quyền hạn chính thức trong SRS, không thay đổi mức ưu tiên chức năng.

| **Chức năng**                | **Guest** | **Customer** | **Admin** |
| ---------------------------- | --------- | ------------ | --------- |
| Tra cứu phim, suất công khai |           |              |           |
| Đăng ký                      |           |              |           |
| Đăng nhập                    |           |              |           |
| Hồ sơ cá nhân                |           |              |           |
| Xem tình trạng ghế           |           |              |           |
| Tạo đơn cá nhân              |           |              |           |
| Thanh toán đơn cá nhân       |           |              |           |
| Thử lại thanh toán hợp lệ    |           |              |           |
| Hủy đơn cá nhân hợp lệ       |           |              |           |
| Xem lịch sử, vé cá nhân      |           |              |           |
| Quản lý người dùng           |           |              |           |
| Quản lý phim, thể loại       |           |              |           |
| Quản lý phòng, ghế           |           |              |           |
| Quản lý suất chiếu           |           |              |           |
| Giám sát toàn bộ đơn         |           |              |           |
| Giám sát toàn bộ giao dịch   |           |              |           |
| Thanh toán thay người khác   |           |              |           |
| Hủy đơn thay người khác      |           |              |           |

AUTH-MTX-01 — Role Authorization Matrix. Quyền được cấp vẫn phụ thuộc các điều kiện nghiệp vụ tương ứng.

### **11.3. Enforcement Strategy**

Đề xuất triển khai phân quyền bằng hai cấp:

| Cấp                        | Cơ chế                                                                                 |
| -------------------------- | -------------------------------------------------------------------------------------- |
| API-level Authorization    | Spring Security SecurityFilterChain tại service và SecurityWebFilterChain tại Gateway. |
| Method-level Authorization | Spring Security Method Security tại các nghiệp vụ cần kiểm tra quyền.                  |

Gateway kiểm soát quyền truy cập sơ bộ. Business Service tiếp tục kiểm tra quyền trước khi thực hiện nghiệp vụ.

Không dựa hoàn toàn vào Gateway để cấp quyền cho backend.

## **12. Resource Ownership Authorization**

RBAC chỉ trả lời câu hỏi người dùng thuộc nhóm quyền nào. Resource Ownership trả lời câu hỏi người dùng có quyền thao tác trên tài nguyên cụ thể hay không.

### **12.1. Quy tắc cấp quyền**

Một thao tác cá nhân được cho phép khi đồng thời thỏa mãn:

\\[ Allow = A \land R \land O \land B \\]

Trong đó:

- \\(A\\): Danh tính đã được xác thực hợp lệ.
- \\(R\\): Role được phép thực hiện thao tác.
- \\(O\\): Người dùng sở hữu tài nguyên.
- \\(B\\): Đáp ứng các điều kiện nghiệp vụ.

Đối với chức năng giám sát của ADMIN, điều kiện quyền sở hữu được thay bằng quyền giám sát tương ứng. Ngoại lệ này chỉ áp dụng cho thao tác được phép giám sát, không áp dụng cho thanh toán hoặc hủy đơn.

### **12.2. Mô phỏng kiểm tra quyền**

### **Authorization Policy Simulator**

Vai trò

GuestCUSTOMERADMIN

Quyền sở hữu đơn

Đơn của chính mình

Đơn của người khác

Thao tácThanh toán đơn

Token hợp lệ và các điều kiện nghiệp vụ khác được đáp ứng

## **ACCESS DENIED**

Người dùng không sở hữu đơn. Role ADMIN không được dùng để bỏ qua quyền sở hữu.

Mô phỏng RBAC và Resource Ownership theo BR-US-05–09, INV-12.

### **12.3. Resource Authorization Matrix**

| ID     | Tài nguyên         | Service kiểm tra | Quy tắc                                   |
| ------ | ------------------ | ---------------- | ----------------------------------------- |
| OWN-01 | Hồ sơ cá nhân      | User             | Chính chủ.                                |
| OWN-02 | Đơn đặt vé cá nhân | Booking          | Chính chủ.                                |
| OWN-03 | Hủy đơn            | Booking          | Chính chủ và đủ điều kiện hủy.            |
| OWN-04 | Thanh toán         | Booking          | Chính chủ và đủ điều kiện thanh toán.     |
| OWN-05 | Thử lại thanh toán | Booking          | Chính chủ và lần trước thất bại xác định. |
| OWN-06 | Vé điện tử         | Booking          | Chính chủ đối với chức năng vé cá nhân.   |
| OWN-07 | Giao dịch cá nhân  | Payment          | Chính chủ.                                |
| OWN-08 | Giám sát đơn       | Booking          | ADMIN, chỉ đọc theo phạm vi.              |
| OWN-09 | Giám sát giao dịch | Payment          | ADMIN, chỉ đọc theo phạm vi.              |
| OWN-10 | Quản lý tài khoản  | User             | ADMIN và điều kiện BR-US.                 |

Định danh người dùng phải được lấy từ Security Context đã xác thực, không lấy trực tiếp từ trường `userId` do client tự khai báo.

Payment cần bảo toàn thông tin định danh chủ sở hữu đã được Booking xác minh để có thể kiểm tra quyền truy cập giao dịch mà không phụ thuộc vào việc Booking luôn khả dụng.

Đây là yêu cầu dữ liệu logic, chưa phải quyết định về cấu trúc bảng.

# **Phần E — Internal Service Security**

## **13. Service-to-Service Authentication**

Đây là phần cần thiết để tránh tình trạng Internal API có thể bị truy cập trực tiếp mà không cần xác thực.

### **13.1. Các phương án**

| Phương án                               | Ưu điểm                       | Hạn chế                           |
| --------------------------------------- | ----------------------------- | --------------------------------- |
| Không xác thực, chỉ dựa vào mạng nội bộ | Dễ triển khai                 | Không đủ bảo vệ Internal API      |
| Forward User JWT                        | Giữ được danh tính người dùng | Không phù hợp mọi background task |
| Service Credentials                     | Xác định được caller service  | Cần quản lý secret                |
| OAuth2 Client Credentials               | Chuẩn hóa danh tính service   | Tăng độ phức tạp hạ tầng          |
| Mutual TLS                              | Xác thực hai chiều            | Tăng công việc quản lý chứng chỉ  |

**Đề xuất sử dụng Service Credentials riêng theo quan hệ gọi liên dịch vụ, kết hợp User JWT khi thao tác cần ngữ cảnh người dùng.**

Đây là phương án tối giản cho môi trường bài tập lớn, không phải mô hình bảo mật tối ưu cho hệ thống thương mại quy mô lớn.

### **13.2. Internal Trust Architecture**

ARCH-DGM-27 — Internal Service Authentication. Minh họa hai quan hệ gọi từ Booking; các quan hệ gọi ngược áp dụng credential riêng.

### **13.3. Internal Security Policy**

| Policy ID  | Chính sách                                                                                  |
| ---------- | ------------------------------------------------------------------------------------------- |
| INT-SEC-01 | Internal API không được công khai qua Gateway.                                              |
| INT-SEC-02 | Service tiếp nhận phải xác minh danh tính caller.                                           |
| INT-SEC-03 | Credential riêng theo từng quan hệ caller–receiver.                                         |
| INT-SEC-04 | Credential chỉ cho phép các nhóm thao tác cần thiết.                                        |
| INT-SEC-05 | Secret được sinh ngẫu nhiên, đủ mạnh và quản lý ngoài source code.                          |
| INT-SEC-06 | Không tin cậy header định danh service do client tự khai báo.                               |
| INT-SEC-07 | Background Worker sử dụng danh tính hệ thống của service.                                   |
| INT-SEC-08 | Không sử dụng User JWT hết hạn để phục hồi giao dịch.                                       |
| INT-SEC-09 | Không ghi credential hoặc token vào log.                                                    |
| INT-SEC-10 | Service Credentials phải được truyền qua kênh bảo mật khi giao tiếp qua mạng không tin cậy. |

Đối với baseline demo cục bộ, có thể sử dụng shared credential riêng theo từng quan hệ gọi, trên mạng nội bộ cô lập. Không sử dụng một master secret chung cho toàn bộ hệ thống.

### **13.4. Service Permission Matrix**

| Caller           | Receiver | Phạm vi quyền                                                      |
| ---------------- | -------- | ------------------------------------------------------------------ |
| Booking          | Cinema   | Truy xuất và xác minh thông tin suất, ghế, phối hợp nhất quán.     |
| Cinema           | Booking  | Kiểm tra lịch sử đơn và phối hợp nhất quán suất chiếu.             |
| Booking          | Payment  | Thực hiện giao dịch đã được tiếp nhận hợp lệ.                      |
| Booking          | Payment  | Truy xuất kết quả và đối chiếu giao dịch.                          |
| Business Service | User     | Kiểm tra trạng thái tài khoản nếu triển khai cơ chế thu hồi quyền. |

Các quyền phối hợp nhất quán Cinema–Booking sẽ được cụ thể hóa sau bước 4.8.

Không cấp cho caller quyền truy cập toàn bộ API của service đích chỉ vì caller là một thành phần nội bộ.

## **14. User Context và System Context**

Hệ thống cần phân biệt hai loại Security Context.

**User Context**

User-initiated operations

- Định danh người dùng.
- Role.
- Quyền sở hữu.
- JWT hợp lệ.

**System Context**

System-initiated operations

- Danh tính service.
- Quyền nội bộ giới hạn.
- Tham chiếu nghiệp vụ.
- Service Credentials.

Ví dụ, khi người dùng bắt đầu thanh toán, Booking xác thực User Context và kiểm tra quyền sở hữu.

Sau khi lần thanh toán được tiếp nhận hợp lệ, việc đối chiếu và hoàn tất giao dịch sử dụng System Context. Quá trình này không phụ thuộc vào việc người dùng còn đăng nhập hay không.


*ARCH-DGM-28 — User Context to System Context Transition.*

Thiết kế này trực tiếp hỗ trợ BR-US-21 và GAP-01/GAP-03 mà không yêu cầu lưu JWT người dùng để thực hiện background task.

# **Phần F — Account Status & Token Revocation**


### Nguồn 4.7, dòng 494–704

## **15. Xử lý tài khoản bị khóa**

Đây là một vấn đề quan trọng của JWT.

Nếu các service chỉ xác minh chữ ký và thời hạn JWT, người dùng đã bị khóa tài khoản vẫn có thể sử dụng token cũ cho đến khi token hết hạn.

Điều đó không đáp ứng FR-US-08 và BR-US-18 nếu chức năng khóa tài khoản được triển khai.

### **15.1. So sánh phương án**

| Phương án                               | Hiệu lực khóa             | Độ phức tạp |
| --------------------------------------- | ------------------------- | ----------- |
| Chờ JWT hết hạn                         | Có độ trễ                 | Thấp        |
| Giảm thời hạn JWT                       | Vẫn có độ trễ             | Thấp        |
| Kiểm tra trạng thái tài khoản trực tiếp | Từ lần kiểm tra tiếp theo | Trung bình  |
| Distributed Token Revocation Store      | Có thể nhanh              | Cao hơn     |
| Event-driven Revocation                 | Phụ thuộc đồng bộ sự kiện | Cao hơn     |

Không lựa chọn phương án chờ JWT hết hạn làm giải pháp hoàn chỉnh cho chức năng khóa tài khoản.

### **15.2. Đề xuất kiến trúc theo MoSCoW**

**MVP — Must Have**

Baseline

Xác minh JWT cục bộ, không bổ sung lời gọi User Service cho mọi request. Chưa bắt buộc triển khai chức năng khóa/mở khóa tài khoản US-08.

**Should Have — Account Locking**

Extension

Nếu triển khai US-08, bổ sung kiểm tra trạng thái tài khoản có thẩm quyền tại User Service trước khi chấp nhận request được bảo vệ. Không chỉ kiểm tra chữ ký JWT.

Đối với phương án mở rộng, đề xuất sử dụng một giá trị phiên bản xác thực logic — Authentication Version.

JWT chứa phiên bản xác thực tại thời điểm phát hành. User Service sở hữu phiên bản hiện tại của tài khoản.

Khi khóa tài khoản hoặc thực hiện thay đổi mật khẩu cần thu hồi token cũ, User Service cập nhật phiên bản xác thực. Khi mở khóa, token cũ không tự động trở lại hợp lệ.

Đây là đề xuất về cơ chế, chưa xác định trường dữ liệu hoặc cấu trúc database.

### **15.3. Account Locking Flow**


*ARCH-DGM-29 — Account Locking and Token Invalidation.*

Đối với API được bảo vệ của User Service, việc kiểm tra được thực hiện cục bộ trên dữ liệu do chính User Service sở hữu.

Các service còn lại thực hiện kiểm tra từ xa nếu triển khai cơ chế này.

### **15.4. Ảnh hưởng đến Resilience Architecture**

Việc bổ sung kiểm tra trạng thái tài khoản tạo ra một dependency runtime mới đến User Service.

| Thuộc tính          | Chính sách mở rộng đề xuất                                                    |
| ------------------- | ----------------------------------------------------------------------------- |
| Caller              | Cinema, Booking, Payment                                                      |
| Receiver            | User Service                                                                  |
| Communication       | Synchronous HTTP                                                              |
| Timeout             | Tổng ngân sách ban đầu 1.000 ms                                               |
| Retry               | Không mặc định                                                                |
| Circuit Breaker     | Một instance tại mỗi caller                                                   |
| Fallback            | Fail Closed — từ chối thao tác được bảo vệ khi không xác minh được trạng thái |
| Public API          | Không bị phụ thuộc vào kiểm tra tài khoản                                     |
| Background Recovery | Không yêu cầu trạng thái đăng nhập hiện tại của chủ đơn                       |

Nếu triển khai phần mở rộng này, hệ thống sẽ có thêm ba Circuit Breaker instance, dự kiến CB-05 đến CB-07.

Điều này **không thay đổi baseline bốn Circuit Breaker đã phê duyệt tại ADR-026**. Phần mở rộng chỉ được kích hoạt nếu lựa chọn triển khai US-08 hoặc cơ chế thu hồi token tương ứng.

Cần kiểm chứng lại ngân sách timeout và mục tiêu P95 khi bổ sung dependency này.

### **15.5. Bảo toàn nghiệp vụ khi khóa tài khoản**

| Tình huống                             | Hành vi                                                                |
| -------------------------------------- | ---------------------------------------------------------------------- |
| Tài khoản bị khóa trước khi đăng nhập  | Từ chối đăng nhập.                                                     |
| Token cũ được sử dụng sau khi khóa     | Từ chối request được bảo vệ.                                           |
| Người dùng đang có đơn PENDING_PAYMENT | Không tự động hủy chỉ vì khóa tài khoản; xử lý theo quy tắc hiện hành. |
| Đã tiếp nhận lần thanh toán hợp lệ     | Tiếp tục xử lý và đối chiếu.                                           |
| Đã thanh toán thành công               | Bảo toàn đơn và vé.                                                    |
| Tài khoản được mở khóa                 | Yêu cầu xác thực lại.                                                  |

Ranh giới giữa request đã được tiếp nhận và request mới khi thao tác khóa diễn ra đồng thời cần được xác định rõ khi thiết kế giao dịch và API. Việc kiểm tra trạng thái từ xa không tự động bảo đảm tính nguyên tử giữa thao tác khóa và thao tác nghiệp vụ tại service khác.

# **Phần G — Security Protection & Failure Handling**

## **16. Security Error Handling**

| Error ID | Tình huống                                                 | HTTP Status định hướng                           |
| -------- | ---------------------------------------------------------- | ------------------------------------------------ |
| SEC-E01  | Thiếu JWT tại Protected API                                | 401                                              |
| SEC-E02  | JWT hết hạn                                                | 401                                              |
| SEC-E03  | Chữ ký hoặc claim không hợp lệ                             | 401                                              |
| SEC-E04  | Sai thông tin đăng nhập                                    | 401                                              |
| SEC-E05  | Role không đủ quyền                                        | 403                                              |
| SEC-E06  | Không sở hữu tài nguyên                                    | 403 hoặc 404 theo chính sách che giấu tài nguyên |
| SEC-E07  | Tài khoản bị khóa hoặc token đã bị thu hồi                 | 401                                              |
| SEC-E08  | Thiếu hoặc sai Service Credentials                         | 401                                              |
| SEC-E09  | Service không được cấp quyền thao tác                      | 403                                              |
| SEC-E10  | Không xác minh được trạng thái tài khoản do dependency lỗi | 503                                              |

Đây là định hướng ngữ nghĩa lỗi. Error Response Schema, mã lỗi ứng dụng và lựa chọn thống nhất giữa 403/404 sẽ được chốt ở giai đoạn 6.

Không trả stack trace, nội dung exception nội bộ hoặc thông tin secret cho client.

## **17. Security Threat Analysis**

| Threat ID | Rủi ro                              | Biện pháp kiểm soát                                                  |
| --------- | ----------------------------------- | -------------------------------------------------------------------- |
| THR-01    | Lộ mật khẩu từ database             | BCrypt và bảo vệ database.                                           |
| THR-02    | Giả mạo JWT                         | RS256 và kiểm tra claim.                                             |
| THR-03    | Tự nâng quyền ADMIN                 | Role do User Service quản lý.                                        |
| THR-04    | Truy cập đơn của người khác (IDOR)  | Resource Ownership Authorization.                                    |
| THR-05    | Bỏ qua Gateway                      | Security tại từng service và giới hạn network exposure.              |
| THR-06    | Truy cập trái phép Internal API     | Service Credentials và operation allowlist.                          |
| THR-07    | Giả mạo giá vé hoặc tổng tiền       | Tính toán và xác minh phía server.                                   |
| THR-08    | Giả mạo kết quả thanh toán          | Chỉ chấp nhận kết quả có thẩm quyền từ Payment.                      |
| THR-09    | JWT bị đánh cắp                     | Token ngắn hạn, bảo vệ transport và không lưu bền vững trên browser. |
| THR-10    | SQL Injection                       | Parameterized Query, ORM và server-side validation.                  |
| THR-11    | XSS                                 | Output escaping, không render HTML không tin cậy.                    |
| THR-12    | Lộ secret trên GitHub               | Externalized Configuration và secret management.                     |
| THR-13    | Sử dụng token cũ sau khóa tài khoản | Account Status Verification nếu triển khai US-08.                    |
| THR-14    | Gián đoạn recovery khi JWT hết hạn  | System Context độc lập với User Context.                             |

Đây là phân tích rủi ro ở cấp kiến trúc, không phải kết quả kiểm thử bảo mật.

### **17.1. CORS, CSRF và Transport Security**

| Cơ chế            | Thiết kế đề xuất                                                                                  |
| ----------------- | ------------------------------------------------------------------------------------------------- |
| CORS              | Chỉ cho phép frontend origin đã cấu hình.                                                         |
| CSRF              | API sử dụng Bearer Token qua Authorization Header, không sử dụng cookie tự động xác thực.         |
| HTTPS             | Bắt buộc khi truyền thông tin xác thực qua mạng không tin cậy.                                    |
| Network Isolation | Chỉ công khai các thành phần cần thiết.                                                           |
| Actuator          | Không công khai endpoint vận hành nhạy cảm cho người dùng thông thường.                           |
| Login Protection  | Thông báo lỗi đăng nhập chung; xem xét giới hạn tần suất nếu triển khai ra ngoài môi trường demo. |

Việc vô hiệu hóa CSRF chỉ áp dụng cho Security Chain thực sự sử dụng Bearer Token không dựa trên cookie. Nếu sau này thay đổi cơ chế xác thực sang cookie, phải đánh giá lại chính sách CSRF.

## **18. Secret Management**

**User Service**

RSA Private Key, Public Key, Database Credentials

**API Gateway**

JWT Public Key và cấu hình Security

**Cinema / Booking / Payment**

Public Key, Service Credentials và Database Credentials riêng

Quyết định đề xuất:

- Secret được cung cấp qua environment variable hoặc configuration file nằm ngoài repository.
- Repository chỉ chứa cấu hình mẫu, không chứa secret thực tế.
- Private Key không được phân phối đến các service chỉ có nhiệm vụ xác minh.
- Mỗi service sử dụng tài khoản MySQL có quyền giới hạn trong vùng dữ liệu của chính mình.
- Tài khoản ADMIN khởi tạo sử dụng mật khẩu được cung cấp từ cấu hình bảo mật, không hardcode mật khẩu thực tế.

Không bổ sung HashiCorp Vault hoặc hệ thống quản lý khóa chuyên dụng trong baseline.

## **19. Security Observability**

| ID      | Sự kiện cần ghi nhận                   |
| ------- | -------------------------------------- |
| SOBS-01 | Đăng nhập thành công/thất bại.         |
| SOBS-02 | JWT không hợp lệ.                      |
| SOBS-03 | Truy cập bị từ chối do role.           |
| SOBS-04 | Truy cập bị từ chối do quyền sở hữu.   |
| SOBS-05 | Internal Authentication Failure.       |
| SOBS-06 | Khóa/mở khóa tài khoản nếu triển khai. |
| SOBS-07 | Thay đổi mật khẩu nếu triển khai.      |

Log có thể chứa timestamp, service name, correlation ID, loại sự kiện, định danh người thực hiện và kết quả xử lý phù hợp.

Không ghi raw JWT, Authorization Header, mật khẩu, password hash hoặc Service Credentials.

# **Phần H — Security Verification**

## **20. Kịch bản kiểm chứng kiến trúc**

Các kịch bản dưới đây là đầu vào cho giai đoạn 8, chưa phải kết quả kiểm thử thực tế.

| Scenario ID | Kịch bản                                            | Kết quả mong muốn                                       |
| ----------- | --------------------------------------------------- | ------------------------------------------------------- |
| SEC-TEST-01 | Đăng ký tài khoản hợp lệ                            | Tạo CUSTOMER.                                           |
| SEC-TEST-02 | Đăng ký kèm role ADMIN                              | Không được cấp ADMIN.                                   |
| SEC-TEST-03 | Đăng nhập đúng thông tin                            | Nhận JWT hợp lệ.                                        |
| SEC-TEST-04 | Đăng nhập sai mật khẩu                              | Từ chối.                                                |
| SEC-TEST-05 | Truy cập Protected API không có token               | Từ chối.                                                |
| SEC-TEST-06 | JWT hết hạn                                         | Từ chối.                                                |
| SEC-TEST-07 | JWT bị sửa role hoặc chữ ký                         | Từ chối.                                                |
| SEC-TEST-08 | CUSTOMER truy cập chức năng quản trị                | Từ chối.                                                |
| SEC-TEST-09 | CUSTOMER truy cập đơn của người khác                | Từ chối.                                                |
| SEC-TEST-10 | ADMIN giám sát đơn người khác                       | Cho phép đọc theo quyền.                                |
| SEC-TEST-11 | ADMIN thanh toán/hủy đơn người khác                 | Từ chối.                                                |
| SEC-TEST-12 | Truy cập trực tiếp Internal API không có credential | Từ chối.                                                |
| SEC-TEST-13 | Caller có credential nhưng sai phạm vi quyền        | Từ chối.                                                |
| SEC-TEST-14 | Client cung cấp giá vé hoặc kết quả thanh toán giả  | Không sử dụng làm dữ liệu có thẩm quyền.                |
| SEC-TEST-15 | JWT hết hạn trong lúc phục hồi thanh toán           | Recovery vẫn tiếp tục.                                  |
| SEC-TEST-16 | Sử dụng token cũ sau khi khóa tài khoản             | Từ chối nếu triển khai US-08.                           |
| SEC-TEST-17 | User Service lỗi khi kiểm tra trạng thái            | Fail Closed nếu triển khai phần mở rộng.                |
| SEC-TEST-18 | Kiểm tra database, log và repository                | Không chứa plaintext password hoặc secret bị công khai. |

# **Phần I — Architecture Decision Records**


### Nguồn 4.8, dòng 126–181

## **5. ACID Transactions với MySQL/InnoDB**

Sử dụng InnoDB làm Storage Engine cho các database nghiệp vụ.

# **A**

**Atomicity**

Tạo đơn và giữ toàn bộ ghế cùng thành công hoặc cùng rollback.

# **C**

**Consistency**

Dữ liệu sau transaction phải thỏa mãn các bất biến nghiệp vụ.

# **I**

**Isolation**

Các transaction đồng thời không được gây ra kết quả đặt ghế mâu thuẫn.

# **D**

**Durability**

Dữ liệu đã commit phải được bảo toàn khi service khởi động lại.

Spring Transaction quản lý ranh giới transaction tại Application Service Layer. Hibernate/JPA thực hiện truy cập dữ liệu, kết hợp cơ chế locking và ràng buộc của MySQL.

Cần lưu ý rằng ACID không tự động bảo đảm mọi Business Rule. Các điều kiện nghiệp vụ vẫn phải được kiểm tra và bảo vệ đúng cách.

## **6. Transaction Isolation Level**

### **6.1. So sánh các mức cô lập**

| Isolation Level  | Đặc điểm                                               | Đánh giá           |
| ---------------- | ------------------------------------------------------ | ------------------ |
| READ UNCOMMITTED | Có thể đọc dữ liệu chưa commit                         | Không chọn         |
| READ COMMITTED   | Chỉ đọc dữ liệu đã commit                              | Đề xuất            |
| REPEATABLE READ  | Duy trì snapshot cho consistent read trong transaction | Có thể sử dụng     |
| SERIALIZABLE     | Mức cô lập cao, hạn chế đồng thời                      | Không dùng đại trà |

MySQL/InnoDB mặc định sử dụng REPEATABLE READ.

Tuy nhiên, tôi đề xuất cấu hình rõ ràng **READ COMMITTED kết hợp Explicit Locking** cho các transaction nghiệp vụ quan trọng.

Lý do lựa chọn:

- Không cần mức cô lập SERIALIZABLE cho toàn hệ thống.
- Giảm một số dạng locking không cần thiết so với REPEATABLE READ.
- Dễ kiểm soát việc đọc trạng thái hiện hành trước khi cập nhật.
- Phù hợp với cơ chế Pessimistic Locking được đề xuất bên dưới.

READ COMMITTED không tự ngăn chặn đặt trùng ghế, lost update hoặc phantom read. Các nghiệp vụ cạnh tranh vẫn phải sử dụng locking, conditional update và database constraint thích hợp.


### Nguồn 4.8, dòng 241–386

## **8. Lựa chọn cơ chế Locking**

### **8.1. Optimistic Locking và Pessimistic Locking**

**Optimistic Locking**

Kiểm tra version khi cập nhật. Phù hợp dữ liệu ít tranh chấp.

**Pessimistic Locking**

Khóa tài nguyên trước khi kiểm tra và cập nhật. Phù hợp nghiệp vụ có tranh chấp cao.

### **8.2. Locking Strategy Matrix**

| ID    | Tài nguyên                               | Cơ chế đề xuất                                        |
| ----- | ---------------------------------------- | ----------------------------------------------------- |
| LK-01 | Email đăng ký                            | Database Unique Constraint                            |
| LK-02 | Thông tin phim, hồ sơ                    | Optimistic Locking khi cần chống ghi đè               |
| LK-03 | Lịch chiếu trong phòng                   | Pessimistic Lock trên tài nguyên điều phối lịch phòng |
| LK-04 | Trạng thái ghế theo suất                 | Pessimistic Write Lock                                |
| LK-05 | Trạng thái đơn                           | Pessimistic Write Lock                                |
| LK-06 | Điều phối giao dịch theo đơn tại Payment | Pessimistic Lock + Database Constraint                |
| LK-07 | Phát hành vé                             | Order Lock + Unique Constraint                        |
| LK-08 | Phối hợp Cinema–Booking                  | Persistent Logical Guard                              |

Đối với nghiệp vụ đặt vé, **Pessimistic Locking là cơ chế chính được đề xuất**, kết hợp Database Constraint như lớp bảo vệ bổ sung.

Trong JPA, có thể sử dụng cơ chế tương ứng với `PESSIMISTIC_WRITE`, được ánh xạ sang locking read của InnoDB, chẳng hạn `SELECT ... FOR UPDATE`.

Chi tiết query và index sẽ được thiết kế ở giai đoạn 5–7.

# **Phần D — Seat Reservation Architecture**

## **9. Mô hình quản lý ghế theo suất chiếu**

Tiếp tục kế thừa ADR-007: ghế vật lý thuộc Cinema, tình trạng đặt ghế theo suất thuộc Booking.

### **Physical Seat và Showtime Seat**

Cinema Service — Sơ đồ ghế vật lý

A1

A2

A3

A4

A5

A6

B1

B2

B3

B4

B5

B6

Booking Service — Suất 10:00

A1

A2

A3

A4

A5

A6

B1

B2

B3

B4

B5

B6

Booking Service — Suất 14:00

A1

A2

A3

A4

A5

A6

B1

B2

B3

B4

B5

B6

AVAILABLE

HELD

BOOKED

ARCH-DGM-32 — Showtime Seat Inventory. Dữ liệu ghế minh họa, không phải kích thước phòng đã phê duyệt.

### **9.1. Seat Inventory Initialization**

Có hai phương án:

| Phương án            | Đặc điểm                                       |
| -------------------- | ---------------------------------------------- |
| Eager Initialization | Khởi tạo trạng thái ghế cho suất khi công bố.  |
| Lazy Initialization  | Khởi tạo khi Booking lần đầu cần sử dụng suất. |

Đề xuất sử dụng **Lazy Initialization có kiểm soát**.

Booking khởi tạo tập trạng thái ghế từ thông tin suất và sơ đồ ghế có thẩm quyền của Cinema. Việc khởi tạo phải:

- Có khả năng thực hiện lặp mà không tạo trùng.
- Gắn với phiên bản thông tin suất tương ứng.
- Không ghi đè trạng thái HELD hoặc BOOKED.
- Hoàn thành đầy đủ trước khi thực hiện transaction giữ ghế.
- Không sử dụng dữ liệu phiên bản cũ để tạo đơn sau khi suất được cập nhật.

Cách này tránh việc Cinema phải tạo toàn bộ Seat Inventory tại Booking mỗi khi công bố một suất chưa chắc có người đặt.


### Nguồn 4.8, dòng 760–798

## **18. Persistent Coordination Guard**

### **18.1. Mô hình trạng thái logic**

| Guard State          | Ý nghĩa                                     |
| -------------------- | ------------------------------------------- |
| IDLE                 | Không có thao tác phối hợp đang thực hiện.  |
| BOOKING_IN_PROGRESS  | Có yêu cầu tạo đơn đang được phối hợp.      |
| MUTATION_IN_PROGRESS | Có yêu cầu sửa/hủy suất đang được phối hợp. |

Các trạng thái trên là trạng thái kỹ thuật nội bộ, không thay thế DRAFT, PUBLISHED hoặc CANCELLED trong SRS.

Mỗi thao tác phối hợp có định danh riêng và gắn với phiên bản suất được xác minh.

ARCH-DGM-39 — Persistent Coordination Guard State Machine.

### **18.2. Nguyên tắc hoạt động**

| ID    | Quy tắc                                                               |
| ----- | --------------------------------------------------------------------- |
| CG-01 | Cinema sở hữu Guard của suất.                                         |
| CG-02 | Thao tác chiếm Guard được thực hiện trong Local Transaction.          |
| CG-03 | Không đồng thời cấp quyền tạo đơn và quyền sửa/hủy cùng suất.         |
| CG-04 | Booking chỉ tạo đơn khi có quyền phối hợp hợp lệ.                     |
| CG-05 | Quyền phối hợp gắn với định danh thao tác và phiên bản suất.          |
| CG-06 | Guard không phải database lock giữ xuyên qua lời gọi HTTP.            |
| CG-07 | Guard chỉ được giải phóng khi kết quả thao tác được xác định an toàn. |
| CG-08 | Không giải phóng Guard chỉ vì timeout hoặc service restart.           |
| CG-09 | Thao tác cũ đã bị vô hiệu hóa không được phép tạo đơn muộn.           |
| CG-10 | Các thao tác phối hợp phải có tính idempotent.                        |

### **18.3. Trade-off về hiệu năng**

Để đơn giản hóa baseline, đề xuất chỉ cho phép một thao tác tạo đơn đang phối hợp trên mỗi suất tại một thời điểm.

Điều này có thể làm các yêu cầu đặt những ghế khác nhau trong cùng suất phải chờ hoặc bị từ chối tạm thời, nhưng giảm đáng kể độ phức tạp của giao thức phối hợp.

Đây là một hạn chế mới về concurrency do tôi đề xuất, cần được bạn phê duyệt và kiểm thử hiệu năng. Không được đánh đồng nó với giới hạn nghiệp vụ một đơn trên mỗi suất.


### Nguồn 4.8, dòng 968–1014

## **25. Deadlock Prevention**

Pessimistic Locking có thể gây deadlock nếu các transaction khóa nhiều tài nguyên theo thứ tự khác nhau.

Thứ tự khóa khác nhau

Hai transaction chờ tài nguyên của nhau.

Thứ tự khóa cố định

Cả hai transaction sử dụng cùng thứ tự khóa.

### **25.1. Locking Policies**

| ID     | Chính sách đề xuất                                                                     |
| ------ | -------------------------------------------------------------------------------------- |
| LKP-01 | Khóa ghế theo thứ tự định danh cố định.                                                |
| LKP-02 | Khóa đơn trước khi khóa các ghế của đơn hiện có.                                       |
| LKP-03 | Khóa tài nguyên phòng theo thứ tự định danh cố định.                                   |
| LKP-04 | Giữ Local Transaction ngắn.                                                            |
| LKP-05 | Không gọi HTTP trong khi giữ database lock.                                            |
| LKP-06 | Giới hạn thời gian chờ lock.                                                           |
| LKP-07 | Rollback toàn bộ transaction khi gặp deadlock hoặc lock timeout.                       |
| LKP-08 | Chỉ thử lại Local Transaction khi biết chắc lần trước đã rollback và còn đủ điều kiện. |

Thứ tự khóa toàn cục đối với các tài nguyên phim, phòng, suất và trạng thái điều phối phải được hoàn thiện ở giai đoạn 5. Thứ tự cố định giúp giảm deadlock nhưng không bảo đảm loại bỏ hoàn toàn deadlock.

### **25.2. Initial Configuration**

| Configuration                     | Giá trị đề xuất |
| --------------------------------- | --------------- |
| Transaction Isolation             | READ COMMITTED  |
| InnoDB Row Lock Wait Budget       | 1 giây ban đầu  |
| Automatic Local Transaction Retry | Tắt mặc định    |
| Expiration Scan Interval          | 5 giây          |
| Guard Recovery Scan Interval      | 5 giây ban đầu  |
| Database Engine                   | InnoDB          |

Các giá trị thời gian phải nằm trong ngân sách workflow đã phê duyệt tại ADR-027.

Không coi lock wait timeout là giới hạn tổng thời gian của transaction. Cần phối hợp timeout tại JDBC, Spring Transaction và Application Layer.

# **Phần K — Verification & Traceability**

## **26. Concurrency Verification Scenarios**

| ID    | Kịch bản kiểm chứng                 | Kết quả mong muốn                                                      |

### Nguồn 4.9, dòng 144–188

## **6. Phân biệt các định danh nghiệp vụ**

Để triển khai idempotency và recovery chính xác, cần phân biệt bốn loại định danh.

| Định danh          | Ý nghĩa                                     | Nguồn cấp |
| ------------------ | ------------------------------------------- | --------- |
| Order ID           | Định danh đơn đặt vé                        | Booking   |
| Idempotency Key    | Định danh yêu cầu logic từ client           | Client    |
| Payment Attempt ID | Định danh một lần thanh toán được tiếp nhận | Booking   |
| Transaction ID     | Định danh giao dịch thực tế                 | Payment   |

### **Ví dụ quan hệ giữa đơn và giao dịch**

Order

**ORD-001**

CONFIRMED

Payment Attempt

**ATT-001**

Idempotency Key: KEY-APayment Transaction

**TX-001**

FAILED

Payment Attempt

**ATT-002**

Idempotency Key: KEY-BPayment Transaction

**TX-002**

SUCCESS

ARCH-DGM-44 — Payment Attempt Identity Model. Các định danh chỉ mang tính minh họa, chưa phải định dạng chính thức.

Một đơn có thể có nhiều Payment Attempt hợp lệ theo thời gian, nhưng tối đa một lần đang xử lý và tối đa một giao dịch SUCCESS.

Một Payment Attempt có tối đa một giao dịch thanh toán thực tế. Trong trường hợp request chưa đến Payment Service, Attempt có thể tồn tại mà chưa có Transaction.


### Nguồn 4.9, dòng 240–296

## **9. Khái niệm Idempotency**

Idempotency bảo đảm việc gửi lại cùng một yêu cầu logic không làm phát sinh thêm hiệu ứng nghiệp vụ ngoài yêu cầu ban đầu.

Ví dụ: người dùng gửi yêu cầu thanh toán, Payment xử lý thành công nhưng trình duyệt không nhận được phản hồi. Khi gửi lại yêu cầu đó, hệ thống phải trả về hoặc tiếp tục xử lý lần thanh toán hiện có, thay vì tạo một giao dịch mới.

### **9.1. Ba lớp bảo vệ Idempotency**

Booking Service

Layer 1 — Request Idempotency

Cùng Idempotency Key và nội dung hợp lệ → cùng Payment Attempt.

Payment Service

Layer 2 — Execution Idempotency

Cùng Payment Attempt ID → tối đa một Payment Transaction.

Booking Service

Layer 3 — Result Idempotency

Cùng kết quả SUCCESS → tối đa một lần xác nhận và một mã vé.

ARCH-DGM-47 — Three-layer Idempotency Architecture.

## **10. Idempotency Key Policy**

| ID      | Chính sách                                                                             |
| ------- | -------------------------------------------------------------------------------------- |
| IDEM-01 | Client tạo key cho mỗi yêu cầu thanh toán logic mới.                                   |
| IDEM-02 | Gửi lại cùng yêu cầu phải sử dụng lại key cũ.                                          |
| IDEM-03 | Key được kiểm tra trong phạm vi chủ sở hữu và đơn tương ứng.                           |
| IDEM-04 | Cùng key và cùng nội dung phải liên kết cùng Attempt.                                  |
| IDEM-05 | Cùng key nhưng thay đổi nội dung nghiệp vụ phải bị từ chối.                            |
| IDEM-06 | Key mới không được vượt qua điều kiện chỉ có một Attempt đang xử lý.                   |
| IDEM-07 | Chỉ tạo Attempt mới khi đơn đủ điều kiện thanh toán.                                   |
| IDEM-08 | Liên kết key–Attempt phải được lưu bền vững.                                           |
| IDEM-09 | Không sử dụng bộ nhớ tạm làm nguồn bảo vệ duy nhất.                                    |
| IDEM-10 | Không xóa thông tin idempotency khi request cũ vẫn có khả năng gây hiệu ứng nghiệp vụ. |

Đề xuất sử dụng UUID cho các định danh kỹ thuật cần tính duy nhất. Định dạng chính xác sẽ được chốt trong giai đoạn thiết kế DB và API.

### **10.1. Phân biệt Retry và Resubmit**

| Thao tác                            | Key                              | Attempt       | Transaction                |
| ----------------------------------- | -------------------------------- | ------------- | -------------------------- |
| Gửi lại request do mất phản hồi     | Giữ nguyên                       | Giữ nguyên    | Không tạo trùng            |
| Đối chiếu kết quả UNKNOWN           | Không tạo yêu cầu thanh toán mới | Giữ nguyên    | Truy vấn giao dịch hiện có |
| Thử lại sau FAILED xác định         | Mới                              | Mới           | Mới                        |
| Nhấn thanh toán khi đang PROCESSING | Có thể là key mới                | Không tạo mới | Không tạo mới              |
| Thanh toán đơn CONFIRMED            | Bất kỳ                           | Không tạo mới | Không tạo mới              |

Đây là sự phân biệt quan trọng giữa **Technical Resubmission** và **Business Payment Retry**.


### Nguồn 4.9, dòng 376–395

## **15. Payment Result Validation**

Trước khi áp dụng kết quả, Booking phải xác minh:

| ID     | Điều kiện                                                          |
| ------ | ------------------------------------------------------------------ |
| PRV-01 | Kết quả đến từ Payment Service có thẩm quyền.                      |
| PRV-02 | Order ID khớp với đơn đang xử lý.                                  |
| PRV-03 | Payment Attempt ID khớp lần thanh toán liên quan.                  |
| PRV-04 | Transaction ID hợp lệ và không mâu thuẫn với liên kết đã ghi nhận. |
| PRV-05 | Số tiền giao dịch khớp tổng tiền chính thức.                       |
| PRV-06 | Attempt được tiếp nhận hợp lệ trước deadline.                      |
| PRV-07 | Trạng thái kết quả phù hợp với giao dịch có thẩm quyền.            |
| PRV-08 | Ghế vẫn được bảo vệ bởi đơn tương ứng.                             |
| PRV-09 | Không tồn tại kết quả kết thúc mâu thuẫn.                          |

Nếu kết quả không khớp, không tự động xác nhận đơn hoặc giải phóng ghế. Ghi nhận lỗi nhất quán để đối chiếu và giám sát.

# **Phần E — GAP-01: Prolonged Payment Uncertainty**


### Nguồn 4.9, dòng 645–665

## **25. Payment Pending Recovery Worker**

Vì hệ thống chỉ thanh toán mô phỏng, có thể đơn giản hóa đáng kể việc phục hồi giao dịch PENDING.

Đề xuất lưu bền vững ngữ cảnh mô phỏng ngay khi tiếp nhận giao dịch, bao gồm lựa chọn kết quả mô phỏng của người dùng.

Khi Payment Service khởi động lại:


*ARCH-DGM-57 — Payment Pending Recovery.*

Không tự động đổi PENDING thành FAILED chỉ vì giao dịch đã tồn tại quá lâu.

Giải pháp này phù hợp với thanh toán mô phỏng, nhưng không thể áp dụng nguyên trạng cho hệ thống thanh toán tiền thật.

## **26. Worker Concurrency Control**

Worker cũng có thể chạy đồng thời với request thông thường hoặc với worker khác.

| ID     | Chính sách                                                                             |

### Nguồn 4.10, dòng 184–218

## **7. Feature-based Architecture**

Có hai phương pháp phổ biến để tổ chức mã nguồn React:

| Phương pháp   | Đặc điểm                                                  |
| ------------- | --------------------------------------------------------- |
| Layer-based   | Tập trung toàn bộ component, hook, API theo loại kỹ thuật |
| Feature-based | Nhóm component, hook và logic theo chức năng nghiệp vụ    |

Đề xuất sử dụng **Feature-based Architecture kết hợp Shared Infrastructure**.

Cách tổ chức này giúp các thành viên có thể phụ trách từng nhóm chức năng tương đối độc lập, giảm phụ thuộc chéo và hạn chế xung đột mã nguồn.

## **8. Frontend Module Inventory**

| Module ID | Module              | Trách nhiệm                    | Backend chính         |
| --------- | ------------------- | ------------------------------ | --------------------- |
| FM-01     | Authentication      | Đăng nhập, đăng ký, session    | User                  |
| FM-02     | Profile             | Hồ sơ cá nhân                  | User                  |
| FM-03     | Movie Catalog       | Danh sách, chi tiết phim       | Cinema                |
| FM-04     | Showtime            | Chọn suất chiếu                | Cinema                |
| FM-05     | Seat Selection      | Hiển thị và chọn ghế           | Booking, Cinema       |
| FM-06     | Booking             | Tạo đơn, hủy đơn, chi tiết     | Booking               |
| FM-07     | Checkout            | Thanh toán và theo dõi kết quả | Booking, Payment      |
| FM-08     | Ticket              | Hiển thị vé điện tử            | Booking               |
| FM-09     | User Management     | Quản lý tài khoản              | User                  |
| FM-10     | Movie Management    | Quản lý phim, thể loại         | Cinema                |
| FM-11     | Room Management     | Phòng và ghế vật lý            | Cinema                |
| FM-12     | Showtime Management | Quản lý suất chiếu             | Cinema                |
| FM-13     | Booking Monitoring  | Giám sát đơn đặt vé            | Booking               |
| FM-14     | Payment Monitoring  | Giám sát giao dịch             | Payment               |
| FM-15     | Dashboard           | Tổng hợp số liệu, tùy chọn     | Các service liên quan |

Cột Backend chính biểu thị nguồn dữ liệu và trách nhiệm nghiệp vụ, không xác định endpoint hoặc thay đổi chiều gọi đã được phê duyệt.


### Nguồn 4.10, dòng 383–444

## **13. Phân loại trạng thái frontend**

Không nên đưa toàn bộ dữ liệu ứng dụng vào một Global Store.

**Local UI State**

Modal, form, tab, loading, ghế đang chọn.

useState / useReducer

**Shared Application State**

Thông tin phiên đăng nhập, role và trạng thái xác thực.

React Context

**Server State**

Phim, suất chiếu, ghế, đơn, giao dịch và vé.

Feature Hooks + Axios

**Navigation State**

Movie ID, Showtime ID, Order ID, bộ lọc phù hợp.

React Router

### **13.1. State Ownership Matrix**

| Dữ liệu            | Frontend State | Nguồn có thẩm quyền |
| ------------------ | -------------- | ------------------- |
| Trạng thái Modal   | Local          | Frontend            |
| Ghế đang chọn      | Local          | Frontend            |
| Thông tin xác thực | Auth Context   | User Service        |
| Danh sách phim     | Server State   | Cinema Service      |
| Giá vé theo suất   | Server State   | Cinema Service      |
| Trạng thái ghế     | Server State   | Booking Service     |
| Tổng tiền đơn      | Server State   | Booking Service     |
| Thời hạn giữ ghế   | Server State   | Booking Service     |
| Trạng thái đơn     | Server State   | Booking Service     |
| Kết quả giao dịch  | Server State   | Payment Service     |
| Mã vé              | Server State   | Booking Service     |

Frontend được phép giữ bản sao dữ liệu để hiển thị, nhưng không trở thành Single Source of Truth của nghiệp vụ.

## **14. State Synchronization Policy**

| ID     | Chính sách                                                                            |
| ------ | ------------------------------------------------------------------------------------- |
| FSP-01 | Tải dữ liệu khi người dùng truy cập màn hình cần thiết.                               |
| FSP-02 | Làm mới dữ liệu sau thao tác thay đổi thành công.                                     |
| FSP-03 | Không ghi đè dữ liệu mới bằng response cũ đến muộn.                                   |
| FSP-04 | Hủy hoặc bỏ qua request không còn liên quan khi đổi trang.                            |
| FSP-05 | Không sử dụng cache ghế để bảo đảm quyền giữ ghế.                                     |
| FSP-06 | Không lưu trạng thái đơn hoặc thanh toán như dữ liệu có thẩm quyền trong trình duyệt. |
| FSP-07 | Khôi phục màn hình chi tiết đơn bằng Order ID và dữ liệu backend.                     |

Không cần WebSocket hoặc Server-Sent Events trong baseline. Đề xuất sử dụng HTTP request và polling có kiểm soát đối với những màn hình cần cập nhật trạng thái.

# **Phần F — Authentication & Authorization Integration**


### Nguồn 4.10, dòng 481–545

## **16. Centralized API Client**

**Page / Component**

Hiển thị dữ liệu và tiếp nhận thao tác

**Feature Hook**

Điều phối trạng thái giao diện

**Feature API Adapter**

Ánh xạ thao tác nghiệp vụ sang request

**Shared Axios Client**

Base URL, authentication, error handling

**API Gateway**

Định tuyến tới backend service

ARCH-DGM-62 — Frontend API Integration Layers.

### **16.1. API Client Responsibilities**

Shared Axios Client chịu trách nhiệm cấu hình địa chỉ Gateway, tích hợp cơ chế xác thực đã duyệt, chuẩn hóa lỗi, quản lý timeout phía trình duyệt và hỗ trợ hủy request không còn cần thiết.

Feature API Adapter chịu trách nhiệm cung cấp các thao tác như lấy danh sách phim, tải trạng thái ghế, tạo đơn, bắt đầu thanh toán và tải vé.

Không đưa quy trình điều phối giao dịch phân tán vào Axios Interceptor hoặc React Component.

## **17. Error Handling Policy**

Các nhóm lỗi dưới đây mô tả hành vi giao diện. HTTP Status Code và Error Response Schema chính thức sẽ được xác định tại giai đoạn 6.

| Nhóm lỗi             | Hành vi frontend                                                |
| -------------------- | --------------------------------------------------------------- |
| Validation Error     | Hiển thị lỗi tại trường nhập liệu                               |
| Authentication Error | Yêu cầu xác thực lại theo security policy                       |
| Authorization Error  | Hiển thị không có quyền                                         |
| Resource Not Found   | Thông báo tài nguyên không tồn tại hoặc không còn truy cập được |
| Seat Conflict        | Làm mới sơ đồ ghế và yêu cầu chọn lại                           |
| Booking Expired      | Hiển thị trạng thái hết hạn đã xác minh                         |
| Payment Failed       | Cho phép thử lại nếu backend xác nhận đủ điều kiện              |
| Payment Unknown      | Hiển thị đang xác minh, không tạo thanh toán mới                |
| Service Unavailable  | Thông báo chức năng tạm thời không khả dụng                     |
| Network Timeout      | Không suy diễn thao tác nghiệp vụ đã thất bại                   |

### **17.1. Request Retry Policy**

| Operation                 | Tự động gửi lại          |
| ------------------------- | ------------------------ |
| Đọc danh sách phim        | Có giới hạn, nếu phù hợp |
| Đọc trạng thái ghế        | Theo chính sách polling  |
| Đọc chi tiết đơn          | Theo chính sách polling  |
| Tạo đơn đặt vé            | Không mặc định           |
| Hủy đơn                   | Không mặc định           |
| Bắt đầu thanh toán        | Không mặc định           |
| Thay đổi dữ liệu quản trị | Không mặc định           |

Frontend không bổ sung retry vô điều kiện lên các cơ chế retry đã thiết kế tại Gateway và backend.

# **Phần H — Seat Selection Architecture**


### Nguồn 4.10, dòng 546–558

## **18. Seat Selection Model**

Frontend cần phân biệt hai nhóm trạng thái:

| State     | Nguồn           | Ý nghĩa                                        |
| --------- | --------------- | ---------------------------------------------- |
| AVAILABLE | Booking Service | Ghế có thể được chọn tại thời điểm tải dữ liệu |
| HELD      | Booking Service | Ghế đang được giữ                              |
| BOOKED    | Booking Service | Ghế đã được đặt thành công                     |
| SELECTED  | Frontend        | Ghế người dùng đang lựa chọn                   |

SELECTED không phải trạng thái nghiệp vụ được lưu tại Booking Service.


### Nguồn 4.11, dòng 118–194

## **4. Physical Deployment Topology**

ARCH-DGM-66 — Single-host Deployment Architecture. Đường nét đứt màu cam biểu thị giao tiếp nội bộ, không phải sơ đồ đầy đủ các lời gọi runtime.

### **4.1. Deployment Unit Inventory**

| ID    | Deployment Unit | Công nghệ            | Số instance mặc định |
| ----- | --------------- | -------------------- | -------------------- |
| DU-01 | Frontend        | React Build + NGINX  | 1                    |
| DU-02 | API Gateway     | Spring Cloud Gateway | 1                    |
| DU-03 | User Service    | Spring Boot          | 1                    |
| DU-04 | Cinema Service  | Spring Boot          | 1                    |
| DU-05 | Booking Service | Spring Boot          | 1                    |
| DU-06 | Payment Service | Spring Boot          | 1                    |
| DU-07 | Database Server | MySQL 8.4 LTS        | 1                    |

Container

# **7**

Business Service

# **4**

Logical Database

# **4**

Booking Expiration Worker và Payment Reconciliation Worker chạy bên trong Booking Service. Không bổ sung container riêng cho scheduler, Circuit Breaker hoặc authentication server.

## **5. Frontend Deployment Strategy**

Vite được sử dụng để phát triển và build frontend. Khi triển khai demo, NGINX phục vụ các static assets được tạo ra từ production build.

Đề xuất NGINX đồng thời làm reverse proxy cho các request API tới Gateway.


*ARCH-DGM-67 — Frontend Hosting and API Access.*

### **Lợi ích**

- Frontend và API có thể sử dụng cùng một origin.
- Giảm vấn đề cấu hình CORS trong môi trường demo.
- Hỗ trợ React Router khi tải lại trang.
- Không cần công khai cổng của từng Business Service.
- Không cần Node.js runtime để phục vụ bản frontend đã build.

NGINX chỉ đảm nhiệm static hosting và reverse proxy ở tầng HTTP. API Gateway vẫn chịu trách nhiệm định tuyến API, kiểm soát truy cập và các chính sách đã phê duyệt.

Không chuyển nghiệp vụ hoặc Circuit Breaker sang NGINX.

# **Phần B — Environment Architecture**

## **6. Phân chia môi trường**

| Environment ID | Môi trường        | Mục đích                             |
| -------------- | ----------------- | ------------------------------------ |
| ENV-01         | Local Development | Viết code, debugging                 |
| ENV-02         | Automated Test    | Unit Test, Integration Test          |
| ENV-03         | Demo              | Kiểm thử toàn hệ thống và trình diễn |

### **6.1. Environment Matrix**

| Thành phần          | Development      | Test                       | Demo          |
| ------------------- | ---------------- | -------------------------- | ------------- |
| Frontend            | Vite Dev Server  | Test runner                | NGINX         |
| Backend             | IDE / Maven      | Spring Boot Test           | Docker        |
| Database            | MySQL local      | MySQL test độc lập         | MySQL Docker  |
| External dependency | Service thực     | WireMock hoặc service thực | Service thực  |
| Logging             | DEBUG khi cần    | Phục vụ kiểm thử           | INFO mặc định |
| Fault injection     | Có kiểm soát     | Cho phép                   | Kịch bản demo |
| Dữ liệu             | Development data | Test fixtures              | Demo data     |
| Configuration       | Local profile    | Test profile               | Demo profile  |

Không dùng chung database test với database development hoặc demo.


### Nguồn 4.11, dòng 229–417

## **8. Docker Network Architecture**

Đề xuất sử dụng ba network logic trong Docker Compose.

ARCH-DGM-68 — Docker Network Segmentation.

### **8.1. Network Membership Matrix**

| Container       | Edge | Application | Database |
| --------------- | ---- | ----------- | -------- |
| Frontend        | ✓    | —           | —        |
| API Gateway     | ✓    | ✓           | —        |
| User Service    | —    | ✓           | ✓        |
| Cinema Service  | —    | ✓           | ✓        |
| Booking Service | —    | ✓           | ✓        |
| Payment Service | —    | ✓           | ✓        |
| MySQL           | —    | —           | ✓        |

Network segmentation giảm phạm vi truy cập không cần thiết. Tuy nhiên, các container cùng network vẫn có khả năng giao tiếp với nhau. Vì vậy, network không thay thế authentication, authorization hoặc database privileges.

## **9. Service Discovery**

Kế thừa ADR-012, sử dụng Docker DNS trong môi trường container.

| Service         | Logical Hostname đề xuất |
| --------------- | ------------------------ |
| API Gateway     | `api-gateway`            |
| User Service    | `user-service`           |
| Cinema Service  | `cinema-service`         |
| Booking Service | `booking-service`        |
| Payment Service | `payment-service`        |
| Database Server | `mysql`                  |
| Frontend        | `frontend`               |

Các service truy cập nhau thông qua hostname ổn định thay vì địa chỉ IP container.

Không bổ sung Eureka, Consul hoặc Service Registry độc lập.

## **10. Port Allocation**

Đề xuất sơ bộ các cổng để tránh xung đột khi chạy trực tiếp trên máy phát triển.

| Component       | Local Development | Docker Demo |
| --------------- | ----------------- | ----------- |
| Frontend        | 5173              | 8088 → 80   |
| API Gateway     | 8080              | 8080 nội bộ |
| User Service    | 8081              | 8081 nội bộ |
| Cinema Service  | 8082              | 8082 nội bộ |
| Booking Service | 8083              | 8083 nội bộ |
| Payment Service | 8084              | 8084 nội bộ |
| MySQL           | 3306              | 3306 nội bộ |

Trong môi trường demo, mặc định chỉ publish cổng frontend trên loopback của host. Gateway, Business Service và MySQL không cần publish cổng ra host.

Nếu cần kiểm thử API trực tiếp qua Gateway bằng Postman hoặc JMeter, có thể sử dụng reverse proxy của NGINX hoặc cấu hình kiểm thử riêng giới hạn trên localhost.

Các cổng trên chưa phải cấu hình chính thức và có thể điều chỉnh ở giai đoạn 7.

# **Phần D — Database Deployment**

## **11. Physical Database Topology**

Ở bước 4.2, Database per Service mới được phê duyệt ở cấp logic. Bước 4.11 cần quyết định cách triển khai vật lý.

| Tiêu chí           | Một MySQL server, 4 database | Bốn MySQL server |
| ------------------ | ---------------------------- | ---------------- |
| Data Ownership     | Đáp ứng nếu phân quyền đúng  | Đáp ứng          |
| Cách ly tài nguyên | Thấp hơn                     | Cao hơn          |
| RAM tiêu thụ       | Thấp hơn                     | Cao hơn          |
| Quản lý            | Đơn giản                     | Phức tạp hơn     |
| Failure Isolation  | Có điểm lỗi chung            | Tốt hơn          |
| Phù hợp BTL        | Cao                          | Trung bình       |

**Đề xuất chọn một MySQL server với bốn logical database và bốn tài khoản runtime riêng biệt.**

ARCH-DGM-69 — Physical Database Deployment.

### **11.1. Database Access Policy**

| Database   | User Service | Cinema Service | Booking Service | Payment Service |
| ---------- | ------------ | -------------- | --------------- | --------------- |
| user_db    | ✓            | —              | —               | —               |
| cinema_db  | —            | ✓              | —               | —               |
| booking_db | —            | —              | ✓               | —               |
| payment_db | —            | —              | —               | ✓               |

Quyền truy cập được thực thi bằng MySQL privileges, không chỉ bằng quy ước lập trình.

Tuyệt đối không sử dụng một tài khoản root chung cho cả bốn service.

### **11.2. Data Isolation Rules**

| ID       | Quy tắc                                                                 |
| -------- | ----------------------------------------------------------------------- |
| DBDEP-01 | Mỗi service sở hữu database riêng.                                      |
| DBDEP-02 | Mỗi service có tài khoản database riêng.                                |
| DBDEP-03 | Không truy vấn trực tiếp database của service khác.                     |
| DBDEP-04 | Không tạo foreign key liên database.                                    |
| DBDEP-05 | Không sử dụng cross-database transaction để thay thế giao tiếp service. |
| DBDEP-06 | Flyway chỉ quản lý migration của database tương ứng.                    |
| DBDEP-07 | Tài khoản runtime không có quyền quản trị toàn MySQL server.            |

Phương thức cấp quyền DDL cho Flyway cần được tách biệt hợp lý với quyền runtime. Chi tiết tài khoản migration và quy trình cấp quyền sẽ được hoàn thiện ở giai đoạn 5 và 7.

## **12. Persistent Storage**

Container không phải nơi lưu trữ bền vững cho dữ liệu nghiệp vụ.


*ARCH-DGM-70 — Persistent Storage Architecture.*

Đề xuất sử dụng Docker Named Volume cho MySQL.

| Thao tác                    | Kết quả mong đợi                        |
| --------------------------- | --------------------------------------- |
| Restart Booking Service     | Đơn và trạng thái phục hồi được giữ lại |
| Restart Payment Service     | Giao dịch đã lưu được giữ lại           |
| Restart MySQL               | Dữ liệu tồn tại nếu volume còn nguyên   |
| Recreate MySQL container    | Dữ liệu tồn tại nếu tái sử dụng volume  |
| Xóa persistent volume       | Có nguy cơ mất dữ liệu                  |
| Host bị hỏng hoặc mất ổ đĩa | Volume không bảo đảm phục hồi           |

Docker Volume không phải giải pháp backup.

### **12.1. Backup & Restore Strategy**

Đối với quy mô BTL, đề xuất sử dụng công cụ backup logic của MySQL, không triển khai hệ thống backup chuyên dụng.

Các thời điểm phù hợp gồm trước khi migration quan trọng, trước buổi demo và khi cần lưu một bộ dữ liệu kiểm thử.

Khi backup toàn hệ thống, cần kiểm soát hoạt động ghi và các workflow liên dịch vụ để tránh tạo bản sao dữ liệu không nhất quán giữa Booking và Payment.

Khả năng phục hồi từ backup phải được kiểm chứng bằng thao tác restore, không chỉ bằng việc tạo tệp backup thành công.

# **Phần E — Security & Secrets Management**

## **13. Secret Classification**

| Secret                           | Nơi sử dụng                              |
| -------------------------------- | ---------------------------------------- |
| MySQL root credential            | Khởi tạo và quản trị MySQL               |
| User DB credential               | User Service                             |
| Cinema DB credential             | Cinema Service                           |
| Booking DB credential            | Booking Service                          |
| Payment DB credential            | Payment Service                          |
| JWT signing material             | Thành phần được phép ký theo ADR bảo mật |
| Internal authentication material | Các service được cấp quyền               |
| Seeded admin credential          | Khởi tạo tài khoản quản trị              |

Không đưa secret vào frontend bundle.

## **14. Secret Management Architecture**

**Git Repository**

Source code, cấu hình mẫu, hướng dẫn chạy

**Local Secret Configuration**

Environment variables hoặc secret files không commit

**Runtime Containers**

Chỉ nhận secret cần thiết cho trách nhiệm tương ứng

| ID        | Chính sách                                              |
| --------- | ------------------------------------------------------- |
| SECDEP-01 | Không commit `.env` chứa secret thật.                   |
| SECDEP-02 | Chỉ commit `.env.example` với placeholder.              |
| SECDEP-03 | Không đóng gói secret cố định trong Docker image.       |
| SECDEP-04 | Không truyền secret backend vào Vite public variables.  |
| SECDEP-05 | Không ghi JWT, password hoặc secret vào log.            |
| SECDEP-06 | Không chia sẻ signing material ngoài phạm vi được phép. |
| SECDEP-07 | Thay đổi credential mặc định trước khi sử dụng.         |
| SECDEP-08 | Không công khai management endpoints nhạy cảm.          |

Không bổ sung HashiCorp Vault hoặc Cloud Secret Manager vào baseline.

Environment variables và local secret files là giải pháp phù hợp cho demo, nhưng không có mức bảo vệ tương đương hệ thống quản lý secret chuyên dụng.

### **14.1. Deployment Security Boundary**

Môi trường mặc định là demo trên máy cá nhân, không phải public production deployment.

Nếu sau này cần công khai hệ thống trên Internet, phải xem xét riêng TLS/HTTPS, firewall, quản lý secret, bảo mật host và các chính sách vận hành. Không coi cấu hình localhost là cấu hình production-ready.

# **Phần F — Service Lifecycle & Health Checks**


### Nguồn 4.11, dòng 440–491

## **16. Health Check Architecture**

Sử dụng Spring Boot Actuator để quan sát tình trạng Gateway và bốn Business Service.

Phân biệt ba khái niệm quan trọng:

| Health Type       | Ý nghĩa                                               |
| ----------------- | ----------------------------------------------------- |
| Liveness          | Tiến trình ứng dụng còn hoạt động hay không           |
| Readiness         | Ứng dụng đã sẵn sàng tiếp nhận yêu cầu hay chưa       |
| Dependency Health | Database hoặc service phụ thuộc có khả dụng hay không |

### **16.1. Health Assessment Matrix**

| Tình huống                        | Liveness  | Readiness | Dependency          |
| --------------------------------- | --------- | --------- | ------------------- |
| Booking hoạt động bình thường     | UP        | Ready     | UP                  |
| Payment Service ngừng hoạt động   | UP        | Ready\*   | Payment unavailable |
| Cinema Service ngừng hoạt động    | UP        | Ready\*   | Cinema unavailable  |
| Booking không truy cập được DB    | UP        | Not ready | DB unavailable      |
| Booking chưa hoàn thành migration | Có thể UP | Not ready | Initializing        |
| Booking process bị dừng           | DOWN      | Not ready | Không đánh giá      |

\* Booking vẫn có thể tiếp nhận những yêu cầu không cần service đang lỗi, nếu dữ liệu và điều kiện nghiệp vụ cho phép.

**Không đưa mọi lỗi của service phụ thuộc vào liveness check.** Nếu Payment gặp lỗi mà Booking bị restart liên tục theo, hệ thống sẽ mất khả năng cô lập sự cố.

## **17. Service Restart & Recovery**

Đề xuất restart policy `unless-stopped` cho các container demo dài hạn.

Chính sách này hỗ trợ khởi động lại khi tiến trình gặp lỗi, đồng thời cho phép chủ động dừng một service để kiểm thử Circuit Breaker.

Cần lưu ý Docker health check đánh dấu container unhealthy không tự động đồng nghĩa với việc Docker Compose sẽ restart container.

### **17.1. Recovery Responsibilities**

| Thành phần      | Sau khi khởi động lại                                    |
| --------------- | -------------------------------------------------------- |
| User Service    | Khôi phục khả năng xác thực theo chính sách đã duyệt     |
| Cinema Service  | Đọc lại dữ liệu và trạng thái nghiệp vụ bền vững         |
| Booking Service | Tiếp tục xử lý expiration và reconciliation đủ điều kiện |
| Payment Service | Khôi phục khả năng truy xuất giao dịch đã lưu            |
| API Gateway     | Khôi phục routing và access control                      |
| Circuit Breaker | Khởi tạo lại trạng thái runtime theo cấu hình            |

Trạng thái Circuit Breaker mặc định là trạng thái trong bộ nhớ, không phải dữ liệu nghiệp vụ bền vững.

Việc restart service có thể làm mất lịch sử thống kê của Circuit Breaker, nhưng không được làm mất trạng thái đơn, payment attempt hoặc transaction.

# **Phần G — Resource Architecture**


### Nguồn 4.11, dòng 624–697

## **21. Observability Component Architecture**

ARCH-DGM-72 — Lightweight Observability Architecture. Các thư viện được tích hợp trong từng ứng dụng, không phải container tập trung riêng.

## **22. Logging Architecture**

Sử dụng SLF4J và Logback cho tất cả ứng dụng Spring Boot.

Log được ghi ra standard output và standard error để Docker thu thập.

### **22.1. Log Levels**

| Level | Mục đích                                                  |
| ----- | --------------------------------------------------------- |
| ERROR | Lỗi kỹ thuật nghiêm trọng, xử lý không thành công         |
| WARN  | Sự cố có thể phục hồi, dependency unavailable, bất thường |
| INFO  | Sự kiện nghiệp vụ quan trọng, lifecycle, state transition |
| DEBUG | Thông tin chi tiết phục vụ phát triển                     |

Không ghi mọi từ chối nghiệp vụ thông thường ở mức ERROR.

Ví dụ, người dùng chọn một ghế đã được giữ không đồng nghĩa với lỗi hệ thống.

### **22.2. Common Log Fields**

| Field            | Ý nghĩa                         |
| ---------------- | ------------------------------- |
| timestamp        | Thời điểm xảy ra sự kiện        |
| level            | Mức độ log                      |
| service          | Service phát sinh               |
| correlationId    | Mã liên kết yêu cầu             |
| event            | Tên sự kiện                     |
| outcome          | Kết quả xử lý                   |
| orderId          | Mã đơn nếu liên quan            |
| paymentAttemptId | Mã lần thanh toán nếu liên quan |
| transactionId    | Mã giao dịch nếu liên quan      |
| durationMs       | Thời gian xử lý nếu phù hợp     |
| errorCategory    | Nhóm lỗi kỹ thuật nếu có        |

Không bắt buộc tất cả trường phải xuất hiện trong mọi log entry.

### **22.3. Business Event Logging**

| Event ID | Event                      | Service                   |
| -------- | -------------------------- | ------------------------- |
| EVT-01   | ORDER_CREATED              | Booking                   |
| EVT-02   | SEAT_RESERVATION_REJECTED  | Booking                   |
| EVT-03   | ORDER_EXPIRED              | Booking                   |
| EVT-04   | PAYMENT_ATTEMPT_ACCEPTED   | Booking                   |
| EVT-05   | PAYMENT_RESULT_RECORDED    | Payment                   |
| EVT-06   | PAYMENT_OUTCOME_UNKNOWN    | Booking                   |
| EVT-07   | RECONCILIATION_STARTED     | Booking                   |
| EVT-08   | ORDER_CONFIRMED            | Booking                   |
| EVT-09   | TICKET_ISSUED              | Booking                   |
| EVT-10   | RECONCILIATION_DEFERRED    | Booking                   |
| EVT-11   | SHOWTIME_MUTATION_REJECTED | Cinema                    |
| EVT-12   | CIRCUIT_BREAKER_TRANSITION | Service chứa CB           |
| EVT-13   | ACCESS_DENIED              | Thành phần kiểm tra quyền |
| EVT-14   | SERVICE_STARTED            | Tất cả service            |

Đây là danh mục sự kiện log đề xuất, không phải event bus hoặc Event Sourcing.

Log không thay thế dữ liệu giao dịch bền vững trong database.

## **23. Log Retention & Rotation**

Đề xuất giới hạn log Docker ban đầu ở mức 10 MiB mỗi tệp, tối đa ba tệp cho mỗi container.

Mục đích là tránh log tăng không giới hạn làm đầy ổ đĩa trong quá trình chạy và kiểm thử.

Giới hạn này cần được điều chỉnh nếu các kịch bản kiểm thử dài làm mất log cần thiết. Các log quan trọng phục vụ báo cáo có thể được xuất riêng trước khi reset môi trường.

# **Phần I — Request Correlation Architecture**


### Nguồn 4.12, dòng 704–750

## **22. ASR Traceability Matrix**

Đây là ma trận truy xuất cấp kiến trúc dựa trên 15 Architecturally Significant Requirements đã xác định tại bước 4.1.

| ASR    | Requirement & Architecture Solution                             | Design Step    |
| ------ | --------------------------------------------------------------- | -------------- |
| ASR-01 | Bốn service độc lập<br>ADR-002, 006, 010, 064                   | 4.2–4.4, 4.11  |
| ASR-02 | Client truy cập qua Gateway<br>ADR-004, 011, 025                | 4.2, 4.6       |
| ASR-03 | Giao tiếp và sở hữu dữ liệu<br>ADR-003, 006, 012, 023, 066      | 4.3, 4.5, 4.11 |
| ASR-04 | Cô lập lỗi và phục hồi<br>ADR-013, 026–030                      | 4.6            |
| ASR-05 | Chống đặt trùng ghế<br>ADR-007; consistency design              | 4.8            |
| ASR-06 | All-or-nothing reservation<br>Local transaction design          | 4.8            |
| ASR-07 | Idempotency thanh toán<br>ADR-008, 021; payment design          | 4.9            |
| ASR-08 | Payment/expiry/cancel race<br>State transition design           | 4.8–4.9        |
| ASR-09 | Cinema–Booking consistency<br>Coordination design               | 4.8            |
| ASR-10 | UNKNOWN và recovery<br>ADR-008, 017, 022, 029, 071              | 4.9, 4.11      |
| ASR-11 | Dữ liệu lịch sử bền vững<br>ADR-009, 014, 066                   | 4.3, 4.8–4.9   |
| ASR-12 | Authentication & authorization<br>ADR-015, 025; security design | 4.7            |
| ASR-13 | Performance & timing<br>ADR-027, 028, 071                       | 4.6, 4.8–4.11  |
| ASR-14 | Hai Web Portal<br>ADR-005, 016, 065                             | 4.10           |
| ASR-15 | Deployment & observability<br>ADR-018–019, 064–072              | 4.11           |

Cả 15 ASR đều đã được phân bổ vào các bước thiết kế. Các hàng liên quan đến security, consistency, payment và frontend vẫn cần bổ sung liên kết ADR chi tiết sau khi truy xuất đầy đủ nội dung các bước tương ứng.

## **23. Technical Requirements Traceability**

| Requirement | Priority | Architecture Solution        |
| ----------- | -------- | ---------------------------- |
| TR-01       | M        | Java Spring Boot             |
| TR-02       | M        | Four Business Services       |
| TR-03       | M        | Spring Cloud Gateway         |
| TR-04       | M        | Resilience4j                 |
| TR-05       | M        | Internal REST                |
| TR-06       | M        | Database per Service         |
| TR-07       | M        | Security Architecture        |
| TR-08       | M        | Concurrency Control          |
| TR-09       | M        | Consistency & Reconciliation |
| TR-10       | M        | Error Handling & Fallback    |
| TR-11       | M        | Testing Architecture         |
| TR-12       | M        | React Web Application        |
| TR-13       | M        | Git/GitHub                   |
| TR-14       | S        | OpenAPI                      |
| TR-15       | S        | Docker Compose               |
| TR-16       | C        | Optional CI                  |

Không thay đổi mức ưu tiên TR-14–16 chỉ vì đã lựa chọn công nghệ hỗ trợ.


## Amendment DB-2026-11-26 — Approved
Decision Time under Lock (Approved tại 5.7): đối với Booking Payment Acceptance mới và RG-02, đọc thời gian database sau khi lấy đủ lock và kiểm tra cuối cùng; decision time phải nhỏ hơn deadline áp dụng (với payment: ExpiresAt và StartTime; với RG-02: StartTime). Quyết định chỉ có hiệu lực nếu transaction commit thành công; commit có thể hoàn tất sau deadline. Rollback không xác lập quyết định. Kết quả commit chưa rõ phải đối chiếu cùng ID; không suy diễn từ timeout. Replay thao tác đã xác lập không phải tiếp nhận mới. Không thay đổi cutoff tạo đơn.

DBD-140 (Approved tại 5.10): từ chối thay đổi thời lượng phim nếu còn bất kỳ suất chưa hủy và chưa kết thúc; giữ nguyên lịch sử suất đã kết thúc, không tính lại hàng loạt. Kiểm tra dưới movie lock, phối hợp với tạo/sửa suất.

Quy tắc này ưu tiên hơn cách diễn đạt cũ mâu thuẫn trong tài liệu. Đây là đồng bộ có mục tiêu, chưa phải semantic audit toàn bộ. Xem 05_database_design.md.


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


## AM-07A-10 — approved exact CBF matrix

Supersedes the earlier CBF reconstruction restriction: recovered from the explicit 07.A.4.3 approval in this conversation, not historical archive.

| ID | Observation | Classification |
|---|---|---|
| CBF-01 | Connection refused | FAILURE |
| CBF-02 | DNS/network failure | FAILURE |
| CBF-03 | Connect timeout | FAILURE |
| CBF-04 | Read/response timeout | FAILURE |
| CBF-05 | Total deadline exceeded after call starts | FAILURE |
| CBF-06 | HTTP 500/502/503/504 technical failure | FAILURE |
| CBF-07 | Malformed response/JSON decoding failure | FAILURE |
| CBF-08 | Response identity/context mismatch | FAILURE |
| CBF-09 | Valid COMPLETED/SUCCESS | SUCCESS |
| CBF-10 | Valid durable REJECTED/ABORTED | SUCCESS |
| CBF-11 | Valid payment FAILED | SUCCESS |
| CBF-12 | Valid PENDING/IN_PROGRESS | SUCCESS |
| CBF-13 | Valid business NOT_FOUND | SUCCESS |
| CBF-14 | Valid business validation/conflict | SUCCESS |
| CBF-15 | Valid protocol conflict/stale fence/ownership conflict | SUCCESS |
| CBF-16 | Valid internal authentication/authorization failure | IGNORED |
| CBF-17 | CB call not permitted | NO NEW CALL |
| CBF-18 | Budget exhausted before call | NO CALL |
| CBF-19 | Local validation/database failure outside remote call | OUTSIDE CB |

SUCCESS means contract-valid response, not business success. IGNORED excludes the sample from the sliding window; unexpected HTTP responses are contract failures. Automatic transition enabled; no synthetic probes. Effective call budget = min(call cap, remaining workflow budget minus local reserve); reserve and transport enforcement remain conditional. Nested Booking→Cinema→Booking deadline propagation is not specified; do not claim end-to-end enforcement. Gateway connect 500ms. No automatic retry or redirect.



## Delegated transport contract — supersedes earlier budget TBD
07A-DD01 — Internal HTTP header X-Workflow-Budget-Ms (required, integer 1–4000). At workflow entry establish a 4000ms monotonic deadline; each independent worker cycle starts its own budget. Before each call send floor(min(call cap, remaining minus 100ms)); do not call if nonpositive. Receiver starts a local deadline from received budget, never resets to 4000ms; caller enforces its own total deadline including transit. This is a relative budget, not a synchronized global deadline; network transit may outlive caller timeout. Missing/invalid/duplicate header: 400 SYS_INVALID_REQUEST; no admission. Gateway strips external copies. Header is transport metadata, never durable context or idempotency identity. No retry, timeout is not rollback; recovery uses existing durable operation. Runtime enforcement pending.


## Recovery metadata clarification
07A-DD02: BK14/PS03 only update unresolved rows under local lock; count saturates at 2147483647, next due from DB clock using 5/10/20/30s backoff (count after increment: 1→5, 2→10, 3→20, >=4→30). Terminal race no-op; PS03 has no observation column. No new columns.
