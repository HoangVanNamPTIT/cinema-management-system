# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 02_project_scope.md (nguồn gốc)

# Project Scope Definition — CMS-SCOPE-001

> **Trạng thái chuyển giao: Approved with Conditions.** Người dùng chốt giai đoạn 4 có điều kiện. Release Gate đầy đủ chưa đạt; nội dung chưa audit không được coi là đặc tả đã kiểm chứng. Các quyết định SIM-01-R2, SIM-02, SIM-03-R1, SIM-04, SIM-05, CR-01–03 và RG-02 đã duyệt có ưu tiên đối với quy định cũ mâu thuẫn. Nếu phát hiện mâu thuẫn ảnh hưởng thiết kế, báo cáo và xử lý trước phần việc bị ảnh hưởng; không tự thay đổi nghiệp vụ. Xem 00_project_status.md.

- Phiên bản: 1.2 (đồng bộ SRS v1.1)
- Trạng thái: Approved — phạm vi v1.0 và các hiệu chỉnh đã phê duyệt tại giai đoạn 3.
- Kế thừa quyết định DEC-01–08 trong `01_project_overview.md`.
- Các bảng chức năng và ràng buộc bên dưới giữ nội dung bản phạm vi đã trình bày; là đường cơ sở phạm vi (Scope Baseline) đã được phê duyệt.

## 1. Lựa chọn đã được người dùng xác nhận

| Mã | Quyết định |
|---|---|
| DEC-09 | Hai vai trò CUSTOMER, ADMIN |
| DEC-10 | Chỉ ghế thường |
| DEC-11 | Giữ ghế 5 phút |
| DEC-12 | Tối đa 6 ghế mỗi đơn |
| DEC-13 | Khách không tự hủy vé đã thanh toán; ADMIN hủy suất làm vé mất hiệu lực |
| DEC-14 | Không thực hiện hoàn tiền trong hệ thống |
| DEC-15 | Vé điện tử gồm mã vé và thông tin đặt vé |
| DEC-16 | Dashboard là chức năng bổ sung |

Số thành viên và thời gian thực hiện: chưa xác định. Người dùng không yêu cầu điều chỉnh khác.

## 2. Mục tiêu và actors (đã phê duyệt)

Một rạp nhiều phòng, bốn service nghiệp vụ, Java Spring Boot, API Gateway, Circuit Breaker. Mục tiêu kỹ thuật: phân chia trách nhiệm và sở hữu dữ liệu, giao tiếp liên dịch vụ, chống đặt trùng ghế, nhất quán đặt vé/thanh toán, xác thực/phân quyền, giao diện web, kiểm thử chức năng/tích hợp/chịu lỗi.

- Guest: chưa xác thực, không phải vai trò tài khoản; tra cứu phim/suất chiếu, đăng ký, đăng nhập.
- CUSTOMER: tra cứu phim/suất chiếu, hồ sơ cá nhân, chọn ghế, tạo đơn, thanh toán, hủy đơn chưa thanh toán hợp lệ, lịch sử và chi tiết đơn của mình.
- ADMIN: tra cứu phim/suất chiếu, đăng nhập, hồ sơ cá nhân, quản lý người dùng/phim/phòng/suất chiếu, theo dõi toàn bộ đơn và giao dịch. ADMIN cũng có đầy đủ vòng đời đặt vé cá nhân như CUSTOMER, kể cả xem tình trạng ghế; không thanh toán/hủy đơn cá nhân thay người khác; hủy suất là nghiệp vụ quản trị riêng. Tài khoản ADMIN được tạo sẵn khi khởi tạo. Không có STAFF riêng.

## 3. Phạm vi chức năng MoSCoW (đã phê duyệt)

M = bắt buộc; S = nên có; C = bổ sung nếu còn thời gian; W = không triển khai phiên bản hiện tại.

### 3.1 User Service

| Mã | Chức năng | Ưu tiên |
|---|---|---|
| US-01 | Đăng ký | M |
| US-02 | Đăng nhập | M |
| US-03 | Xác thực | M |
| US-04 | Phân quyền CUSTOMER/ADMIN | M |
| US-05 | Xem thông tin cá nhân | M |
| US-06 | Cập nhật thông tin cá nhân | S |
| US-07 | Xem danh sách người dùng | M |
| US-08 | Khóa/mở khóa tài khoản | S |
| US-09 | Đổi mật khẩu | S |
| US-10 | Quên/đặt lại mật khẩu | C |
| US-11 | Xác minh email | W |
| US-12 | Đăng nhập mạng xã hội | W |

Đăng ký bằng email/mật khẩu, mặc định CUSTOMER, không tự cấp ADMIN.

### 3.2 Cinema Service

| Mã | Chức năng | Ưu tiên |
|---|---|---|
| CS-01 | Thêm phim | M |
| CS-02 | Cập nhật phim | M |
| CS-03 | Ngừng hiển thị phim | M |
| CS-04 | Danh sách phim | M |
| CS-05 | Chi tiết phim | M |
| CS-06 | Tìm theo tên | M |
| CS-07 | Quản lý thể loại | M |
| CS-08 | Phim đang chiếu/sắp chiếu | M |
| CS-09 | Lọc theo thể loại | S |
| CS-10 | Trailer | C |
| CS-11 | Đánh giá/bình luận | W |
| CS-12 | Tạo phòng chiếu | M |
| CS-13 | Cập nhật phòng | M |
| CS-14 | Danh sách phòng | M |
| CS-15 | Tạo sơ đồ ghế theo hàng/cột | M |
| CS-16 | Xem sơ đồ ghế | M |
| CS-17 | Trạng thái hoạt động phòng | S |
| CS-18 | Ghế thường/VIP | W |
| CS-19 | Sơ đồ ghế kéo thả | W |
| CS-20 | Nhiều chi nhánh | W |
| CS-21 | Tạo suất chiếu | M |
| CS-22 | Cập nhật suất chiếu | M |
| CS-23 | Hủy suất chưa bắt đầu kể cả đã có đơn | M |
| CS-24 | Danh sách suất chiếu | M |
| CS-25 | Kiểm tra xung đột lịch | M |
| CS-26 | Giá vé theo suất | M |
| CS-27 | Tra cứu suất theo phim/ngày | M |
| CS-28 | Lọc lịch theo phòng | S |
| CS-29 | Lịch dạng Calendar | C |
| CS-30 | Tự động tối ưu lịch | W |
| CS-31 | Giá động | W |

### 3.3 Booking Service

| Mã | Chức năng | Ưu tiên |
|---|---|---|
| BS-01 | Xem tình trạng ghế theo suất | M |
| BS-02 | Chọn ghế cụ thể | M |
| BS-03 | Kiểm tra suất hợp lệ | M |
| BS-04 | Kiểm tra ghế khả dụng | M |
| BS-05 | Chống đặt trùng ghế | M |
| BS-06 | Giữ ghế 5 phút | M |
| BS-07 | Tính tổng tiền | M |
| BS-08 | Tạo đơn chờ thanh toán | M |
| BS-09 | Xác nhận đơn sau thanh toán | M |
| BS-10 | Hủy đơn chưa thanh toán | M |
| BS-11 | Xử lý đơn hết hạn | M |
| BS-12 | Giải phóng ghế khi hủy/hết hạn hợp lệ | M |
| BS-13 | Lịch sử đặt vé cá nhân | M |
| BS-14 | Chi tiết đơn | M |
| BS-15 | Mã vé và thông tin đặt vé | M |
| BS-16 | Admin xem danh sách đơn | M |
| BS-17 | Lọc đơn theo trạng thái | S |
| BS-18 | QR vé | W |
| BS-19 | Gửi vé email | C |
| BS-20 | Đổi ghế sau thanh toán | W |
| BS-21 | Khách tự hủy vé đã thanh toán/hoàn tiền trong hệ thống | W |
| BS-22 | Đặt đồ ăn, thức uống | W |

### 3.4 Payment Service

| Mã | Chức năng | Ưu tiên |
|---|---|---|
| PS-01 | Tiếp nhận yêu cầu thanh toán | M |
| PS-02 | Kiểm tra đơn hợp lệ | M |
| PS-03 | Kiểm tra số tiền | M |
| PS-04 | Tạo giao dịch | M |
| PS-05 | Mô phỏng thành công | M |
| PS-06 | Mô phỏng thất bại | M |
| PS-07 | Trạng thái giao dịch | M |
| PS-08 | Cung cấp kết quả cho Booking | M |
| PS-09 | Chống thanh toán thành công trùng | M |
| PS-10 | Thử lại khi đơn còn hợp lệ | M |
| PS-11 | Chi tiết giao dịch | M |
| PS-12 | Admin xem danh sách giao dịch | M |
| PS-13 | Lịch sử thanh toán khách hàng | S |
| PS-14 | Thống kê doanh thu mô phỏng | C |
| PS-15 | Cổng thanh toán ngoài | W |
| PS-16 | Hoàn tiền | W |
| PS-17 | Lưu thông tin thẻ | W |

## 4. Ràng buộc nghiệp vụ (đã phê duyệt)

| Mã | Ràng buộc |
|---|---|
| BC-01 | Một rạp |
| BC-02 | Nhiều phòng |
| BC-03 | CUSTOMER và ADMIN |
| BC-04 | Một suất tương ứng một phim và một phòng |
| BC-05 | Không chồng lấn suất trong cùng phòng |
| BC-06 | Chỉ ghế thường |
| BC-07 | Một mức giá cố định mỗi suất |
| BC-08 | Một suất mỗi đơn |
| BC-09 | 1–6 ghế mỗi đơn |
| BC-10 | Giữ ghế 5 phút |
| BC-11 | Không đặt thành công trùng ghế trong cùng suất |
| BC-12 | Chỉ xác nhận đơn khi thanh toán thành công hợp lệ |
| BC-13 | Cho hủy đơn chưa thanh toán đủ điều kiện |
| BC-14 | Giải phóng ghế khi hủy/hết hạn hợp lệ |
| BC-15 | Khách không tự hủy vé đã thanh toán; ADMIN hủy suất làm vé mất hiệu lực |
| BC-16 | Không thực hiện hoàn tiền trong hệ thống |
| BC-17 | Không đổi ghế sau thanh toán |
| BC-18 | Chỉ thanh toán mô phỏng |
| BC-19 | Tối đa một giao dịch thành công mỗi đơn |
| BC-20 | Chỉ phát hành vé sau xác nhận đơn |

Ghế theo suất: AVAILABLE → HELD → BOOKED; HELD → AVAILABLE khi hủy/hết hạn hợp lệ. Không giải phóng thiếu kiểm soát khi giao dịch có thể đã thành công. Khi chưa xác minh được kết quả, giữ PAYMENT_PROCESSING và HELD, không hủy, thử lại hoặc giải phóng. Xem DEC-30, BR-PAY-18–27 và GAP-05 trong SRS.

## 5. Luồng nghiệp vụ

Admin đăng nhập → quản lý phim/thể loại → tạo phòng/sơ đồ ghế → tạo suất/giá → kiểm tra xung đột → công bố suất → theo dõi đơn/giao dịch.

CUSTOMER hoặc ADMIN đặt vé cá nhân: đăng nhập → chọn phim/suất → chọn 1–6 ghế → kiểm tra, giữ ghế và tạo đơn chờ thanh toán → thanh toán mô phỏng. Thành công hợp lệ: xác nhận đơn, ghế BOOKED, phát hành mã vé và thông tin đặt vé. Thất bại: thử lại nếu đơn còn hợp lệ hoặc hủy; chưa rõ kết quả: kiểm tra lại, chưa xác nhận vé. Giải phóng ghế khi đủ điều kiện.

## 6. Phạm vi kỹ thuật (đã phê duyệt)

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| TR-01 | Java Spring Boot | M |
| TR-02 | 4 service độc lập | M |
| TR-03 | API Gateway | M |
| TR-04 | Circuit Breaker | M |
| TR-05 | Giao tiếp liên dịch vụ | M |
| TR-06 | Service sở hữu dữ liệu riêng | M |
| TR-07 | Xác thực/phân quyền | M |
| TR-08 | Kiểm soát đồng thời | M |
| TR-09 | Nhất quán đặt vé/thanh toán | M |
| TR-10 | Xử lý/thông báo lỗi | M |
| TR-11 | Kiểm thử chức năng/tích hợp | M |
| TR-12 | Giao diện web | M |
| TR-13 | Git/GitHub | M |
| TR-14 | Tài liệu API | S |
| TR-15 | Docker | S |
| TR-16 | CI build/test | C |

Định hướng Circuit Breaker sơ bộ: Booking → Cinema (không tạo đơn nếu không xác minh được suất); Booking → Payment (không xác nhận vé nếu chưa có kết quả hợp lệ). Hướng giao tiếp, timeout, fallback, retry, cấu hình chưa chốt. Technology Stack xem `00_project_status.md`.

## 7. Giao diện và dữ liệu demo (phạm vi giao diện đã phê duyệt; dữ liệu demo tham khảo)

Customer Portal (M): trang chủ/danh sách phim, chi tiết phim, đăng nhập/đăng ký, chọn suất, chọn ghế, xác nhận đặt vé, thanh toán mô phỏng, kết quả/vé điện tử, lịch sử/chi tiết đơn, hồ sơ cá nhân. Lịch sử thanh toán riêng (S).

Admin Portal (M): quản lý người dùng, phim, thể loại, phòng/sơ đồ ghế, suất chiếu, đơn và giao dịch. Dashboard (C): số phim, số đơn, vé bán, doanh thu mô phỏng; không phải tiêu chí MVP.

Dữ liệu demo đề xuất: 3 phòng, 40–80 ghế/phòng, 10–15 phim, 20–30 suất, 10–20 tài khoản. Không phải giới hạn hệ thống. Giá và sơ đồ ghế minh họa trước đây không phải quyết định chính thức.

## 8. Ngoài phạm vi

Nhiều chi nhánh; nhân sự/ca làm/chấm công/lương; STAFF; đăng nhập mạng xã hội/MFA; ghế VIP/đôi; kéo thả sơ đồ; tự động lập lịch; giá động; nhiều suất mỗi đơn; quá 6 ghế; đổi ghế sau thanh toán; khách tự hủy vé đã thanh toán; tiền thật/cổng thanh toán ngoài; hoàn tiền/lưu thẻ; QR/quét vé; đồ ăn/thức uống/combo; voucher/khuyến mãi; tích điểm/xếp hạng; đánh giá/bình luận; AI gợi ý; streaming; Android/iOS/Desktop App; kế toán/báo cáo tài chính chuyên sâu. Thay đổi phải được người dùng đồng ý.

## 9. Sản phẩm bàn giao (đã phê duyệt)

DEL-01 tài liệu phân tích; DEL-02 kiến trúc/stack/pattern; DEL-03 dữ liệu/ERD; DEL-04 API; DEL-05 backend 4 service và gateway; DEL-06 frontend hai portal; DEL-07 tài liệu kiểm thử; DEL-08 hướng dẫn triển khai; DEL-09 GitHub; DEL-10 báo cáo; DEL-11 slide/kịch bản demo.

## 10. Tiêu chí nghiệm thu MVP (đã phê duyệt)

- [ ] Bốn service khởi chạy độc lập.
- [ ] Client truy cập qua gateway.
- [ ] Giao tiếp thực tế liên dịch vụ.
- [ ] Circuit Breaker hoạt động khi phụ thuộc lỗi và phục hồi.
- [ ] Đăng ký, đăng nhập, phân quyền chính xác.
- [ ] Admin quản lý phim, thể loại, phòng.
- [ ] Admin tạo/quản lý suất, hủy suất có đơn, vô hiệu vé và xem danh sách cần hoàn tiền.
- [ ] Từ chối suất chồng lấn.
- [ ] Xem tình trạng ghế theo suất.
- [ ] Đặt 1–6 ghế.
- [ ] Từ chối vượt 6 ghế.
- [ ] Không giữ/đặt trùng ghế đồng thời.
- [ ] Giữ ghế 5 phút.
- [ ] Giải phóng ghế đúng quy định.
- [ ] Thanh toán thành công xác nhận đơn/phát hành vé.
- [ ] Thất bại không xác nhận sai.
- [ ] Thử lại khi đơn hợp lệ.
- [ ] Không thanh toán thành công trùng.
- [ ] Xử lý kết quả thanh toán chưa xác định.
- [ ] Customer xem lịch sử/chi tiết đơn.
- [ ] Admin theo dõi đơn/giao dịch.
- [ ] Hai portal hoạt động.
- [ ] Có mã nguồn, tài liệu, hướng dẫn chạy và kết quả kiểm thử.

## 11. Rủi ro và nội dung chưa xác định

Rủi ro cao: đặt trùng ghế, thanh toán thành công nhưng đơn chưa xác nhận, hết hạn trong khi thanh toán, thay đổi suất đã có đơn. Rủi ro trung bình–cao: lỗi service phụ thuộc. Rủi ro trung bình: 4 service vượt định hướng 2–3 ban đầu, khối lượng frontend. Chưa đánh giá nguồn lực do chưa biết thành viên/thời hạn. Booking là phần phức tạp nhất theo đánh giá tư vấn.

Các nội dung bổ trợ đã được phê duyệt cùng tài liệu v1.0: Guest, sơ đồ ghế hàng/cột, giá cố định theo suất, một suất mỗi đơn, hai portal web, chi tiết MoSCoW và tiêu chí nghiệm thu. Quy tắc thanh toán sát hạn và không sửa suất đã từng có đơn; cho phép ADMIN hủy suất chưa bắt đầu đã chốt trong SRS. Cơ chế nhất quán liên dịch vụ và stack đã được chọn tại giai đoạn 4; phiên bản thư viện cụ thể chốt tại giai đoạn 7.

## 12. Tổng hợp MoSCoW

| Service | M | S | C | W | Tổng |
|---|---:|---:|---:|---:|---:|
| US | 6 | 3 | 1 | 2 | 12 |
| CS | 20 | 3 | 2 | 6 | 31 |
| BS | 16 | 1 | 1 | 4 | 22 |
| PS | 12 | 1 | 1 | 3 | 17 |
| Tổng | 54 | 8 | 5 | 15 | 82 |

Số liệu được đếm lại từ các mã chức năng, sửa sai số thống kê trong bản trình bày trước; không thay đổi chức năng hoặc ưu tiên. Dashboard và yêu cầu kỹ thuật không tính trong bảng này. Các mục M không tương đương số API hoặc Use Case độc lập.

**Trạng thái cuối: Scope v1.1 đồng bộ SRS v1.0; không thay đổi danh mục MoSCoW.**

## 13. Đồng bộ giai đoạn 3 (REV-01, REV-02)

DEC-17–20, DEC-22–32, BRP-01–12 và GAP-05 được kế thừa từ `03_business_requirements.md`. Suất DRAFT/PUBLISHED/CANCELLED; chỉ tạo đơn trước giờ chiếu 5 phút; thời hạn giữ ghế thông thường 300 giây, ngoại lệ bảo vệ ghế khi chưa rõ thanh toán. SUCCESS hợp lệ của lần tiếp nhận trước hạn vẫn xác nhận kể cả sau giờ chiếu nếu ghế được bảo vệ. Không sửa suất đã từng có đơn; ADMIN được hủy suất chưa bắt đầu; không sửa cấu trúc ghế phòng đã từng có suất. Các quy tắc chi tiết và NFR xem SRS. ADMIN có quyền truy cập nghiệp vụ cá nhân từ hai portal theo FR-SYS-05/06. Các tiêu chí MVP giữ nguyên, mã AC-MVP-01–23 theo thứ tự mục 10.

## Quy tắc liên kết hủy suất và thanh toán (Approved: SIM-01-R2, SIM-02, CR-01–03)

ADMIN được sửa suất chưa bắt đầu, chưa hủy và chưa từng có đơn; được hủy suất chưa bắt đầu, chưa hủy kể cả đã có đơn. Không nhận đơn hoặc attempt mới sau khi Booking chặn suất. Hủy đơn cá nhân vẫn chỉ dành cho chủ sở hữu đủ điều kiện. Hủy suất là nghiệp vụ quản trị riêng.

Khi suất bị hủy: PENDING_PAYMENT → CANCELLED và giải phóng ghế; PAYMENT_PROCESSING giữ ghế và đối chiếu; FAILED → CANCELLED và giải phóng; SUCCESS → CONFIRMED, BOOKED và đúng một mã vé lịch sử không có hiệu lực. CONFIRMED giữ nguyên lịch sử và ghế BOOKED, vé mất hiệu lực; CANCELLED/EXPIRED giữ nguyên. ADMIN xem danh sách đơn CONFIRMED thuộc suất hủy, số tiền và thông tin khách hàng để hoàn tiền bên ngoài; không theo dõi đã hoàn tiền, không Refund API/Transaction/Service. Không thay đổi SUCCESS. Không hiển thị vé của suất đang bị chặn hủy là có hiệu lực.

Booking Acceptance ghi bền vững attempt và bảo vệ ghế theo Decision Time under Lock: quyết định trước deadline, transaction commit thành công, có thể commit sau deadline. Recovery được replay đúng attempt và context bất biến kể cả sau deadline hoặc khi suất bị hủy; không phải lần thanh toán mới. Payment Acceptance tạo đúng một transaction PENDING, Payment Recovery Worker hoàn tất SUCCESS/FAILED. NOT_FOUND hoặc timeout không phải FAILED; Booking query/replay cùng attempt, không giải phóng ghế hoặc tạo attempt mới khi UNKNOWN. Chỉ thử lại bằng attempt mới sau FAILED xác định nếu đơn và suất còn đủ điều kiện. Không dùng Safe Abort cho payment trong luồng replay này; không loại bỏ fencing/safe abort của coordination Cinema–Booking.

## Quy tắc hủy sát giờ chiếu

**RG-02 (Approved):** Booking phải quyết định chặn suất dưới lock trước StartTime và transaction phải commit thành công; commit có thể hoàn tất sau StartTime. Recovery tiếp tục thao tác đã xác lập kể cả sau StartTime. Nếu decision time tại hoặc sau StartTime, không tiếp nhận hủy mới; nếu chưa rõ kết quả, đối chiếu cùng operation ID, không suy diễn hoặc tự mở khóa vì timeout.


## Amendment DB-2026-11-26 — Approved
Decision Time under Lock (Approved tại 5.7): đối với Booking Payment Acceptance mới và RG-02, đọc thời gian database sau khi lấy đủ lock và kiểm tra cuối cùng; decision time phải nhỏ hơn deadline áp dụng (với payment: ExpiresAt và StartTime; với RG-02: StartTime). Quyết định chỉ có hiệu lực nếu transaction commit thành công; commit có thể hoàn tất sau deadline. Rollback không xác lập quyết định. Kết quả commit chưa rõ phải đối chiếu cùng ID; không suy diễn từ timeout. Replay thao tác đã xác lập không phải tiếp nhận mới. Không thay đổi cutoff tạo đơn.

DBD-140 (Approved tại 5.10): từ chối thay đổi thời lượng phim nếu còn bất kỳ suất chưa hủy và chưa kết thúc; giữ nguyên lịch sử suất đã kết thúc, không tính lại hàng loạt. Kiểm tra dưới movie lock, phối hợp với tạo/sửa suất.

Quy tắc này ưu tiên hơn cách diễn đạt cũ mâu thuẫn trong tài liệu. Đây là đồng bộ có mục tiêu, chưa phải semantic audit toàn bộ. Xem 05_database_design.md.
