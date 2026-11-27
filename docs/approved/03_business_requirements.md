# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 03_business_requirements.md (nguồn gốc)

# Software Requirements Specification — CMS-SRS-001

> **Trạng thái chuyển giao: Approved with Conditions.** Người dùng chốt giai đoạn 4 có điều kiện. Release Gate đầy đủ chưa đạt; nội dung chưa audit không được coi là đặc tả đã kiểm chứng. Các quyết định SIM-01-R2, SIM-02, SIM-03-R1, SIM-04, SIM-05, CR-01–03 và RG-02 đã duyệt có ưu tiên đối với quy định cũ mâu thuẫn. Nếu phát hiện mâu thuẫn ảnh hưởng thiết kế, báo cáo và xử lý trước phần việc bị ảnh hưởng; không tự thay đổi nghiệp vụ. Xem 00_project_status.md.

- Phiên bản: 1.1
- Trạng thái: Approved — người dùng phê duyệt Final Requirements Review và tổng hợp baseline.
- Dự án: Microservices-Based Cinema Management System.
- Nguồn: 01_project_overview.md, 02_project_scope.md v1.2 và các bản đặc tả 3.3–3.8 đã duyệt. Scope v1.2 đồng bộ cùng lần phát hành này.
- 8/8 bước phân tích đã duyệt. Không có thiết kế kiến trúc chi tiết, DB, API hoặc kết quả chạy test trong tài liệu này.
- Quy tắc đọc: các BR, BF và quyết định GAP-05 được duyệt sau UC/FR là điều kiện bổ sung bắt buộc cho UC/FR tương ứng; không coi mô tả cũ ít chi tiết hơn là ngoại lệ. M/S/C/W giữ nguyên; S/C chỉ áp dụng khi chức năng được triển khai.

## 1. Bối cảnh và actors
Một rạp nhiều phòng, Java Spring Boot, bốn service User, Cinema, Booking, Payment; API Gateway và Circuit Breaker. Không giao dịch tiền thật. Guest (ACT-01) chưa xác thực, không phải role; CUSTOMER (ACT-02) và ADMIN (ACT-03) là hai role. ADMIN có đầy đủ quyền đặt vé cá nhân như CUSTOMER nhưng không được thao tác thay chủ sở hữu. Phạm vi 82 chức năng (54 M, 8 S, 5 C, 15 W); 44 UC (31 M, 8 S, 5 C); 74 FR (60 M, 8 S, 6 C); 147 BR; 12 INV; 14 BF; 57 NFR (51 M, 5 S, 1 C); 23 AC-MVP. Dashboard C ngoài 44 UC. BH-01–04 không phải UC độc lập.

## **3.4. Ma trận phân quyền chính thức**

| Nghiệp vụ                    | Guest | CUSTOMER | ADMIN |
| ---------------------------- | ----- | -------- | ----- |
| Xem phim công khai           | ✓     | ✓        | ✓     |
| Xem suất chiếu công khai     | ✓     | ✓        | ✓     |
| Đăng ký                      | ✓     | —        | —     |
| Đăng nhập                    | ✓     | ✓        | ✓     |
| Quản lý hồ sơ cá nhân        | —     | ✓        | ✓     |
| Xem tình trạng ghế           | —     | ✓        | ✓     |
| Tạo đơn cá nhân              | —     | ✓        | ✓     |
| Thanh toán đơn cá nhân       | —     | ✓        | ✓     |
| Hủy đơn cá nhân đủ điều kiện | —     | ✓        | ✓     |
| Xem lịch sử cá nhân          | —     | ✓        | ✓     |
| Xem vé cá nhân               | —     | ✓        | ✓     |
| Quản lý tài khoản            | —     | —        | ✓     |
| Quản lý phim/thể loại        | —     | —        | ✓     |
| Quản lý phòng/ghế            | —     | —        | ✓     |
| Quản lý suất chiếu           | —     | —        | ✓     |
| Giám sát toàn bộ đơn         | —     | —        | ✓     |
| Giám sát toàn bộ giao dịch   | —     | —        | ✓     |
| Thanh toán thay người khác   | —     | —        | —     |
| Hủy đơn thay người khác      | —     | —        | —     |

Dấu ✓ biểu thị quyền thực hiện nghiệp vụ khi đáp ứng các điều kiện tương ứng, không làm thay đổi mức ưu tiên MoSCoW.

## 2. Decision Register

DEC-01–16: xem nguyên văn trong 01_project_overview.md và 02_project_scope.md v1.1.

| Mã     | Quyết định                                                                                          | Trạng thái |
| ------ | --------------------------------------------------------------------------------------------------- | ---------- |
| DEC-17 | Tài khoản ADMIN được tạo sẵn khi khởi tạo hệ thống                                                  | Confirmed  |
| DEC-18 | CUSTOMER và ADMIN đều được đặt vé và thanh toán                                                     | Confirmed  |
| DEC-19 | CUSTOMER và ADMIN đều được xem tình trạng ghế                                                       | Confirmed  |
| DEC-20 | ADMIN có đầy đủ quyền trong vòng đời đặt vé cá nhân như CUSTOMER và tuân thủ cùng quy tắc nghiệp vụ | Confirmed  |
| DEC-21 | Phê duyệt danh mục 44 Use Case tại bước 3.2                                                         | Approved   |

DEC-20 làm rõ DEC-18. Không xây dựng quy trình đặt vé riêng cho ADMIN, không cho phép ADMIN bỏ qua các ràng buộc đặt vé và không bổ sung nghiệp vụ đặt vé thay người khác.

| Mã quyết định | Nguồn    | Nội dung đã phê duyệt                                                     |
| ------------- | -------- | ------------------------------------------------------------------------- |
| DEC-22        | PR-01    | Một mã vé điện tử cho mỗi đơn đặt vé                                      |
| DEC-23        | PR-02    | Không sửa suất chiếu đã phát sinh đơn                                     |
| DEC-24        | PR-03    | Không sửa cấu trúc ghế khi phòng đã từng phát sinh suất chiếu             |
| DEC-25        | PR-04    | Không ẩn phim còn suất chiếu tương lai chưa xử lý                         |
| DEC-26        | PR-05    | Không bắt buộc khoảng nghỉ giữa hai suất chiếu                            |
| DEC-27        | PR-06    | Tạo đơn và giữ ghế theo nguyên tắc All-or-Nothing                         |
| DEC-28        | PR-07    | Cho phép lựa chọn kết quả thanh toán mô phỏng                             |
| DEC-29        | PR-08    | Thử lại thanh toán không gia hạn giữ ghế                                  |
| DEC-30        | PR-09    | Không giải phóng ghế, hủy đơn hoặc thử lại khi kết quả thanh toán chưa rõ |
| DEC-31        | PR-10    | Không xóa thể loại đang được sử dụng                                      |
| DEC-32        | PR-11    | Không sửa thời lượng phim nếu gây sai lệch lịch chiếu đã thiết lập        |
| DEC-33        | Bước 3.3 | Phê duyệt bản đặc tả 44 Use Case ở mức hiện tại                           |

Tất cả quyết định trên có trạng thái **Approved**.

| Mã quyết định | Nội dung                                                                                            | Trạng thái |
| ------------- | --------------------------------------------------------------------------------------------------- | ---------- |
| DEC-34        | Phê duyệt 67 Functional Requirements của bốn service                                                | Approved   |
| DEC-35        | Phê duyệt 7 Functional Requirements cấp hệ thống                                                    | Approved   |
| DEC-36        | Xác nhận các đề xuất kiểm tra dữ liệu đầu vào ở mức hiện tại, tiếp tục chuẩn hóa tại Business Rules | Confirmed  |


## **1.1. Các quyết định nghiệp vụ được phê duyệt**

Giữ nguyên các mã BRP để bảo đảm khả năng truy xuất quyết định.

| Mã     | Nội dung đã phê duyệt                          | Trạng thái |
| ------ | ---------------------------------------------- | ---------- |
| BRP-01 | Chuẩn hóa email và quy tắc khóa tài khoản      | Approved   |
| BRP-02 | Tự động phân loại phim đang chiếu và sắp chiếu | Approved   |
| BRP-03 | Quy tắc mã ghế và trạng thái phòng             | Approved   |
| BRP-04 | Quy tắc thời gian và quản lý suất chiếu        | Approved   |
| BRP-05 | Ba trạng thái công bố suất chiếu               | Approved   |
| BRP-06 | Ngừng nhận đơn mới trước giờ chiếu 5 phút      | Approved   |
| BRP-07 | Năm trạng thái đơn đặt vé                      | Approved   |
| BRP-08 | Điều kiện hết hạn và hủy đơn                   | Approved   |
| BRP-09 | Trạng thái giao dịch và kết quả UNKNOWN        | Approved   |
| BRP-10 | Chấp nhận kết quả thanh toán hợp lệ sau hạn    | Approved   |
| BRP-11 | Bảo vệ ghế và đối chiếu thanh toán chưa rõ     | Approved   |
| BRP-12 | Mã vé duy nhất và bảo toàn thông tin vé        | Approved   |

## **1.1. Quyết định nghiệp vụ đã phê duyệt**

| Mã tham chiếu     | Nội dung                                                                                                                                                             | Trạng thái |
| ----------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------- |
| BF-01–BF-14       | Danh mục 14 Business Flows                                                                                                                                           | Approved   |
| GAP-05            | Xác nhận đơn khi nhận kết quả SUCCESS hợp lệ của lần thanh toán được tiếp nhận trước hạn, kể cả khi suất đã bắt đầu hoặc kết thúc, với điều kiện ghế vẫn được bảo vệ | Approved   |
| Booking Lifecycle | Vòng đời đơn đặt vé                                                                                                                                                  | Approved   |
| Seat Lifecycle    | Vòng đời trạng thái ghế                                                                                                                                              | Approved   |
| Payment Lifecycle | Vòng đời giao dịch thanh toán                                                                                                                                        | Approved   |

GAP-05 được giải quyết ở cấp nghiệp vụ. Quyết định này phải được kế thừa khi thiết kế cơ chế đối chiếu và phục hồi thanh toán tại giai đoạn 4.

## 3. Use Case Specifications

31 đặc tả chi tiết và 13 đặc tả rút gọn. Các điều kiện bổ sung tại mục 7 là một phần của đặc tả hiện hành.

## **UC-US-01 — Đăng ký tài khoản**

| Thuộc tính     | Nội dung                               |
| -------------- | -------------------------------------- |
| Actor          | Guest                                  |
| Priority       | Must Have                              |
| Traceability   | US-01, DEC-09                          |
| Trigger        | Người dùng chọn đăng ký                |
| Preconditions  | Người dùng chưa xác thực               |
| Postconditions | Tài khoản CUSTOMER được tạo thành công |

**Main Flow**

1. Guest mở trang đăng ký.
2. Hệ thống hiển thị biểu mẫu đăng ký.
3. Guest nhập email, mật khẩu và thông tin cá nhân cần thiết.
4. Guest gửi yêu cầu đăng ký.
5. Hệ thống kiểm tra tính hợp lệ của dữ liệu.
6. Hệ thống kiểm tra email đã được sử dụng hay chưa.
7. Hệ thống tạo tài khoản với vai trò CUSTOMER.
8. Hệ thống thông báo đăng ký thành công và cho phép chuyển sang đăng nhập.

**Alternative Flow / Exception Flow**

| Mã    | Điều kiện                        | Xử lý                                           |
| ----- | -------------------------------- | ----------------------------------------------- |
| AF-01 | Email đã tồn tại                 | Thông báo và yêu cầu sử dụng email khác         |
| AF-02 | Dữ liệu không hợp lệ             | Hiển thị lỗi tương ứng                          |
| AF-03 | Người dùng hủy đăng ký           | Không tạo tài khoản                             |
| EF-01 | Hệ thống không thể tạo tài khoản | Thông báo thất bại, không tạo tài khoản dở dang |

**Business Constraints:** Không cho phép tự đăng ký với vai trò ADMIN. Không yêu cầu xác minh email trong phiên bản hiện tại.

## **UC-US-02 — Đăng nhập**

| Thuộc tính     | Nội dung                                                |
| -------------- | ------------------------------------------------------- |
| Actor          | Guest                                                   |
| Priority       | Must Have                                               |
| Traceability   | US-02, US-03, US-04                                     |
| Trigger        | Người dùng gửi yêu cầu đăng nhập                        |
| Preconditions  | Đã có tài khoản                                         |
| Postconditions | Người dùng được xác thực và có quyền truy cập tương ứng |

**Main Flow**

1. Người dùng mở trang đăng nhập.
2. Người dùng nhập email và mật khẩu.
3. Hệ thống tiếp nhận thông tin.
4. Hệ thống xác minh thông tin đăng nhập.
5. Hệ thống kiểm tra điều kiện hoạt động của tài khoản.
6. Hệ thống xác định vai trò CUSTOMER hoặc ADMIN.
7. Hệ thống xác thực người dùng thành công.
8. Người dùng được chuyển đến giao diện phù hợp với quyền hạn.

**Alternative Flow / Exception Flow**

| Mã    | Điều kiện                                    | Xử lý                         |
| ----- | -------------------------------------------- | ----------------------------- |
| AF-01 | Email hoặc mật khẩu không đúng               | Từ chối đăng nhập             |
| AF-02 | Thiếu thông tin                              | Yêu cầu bổ sung               |
| AF-03 | Tài khoản bị khóa, nếu US-08 được triển khai | Từ chối đăng nhập             |
| EF-01 | Dịch vụ xác thực gặp lỗi                     | Thông báo không thể đăng nhập |

Không xác định JWT, Session hay cơ chế lưu thông tin xác thực tại bước này. Đây là nội dung của giai đoạn 4.

## **UC-US-03 — Xem hồ sơ cá nhân**

| Thuộc tính     | Nội dung                              |
| -------------- | ------------------------------------- |
| Actor          | Customer, Admin                       |
| Priority       | Must Have                             |
| Traceability   | US-05                                 |
| Trigger        | Người dùng mở trang hồ sơ             |
| Preconditions  | Đã xác thực                           |
| Postconditions | Thông tin hồ sơ cá nhân được hiển thị |

**Main Flow**

1. Người dùng truy cập trang hồ sơ.
2. Hệ thống xác định tài khoản đang đăng nhập.
3. Hệ thống truy xuất thông tin của tài khoản.
4. Hệ thống hiển thị thông tin cá nhân.

**Alternative Flow / Exception Flow**

| Điều kiện                                    | Xử lý                         |
| -------------------------------------------- | ----------------------------- |
| Chưa xác thực hoặc xác thực không còn hợp lệ | Yêu cầu đăng nhập             |
| Tài khoản không tồn tại                      | Thông báo lỗi                 |
| Không thể truy xuất dữ liệu                  | Thông báo không thể tải hồ sơ |

Không hiển thị mật khẩu hoặc thông tin xác thực nhạy cảm.

## **UC-US-05 — Xem danh sách người dùng**

| Thuộc tính     | Nội dung                           |
| -------------- | ---------------------------------- |
| Actor          | Admin                              |
| Priority       | Must Have                          |
| Traceability   | US-07                              |
| Trigger        | Admin mở trang quản lý người dùng  |
| Preconditions  | Đã xác thực với vai trò ADMIN      |
| Postconditions | Danh sách người dùng được hiển thị |

**Main Flow**

1. Admin truy cập trang quản lý người dùng.
2. Hệ thống kiểm tra quyền ADMIN.
3. Hệ thống truy xuất danh sách tài khoản.
4. Hệ thống hiển thị danh sách và thông tin quản lý phù hợp.

**Alternative Flow / Exception Flow**

| Điều kiện             | Xử lý                                |
| --------------------- | ------------------------------------ |
| Không có quyền ADMIN  | Từ chối truy cập                     |
| Danh sách rỗng        | Hiển thị trạng thái không có dữ liệu |
| Không thể tải dữ liệu | Thông báo lỗi                        |

### **UC-CS-01 — Xem danh sách phim**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Guest, Customer, Admin               |
| Priority       | M                                    |
| Traceability   | CS-04, CS-08                         |
| Trigger        | Truy cập trang danh sách phim        |
| Preconditions  | Không yêu cầu xác thực               |
| Postconditions | Danh sách phim phù hợp được hiển thị |

**Main Flow:** Người dùng mở danh sách phim → hệ thống truy xuất phim được phép hiển thị → phân nhóm phim đang chiếu và sắp chiếu → hiển thị kết quả.

**Alternative Flow:** Không có phim phù hợp thì hiển thị danh sách rỗng.

**Exception Flow:** Không truy xuất được dữ liệu thì thông báo lỗi.

Tiêu chí xác định phim đang chiếu và sắp chiếu sẽ được thống nhất ở bước Business Rules.

### **UC-CS-02 — Xem chi tiết phim**

| Thuộc tính     | Nội dung                                 |
| -------------- | ---------------------------------------- |
| Actor          | Guest, Customer, Admin                   |
| Priority       | M                                        |
| Traceability   | CS-05                                    |
| Trigger        | Người dùng chọn một phim                 |
| Preconditions  | Phim tồn tại và người dùng được phép xem |
| Postconditions | Thông tin chi tiết phim được hiển thị    |

**Main Flow:** Chọn phim → kiểm tra khả năng truy cập → truy xuất thông tin → hiển thị chi tiết phim.

**Alternative Flow:** Phim chưa có suất chiếu thì vẫn hiển thị thông tin phim nếu được phép công bố.

**Exception Flow:** Phim không tồn tại, không được phép hiển thị hoặc không thể tải dữ liệu.

### **UC-CS-03 — Tìm kiếm phim**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Guest, Customer, Admin               |
| Priority       | M                                    |
| Traceability   | CS-06                                |
| Trigger        | Người dùng nhập từ khóa tìm kiếm     |
| Preconditions  | Không yêu cầu xác thực               |
| Postconditions | Danh sách phim phù hợp được hiển thị |

**Main Flow:** Nhập từ khóa → hệ thống tìm kiếm theo tên phim → lọc các phim được phép hiển thị → trả kết quả.

**Alternative Flow:** Không tìm thấy phim thì thông báo không có kết quả.

**Exception Flow:** Không thể thực hiện tìm kiếm thì thông báo lỗi.

### **UC-CS-05 — Thêm phim**

| Thuộc tính     | Nội dung                     |
| -------------- | ---------------------------- |
| Actor          | Admin                        |
| Priority       | M                            |
| Traceability   | CS-01                        |
| Trigger        | Admin chọn thêm phim         |
| Preconditions  | Có quyền ADMIN               |
| Postconditions | Phim mới được tạo thành công |

**Main Flow**

1. Admin mở biểu mẫu thêm phim.
2. Admin nhập thông tin phim.
3. Admin lựa chọn thể loại phù hợp.
4. Hệ thống kiểm tra tính hợp lệ của thông tin.
5. Hệ thống lưu phim.
6. Hệ thống thông báo thành công.

**Alternative Flow:** Dữ liệu thiếu hoặc không hợp lệ thì yêu cầu điều chỉnh.

**Exception Flow:** Không có quyền hoặc không thể lưu phim thì từ chối yêu cầu.

Thông tin phim dự kiến gồm tên, mô tả, thời lượng, thể loại, ngày phát hành và hình ảnh đại diện. Danh sách trường này là đề xuất nghiệp vụ, chưa phải thiết kế cơ sở dữ liệu.

### **UC-CS-06 — Cập nhật phim**

| Thuộc tính     | Nội dung                            |
| -------------- | ----------------------------------- |
| Actor          | Admin                               |
| Priority       | M                                   |
| Traceability   | CS-02                               |
| Trigger        | Admin chọn chỉnh sửa phim           |
| Preconditions  | Có quyền ADMIN; phim tồn tại        |
| Postconditions | Thông tin phim được cập nhật hợp lệ |

**Main Flow:** Chọn phim → hiển thị thông tin hiện tại → chỉnh sửa → kiểm tra dữ liệu và ràng buộc liên quan → lưu thay đổi.

**Alternative Flow:** Admin hủy thao tác thì giữ nguyên dữ liệu.

**Exception Flow:** Dữ liệu không hợp lệ, phim không tồn tại hoặc thay đổi gây xung đột nghiệp vụ thì từ chối cập nhật.

**Đề xuất:** Không cho thay đổi thời lượng phim nếu việc thay đổi làm sai lệch lịch chiếu đã được thiết lập.

### **UC-CS-07 — Ngừng hiển thị phim**

| Thuộc tính     | Nội dung                                           |
| -------------- | -------------------------------------------------- |
| Actor          | Admin                                              |
| Priority       | M                                                  |
| Traceability   | CS-03                                              |
| Trigger        | Admin yêu cầu ngừng hiển thị phim                  |
| Preconditions  | Có quyền ADMIN; phim tồn tại                       |
| Postconditions | Phim không còn xuất hiện trong danh sách công khai |

**Main Flow:** Chọn phim → kiểm tra các suất chiếu liên quan → xác nhận thao tác → ngừng hiển thị phim.

**Alternative Flow:** Admin hủy thao tác thì giữ nguyên trạng thái.

**Exception Flow:** Từ chối nếu phim vẫn có suất chiếu tương lai chưa được xử lý theo quy định.

Không xóa thông tin lịch sử phim đã phát sinh đơn đặt vé.

Quy tắc ngừng hiển thị phim đang có suất chiếu là đề xuất xử lý TBD-09, chưa được phê duyệt.

### **UC-CS-08 — Quản lý thể loại**

| Thuộc tính     | Nội dung                                               |
| -------------- | ------------------------------------------------------ |
| Actor          | Admin                                                  |
| Priority       | M                                                      |
| Traceability   | CS-07                                                  |
| Trigger        | Admin mở trang quản lý thể loại                        |
| Preconditions  | Có quyền ADMIN                                         |
| Postconditions | Thông tin thể loại được truy xuất hoặc cập nhật hợp lệ |

**Main Flow:** Admin xem danh sách thể loại → chọn thêm, sửa hoặc xóa thể loại đủ điều kiện → hệ thống kiểm tra dữ liệu → thực hiện thao tác → thông báo kết quả.

**Alternative Flow:** Tên thể loại đã tồn tại hoặc dữ liệu không hợp lệ thì yêu cầu điều chỉnh.

**Exception Flow:** Từ chối xóa thể loại đang được phim sử dụng.

Các thao tác quản lý cụ thể và quy tắc chống trùng tên thể loại là đề xuất chi tiết hóa CS-07.

### **UC-CS-10 — Tạo phòng chiếu**

| Thuộc tính     | Nội dung                                 |
| -------------- | ---------------------------------------- |
| Actor          | Admin                                    |
| Priority       | M                                        |
| Traceability   | CS-12, CS-15                             |
| Trigger        | Admin chọn tạo phòng chiếu               |
| Preconditions  | Có quyền ADMIN                           |
| Postconditions | Phòng chiếu và sơ đồ ghế hợp lệ được tạo |

**Main Flow**

1. Admin mở biểu mẫu tạo phòng chiếu.
2. Admin nhập tên phòng.
3. Admin nhập số hàng và số cột ghế.
4. Hệ thống kiểm tra thông tin phòng.
5. Hệ thống tạo sơ đồ ghế theo hàng và cột.
6. Hệ thống hiển thị sơ đồ ghế dự kiến.
7. Admin xác nhận.
8. Hệ thống lưu phòng và sơ đồ ghế.
9. Hệ thống thông báo thành công.

**Alternative Flow / Exception Flow**

| Điều kiện                        | Xử lý                                       |
| -------------------------------- | ------------------------------------------- |
| Tên phòng đã tồn tại             | Yêu cầu sử dụng tên khác                    |
| Số hàng hoặc số cột không hợp lệ | Từ chối tạo sơ đồ                           |
| Admin hủy thao tác               | Không tạo phòng                             |
| Không thể lưu phòng hoặc ghế     | Không để lại phòng được tạo thiếu sơ đồ ghế |

### **UC-CS-11 — Cập nhật phòng chiếu**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Admin                                |
| Priority       | M                                    |
| Traceability   | CS-13                                |
| Trigger        | Admin yêu cầu chỉnh sửa phòng        |
| Preconditions  | Có quyền ADMIN; phòng tồn tại        |
| Postconditions | Thông tin phòng được cập nhật hợp lệ |

**Main Flow:** Chọn phòng → chỉnh sửa thông tin → kiểm tra ràng buộc với suất chiếu → lưu thay đổi.

**Alternative Flow:** Admin hủy thao tác thì giữ nguyên thông tin.

**Exception Flow:** Từ chối thay đổi cấu trúc ghế nếu phòng đã có suất chiếu liên quan.

Đề xuất giải quyết TBD-08: chỉ cho phép thay đổi số hàng, số cột khi phòng chưa từng phát sinh suất chiếu. Cách này giúp tránh phải quản lý nhiều phiên bản sơ đồ ghế.

### **UC-CS-12 — Xem danh sách phòng**

| Thuộc tính     | Nội dung                      |
| -------------- | ----------------------------- |
| Actor          | Admin                         |
| Priority       | M                             |
| Traceability   | CS-14                         |
| Trigger        | Admin mở trang quản lý phòng  |
| Preconditions  | Có quyền ADMIN                |
| Postconditions | Danh sách phòng được hiển thị |

**Main Flow:** Kiểm tra quyền → truy xuất danh sách phòng → hiển thị thông tin phòng và sức chứa.

**Alternative Flow:** Danh sách rỗng thì hiển thị trạng thái chưa có phòng.

**Exception Flow:** Từ chối truy cập trái quyền hoặc thông báo lỗi tải dữ liệu.

### **UC-CS-13 — Xem sơ đồ ghế**

| Thuộc tính     | Nội dung                       |
| -------------- | ------------------------------ |
| Actor          | Admin                          |
| Priority       | M                              |
| Traceability   | CS-16                          |
| Trigger        | Admin chọn xem sơ đồ một phòng |
| Preconditions  | Có quyền ADMIN; phòng tồn tại  |
| Postconditions | Sơ đồ ghế vật lý được hiển thị |

**Main Flow:** Chọn phòng → truy xuất cấu trúc ghế → hiển thị các hàng, cột và mã ghế.

**Exception Flow:** Phòng không tồn tại hoặc không thể truy xuất sơ đồ ghế.

Use Case này không hiển thị trạng thái AVAILABLE, HELD, BOOKED của một suất cụ thể. Trạng thái đặt ghế thuộc UC-BS-01.

### **UC-CS-15 — Tạo suất chiếu**

Đây là Use Case trọng tâm của Cinema Service vì liên quan đến kiểm tra xung đột lịch chiếu và dữ liệu đầu vào của Booking Service.

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Admin                                |
| Priority       | M                                    |
| Traceability   | CS-21, CS-25, CS-26                  |
| Trigger        | Admin chọn tạo suất chiếu            |
| Preconditions  | Có quyền ADMIN; phim và phòng hợp lệ |
| Postconditions | Suất chiếu hợp lệ được tạo           |

**Main Flow**

1. Admin mở biểu mẫu tạo suất chiếu.
2. Admin chọn phim.
3. Admin chọn phòng chiếu.
4. Admin chọn thời gian bắt đầu.
5. Admin nhập giá vé của suất chiếu.
6. Hệ thống kiểm tra thông tin phim và phòng.
7. Hệ thống xác định thời gian kết thúc dựa trên thời lượng phim.
8. Hệ thống kiểm tra xung đột lịch trong cùng phòng.
9. Hệ thống kiểm tra tính hợp lệ của giá vé.
10. Hệ thống tạo suất chiếu.
11. Hệ thống thông báo thành công.

**Alternative Flow / Exception Flow**

| Mã    | Điều kiện                             | Xử lý                                             |
| ----- | ------------------------------------- | ------------------------------------------------- |
| AF-01 | Suất chiếu bị chồng lấn               | Từ chối và yêu cầu chọn thời gian hoặc phòng khác |
| AF-02 | Phim hoặc phòng không hợp lệ          | Yêu cầu lựa chọn lại                              |
| AF-03 | Giá vé không hợp lệ                   | Yêu cầu điều chỉnh                                |
| AF-04 | Thời gian chiếu không hợp lệ          | Từ chối tạo suất                                  |
| EF-01 | Không thể kiểm tra lịch hoặc lưu suất | Không tạo suất chiếu                              |

### **UC-CS-16 — Cập nhật suất chiếu**

| Thuộc tính     | Nội dung                        |
| -------------- | ------------------------------- |
| Actor          | Admin                           |
| Priority       | M                               |
| Traceability   | CS-22, CS-25, CS-26             |
| Trigger        | Admin chọn chỉnh sửa suất       |
| Preconditions  | Có quyền ADMIN; suất tồn tại    |
| Postconditions | Suất chiếu được cập nhật hợp lệ |

**Main Flow:** Chọn suất → kiểm tra tình trạng đơn đặt vé liên quan → chỉnh sửa thông tin → kiểm tra xung đột lịch và giá vé → lưu thay đổi.

**Alternative Flow:** Admin hủy thao tác thì giữ nguyên thông tin.

**Exception Flow:** Từ chối nếu suất đã phát sinh đơn hoặc dữ liệu cập nhật không hợp lệ.

Đề xuất xử lý TBD-02:

| Thông tin         | Chưa phát sinh đơn        | Đã phát sinh đơn |
| ----------------- | ------------------------- | ---------------- |
| Phim              | Cho phép                  | Không            |
| Phòng chiếu       | Cho phép                  | Không            |
| Thời gian bắt đầu | Cho phép                  | Không            |
| Giá vé            | Cho phép                  | Không            |
| Hủy suất          | Cho phép nếu đủ điều kiện | Cho phép nếu chưa bắt đầu |

Mọi cập nhật vẫn phải đáp ứng các ràng buộc nghiệp vụ khác. Quy định cấm sửa suất đã phát sinh đơn là đề xuất mới nhằm tránh phải xây dựng nghiệp vụ đổi vé, hoàn tiền hoặc thông báo thay đổi lịch.

### **UC-CS-17 — Hủy suất chiếu hợp lệ**

| Thuộc tính     | Nội dung                                         |
| -------------- | ------------------------------------------------ |
| Actor          | Admin                                            |
| Priority       | M                                                |
| Traceability   | CS-23                                            |
| Trigger        | Admin yêu cầu hủy suất                           |
| Preconditions  | Có quyền ADMIN; suất tồn tại, chưa bắt đầu, chưa hủy |
| Postconditions | Suất bị hủy và không còn khả dụng để đặt vé      |

**Main Flow:** Chọn suất → xác nhận hủy → chặn tạo đơn/attempt mới tại Booking → Cinema ghi CANCELLED → xử lý đơn/vé theo CR-01 → thông báo kết quả; nếu chưa hoàn tất, hiển thị đang xử lý.

**Alternative Flow:** Admin không xác nhận thì giữ nguyên suất.

**Exception Flow:** Suất đã bắt đầu hoặc đã hủy: từ chối; lỗi phối hợp: chưa báo hoàn tất, phục hồi cùng thao tác.

### **UC-CS-18 — Xem danh sách suất chiếu**

| Thuộc tính     | Nội dung                                           |
| -------------- | -------------------------------------------------- |
| Actor          | Guest, Customer, Admin                             |
| Priority       | M                                                  |
| Traceability   | CS-24                                              |
| Trigger        | Người dùng truy cập danh sách suất                 |
| Preconditions  | Không yêu cầu xác thực đối với thông tin công khai |
| Postconditions | Danh sách suất phù hợp được hiển thị               |

**Main Flow:** Người dùng mở danh sách → hệ thống xác định phạm vi thông tin được phép xem → truy xuất và hiển thị kết quả.

**Alternative Flow:** Không có suất phù hợp thì hiển thị danh sách rỗng.

**Exception Flow:** Không thể truy xuất dữ liệu thì thông báo lỗi.

Admin được xem thông tin phục vụ quản lý; Guest và Customer chỉ xem các suất được phép công bố.

### **UC-CS-19 — Tra cứu suất theo phim/ngày**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Guest, Customer, Admin               |
| Priority       | M                                    |
| Traceability   | CS-27                                |
| Trigger        | Người dùng chọn phim hoặc ngày chiếu |
| Preconditions  | Thông tin tra cứu hợp lệ             |
| Postconditions | Danh sách suất phù hợp được hiển thị |

**Main Flow:** Chọn phim và ngày → kiểm tra điều kiện tìm kiếm → truy xuất suất tương ứng → hiển thị thời gian chiếu và giá vé.

**Alternative Flow:** Không có suất phù hợp thì thông báo không có lịch chiếu.

**Exception Flow:** Điều kiện tra cứu không hợp lệ hoặc không thể tải dữ liệu.

## **UC-BS-01 — Xem tình trạng ghế theo suất**

| Thuộc tính     | Nội dung                                        |
| -------------- | ----------------------------------------------- |
| Actor          | Customer, Admin                                 |
| Priority       | M                                               |
| Traceability   | BS-01, DEC-19                                   |
| Trigger        | Người dùng chọn một suất chiếu                  |
| Preconditions  | Đã xác thực; suất chiếu tồn tại                 |
| Postconditions | Sơ đồ và tình trạng ghế theo suất được hiển thị |

**Main Flow**

1. Người dùng chọn suất chiếu.
2. Hệ thống kiểm tra thông tin suất.
3. Hệ thống xác định sơ đồ ghế tương ứng.
4. Hệ thống truy xuất tình trạng đặt ghế của suất.
5. Hệ thống hiển thị sơ đồ ghế.
6. Người dùng có thể lựa chọn các ghế khả dụng nếu suất còn được phép đặt.

**Alternative Flow / Exception Flow**

| Điều kiện                         | Xử lý                                                  |
| --------------------------------- | ------------------------------------------------------ |
| Tất cả ghế đã được giữ hoặc đặt   | Hiển thị tình trạng hiện tại, không cho chọn ghế       |
| Suất không còn được phép đặt      | Không cho tạo đơn mới                                  |
| Suất không tồn tại                | Thông báo lỗi                                          |
| Không thể xác minh tình trạng ghế | Không hiển thị ghế như đang khả dụng một cách mặc định |

## **UC-BS-02 — Tạo đơn đặt vé**

| Thuộc tính                | Nội dung                                                   |
| ------------------------- | ---------------------------------------------------------- |
| Actor                     | Customer, Admin                                            |
| Priority                  | M                                                          |
| Traceability              | BS-02–08, BC-07–11                                         |
| Trigger                   | Người dùng xác nhận các ghế đã chọn                        |
| Preconditions             | Đã xác thực; suất còn được phép đặt; chọn từ 1 đến 6 ghế   |
| Postconditions thành công | Đơn chờ thanh toán được tạo; các ghế được giữ trong 5 phút |
| Postconditions thất bại   | Không tạo đơn hợp lệ và không giữ ghế dở dang              |

**Main Flow**

1. Người dùng chọn suất chiếu.
2. Người dùng xem tình trạng ghế.
3. Người dùng chọn từ 1 đến 6 ghế khả dụng.
4. Hệ thống hiển thị thông tin đặt vé dự kiến.
5. Người dùng xác nhận tạo đơn.
6. Hệ thống kiểm tra suất chiếu còn hợp lệ.
7. Hệ thống kiểm tra danh sách ghế thuộc đúng phòng và suất.
8. Hệ thống kiểm tra số lượng ghế và khả năng đặt.
9. Hệ thống xác định giá vé chính thức.
10. Hệ thống tính tổng tiền.
11. Hệ thống giữ toàn bộ ghế được chọn và tạo đơn chờ thanh toán.
12. Hệ thống xác định thời hạn giữ ghế là 5 phút.
13. Hệ thống hiển thị thông tin đơn và cho phép thanh toán.

**Alternative Flow / Exception Flow**

| Mã    | Điều kiện                                  | Xử lý                                              |
| ----- | ------------------------------------------ | -------------------------------------------------- |
| AF-01 | Không chọn ghế                             | Yêu cầu chọn ít nhất một ghế                       |
| AF-02 | Chọn quá 6 ghế                             | Từ chối yêu cầu                                    |
| AF-03 | Có ghế không còn khả dụng                  | Từ chối toàn bộ yêu cầu và cập nhật tình trạng ghế |
| AF-04 | Suất không còn hợp lệ                      | Từ chối tạo đơn                                    |
| AF-05 | Người dùng hủy trước khi xác nhận          | Không tạo đơn                                      |
| EF-01 | Không xác minh được thông tin suất         | Không tạo đơn                                      |
| EF-02 | Không thể hoàn tất việc giữ ghế và tạo đơn | Không để lại kết quả giữ ghế dở dang               |

## **UC-BS-03 — Hủy đơn chưa thanh toán**

| Thuộc tính     | Nội dung                                      |
| -------------- | --------------------------------------------- |
| Actor          | Customer, Admin                               |
| Priority       | M                                             |
| Traceability   | BS-10, BS-12, BC-13–16                        |
| Trigger        | Người dùng yêu cầu hủy đơn                    |
| Preconditions  | Đã xác thực; sở hữu đơn; đơn đủ điều kiện hủy |
| Postconditions | Đơn bị hủy và các ghế được giải phóng hợp lệ  |

**Main Flow**

1. Người dùng mở chi tiết đơn.
2. Người dùng chọn hủy đơn.
3. Hệ thống kiểm tra quyền sở hữu.
4. Hệ thống kiểm tra trạng thái đơn.
5. Hệ thống xác minh đơn chưa thanh toán thành công và không có giao dịch chưa rõ kết quả.
6. Người dùng xác nhận hủy.
7. Hệ thống hủy đơn và giải phóng ghế.
8. Hệ thống thông báo thành công.

**Alternative Flow / Exception Flow**

| Điều kiện                         | Xử lý                        |
| --------------------------------- | ---------------------------- |
| Đơn đã thanh toán                 | Không cho hủy                |
| Đơn đã hủy                        | Hiển thị trạng thái hiện tại |
| Đơn đã hết hạn                    | Hiển thị trạng thái hết hạn  |
| Thanh toán chưa rõ kết quả        | Tạm thời không cho hủy       |
| Không sở hữu đơn                  | Từ chối yêu cầu hủy          |
| Không xác minh được điều kiện hủy | Không giải phóng ghế         |

Việc tạm thời không cho hủy khi chưa rõ kết quả thanh toán là đề xuất bảo đảm tính nhất quán, cần xác nhận cùng quy tắc xử lý thanh toán sát hạn.

## **UC-BS-04 — Xem lịch sử đặt vé cá nhân**

| Thuộc tính     | Nội dung                                         |
| -------------- | ------------------------------------------------ |
| Actor          | Customer, Admin                                  |
| Priority       | M                                                |
| Traceability   | BS-13, DEC-20                                    |
| Trigger        | Người dùng mở lịch sử đặt vé                     |
| Preconditions  | Đã xác thực                                      |
| Postconditions | Danh sách đơn của chính người dùng được hiển thị |

**Main Flow:** Xác định tài khoản → truy xuất các đơn thuộc tài khoản → hiển thị thông tin tóm tắt và trạng thái đơn.

**Alternative Flow:** Chưa từng đặt vé thì hiển thị danh sách rỗng.

**Exception Flow:** Không xác thực được người dùng hoặc không thể tải dữ liệu.

## **UC-BS-05 — Xem chi tiết đơn**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Customer, Admin                      |
| Priority       | M                                    |
| Traceability   | BS-14                                |
| Trigger        | Người dùng chọn một đơn              |
| Preconditions  | Đơn tồn tại; người dùng có quyền xem |
| Postconditions | Thông tin chi tiết đơn được hiển thị |

**Main Flow:** Chọn đơn → kiểm tra quyền truy cập → truy xuất thông tin đơn → hiển thị phim, suất, phòng, ghế, tổng tiền và trạng thái.

**Alternative Flow:** Nếu đơn đang chờ thanh toán, hiển thị thời hạn giữ ghế và các thao tác còn được phép thực hiện.

**Exception Flow:** Đơn không tồn tại, truy cập trái quyền hoặc không thể tải dữ liệu.

Customer chỉ xem đơn của mình. Admin có thể xem chi tiết đơn của người khác phục vụ quản lý nhưng không được hủy hoặc thanh toán thay.

## **UC-BS-06 — Xem vé điện tử**

| Thuộc tính     | Nội dung                                 |
| -------------- | ---------------------------------------- |
| Actor          | Customer, Admin                          |
| Priority       | M                                        |
| Traceability   | BS-15, DEC-15, BC-20                     |
| Trigger        | Người dùng chọn xem vé                   |
| Preconditions  | Đã xác thực; sở hữu đơn; đơn đã xác nhận |
| Postconditions | Vé điện tử được hiển thị                 |

**Main Flow**

1. Người dùng chọn đơn đã xác nhận.
2. Hệ thống kiểm tra quyền truy cập.
3. Hệ thống kiểm tra trạng thái đơn.
4. Hệ thống truy xuất thông tin vé.
5. Hệ thống hiển thị vé điện tử.

**Alternative Flow:** Đơn chưa được xác nhận thì hiển thị thông báo vé chưa được phát hành.

**Exception Flow:** Không có quyền xem hoặc không thể truy xuất vé.

CINEMA · E-TICKET

DEMO

## **UC-BS-07 — Xem danh sách toàn bộ đơn**

| Thuộc tính     | Nội dung                                  |
| -------------- | ----------------------------------------- |
| Actor          | Admin                                     |
| Priority       | M                                         |
| Traceability   | BS-16                                     |
| Trigger        | Admin mở trang quản lý đơn                |
| Preconditions  | Có quyền ADMIN                            |
| Postconditions | Danh sách đơn toàn hệ thống được hiển thị |

**Main Flow:** Kiểm tra quyền ADMIN → truy xuất danh sách đơn → hiển thị thông tin người đặt, suất chiếu, số ghế, tổng tiền và trạng thái.

**Alternative Flow:** Không có đơn thì hiển thị danh sách rỗng.

**Exception Flow:** Từ chối truy cập trái quyền hoặc thông báo lỗi tải dữ liệu.

## **UC-PS-01 — Thanh toán đơn đặt vé**

| Thuộc tính                | Nội dung                                                            |
| ------------------------- | ------------------------------------------------------------------- |
| Actor                     | Customer, Admin                                                     |
| Priority                  | M                                                                   |
| Traceability              | PS-01–09, BS-09, BC-12, BC-18–20                                    |
| Trigger                   | Người dùng xác nhận thanh toán                                      |
| Preconditions             | Đã xác thực; sở hữu đơn; đơn còn đủ điều kiện thanh toán            |
| Postconditions thành công | Giao dịch thành công hợp lệ, đơn được xác nhận và vé được phát hành |
| Postconditions thất bại   | Không xác nhận đơn hoặc phát hành vé sai                            |

**Main Flow**

1. Người dùng mở đơn đang chờ thanh toán.
2. Hệ thống hiển thị thông tin đơn và số tiền cần thanh toán.
3. Người dùng lựa chọn kết quả thanh toán mô phỏng.
4. Người dùng xác nhận thanh toán.
5. Hệ thống kiểm tra quyền sở hữu đơn.
6. Hệ thống kiểm tra trạng thái và thời hạn của đơn.
7. Hệ thống xác minh số tiền cần thanh toán.
8. Hệ thống kiểm tra đơn chưa có giao dịch thành công và không có giao dịch đang chờ xác định kết quả.
9. Hệ thống tạo giao dịch thanh toán.
10. Hệ thống thực hiện thanh toán mô phỏng.
11. Hệ thống ghi nhận kết quả thành công.
12. Kết quả thanh toán hợp lệ được cung cấp cho nghiệp vụ Booking.
13. Hệ thống xác nhận đơn và chuyển các ghế tương ứng sang BOOKED.
14. Hệ thống phát hành vé điện tử.
15. Hệ thống hiển thị kết quả thành công.

**Alternative Flow / Exception Flow**

| Mã    | Điều kiện                                         | Xử lý                                                             |
| ----- | ------------------------------------------------- | ----------------------------------------------------------------- |
| AF-01 | Thanh toán mô phỏng thất bại                      | Ghi nhận thất bại; cho phép thử lại nếu đơn còn hợp lệ            |
| AF-02 | Đơn đã hết hạn                                    | Từ chối bắt đầu giao dịch mới                                     |
| AF-03 | Đơn đã thanh toán                                 | Không tạo thêm giao dịch thành công                               |
| AF-04 | Số tiền không hợp lệ                              | Từ chối thanh toán                                                |
| AF-05 | Không sở hữu đơn                                  | Từ chối yêu cầu                                                   |
| AF-06 | Có giao dịch chưa rõ kết quả                      | Không bắt đầu giao dịch mới                                       |
| EF-01 | Không thể xác minh đơn                            | Không thực hiện thanh toán                                        |
| EF-02 | Không xác định được kết quả giao dịch             | Chưa xác nhận vé; cần kiểm tra lại kết quả                        |
| EF-03 | Giao dịch thành công nhưng chưa xác nhận được đơn | Giữ kết quả thanh toán; tiếp tục đối chiếu để xác nhận đơn hợp lệ |

## **UC-PS-02 — Thử lại thanh toán**

| Thuộc tính     | Nội dung                                                         |
| -------------- | ---------------------------------------------------------------- |
| Actor          | Customer, Admin                                                  |
| Priority       | M                                                                |
| Traceability   | PS-10                                                            |
| Trigger        | Người dùng chọn thử lại                                          |
| Preconditions  | Sở hữu đơn; đơn còn hợp lệ; giao dịch trước đã thất bại xác định |
| Postconditions | Một lần thanh toán mới được thực hiện hợp lệ                     |

**Main Flow**

1. Người dùng xem kết quả thanh toán thất bại.
2. Người dùng chọn thử lại.
3. Hệ thống kiểm tra thời hạn và trạng thái đơn.
4. Hệ thống kiểm tra các giao dịch trước đó.
5. Hệ thống xác minh không có giao dịch thành công hoặc chưa rõ kết quả.
6. Hệ thống thực hiện lại UC-PS-01 với giao dịch mới.

**Alternative Flow / Exception Flow**

| Điều kiện                         | Xử lý                     |
| --------------------------------- | ------------------------- |
| Đơn đã hết hạn                    | Từ chối thử lại           |
| Đơn đã hủy                        | Từ chối thử lại           |
| Đơn đã thanh toán                 | Hiển thị kết quả hiện tại |
| Giao dịch trước chưa rõ kết quả   | Yêu cầu xác minh trước    |
| Không thể kiểm tra trạng thái đơn | Không tạo giao dịch mới   |

Thử lại thanh toán không làm gia hạn thời gian giữ ghế 5 phút. Đây là đề xuất để tránh việc giữ ghế vô thời hạn bằng nhiều lần thanh toán thất bại.

## **UC-PS-03 — Xem chi tiết giao dịch**

| Thuộc tính     | Nội dung                            |
| -------------- | ----------------------------------- |
| Actor          | Customer, Admin                     |
| Priority       | M                                   |
| Traceability   | PS-11                               |
| Trigger        | Người dùng chọn xem giao dịch       |
| Preconditions  | Đã xác thực; có quyền xem giao dịch |
| Postconditions | Thông tin giao dịch được hiển thị   |

**Main Flow:** Chọn giao dịch → kiểm tra quyền truy cập → truy xuất thông tin → hiển thị mã giao dịch, mã đơn, số tiền, thời gian và kết quả.

**Alternative Flow:** Nếu chưa xác định kết quả thì hiển thị thông tin đang chờ xác minh.

**Exception Flow:** Giao dịch không tồn tại, truy cập trái quyền hoặc không thể tải dữ liệu.

## **UC-PS-04 — Xem toàn bộ giao dịch**

| Thuộc tính     | Nội dung                                        |
| -------------- | ----------------------------------------------- |
| Actor          | Admin                                           |
| Priority       | M                                               |
| Traceability   | PS-12                                           |
| Trigger        | Admin mở trang quản lý giao dịch                |
| Preconditions  | Có quyền ADMIN                                  |
| Postconditions | Danh sách giao dịch toàn hệ thống được hiển thị |

**Main Flow:** Kiểm tra quyền → truy xuất giao dịch → hiển thị thông tin đơn liên quan, số tiền, thời gian và kết quả giao dịch.

**Alternative Flow:** Chưa có giao dịch thì hiển thị danh sách rỗng.

**Exception Flow:** Từ chối truy cập trái quyền hoặc thông báo lỗi tải dữ liệu.

## **Các Use Case bổ trợ của User Service**

| Mã       | Use Case               | Điều kiện và kết quả chính                                             | Ưu tiên |
| -------- | ---------------------- | ---------------------------------------------------------------------- | ------- |
| UC-US-04 | Cập nhật hồ sơ         | Người dùng đã xác thực, cập nhật thông tin được phép của chính mình    | S       |
| UC-US-06 | Khóa/mở khóa tài khoản | Admin thay đổi trạng thái hoạt động của tài khoản đủ điều kiện         | S       |
| UC-US-07 | Đổi mật khẩu           | Người dùng xác minh mật khẩu hiện tại và thiết lập mật khẩu mới hợp lệ | S       |
| UC-US-08 | Khôi phục mật khẩu     | Guest xác minh quyền sở hữu tài khoản trước khi đặt lại mật khẩu       | C       |

Cơ chế khôi phục mật khẩu và các trường thông tin hồ sơ cụ thể chưa được chốt. Không đưa xác minh email bắt buộc khi đăng ký vào phạm vi.

### **Use Case bổ trợ — Movie Management**

| Mã       | Use Case               | Mô tả                                                       | Ưu tiên |
| -------- | ---------------------- | ----------------------------------------------------------- | ------- |
| UC-CS-04 | Lọc phim theo thể loại | Người dùng chọn thể loại và xem danh sách phim tương ứng    | S       |
| UC-CS-09 | Xem trailer            | Người dùng xem trailer nếu phim có thông tin trailer hợp lệ | C       |

### **Use Case bổ trợ — Auditorium Management**

| Mã       | Use Case                  | Mô tả                                                                                          | Ưu tiên |
| -------- | ------------------------- | ---------------------------------------------------------------------------------------------- | ------- |
| UC-CS-14 | Thay đổi trạng thái phòng | Admin thay đổi trạng thái hoạt động của phòng nếu không ảnh hưởng đến các suất chiếu liên quan | S       |

### **Use Case bổ trợ — Showtime Management**

| Mã       | Use Case               | Mô tả                                         | Ưu tiên |
| -------- | ---------------------- | --------------------------------------------- | ------- |
| UC-CS-20 | Lọc lịch theo phòng    | Admin xem các suất chiếu của phòng được chọn  | S       |
| UC-CS-21 | Xem lịch dạng Calendar | Admin xem lịch chiếu dưới dạng lịch trực quan | C       |

### **Use Case bổ trợ — Booking Service**

| Mã       | Use Case                | Mô tả                                                    | Ưu tiên |
| -------- | ----------------------- | -------------------------------------------------------- | ------- |
| UC-BS-08 | Lọc đơn theo trạng thái | Admin xem các đơn thuộc trạng thái được lựa chọn         | S       |
| UC-BS-09 | Nhận vé qua email       | Người sở hữu đơn đã xác nhận nhận thông tin vé qua email | C       |

### **Use Case bổ trợ — Payment Service**

| Mã       | Use Case                       | Mô tả                                                      | Ưu tiên |
| -------- | ------------------------------ | ---------------------------------------------------------- | ------- |
| UC-PS-05 | Xem lịch sử thanh toán cá nhân | Người dùng xem các giao dịch thuộc đơn của mình            | S       |
| UC-PS-06 | Thống kê doanh thu mô phỏng    | Admin xem tổng giá trị các giao dịch thanh toán thành công | C       |

# **7. Đặc tả các hành vi nghiệp vụ tự động**

Ngoài 44 Use Case cấp mục tiêu người dùng, cần đặc tả những hành vi tự động bắt buộc của hệ thống.

Các mã BH (Business Behavior) dưới đây được phê duyệt để quản lý những hành vi không có tác nhân người dùng trực tiếp. Chúng không làm tăng số lượng Use Case đã phê duyệt.

## **BH-01 — Xác nhận đơn sau thanh toán**

| Thuộc tính   | Nội dung                                                        |
| ------------ | --------------------------------------------------------------- |
| Traceability | BS-09, BS-15, PS-08                                             |
| Trigger      | Có kết quả thanh toán thành công hợp lệ                         |
| Điều kiện    | Giao dịch thuộc đúng đơn, đúng số tiền và đủ điều kiện xác nhận |
| Kết quả      | Đơn được xác nhận, ghế BOOKED, vé điện tử được phát hành        |

Nếu kết quả thanh toán thành công được tiếp nhận nhiều lần, hệ thống không được tạo nhiều lần xác nhận hoặc phát hành nhiều mã vé cho cùng đơn.

## **BH-02 — Xử lý đơn hết hạn**

| Thuộc tính   | Nội dung                                       |
| ------------ | ---------------------------------------------- |
| Traceability | BS-11, BS-12, BC-10, BC-14                     |
| Trigger      | Đơn đạt thời hạn giữ ghế                       |
| Điều kiện    | Đơn chưa được xác nhận và đủ điều kiện hết hạn |
| Kết quả      | Đơn hết hạn, ghế được giải phóng nếu an toàn   |

Không được tự động giải phóng ghế nếu giao dịch có khả năng đã thanh toán thành công nhưng kết quả chưa được xác minh.

## **BH-03 — Giải phóng ghế**

| Thuộc tính   | Nội dung                                                                    |
| ------------ | --------------------------------------------------------------------------- |
| Traceability | BS-12, BC-14                                                                |
| Trigger      | Đơn bị hủy hoặc hết hạn hợp lệ                                              |
| Điều kiện    | Không có giao dịch thành công hoặc chưa rõ kết quả có thể ảnh hưởng đến đơn |
| Kết quả      | Các ghế đang giữ bởi đơn trở về AVAILABLE                                   |

Không giải phóng ghế đã BOOKED của đơn xác nhận thành công.

## **BH-04 — Đối chiếu kết quả thanh toán chưa xác định**

| Thuộc tính   | Nội dung                                                                          |
| ------------ | --------------------------------------------------------------------------------- |
| Traceability | PS-07–09, BS-09, TR-09                                                            |
| Trigger      | Kết quả thanh toán chưa xác định hoặc đơn chưa đồng bộ với kết quả thành công     |
| Điều kiện    | Có đơn hoặc giao dịch cần xác minh                                                |
| Kết quả      | Khôi phục trạng thái nghiệp vụ phù hợp với kết quả thanh toán thực tế đã ghi nhận |

Đây là hành vi bổ trợ cần thiết để đáp ứng tiêu chí nghiệm thu MVP về xử lý kết quả thanh toán chưa xác định, không phải một chức năng mới ngoài phạm vi.

## 4. Functional Requirements — Approved

### US

| ID | Tên | Đặc tả | Ưu tiên | Tiêu chí nghiệm thu |
| --- | --- | --- | --- | --- |
| FR-US-01 | Đăng ký tài khoản | Hệ thống phải cho phép Guest đăng ký bằng email, mật khẩu và thông tin cá nhân cần thiết. Email không được trùng với tài khoản hiện có. Tài khoản mới mặc định là CUSTOMER. | M | Đăng ký hợp lệ tạo đúng một tài khoản CUSTOMER; email trùng hoặc dữ liệu không hợp lệ bị từ chối; không thể tự cấp quyền ADMIN. |
| FR-US-02 | Đăng nhập | Hệ thống phải xác minh email, mật khẩu và điều kiện hoạt động của tài khoản trước khi cho phép đăng nhập. | M | Thông tin hợp lệ cho phép đăng nhập; thông tin sai bị từ chối. |
| FR-US-03 | Xác thực người dùng | Hệ thống phải xác định danh tính người dùng khi truy cập chức năng yêu cầu xác thực và từ chối yêu cầu không hợp lệ. | M | Yêu cầu chưa xác thực hoặc xác thực không còn hợp lệ không thể thực hiện chức năng được bảo vệ. |
| FR-US-04 | Phân quyền | Hệ thống phải kiểm tra quyền CUSTOMER hoặc ADMIN và quyền sở hữu tài nguyên đối với từng nghiệp vụ được bảo vệ. | M | CUSTOMER không thể thực hiện chức năng quản trị; người dùng không thể sửa hoặc giao dịch trên đơn của người khác. |
| FR-US-05 | Xem hồ sơ cá nhân | Hệ thống phải cho phép người dùng đã xác thực xem thông tin tài khoản của chính mình, không bao gồm dữ liệu xác thực nhạy cảm. | M | Người dùng xem được hồ sơ của mình; không trả về mật khẩu. |
| FR-US-06 | Cập nhật hồ sơ | Người dùng được sửa các thông tin cá nhân cho phép, không được tự thay đổi vai trò. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-US-07 | Xem danh sách người dùng | Hệ thống phải cho phép ADMIN truy xuất danh sách tài khoản phục vụ quản lý. | M | ADMIN xem được danh sách người dùng; CUSTOMER và Guest bị từ chối. |
| FR-US-08 | Khóa/mở khóa tài khoản | ADMIN được thay đổi trạng thái tài khoản đủ điều kiện. Tài khoản bị khóa không được đăng nhập hoặc tiếp tục sử dụng chức năng được bảo vệ. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-US-09 | Đổi mật khẩu | Người dùng phải xác minh mật khẩu hiện tại trước khi thiết lập mật khẩu mới hợp lệ. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-US-10 | Khôi phục mật khẩu | Người dùng phải chứng minh quyền sở hữu tài khoản trước khi được đặt lại mật khẩu. | C | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |

### CS

| ID | Tên | Đặc tả | Ưu tiên | Tiêu chí nghiệm thu |
| --- | --- | --- | --- | --- |
| FR-CS-01 | Thêm phim | Hệ thống phải cho phép ADMIN tạo phim mới với thông tin hợp lệ và thể loại tồn tại. | M | Phim hợp lệ được tạo thành công; dữ liệu không hợp lệ hoặc truy cập trái quyền bị từ chối. |
| FR-CS-02 | Cập nhật phim | Hệ thống phải cho phép ADMIN sửa thông tin phim, nhưng không được làm sai lệch lịch chiếu đã thiết lập. | M | Thay đổi hợp lệ được lưu; thay đổi thời lượng gây sai lệch lịch chiếu bị từ chối. |
| FR-CS-03 | Ngừng hiển thị phim | Hệ thống phải cho phép ADMIN ngừng công bố phim đủ điều kiện, không làm mất thông tin lịch sử đặt vé. | M | Phim đủ điều kiện không còn xuất hiện trong danh sách công khai; phim còn suất tương lai chưa xử lý không được ẩn. |
| FR-CS-04 | Danh sách phim | Hệ thống phải cung cấp danh sách phim phù hợp với quyền truy cập của người dùng. | M | Guest và Customer xem được phim công khai; ADMIN truy xuất được thông tin cần thiết để quản lý. |
| FR-CS-05 | Chi tiết phim | Hệ thống phải cung cấp thông tin chi tiết của phim tồn tại và được phép truy cập. | M | Hiển thị đúng phim được chọn; không trả về phim trái quyền truy cập. |
| FR-CS-06 | Tìm kiếm phim | Hệ thống phải hỗ trợ tìm kiếm phim theo tên. | M | Trả về phim phù hợp với từ khóa; không có kết quả thì hiển thị danh sách rỗng. |
| FR-CS-07 | Quản lý thể loại | Hệ thống phải cho phép ADMIN xem, thêm, sửa và xóa thể loại đủ điều kiện. | M | Quản lý được thể loại; không xóa thể loại đang được phim sử dụng. |
| FR-CS-08 | Phân loại phim | Hệ thống phải phân biệt và hiển thị phim đang chiếu, phim sắp chiếu theo quy tắc nghiệp vụ được thống nhất. | M | Phim được phân nhóm đúng theo quy tắc đang chiếu/sắp chiếu sẽ được chốt tại bước 3.5. |
| FR-CS-09 | Lọc phim theo thể loại | Hiển thị danh sách phim thuộc thể loại được chọn. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-CS-10 | Trailer phim | Hiển thị trailer nếu phim có thông tin trailer hợp lệ. | C | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-CS-12 | Tạo phòng chiếu | Hệ thống phải cho phép ADMIN tạo phòng chiếu với thông tin và cấu hình ghế hợp lệ. | M | Phòng và sơ đồ ghế được tạo đầy đủ; không tồn tại phòng tạo dở dang do lỗi tạo ghế. |
| FR-CS-13 | Cập nhật phòng | Hệ thống phải cho phép ADMIN cập nhật thông tin phòng, nhưng không được thay đổi cấu trúc ghế nếu phòng đã từng phát sinh suất chiếu. | M | Thay đổi hợp lệ được lưu; sửa cấu trúc ghế của phòng đã từng có suất bị từ chối. |
| FR-CS-14 | Danh sách phòng | Hệ thống phải cung cấp danh sách phòng chiếu cho ADMIN. | M | ADMIN xem được danh sách phòng và thông tin sức chứa. |
| FR-CS-15 | Tạo sơ đồ ghế | Hệ thống phải tạo sơ đồ ghế theo số hàng và số cột, chỉ sử dụng ghế thường và bảo đảm mỗi ghế có định danh riêng trong phòng. | M | Phòng có R hàng và C cột phải tạo đúng R × C ghế, không trùng mã ghế trong phòng. |
| FR-CS-16 | Xem sơ đồ ghế | Hệ thống phải cung cấp sơ đồ ghế vật lý của phòng được chọn. | M | Hiển thị đúng cấu trúc ghế của phòng được chọn. |
| FR-CS-17 | Trạng thái hoạt động phòng | ADMIN được thay đổi trạng thái hoạt động của phòng nếu không ảnh hưởng đến các suất chiếu liên quan. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-CS-21 | Tạo suất chiếu | Hệ thống phải cho phép ADMIN tạo suất chiếu cho một phim và một phòng hợp lệ tại thời gian xác định. | M | Suất có phim, phòng, thời gian và giá hợp lệ được tạo thành công. |
| FR-CS-22 | Cập nhật suất chiếu | Hệ thống phải cho phép cập nhật suất chưa phát sinh đơn và kiểm tra lại toàn bộ điều kiện liên quan. | M | Suất chưa có đơn được cập nhật nếu hợp lệ; suất đã từng phát sinh đơn không được sửa. |
| FR-CS-23 | Hủy suất chiếu | Hệ thống phải cho phép ADMIN hủy suất chưa bắt đầu kể cả đã có đơn; chặn đơn/attempt mới, xử lý đơn và vô hiệu vé theo CR-01. | M | Suất đủ điều kiện được hủy kể cả có đơn; vé mất hiệu lực và ADMIN xem được danh sách cần hoàn tiền. |
| FR-CS-24 | Danh sách suất chiếu | Hệ thống phải cung cấp danh sách suất phù hợp với quyền truy cập của người dùng. | M | Người dùng xem được các suất thuộc phạm vi quyền hạn của mình. |
| FR-CS-25 | Kiểm tra xung đột lịch | Hệ thống phải ngăn các suất chiếu có thời gian chồng lấn trong cùng phòng. | M | Suất chồng lấn cùng phòng bị từ chối, kể cả khi có nhiều yêu cầu tạo hoặc cập nhật đồng thời. |
| FR-CS-26 | Quản lý giá vé | Hệ thống phải cho phép ADMIN xác định một mức giá cố định cho mỗi suất chiếu. | M | Các ghế thường thuộc cùng suất sử dụng chung một mức giá. |
| FR-CS-27 | Tra cứu suất chiếu | Hệ thống phải hỗ trợ tra cứu suất chiếu theo phim và ngày chiếu. | M | Kết quả tra cứu phù hợp với phim và ngày được chọn. |
| FR-CS-28 | Lọc lịch theo phòng | ADMIN xem các suất thuộc phòng được chọn. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-CS-29 | Lịch dạng Calendar | ADMIN xem lịch chiếu dưới dạng lịch trực quan. | C | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |

### BS

| ID | Tên | Đặc tả | Ưu tiên | Tiêu chí nghiệm thu |
| --- | --- | --- | --- | --- |
| FR-BS-01 | Xem tình trạng ghế | Hệ thống phải cung cấp tình trạng ghế theo từng suất chiếu cho CUSTOMER và ADMIN. | M | Hiển thị đúng trạng thái ghế của suất được chọn; không mặc định ghế khả dụng khi không xác minh được dữ liệu. |
| FR-BS-02 | Chọn ghế | Hệ thống phải cho phép người dùng lựa chọn từ 1 đến 6 ghế cụ thể trong cùng một suất. | M | Chấp nhận 1–6 ghế; từ chối yêu cầu có 0 hoặc hơn 6 ghế. |
| FR-BS-03 | Kiểm tra suất | Hệ thống phải xác minh suất tồn tại và còn đủ điều kiện đặt vé trước khi tạo đơn. | M | Từ chối tạo đơn nếu suất không hợp lệ hoặc không thể xác minh. |
| FR-BS-04 | Kiểm tra ghế | Hệ thống phải xác minh tất cả ghế được chọn thuộc đúng phòng chiếu, không trùng nhau trong yêu cầu và còn khả dụng. | M | Từ chối ghế không thuộc phòng, ghế trùng trong yêu cầu hoặc ghế không khả dụng. |
| FR-BS-05 | Chống đặt trùng | Hệ thống phải bảo đảm một ghế trong cùng suất không được đồng thời giữ hoặc đặt thành công cho nhiều đơn. | M | Nhiều yêu cầu đồng thời cho cùng ghế không thể cùng thành công. |
| FR-BS-06 | Giữ ghế | Hệ thống phải giữ các ghế được chọn trong 5 phút kể từ khi tạo đơn thành công, ngoại trừ trường hợp cần bảo vệ ghế theo DEC-30. | M | Ghế được giữ với thời hạn thông thường đúng 5 phút kể từ khi tạo đơn thành công. |
| FR-BS-07 | Tính tổng tiền | Hệ thống phải tính tổng tiền dựa trên số lượng ghế và giá vé chính thức của suất. | M | Tổng tiền được xác định từ giá vé chính thức, không phụ thuộc giá do người dùng tự cung cấp. |
| FR-BS-08 | Tạo đơn | Hệ thống phải tạo đơn chờ thanh toán và giữ toàn bộ ghế theo nguyên tắc All-or-Nothing. | M | Tạo thành công toàn bộ đơn và ghế hoặc không tạo đơn, không giữ ghế dở dang. |
| FR-BS-09 | Xác nhận đơn | Hệ thống phải xác nhận đơn khi nhận được kết quả thanh toán thành công hợp lệ và chuyển ghế sang BOOKED. | M | Chỉ kết quả thanh toán thành công hợp lệ mới xác nhận được đơn; xử lý lặp kết quả không tạo thêm vé. |
| FR-BS-10 | Hủy đơn | Hệ thống phải cho phép chủ sở hữu hủy đơn chưa thanh toán đủ điều kiện. | M | Chủ sở hữu hủy được đơn đủ điều kiện; đơn đã thanh toán hoặc chưa rõ kết quả không được hủy. |
| FR-BS-11 | Xử lý hết hạn | Hệ thống phải xác định và xử lý các đơn đã hết thời hạn giữ ghế theo quy tắc nghiệp vụ. | M | Đơn hết hạn không được bắt đầu giao dịch thanh toán mới. |
| FR-BS-12 | Giải phóng ghế | Hệ thống phải giải phóng ghế thuộc đơn bị hủy hoặc hết hạn hợp lệ, không giải phóng ghế khi kết quả thanh toán chưa rõ hoặc đã thành công. | M | Ghế được giải phóng đúng điều kiện; không giải phóng ghế BOOKED hoặc ghế đang cần bảo vệ do thanh toán chưa rõ. |
| FR-BS-13 | Lịch sử đặt vé | Hệ thống phải cho phép người dùng xem danh sách đơn của chính mình. | M | Người dùng xem được các đơn thuộc tài khoản của mình. |
| FR-BS-14 | Chi tiết đơn | Hệ thống phải cung cấp chi tiết đơn cho chủ sở hữu hoặc ADMIN có quyền giám sát. | M | Chi tiết đơn chính xác và được kiểm tra quyền truy cập. |
| FR-BS-15 | Vé điện tử | Hệ thống phải phát hành một mã vé điện tử cho mỗi đơn đã xác nhận, bao gồm thông tin của toàn bộ ghế trong đơn. | M | Mỗi đơn xác nhận có một mã vé; đơn chưa xác nhận hoặc suất bị hủy/chặn hủy không có vé hợp lệ. |
| FR-BS-16 | Quản lý đơn | Hệ thống phải cho phép ADMIN xem danh sách đơn đặt vé toàn hệ thống. | M | ADMIN xem được danh sách toàn bộ đơn; người không có quyền bị từ chối. |
| FR-BS-17 | Lọc đơn theo trạng thái | ADMIN được lọc danh sách đơn theo trạng thái nghiệp vụ. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-BS-19 | Gửi vé qua email | Hệ thống gửi thông tin vé điện tử cho chủ sở hữu sau khi đơn được xác nhận. | C | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |

### PS

| ID | Tên | Đặc tả | Ưu tiên | Tiêu chí nghiệm thu |
| --- | --- | --- | --- | --- |
| FR-PS-01 | Tiếp nhận thanh toán | Hệ thống phải cho phép chủ sở hữu gửi yêu cầu thanh toán cho đơn của mình. | M | Chủ sở hữu gửi được yêu cầu thanh toán; yêu cầu thanh toán thay tài khoản khác bị từ chối. |
| FR-PS-02 | Kiểm tra đơn | Hệ thống phải xác minh đơn tồn tại, đúng chủ sở hữu và còn đủ điều kiện thanh toán. | M | Đơn đã hủy, hết hạn hoặc không đủ điều kiện không được bắt đầu giao dịch mới. |
| FR-PS-03 | Kiểm tra số tiền | Hệ thống phải xác minh số tiền giao dịch khớp với tổng tiền chính thức của đơn. | M | Số tiền không khớp với tổng tiền chính thức bị từ chối. |
| FR-PS-04 | Tạo giao dịch | Hệ thống phải tạo thông tin giao dịch cho mỗi lần thanh toán được chấp nhận hợp lệ. | M | Mỗi lần thanh toán mới được chấp nhận có thông tin giao dịch định danh riêng. |
| FR-PS-05 | Mô phỏng thành công | Hệ thống phải hỗ trợ thực hiện và ghi nhận kết quả thanh toán mô phỏng thành công. | M | Kết quả thành công được ghi nhận và có thể được xác minh lại. |
| FR-PS-06 | Mô phỏng thất bại | Hệ thống phải hỗ trợ thực hiện và ghi nhận kết quả thanh toán mô phỏng thất bại. | M | Kết quả thất bại được ghi nhận; không dẫn đến xác nhận đơn hoặc phát hành vé. |
| FR-PS-07 | Trạng thái giao dịch | Hệ thống phải lưu và cung cấp kết quả giao dịch, phân biệt thành công, thất bại và trường hợp chưa xác định được kết quả. | M | Lỗi giao tiếp không bị coi mặc định là giao dịch thất bại. |
| FR-PS-08 | Cung cấp kết quả | Hệ thống phải cung cấp kết quả thanh toán cho nghiệp vụ Booking để xử lý trạng thái đơn tương ứng. | M | Booking có thể nhận hoặc xác minh kết quả thanh toán hợp lệ, kể cả sau lỗi giao tiếp. |
| FR-PS-09 | Chống thanh toán trùng | Hệ thống phải bảo đảm mỗi đơn có tối đa một giao dịch thành công, kể cả khi nhiều yêu cầu thanh toán được gửi đồng thời. | M | Không tồn tại hai giao dịch thành công cho cùng một đơn. |
| FR-PS-10 | Thử lại thanh toán | Hệ thống phải cho phép thử lại khi lần trước thất bại xác định và đơn còn hợp lệ, không gia hạn thời gian giữ ghế. | M | Chỉ thử lại khi lần trước thất bại xác định và đơn còn hợp lệ; thời hạn giữ ghế không được đặt lại. |
| FR-PS-11 | Chi tiết giao dịch | Hệ thống phải cung cấp chi tiết giao dịch cho chủ sở hữu đơn hoặc ADMIN có quyền giám sát. | M | Chủ sở hữu và ADMIN được xem chi tiết giao dịch theo quyền hạn. |
| FR-PS-12 | Quản lý giao dịch | Hệ thống phải cho phép ADMIN xem danh sách giao dịch toàn hệ thống. | M | ADMIN xem được toàn bộ giao dịch; người không có quyền bị từ chối. |
| FR-PS-13 | Lịch sử thanh toán | Người dùng được xem các giao dịch thuộc đơn của mình. | S | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |
| FR-PS-14 | Thống kê doanh thu | ADMIN được xem tổng giá trị các giao dịch thanh toán mô phỏng thành công. | C | Theo đặc tả và BR tương ứng; chỉ nghiệm thu nếu triển khai. |

### SYS

| ID | Tên | Đặc tả | Ưu tiên | Tiêu chí nghiệm thu |
| --- | --- | --- | --- | --- |
| FR-SYS-01 | Khởi tạo ADMIN | Hệ thống phải có tài khoản ADMIN được tạo sẵn khi khởi tạo theo DEC-17. | M | Có thể sử dụng tài khoản ADMIN hợp lệ sau khi khởi tạo hệ thống. |
| FR-SYS-02 | Đối chiếu thanh toán | Hệ thống phải hỗ trợ xác minh kết quả thanh toán chưa rõ và khôi phục trạng thái đơn phù hợp. | M | Sau khi dịch vụ phụ thuộc phục hồi và kết quả giao dịch có thể được xác minh, đơn được xử lý đúng với kết quả đó. |
| FR-SYS-03 | Bảo vệ tính nhất quán | Hệ thống phải ngăn xác nhận sai đơn, phát hành vé sai hoặc giải phóng ghế không hợp lệ khi một nghiệp vụ phụ thuộc gặp lỗi. | M | Lỗi dịch vụ không dẫn đến đặt trùng ghế, thanh toán thành công trùng hoặc phát hành vé sai. |
| FR-SYS-04 | Thông báo lỗi nghiệp vụ | Hệ thống phải thông báo kết quả hoặc nguyên nhân thất bại phù hợp cho người dùng. | M | Người dùng nhận được thông báo phù hợp khi yêu cầu thành công, không hợp lệ hoặc không thể hoàn thành. |
| FR-SYS-05 | Customer Portal | Hệ thống phải cung cấp giao diện web cho các nghiệp vụ công khai và đặt vé cá nhân đã được phê duyệt. | M | Customer Portal hỗ trợ các chức năng bắt buộc của Guest và nghiệp vụ đặt vé cá nhân. |
| FR-SYS-06 | Admin Portal | Hệ thống phải cung cấp giao diện web cho các nghiệp vụ quản trị và giám sát đã được phê duyệt. | M | Admin Portal hỗ trợ các chức năng quản trị bắt buộc và cho phép ADMIN truy cập nghiệp vụ đặt vé cá nhân. |
| FR-SYS-07 | Dashboard | Hệ thống có thể cung cấp thông tin tổng hợp về phim, đơn đặt vé, số vé bán và doanh thu mô phỏng cho ADMIN. | C | Nếu được triển khai, số liệu Dashboard phản ánh đúng dữ liệu nghiệp vụ tương ứng. |

### Kiểm tra đầu vào (DEC-36 Confirmed; chuẩn hóa bằng BR)
## **8.1. User Service**

| Dữ liệu             | Điều kiện đề xuất                                    |
| ------------------- | ---------------------------------------------------- |
| Email               | Bắt buộc, đúng định dạng, không trùng tài khoản khác |
| Mật khẩu            | Bắt buộc, tối thiểu 8 ký tự; không cắt ngắn âm thầm  |
| Họ và tên           | Bắt buộc, không được chỉ chứa khoảng trắng           |
| Số điện thoại       | Không bắt buộc                                       |
| Vai trò             | Chỉ CUSTOMER hoặc ADMIN                              |
| Vai trò khi đăng ký | Mặc định CUSTOMER, không cho tự lựa chọn ADMIN       |

## **8.2. Cinema Service**

| Dữ liệu                | Điều kiện đề xuất                    |
| ---------------------- | ------------------------------------ |
| Tên phim               | Bắt buộc, không rỗng                 |
| Thời lượng phim        | Số nguyên dương, đơn vị phút         |
| Mô tả phim             | Không bắt buộc                       |
| Ngày phát hành         | Bắt buộc                             |
| Hình ảnh đại diện      | Không bắt buộc                       |
| Thể loại               | Có ít nhất một thể loại hợp lệ       |
| Tên thể loại           | Bắt buộc, không trùng                |
| Tên phòng              | Bắt buộc, không trùng                |
| Số hàng ghế            | Số nguyên dương                      |
| Số cột ghế             | Số nguyên dương                      |
| Mã ghế                 | Duy nhất trong cùng phòng            |
| Thời gian bắt đầu suất | Phải nằm trong tương lai khi tạo mới |
| Giá vé                 | Số tiền dương, đơn vị VND            |

## **8.3. Booking Service và Payment Service**

| Dữ liệu            | Điều kiện                              |
| ------------------ | -------------------------------------- |
| Suất chiếu         | Tồn tại và còn đủ điều kiện đặt vé     |
| Danh sách ghế      | Không rỗng, không trùng ghế            |
| Số lượng ghế       | Từ 1 đến 6                             |
| Ghế được chọn      | Thuộc đúng phòng và còn khả dụng       |
| Chủ sở hữu đơn     | Xác định từ người dùng đã xác thực     |
| Tổng tiền          | Tính từ giá vé chính thức              |
| Đơn thanh toán     | Tồn tại, đúng chủ sở hữu, đủ điều kiện |
| Số tiền thanh toán | Khớp với tổng tiền của đơn             |
| Kết quả mô phỏng   | Thành công hoặc thất bại               |

Không xác định giới hạn độ dài trường dữ liệu, kiểu dữ liệu SQL, cấu trúc JSON hoặc các annotation validation cụ thể ở bước này.

### Hành vi khi phụ thuộc lỗi
| Tình huống                                    | Hành vi bắt buộc                                                | FR liên quan                   |
| --------------------------------------------- | --------------------------------------------------------------- | ------------------------------ |
| Không xác minh được suất chiếu                | Không tạo đơn mới                                               | FR-BS-03                       |
| Không xác minh được tình trạng ghế            | Không mặc định ghế khả dụng                                     | FR-BS-01, 04                   |
| Lỗi trong quá trình tạo đơn                   | Không để lại ghế giữ dở dang                                    | FR-BS-08                       |
| Không xác minh được điều kiện sửa suất        | Không sửa suất                                                  | FR-CS-22                       |
| Không xác minh được điều kiện hủy suất        | Chưa báo hủy hoàn tất; phục hồi cùng operation                                                  | FR-CS-23                       |
| Không xác minh được đơn thanh toán            | Không bắt đầu giao dịch                                         | FR-PS-02                       |
| Chưa xác định kết quả thanh toán              | Không xác nhận vé, không thử lại, không hủy hoặc giải phóng ghế | FR-BS-09, 10, 12; FR-PS-07, 10 |
| Thanh toán thành công nhưng đơn chưa xác nhận | Đối chiếu và khôi phục trạng thái đơn phù hợp                   | FR-SYS-02                      |
| Tiếp nhận lặp kết quả thành công              | Không phát hành thêm mã vé hoặc xác nhận trùng                  | FR-BS-09, 15                   |
| Nhiều yêu cầu thanh toán đồng thời            | Tối đa một giao dịch thành công                                 | FR-PS-09                       |

## 5. Business Rules — Approved

147 quy tắc; các quy tắc kiểm tra dữ liệu DEC-36 đã Confirmed và được chuẩn hóa tại bước 3.5. BRP-01–12 đã Approved. Các chức năng S/C không trở thành M vì có BR.

### BR-US

| ID | Quy tắc |
| --- | --- |
| BR-US-01 | Hệ thống chỉ có hai vai trò tài khoản: CUSTOMER và ADMIN. Guest không phải vai trò tài khoản. |
| BR-US-02 | Tài khoản đăng ký mới mặc định là CUSTOMER. |
| BR-US-03 | Người dùng không được tự cấp hoặc thay đổi vai trò thành ADMIN. |
| BR-US-04 | Tài khoản ADMIN được tạo sẵn khi khởi tạo hệ thống. |
| BR-US-05 | Guest chỉ được sử dụng các chức năng công khai, đăng ký và đăng nhập. |
| BR-US-06 | CUSTOMER và ADMIN đều được thực hiện đầy đủ nghiệp vụ đặt vé cá nhân. |
| BR-US-07 | Chỉ chủ sở hữu được thanh toán, thử lại thanh toán hoặc hủy đơn cá nhân đủ điều kiện. |
| BR-US-08 | ADMIN được xem toàn bộ đơn và giao dịch để giám sát, nhưng không được thay mặt chủ sở hữu thực hiện thanh toán hoặc hủy đơn. |
| BR-US-09 | Chỉ ADMIN được thực hiện các chức năng quản trị. |
| BR-US-10 | Người dùng không được tự thay đổi vai trò hoặc trạng thái tài khoản thông qua chức năng cập nhật hồ sơ. |
| BR-US-11 | Email bắt buộc, đúng định dạng và duy nhất trong hệ thống. |
| BR-US-12 | Mật khẩu có tối thiểu 8 ký tự, không được cắt ngắn âm thầm. |
| BR-US-13 | Họ và tên bắt buộc, không được chỉ chứa khoảng trắng. |
| BR-US-14 | Số điện thoại không bắt buộc. |
| BR-US-15 | Đổi mật khẩu yêu cầu xác minh mật khẩu hiện tại. |
| BR-US-16 | Đặt lại mật khẩu yêu cầu xác minh quyền sở hữu tài khoản. |
| BR-US-17 | Email được loại bỏ khoảng trắng ở đầu/cuối và so sánh không phân biệt chữ hoa, chữ thường khi kiểm tra trùng. |
| BR-US-18 | Tài khoản bị khóa không được đăng nhập hoặc thực hiện chức năng yêu cầu xác thực. |
| BR-US-19 | ADMIN chỉ được khóa/mở khóa tài khoản CUSTOMER. |
| BR-US-20 | Khóa tài khoản không làm mất lịch sử đơn, giao dịch hoặc vé đã phát hành. |
| BR-US-21 | Các đơn và giao dịch đã được tiếp nhận trước khi tài khoản bị khóa vẫn phải được hệ thống xử lý đúng quy tắc nghiệp vụ. |

### BR-MOV

| ID | Quy tắc |
| --- | --- |
| BR-MOV-01 | Chỉ ADMIN được thêm, cập nhật và ngừng hiển thị phim. |
| BR-MOV-02 | Tên phim bắt buộc và không rỗng. |
| BR-MOV-03 | Thời lượng phim là số nguyên dương, đơn vị phút. |
| BR-MOV-04 | Ngày phát hành phim bắt buộc. |
| BR-MOV-05 | Mô tả, hình ảnh đại diện không bắt buộc. |
| BR-MOV-06 | Mỗi phim có ít nhất một thể loại hợp lệ. |
| BR-MOV-07 | Tên thể loại bắt buộc và không trùng. |
| BR-MOV-08 | Không được xóa thể loại đang được phim sử dụng. |
| BR-MOV-09 | DBD-140 (Approved tại 5.10): từ chối thay đổi thời lượng phim nếu còn bất kỳ suất chưa hủy và chưa kết thúc; giữ nguyên lịch sử suất đã kết thúc, không tính lại hàng loạt. Kiểm tra dưới movie lock, phối hợp với tạo/sửa suất. |
| BR-MOV-10 | Không được ẩn phim còn suất chiếu tương lai chưa xử lý. |
| BR-MOV-11 | Ngừng hiển thị phim không được làm mất dữ liệu lịch sử đặt vé. |
| BR-MOV-12 | Phim đã ngừng hiển thị không xuất hiện trong danh sách công khai. |
| BR-MOV-13 | Phim sắp chiếu (COMING_SOON): phim được phép hiển thị và ngày phát hành nằm trong tương lai. |
| BR-MOV-14 | Phim đang chiếu (NOW_SHOWING): phim được phép hiển thị, đã đến ngày phát hành và có ít nhất một suất chiếu đã công bố chưa kết thúc. |
| BR-MOV-15 | Phim đã đến ngày phát hành nhưng không còn suất chiếu phù hợp không thuộc hai nhóm trên. ADMIN vẫn xem được phim để quản lý. |
| BR-MOV-16 | Phim bị ẩn không xuất hiện trong các nhóm phim công khai, bất kể ngày phát hành. |

### BR-ROOM

| ID | Quy tắc |
| --- | --- |
| BR-ROOM-01 | Hệ thống quản lý một rạp có nhiều phòng chiếu. |
| BR-ROOM-02 | Chỉ ADMIN được tạo và cập nhật phòng. |
| BR-ROOM-03 | Tên phòng bắt buộc và không trùng. |
| BR-ROOM-04 | Số hàng và số cột ghế phải là số nguyên dương. |
| BR-ROOM-05 | Tất cả ghế đều là ghế thường. |
| BR-ROOM-06 | Mỗi ghế thuộc một phòng và có mã duy nhất trong phòng đó. |
| BR-ROOM-07 | Số ghế của phòng bằng số hàng nhân số cột. |
| BR-ROOM-08 | Tạo phòng và sơ đồ ghế phải hoàn thành toàn bộ hoặc không tạo. |
| BR-ROOM-09 | Không thay đổi cấu trúc ghế nếu phòng đã từng phát sinh suất chiếu. |
| BR-ROOM-10 | Tình trạng đặt ghế phải được xác định theo từng suất chiếu, không phải theo toàn bộ phòng. |
| BR-ROOM-11 | Ghế được đánh mã theo hàng chữ cái và cột số, ví dụ A1, A2, B1. |
| BR-ROOM-12 | Phòng ngừng hoạt động không được sử dụng để tạo hoặc công bố suất chiếu mới. |
| BR-ROOM-13 | Không được ngừng hoạt động phòng nếu còn suất chiếu chưa kết thúc và chưa được hủy. |

### BR-SHOW

| ID | Quy tắc |
| --- | --- |
| BR-SHOW-01 | Mỗi suất chiếu tương ứng đúng một phim và một phòng. |
| BR-SHOW-02 | Chỉ ADMIN được tạo, cập nhật và hủy suất chiếu. |
| BR-SHOW-03 | Thời gian bắt đầu của suất tạo mới phải nằm trong tương lai. |
| BR-SHOW-04 | Thời gian kết thúc bằng thời gian bắt đầu cộng thời lượng phim. |
| BR-SHOW-05 | Hai suất trong cùng phòng không được chồng lấn thời gian. |
| BR-SHOW-06 | Không bắt buộc khoảng nghỉ giữa hai suất. |
| BR-SHOW-07 | Mỗi suất có một mức giá vé cố định áp dụng cho mọi ghế. |
| BR-SHOW-08 | Giá vé là số tiền dương, đơn vị VND. |
| BR-SHOW-09 | Không sửa suất đã từng phát sinh đơn đặt vé. |
| BR-SHOW-10 | ADMIN được hủy suất chưa bắt đầu kể cả đã từng phát sinh đơn; xử lý theo CR-01. |
| BR-SHOW-11 | Suất đã hủy không được tiếp nhận đơn mới. |
| BR-SHOW-12 | Suất được tạo không được có thời điểm bắt đầu trước ngày phát hành phim. |
| BR-SHOW-13 | Sử dụng múi giờ nghiệp vụ của rạp là Asia/Ho_Chi_Minh. |
| BR-SHOW-14 | Chỉ sửa suất chưa bắt đầu, chưa từng có đơn, chưa hủy; hủy suất chưa bắt đầu, chưa hủy kể cả có đơn. |
| BR-SHOW-15 | Suất đã hủy không được tính vào tập suất đang chiếm lịch phòng. Khi cập nhật suất, phải loại chính suất đang cập nhật khỏi phép kiểm tra xung đột. |
| BR-SHOW-16 | Suất DRAFT chưa được công bố cho người dùng và không nhận đặt vé. |
| BR-SHOW-17 | Chỉ công bố suất khi phim, phòng, giá vé, thời gian và điều kiện không xung đột đều hợp lệ. |
| BR-SHOW-18 | Suất PUBLISHED được hiển thị công khai nếu phim được phép hiển thị và suất chưa bắt đầu. |
| BR-SHOW-19 | Suất CANCELLED không nhận đặt vé và không được khôi phục; nếu cần, ADMIN tạo suất mới. |
| BR-SHOW-20 | Suất DRAFT và PUBLISHED chưa hủy đều phải được tính khi kiểm tra xung đột lịch. |
| BR-SHOW-21 | Chỉ tạo đơn mới khi thời điểm tạo đơn nhỏ hơn thời điểm bắt đầu suất trừ 5 phút. |
| BR-SHOW-22 | Khi đã ngừng nhận đơn mới do cutoff 5 phút, các đơn tồn tại vẫn được thanh toán nếu còn đủ điều kiện; không tiếp nhận attempt mới khi suất bị hủy/chặn hủy. |
| BR-SHOW-23 | Không tiếp nhận Booking Attempt mới khi suất đã bắt đầu, bị hủy hoặc bị chặn hủy; replay attempt đã tiếp nhận hợp lệ không phải attempt mới. |

### BR-BK

| ID | Quy tắc |
| --- | --- |
| BR-BK-01 | Mỗi đơn đặt vé chỉ thuộc một suất chiếu. |
| BR-BK-02 | Mỗi đơn có tối thiểu 1 và tối đa 6 ghế. |
| BR-BK-03 | Tất cả ghế trong đơn phải thuộc phòng của suất được chọn. |
| BR-BK-04 | Không được lặp cùng một ghế trong danh sách ghế yêu cầu. |
| BR-BK-05 | Chỉ được giữ ghế đang AVAILABLE. |
| BR-BK-06 | Không được đồng thời giữ hoặc đặt cùng một ghế cho nhiều đơn trong cùng suất. |
| BR-BK-07 | Tạo đơn và giữ toàn bộ ghế phải tuân theo nguyên tắc All-or-Nothing. |
| BR-BK-08 | Chủ sở hữu đơn được xác định từ người dùng đã xác thực. |
| BR-BK-09 | Tổng tiền bằng số ghế nhân giá vé chính thức của suất. |
| BR-BK-10 | Tổng tiền được xác định khi tạo đơn và không thay đổi trong vòng đời đơn. |
| BR-BK-11 | Không tạo đơn nếu không thể xác minh đầy đủ điều kiện của suất hoặc ghế. |
| BR-BK-12 | Thời hạn giữ ghế thông thường là 5 phút kể từ khi tạo đơn thành công. |
| BR-BK-13 | Thử lại thanh toán không gia hạn thời gian giữ ghế. |
| BR-BK-14 | Khi đơn hết hạn, không được bắt đầu giao dịch thanh toán mới. |
| BR-BK-15 | Ghế được giữ cho đơn có thanh toán chưa rõ kết quả không được tự động giải phóng. |
| BR-BK-16 | Khi đơn được hủy hoặc hết hạn hợp lệ, toàn bộ ghế thuộc đơn được giải phóng. |
| BR-BK-17 | Ghế đã BOOKED không được chuyển lại AVAILABLE trong phiên bản hiện tại. |
| BR-BK-18 | ExpiresAt = CreatedAt + 300 giây. Đơn còn hạn khi thời điểm hiện tại nhỏ hơn ExpiresAt. Tại đúng ExpiresAt, không được bắt đầu thanh toán mới. |
| BR-BK-19 | Đơn tạo thành công bắt đầu ở PENDING_PAYMENT. |
| BR-BK-20 | Khi bắt đầu một lần thanh toán hợp lệ, đơn chuyển sang PAYMENT_PROCESSING trước khi kết quả thanh toán có thể phát sinh. |
| BR-BK-21 | Kết quả thanh toán thành công hợp lệ chuyển đơn sang CONFIRMED. |
| BR-BK-22 | FAILED xác định: nếu suất bị hủy/chặn hủy thì CANCELLED; nếu suất còn hợp lệ và đơn còn hạn thì PENDING_PAYMENT. |
| BR-BK-23 | FAILED xác định và hết hạn: EXPIRED, giải phóng ghế nếu suất không bị hủy/chặn hủy; nếu bị hủy/chặn hủy thì CANCELLED. |
| BR-BK-24 | Thanh toán chưa rõ kết quả: duy trì PAYMENT_PROCESSING, không phụ thuộc thời hạn giữ ghế thông thường. |
| BR-BK-25 | CONFIRMED, CANCELLED và EXPIRED là các trạng thái kết thúc, không được mở lại. |
| BR-BK-26 | Chỉ chủ sở hữu được yêu cầu hủy đơn cá nhân; hệ thống hủy đơn do ADMIN hủy suất theo CR-01. |
| BR-BK-27 | Hủy cá nhân chỉ với PENDING_PAYMENT còn hạn và không có SUCCESS/UNKNOWN; hủy do suất bị hủy theo CR-01. |
| BR-BK-28 | Không hủy đơn PAYMENT_PROCESSING khi chưa xác minh được kết quả. |
| BR-BK-29 | Không hủy đơn CONFIRMED. |
| BR-BK-30 | Hủy đơn thành công phải giải phóng toàn bộ ghế thuộc đơn. |
| BR-BK-31 | Không đổi ghế của đơn đã thanh toán. |

### BR-PAY

| ID | Quy tắc |
| --- | --- |
| BR-PAY-01 | Hệ thống chỉ thực hiện thanh toán mô phỏng, không giao dịch tiền thật. |
| BR-PAY-02 | Chỉ chủ sở hữu được thực hiện thanh toán cho đơn. |
| BR-PAY-03 | Đơn phải tồn tại và còn đủ điều kiện thanh toán. |
| BR-PAY-04 | Số tiền giao dịch phải khớp tổng tiền chính thức của đơn. |
| BR-PAY-05 | Mỗi Payment Acceptance tạo một transaction ID riêng; replay cùng Booking Attempt không tạo transaction mới. |
| BR-PAY-06 | Người dùng được lựa chọn kết quả mô phỏng thành công hoặc thất bại. |
| BR-PAY-07 | Mỗi đơn có thể phát sinh nhiều lần thanh toán hợp lệ. |
| BR-PAY-08 | Mỗi đơn có tối đa một giao dịch thành công. |
| BR-PAY-09 | Chỉ được thử lại sau thất bại xác định và đơn còn hợp lệ. |
| BR-PAY-10 | Không thử lại khi kết quả giao dịch trước chưa rõ. |
| BR-PAY-11 | Không thực hiện hoàn tiền trong hệ thống, lưu thẻ hoặc tích hợp cổng thanh toán ngoài; ADMIN tra cứu danh sách cần hoàn tiền ngoài hệ thống. |
| BR-PAY-12 | Mỗi đơn chỉ được có tối đa một lần thanh toán đang xử lý tại cùng thời điểm. |
| BR-PAY-13 | Giao dịch được tiếp nhận bắt đầu ở PENDING. |
| BR-PAY-14 | Giao dịch chỉ được chuyển sang SUCCESS khi xử lý thanh toán mô phỏng thành công. |
| BR-PAY-15 | Giao dịch chỉ được chuyển sang FAILED khi đã xác định chắc chắn thanh toán thất bại. |
| BR-PAY-16 | SUCCESS và FAILED là trạng thái kết thúc của một giao dịch, không được sửa thành kết quả khác. |
| BR-PAY-17 | Thử lại thanh toán phải tạo giao dịch mới, không sửa giao dịch FAILED thành SUCCESS. |
| BR-PAY-18 | UNKNOWN được sử dụng như một kết quả chưa xác minh, không thay thế trạng thái giao dịch thực tế. |
| BR-PAY-19 | Một lần thanh toán đã được tiếp nhận hợp lệ trước thời điểm hết hạn vẫn có thể xác nhận đơn thành công sau thời điểm hết hạn thông thường; ghế phải được bảo vệ và đơn chưa kết thúc do hủy/hết hạn. |
| BR-PAY-20 | Khi chưa xác định được kết quả thanh toán, hệ thống phải hỗ trợ đối chiếu lại kết quả. |
| BR-PAY-21 | Không được tự suy diễn giao dịch thất bại chỉ vì đã quá thời hạn chờ. |
| BR-PAY-22 | Khi Payment Service phục hồi, hệ thống phải tiếp tục xác minh và xử lý kết quả thực tế. |
| BR-PAY-23 | Nếu chưa có giao dịch, giữ ghế và replay cùng attempt đã tiếp nhận hợp lệ; không giải phóng do NOT_FOUND/timeout. |
| BR-PAY-24 | ADMIN được theo dõi tình trạng đơn chưa xác minh thông qua chức năng giám sát hiện có, nhưng không được tự ép xác nhận hoặc giải phóng ghế. |
| BR-PAY-25 | Kết quả SUCCESS hợp lệ phải được dùng để xác nhận đơn tương ứng, kể cả khi phản hồi ban đầu bị gián đoạn. |
| BR-PAY-26 | Xử lý lặp cùng một kết quả SUCCESS không được tạo thêm đơn, thêm giao dịch thành công hoặc thêm vé. |
| BR-PAY-27 | Kết quả thanh toán phải tương ứng đúng đơn, đúng lần thanh toán và đúng số tiền. |

### BR-TKT

| ID | Quy tắc |
| --- | --- |
| BR-TKT-01 | Chỉ tạo mã vé khi đơn CONFIRMED; vé không có hiệu lực nếu suất bị hủy hoặc đang bị chặn hủy. |
| BR-TKT-02 | Mỗi đơn xác nhận có đúng một mã vé điện tử. |
| BR-TKT-03 | Mã vé đại diện cho toàn bộ ghế thuộc đơn. |
| BR-TKT-04 | Không phát hành thêm mã vé khi xử lý lặp kết quả thanh toán. |
| BR-TKT-05 | Mã vé phải duy nhất trong hệ thống. |
| BR-TKT-06 | Chỉ chủ sở hữu và ADMIN có quyền giám sát được truy cập thông tin vé. |
| BR-TKT-07 | Không hỗ trợ QR, quét vé, hoàn tiền hoặc đổi ghế sau thanh toán. |
| BR-TKT-08 | Thông tin vé phải phản ánh nội dung đặt vé tại thời điểm xác nhận, không bị sai lệch bởi thay đổi thông tin quản trị về sau. |

### BR-SYS

| ID | Quy tắc |
| --- | --- |
| BR-SYS-01 | Không thực hiện nghiệp vụ làm thay đổi dữ liệu khi chưa xác minh được các điều kiện bắt buộc. |
| BR-SYS-02 | Lỗi giao tiếp không đồng nghĩa với kết quả nghiệp vụ thất bại. |
| BR-SYS-03 | Không cung cấp dữ liệu mặc định sai lệch khi không thể xác minh dữ liệu nghiệp vụ. |
| BR-SYS-04 | Yêu cầu lặp không được làm phát sinh xác nhận đơn, vé hoặc giao dịch thành công trùng. |
| BR-SYS-05 | Dữ liệu lịch sử đặt vé và thanh toán không bị mất do thay đổi trạng thái phim, phòng hoặc tài khoản. |
| BR-SYS-06 | Các điều kiện nghiệp vụ phải được kiểm tra tại hệ thống xử lý nghiệp vụ, không chỉ tại giao diện người dùng. |
| BR-SYS-07 | Khi các thao tác đồng thời có xung đột, kết quả cuối cùng phải tuân thủ toàn bộ Business Rules. |
| BR-SYS-08 | Chức năng thống kê doanh thu mô phỏng chỉ tính các giao dịch SUCCESS, không tính giao dịch FAILED hoặc PENDING. |

### Business Rule Proposals — Approved
| Mã     | Nội dung đề xuất                                                                                                             | BR liên quan    |
| ------ | ---------------------------------------------------------------------------------------------------------------------------- | --------------- |
| BRP-01 | Chuẩn hóa email, ADMIN chỉ khóa CUSTOMER, bảo toàn lịch sử và xử lý giao dịch đã tiếp nhận khi khóa tài khoản.               | BR-US-17, 19–21 |
| BRP-02 | Phân loại phim đang chiếu/sắp chiếu tự động dựa trên ngày phát hành, lịch chiếu và trạng thái hiển thị.                      | BR-MOV-13–16    |
| BRP-03 | Mã ghế theo hàng chữ cái, cột số; chỉ ngừng hoạt động phòng khi không còn suất chưa kết thúc và chưa hủy.                    | BR-ROOM-11–13   |
| BRP-04 | Suất không bắt đầu trước ngày phát hành; sử dụng múi giờ Việt Nam; giới hạn sửa/hủy suất và kiểm tra xung đột.               | BR-SHOW-12–15   |
| BRP-05 | Suất chiếu có ba trạng thái DRAFT, PUBLISHED, CANCELLED.                                                                     | BR-SHOW-16–20   |
| BRP-06 | Ngừng nhận đơn mới trước giờ chiếu 5 phút.                                                                                   | BR-SHOW-21–23   |
| BRP-07 | Đơn có năm trạng thái PENDING_PAYMENT, PAYMENT_PROCESSING, CONFIRMED, CANCELLED, EXPIRED.                                    | BR-BK-19–25     |
| BRP-08 | Quy định thời điểm hết hạn chính xác và điều kiện hủy đơn.                                                                   | BR-BK-18, 27    |
| BRP-09 | Tối đa một lần thanh toán đang xử lý; giao dịch có ba trạng thái PENDING, SUCCESS, FAILED; UNKNOWN là kết quả chưa xác minh. | BR-PAY-12–18    |
| BRP-10 | Thanh toán được tiếp nhận hợp lệ trước hạn vẫn có thể xác nhận thành công sau hạn.                                           | BR-PAY-19       |
| BRP-11 | Bảo vệ ghế đến khi xác minh kết quả; đối chiếu sau phục hồi; không giải phóng hoặc xác nhận thủ công thiếu căn cứ.           | BR-PAY-20–24    |
| BRP-12 | Mã vé duy nhất và bảo toàn thông tin vé đã xác nhận.                                                                         | BR-TKT-05, 08   |

## 6. Business Invariants — Approved
| Mã     | Bất biến                                                                           |
| ------ | ---------------------------------------------------------------------------------- |
| INV-01 | Một ghế trong một suất chỉ được giữ hoặc đặt bởi tối đa một đơn tại một thời điểm. |
| INV-02 | Mỗi đơn có từ 1 đến 6 ghế.                                                         |
| INV-03 | Mỗi đơn thuộc đúng một suất và một chủ sở hữu.                                     |
| INV-04 | Mỗi đơn có tối đa một giao dịch SUCCESS.                                           |
| INV-05 | Đơn CONFIRMED phải có thanh toán SUCCESS hợp lệ.                                   |
| INV-06 | Mỗi đơn CONFIRMED có đúng một mã vé.                                               |
| INV-07 | Đơn chưa CONFIRMED hoặc suất bị hủy/chặn hủy không được có vé hợp lệ.                                        |
| INV-08 | Ghế của đơn CONFIRMED phải ở trạng thái BOOKED.                                    |
| INV-09 | Ghế của đơn có thanh toán chưa rõ kết quả không được giải phóng.                   |
| INV-10 | Các suất chưa hủy trong cùng phòng không được chồng lấn.                           |
| INV-11 | Tổng tiền đơn bằng số ghế nhân giá vé được xác định khi tạo đơn.                   |
| INV-12 | Người dùng không được thực hiện giao dịch trái quyền sở hữu hoặc quyền hạn.        |

Đây là danh mục tổng hợp từ các BR, không phải 12 chức năng mới. Codex có thể sử dụng các bất biến này làm cơ sở xây dựng những kịch bản kiểm thử quan trọng sau này.

## 7. Đồng bộ đặc tả UC/FR (quy định hiện hành)

| UC/FR chịu ảnh hưởng | Điều kiện bổ sung đã duyệt | Căn cứ |
| --- | --- | --- |
| UC-US-01, 02, 04, 06; FR-US-01–04, 06, 08 | Email trim, so sánh không phân biệt hoa thường; chỉ khóa CUSTOMER (S); không thay role/trạng thái qua hồ sơ; xử lý đúng các giao dịch đã tiếp nhận trước khóa. | BR-US-10–21 |
| UC-CS-01–03, 05–08; FR-CS-01–08 | Phân loại tự động theo BR-MOV-13–16; không ẩn phim còn suất tương lai chưa xử lý; không xóa thể loại đang dùng hoặc sửa thời lượng gây sai lệch lịch. | BR-MOV-01–16 |
| UC-CS-10–14; FR-CS-12–17 | Mã ghế hàng chữ cái/cột số; tạo phòng và ghế toàn bộ; không sửa cấu trúc nếu từng có suất; trạng thái phòng S theo BR-ROOM-12–13. | BR-ROOM-01–13 |
| UC-CS-15; FR-CS-21, 25, 26 | Tạo DRAFT; ADMIN công bố sau khi kiểm tra lại phim, phòng, thời gian, giá, xung đột. Không đạt: giữ DRAFT. DRAFT không nhận đặt vé. | BR-SHOW-16–20; BF-04; GAP-04 |
| UC-CS-16–19; FR-CS-22–27 | Sửa chỉ khi chưa bắt đầu, chưa từng có đơn, chưa hủy; hủy được kể cả có đơn nếu chưa bắt đầu, chưa hủy. Kiểm tra xung đột loại suất hủy và chính suất đang sửa; DRAFT/PUBLISHED chiếm lịch. Suất công khai phải PUBLISHED, phim hiển thị, chưa bắt đầu. Múi giờ Asia/Ho_Chi_Minh; không trước ngày phát hành. | BR-SHOW-01–20 |
| UC-BS-01–03; FR-BS-01–12 | Chỉ CUSTOMER/ADMIN; tạo đơn trước StartTime − 5 phút, 1–6 ghế khác nhau, giá chính thức cố định khi tạo; giữ toàn bộ hoặc không giữ; PENDING_PAYMENT, ExpiresAt = CreatedAt + 300s. Hủy chỉ khi PENDING_PAYMENT còn hạn và không SUCCESS/UNKNOWN. | BR-SHOW-21–23; BR-BK-01–31 |
| UC-PS-01–02; FR-PS-01–10; BH-01–04 | Chỉ chủ sở hữu; không bắt đầu thanh toán tại/sau ExpiresAt hoặc giờ chiếu; chuyển PAYMENT_PROCESSING trước khi kết quả có thể phát sinh; tối đa một lần đang xử lý; giao dịch PENDING → SUCCESS/FAILED. FAILED nếu suất bị chặn hủy thì CANCELLED và giải phóng; nếu không, còn hạn trở về PENDING_PAYMENT, hết hạn EXPIRED và giải phóng. UNKNOWN giữ PAYMENT_PROCESSING và HELD, không hủy/thử lại/giải phóng. Thử lại không gia hạn. | BR-BK-18–30; BR-PAY-01–27 |
| UC-PS-01; FR-BS-09, 12; FR-SYS-02; BH-01, 04 | SUCCESS hợp lệ của lần tiếp nhận trước hạn, đúng đơn/lần/số tiền và ghế còn được bảo vệ: xác nhận kể cả sau giờ bắt đầu/kết thúc. Không tự suy diễn FAILED khi timeout. | GAP-05; BR-PAY-19–27 |
| UC-BS-04–09; UC-PS-03–06; FR-BS-13–19; FR-PS-11–14 | Chủ sở hữu xem dữ liệu cá nhân; ADMIN giám sát toàn bộ, không thao tác thay; một mã vé duy nhất cho toàn bộ ghế, bảo toàn nội dung khi xác nhận; doanh thu chỉ SUCCESS (C). | BR-US-06–08; BR-TKT-01–08; BR-SYS-08 |

## 8. Business Flows — Approved

Luồng dưới đây là logic nghiệp vụ, không phải hướng gọi API. Sơ đồ xuất bị mất định dạng được chuyển thành trình tự văn bản.

## **BF-01 — Đăng ký và đăng nhập**

| Thuộc tính     | Nội dung                                                  |
| -------------- | --------------------------------------------------------- |
| Actor          | Guest, CUSTOMER, ADMIN                                    |
| Use Case       | UC-US-01, UC-US-02                                        |
| Tiền điều kiện | Người dùng truy cập hệ thống                              |
| Kết quả        | Tài khoản CUSTOMER được tạo hoặc người dùng được xác thực |
| Business Rules | BR-US-01–05, BR-US-11–14, BR-US-17–18                     |

Sơ đồ luồng thành công. Các nhánh từ chối được mô tả bên dưới.

### **Luồng ngoại lệ**

| Điều kiện                    | Xử lý                                       |
| ---------------------------- | ------------------------------------------- |
| Email không hợp lệ           | Từ chối đăng ký                             |
| Email đã tồn tại             | Không tạo tài khoản trùng                   |
| Mật khẩu không đạt yêu cầu   | Yêu cầu điều chỉnh                          |
| Sai thông tin đăng nhập      | Không xác thực                              |
| Tài khoản bị khóa            | Từ chối truy cập chức năng yêu cầu xác thực |
| Yêu cầu chức năng vượt quyền | Từ chối thực hiện nghiệp vụ                 |

Tài khoản ADMIN được tạo sẵn khi khởi tạo hệ thống, không đi qua luồng đăng ký công khai.


**Trình tự chính:** Đăng ký: nhập email/mật khẩu/họ tên → kiểm tra → tạo CUSTOMER → đăng nhập. Đăng nhập: kiểm tra thông tin, trạng thái, quyền → xác thực hoặc từ chối.

## **BF-02 — Quản lý phim và thể loại**

| Thuộc tính     | Nội dung                        |
| -------------- | ------------------------------- |
| Actor          | ADMIN                           |
| Use Case       | UC-CS-05–08                     |
| Tiền điều kiện | ADMIN đã xác thực               |
| Kết quả        | Dữ liệu phim và thể loại hợp lệ |
| Business Rules | BR-MOV-01–16                    |


### **Điều kiện xử lý quan trọng**

| Thao tác       | Điều kiện                                                      |
| -------------- | -------------------------------------------------------------- |
| Thêm phim      | Thông tin hợp lệ, có thể loại hợp lệ                           |
| Cập nhật phim  | Không làm sai lệch lịch chiếu đã thiết lập                     |
| Ẩn phim        | Không còn suất tương lai chưa xử lý                            |
| Xóa thể loại   | Thể loại không được phim nào sử dụng                           |
| Phân loại phim | Tự động theo ngày phát hành, lịch chiếu và trạng thái hiển thị |

Ngừng hiển thị phim không làm mất dữ liệu lịch sử đặt vé.


**Trình tự chính:** ADMIN chọn thêm/sửa/ẩn phim hoặc quản lý thể loại → kiểm tra điều kiện tương ứng → lưu hợp lệ hoặc từ chối → cập nhật danh sách công khai.

## **BF-03 — Tạo phòng và sơ đồ ghế**

| Thuộc tính     | Nội dung                  |
| -------------- | ------------------------- |
| Actor          | ADMIN                     |
| Use Case       | UC-CS-10–14               |
| Tiền điều kiện | ADMIN đã xác thực         |
| Kết quả        | Phòng và sơ đồ ghế hợp lệ |
| Business Rules | BR-ROOM-01–13             |


### **Luồng cập nhật phòng**

Khi ADMIN cập nhật phòng, hệ thống phân biệt thông tin mô tả với cấu trúc ghế. Nếu phòng đã từng phát sinh suất chiếu, yêu cầu thay đổi cấu trúc ghế phải bị từ chối.

Nếu triển khai chức năng ngừng hoạt động phòng, hệ thống phải kiểm tra các suất chiếu chưa kết thúc và chưa hủy trước khi chấp nhận thay đổi trạng thái.


**Trình tự chính:** ADMIN nhập tên, hàng, cột → kiểm tra → sinh mã ghế → ghi nhận toàn bộ phòng và ghế hoặc không tạo.

## **BF-04 — Quản lý và công bố suất chiếu**

| Thuộc tính     | Nội dung                       |
| -------------- | ------------------------------ |
| Actor          | ADMIN                          |
| Use Case       | UC-CS-15–17                    |
| Tiền điều kiện | Phim và phòng chiếu đã tồn tại |
| Kết quả        | Suất chiếu hợp lệ được công bố |
| Business Rules | BR-SHOW-01–23                  |


### **Ví dụ kiểm tra lịch chiếu**

### **Lịch chiếu của Phòng 01**

Suất A: 09:00–11:00 — đã tồn tại.

Suất B: 10:30–12:30 — bị từ chối.

Suất C: 11:00–13:00 — không xung đột với A.

B và C là hai phương án tạo suất độc lập.

### **Luồng sửa và hủy suất**

| Điều kiện                                | Sửa suất                    | Hủy suất |
| ---------------------------------------- | --------------------------- | -------- |
| Chưa bắt đầu, chưa từng có đơn, chưa hủy | Cho phép nếu dữ liệu hợp lệ | Cho phép |
| Đã từng phát sinh đơn                    | Không                       | Có nếu chưa bắt đầu |
| Đã bắt đầu                               | Không                       | Không    |
| Đã hủy                                   | Không                       | Không    |

Khi sửa suất, phải kiểm tra lại xung đột lịch. Khi hủy suất thành công, suất không còn được phép nhận đơn mới.


**Trình tự chính:** ADMIN chọn phim/phòng/thời gian/giá → tính kết thúc → kiểm tra dữ liệu và xung đột → DRAFT → yêu cầu công bố → kiểm tra lại → PUBLISHED hoặc giữ DRAFT.

## **BF-05 — Tra cứu phim và suất chiếu**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | Guest, CUSTOMER, ADMIN               |
| Use Case       | UC-CS-01–04, UC-CS-18–19             |
| Tiền điều kiện | Không bắt buộc đăng nhập             |
| Kết quả        | Danh sách phim và suất chiếu phù hợp |
| Business Rules | BR-MOV-12–16, BR-SHOW-18, 21         |


Việc hiển thị một suất chiếu không đồng nghĩa với việc suất đó vẫn nhận đơn mới. Hệ thống phải áp dụng thời điểm ngừng đặt vé đã được phê duyệt.

Nếu suất đã đến thời điểm ngừng nhận đơn, người dùng không được tiếp tục tạo đơn cho suất đó.


**Trình tự chính:** Tra cứu phim đang/sắp chiếu → tìm/chọn phim → chi tiết → chọn ngày → suất công bố phù hợp hoặc thông báo rỗng → xác thực trước xem ghế.

## **BF-06 — Lựa chọn ghế và tạo đơn**

Đây là một trong những luồng cốt lõi của toàn hệ thống.

| Thuộc tính     | Nội dung                                     |
| -------------- | -------------------------------------------- |
| Actor          | CUSTOMER, ADMIN                              |
| Use Case       | UC-BS-01, UC-BS-02                           |
| Tiền điều kiện | Đã xác thực, suất được công bố               |
| Kết quả        | Đơn PENDING_PAYMENT và toàn bộ ghế được HELD |
| Business Rules | BR-BK-01–18, BR-SHOW-21                      |


### **5.2. Phân biệt lựa chọn và giữ ghế**

| Hành động                      | Ảnh hưởng đến trạng thái nghiệp vụ  |
| ------------------------------ | ----------------------------------- |
| Người dùng nhấn chọn ghế       | Chưa giữ ghế                        |
| Người dùng bỏ chọn ghế         | Không thay đổi trạng thái nghiệp vụ |
| Yêu cầu tạo đơn được tiếp nhận | Bắt đầu kiểm tra điều kiện          |
| Tạo đơn thành công             | Toàn bộ ghế chuyển HELD             |
| Tạo đơn thất bại               | Không được giữ ghế dở dang          |

Thời hạn 5 phút bắt đầu từ khi đơn được tạo thành công, không phải từ lúc người dùng nhấn chọn ghế đầu tiên.

### **5.3. Luồng ngoại lệ**

| Điều kiện                              | Kết quả                               |
| -------------------------------------- | ------------------------------------- |
| Chọn 0 hoặc hơn 6 ghế                  | Từ chối                               |
| Danh sách có ghế trùng                 | Từ chối                               |
| Ghế không thuộc phòng của suất         | Từ chối                               |
| Có ít nhất một ghế đã HELD hoặc BOOKED | Từ chối toàn bộ yêu cầu               |
| Suất chưa công bố hoặc đã hủy          | Từ chối                               |
| Đã đến thời điểm ngừng nhận đơn        | Từ chối                               |
| Không xác minh được thông tin Cinema   | Không tạo đơn                         |
| Không thể hoàn thành toàn bộ thao tác  | Không để lại đơn hoặc ghế giữ dở dang |


**Trình tự chính:** Xem tình trạng ghế → chọn 1–6 ghế → xác nhận → kiểm tra suất/ghế/giá → tạo đơn và giữ toàn bộ ghế → PENDING_PAYMENT, thời hạn 5 phút; lỗi từ chối toàn bộ.

## **BF-07 — Thanh toán thành công và phát hành vé**

| Thuộc tính     | Nội dung                                               |
| -------------- | ------------------------------------------------------ |
| Actor          | CUSTOMER, ADMIN                                        |
| Use Case       | UC-PS-01, UC-BS-06                                     |
| Tiền điều kiện | Đơn thuộc người dùng, còn đủ điều kiện thanh toán      |
| Kết quả        | Giao dịch SUCCESS, đơn CONFIRMED, ghế BOOKED, có mã vé |
| Business Rules | BR-PAY-01–19, BR-BK-19–25, BR-TKT-01–08                |

Swimlane nghiệp vụ: thể hiện trách nhiệm và thứ tự logic, không xác định hướng gọi API trực tiếp.

### **Trình tự nghiệp vụ**

1. Người dùng yêu cầu thanh toán mô phỏng thành công.
2. Hệ thống kiểm tra quyền sở hữu, thời hạn, trạng thái đơn và số tiền.
3. Đơn được bảo vệ khỏi thao tác hủy hoặc hết hạn không hợp lệ và chuyển PAYMENT_PROCESSING.
4. Payment tiếp nhận lần thanh toán hợp lệ, tạo giao dịch PENDING.
5. Payment xác định giao dịch SUCCESS.
6. Booking xác minh kết quả thanh toán tương ứng đúng đơn, đúng lần thanh toán và đúng số tiền.
7. Đơn chuyển CONFIRMED, ghế chuyển BOOKED và mã vé được xác lập.
8. Người dùng được xem vé điện tử.

### **Trạng thái trước và sau**

| Đối tượng | Trước                      | Sau               |
| --------- | -------------------------- | ----------------- |
| Booking   | PENDING_PAYMENT            | CONFIRMED         |
| Ghế       | HELD                       | BOOKED            |
| Payment   | Chưa có lần thanh toán này | SUCCESS           |
| Ticket    | Chưa có                    | Có mã vé duy nhất |

Nếu Payment đã SUCCESS nhưng Booking chưa hoàn thành xác nhận, quy trình chuyển sang BF-11 thay vì thông báo đơn đã được xác nhận.


**Trình tự chính:** Kiểm tra chủ sở hữu, thời hạn, số tiền → PAYMENT_PROCESSING → PENDING → SUCCESS → xác minh đúng đơn/lần/số tiền → CONFIRMED, BOOKED, mã vé.

## **BF-08 — Thanh toán thất bại và thử lại**

| Thuộc tính     | Nội dung                                        |
| -------------- | ----------------------------------------------- |
| Actor          | CUSTOMER, ADMIN                                 |
| Use Case       | UC-PS-01, UC-PS-02                              |
| Tiền điều kiện | Đơn đủ điều kiện thanh toán                     |
| Kết quả        | Giao dịch FAILED; đơn tiếp tục chờ hoặc hết hạn |
| Business Rules | BR-PAY-07–10, BR-PAY-15–17, BR-BK-22–23         |



**Trình tự chính:** FAILED xác định → suất bị hủy/chặn hủy: CANCELLED, giải phóng; nếu không, còn hạn: PENDING_PAYMENT, có thể thử lại bằng giao dịch mới; hết hạn: EXPIRED, giải phóng. Không gia hạn.

## **BF-09 — Hủy đơn và giải phóng ghế**

| Thuộc tính     | Nội dung                             |
| -------------- | ------------------------------------ |
| Actor          | CUSTOMER, ADMIN                      |
| Use Case       | UC-BS-03                             |
| Tiền điều kiện | Người dùng là chủ sở hữu đơn         |
| Kết quả        | Đơn CANCELLED và ghế được giải phóng |
| Business Rules | BR-BK-26–31, BR-PAY-10               |


### **Điều kiện hủy đơn**

| Trạng thái đơn                                                       | Được hủy?           |
| -------------------------------------------------------------------- | ------------------- |
| PENDING_PAYMENT còn hạn, không có thanh toán đang xử lý hoặc chưa rõ | Có                  |
| PENDING_PAYMENT đã hết hạn                                           | Không               |
| PAYMENT_PROCESSING                                                   | Không               |
| CONFIRMED                                                            | Không               |
| CANCELLED                                                            | Không thực hiện lại |
| EXPIRED                                                              | Không               |

ADMIN chỉ được hủy đơn cá nhân của mình theo cùng quy tắc với CUSTOMER, không có quyền hủy thay khách hàng.


**Trình tự chính:** Chủ sở hữu yêu cầu hủy → kiểm tra PENDING_PAYMENT còn hạn và không SUCCESS/UNKNOWN → CANCELLED và giải phóng toàn bộ ghế của đơn; không đạt từ chối.

## **BF-10 — Xử lý hết hạn giữ ghế**

| Thuộc tính        | Nội dung                                |
| ----------------- | --------------------------------------- |
| Actor             | Hệ thống tự động                        |
| Yêu cầu liên quan | FR-BS-11, FR-BS-12                      |
| Tiền điều kiện    | Đơn chưa ở trạng thái kết thúc          |
| Kết quả           | Hết hạn hợp lệ hoặc tiếp tục bảo vệ ghế |
| Business Rules    | BR-BK-12–18, BR-BK-23–25, BR-PAY-19–24  |



**Trình tự chính:** Đến ExpiresAt → kiểm tra trạng thái và kết quả → nếu đủ điều kiện EXPIRED và giải phóng; nếu chưa rõ giữ PAYMENT_PROCESSING/HELD và đối chiếu; trạng thái kết thúc không đổi.

## **BF-11 — Đối chiếu kết quả thanh toán chưa rõ**

Đây là luồng đặc biệt quan trọng để thể hiện khả năng chịu lỗi của hệ thống Microservice.

| Thuộc tính     | Nội dung                                                            |
| -------------- | ------------------------------------------------------------------- |
| Actor          | Hệ thống tự động; người dùng tra cứu kết quả                        |
| Thành phần     | Booking, Payment                                                    |
| Tiền điều kiện | Có lần thanh toán hợp lệ nhưng chưa xác minh được kết quả cuối cùng |
| Kết quả        | Xác nhận đơn, tiếp tục chờ hoặc hết hạn hợp lệ                      |
| Business Rules | BR-PAY-18–27, BR-BK-15, 24                                          |


### **8.1. Kịch bản mất phản hồi thanh toán**

Trao đổi kết quả ở mức logic nghiệp vụ. Kiến trúc v1.1 sử dụng REST; không sử dụng message broker.

### **8.2. Bảng quyết định phục hồi**

| Kết quả xác minh                                       | Hành vi Booking                                              |
| ------------------------------------------------------ | ------------------------------------------------------------ |
| SUCCESS hợp lệ                                         | Xác nhận đơn đúng một lần                                    |
| FAILED, đơn còn hạn, suất chưa bị chặn hủy | Cho phép thử lại |
| FAILED, đơn hết hạn, suất chưa bị chặn hủy | Hết hạn và giải phóng ghế |
| FAILED, suất bị chặn hủy | CANCELLED, giải phóng ghế |
| PENDING                                                | Tiếp tục bảo vệ ghế                                          |
| UNKNOWN                                                | Tiếp tục đối chiếu                                           |
| Không tìm thấy giao dịch                               | Không tự suy diễn thất bại                                   |
| NOT_FOUND sau Booking Acceptance | Replay cùng attempt; không coi là thất bại |

### **8.3. Liên hệ với Circuit Breaker**

Luồng này sử dụng Circuit Breaker theo Architecture v1.1.

| Tình huống                      | Hành vi bắt buộc                           |
| ------------------------------- | ------------------------------------------ |
| Cinema Service không khả dụng   | Không tạo đơn nếu không xác minh được suất |
| Payment Service không khả dụng  | Không xác nhận thanh toán thiếu căn cứ     |
| Mất phản hồi sau khi thanh toán | Không tự chuyển giao dịch thành FAILED     |
| Service phụ thuộc phục hồi      | Có khả năng tiếp tục xác minh kết quả      |

Circuit Breaker không tự giải quyết vấn đề nhất quán dữ liệu. Nó hỗ trợ xử lý sự cố giao tiếp; việc đối chiếu và phục hồi nghiệp vụ vẫn phải được thiết kế riêng.


**Trình tự chính:** Mất phản hồi → bảo vệ ghế → xác minh kết quả thực tế → SUCCESS hợp lệ xác nhận một lần; FAILED khi suất bị chặn hủy chuyển CANCELLED và giải phóng; nếu không, còn hạn trở về pending, hết hạn giải phóng; chưa rõ tiếp tục bảo vệ.

## **BF-12 — Xử lý thao tác nghiệp vụ đồng thời**

BF-12 không phải Use Case mới. Đây là tập hợp các luồng xung đột cần kiểm soát để bảo đảm Business Invariants.

### **BF-12.1 — Hai người cùng đặt một ghế**

**Người dùng A**

Yêu cầu ghế B3

**Người dùng B**

Yêu cầu ghế B3

**Booking Service**

Kiểm tra và xác lập quyền giữ ghế

**B3**

**A thành công**

Ghế B3: HELD bởi A

**B bị từ chối**

Yêu cầu chọn ghế khác

A thành công là một kết quả minh họa. Hệ thống không mặc định ưu tiên A hơn B.

Nếu A yêu cầu ba ghế và B đã giữ thành công một trong ba ghế đó, toàn bộ yêu cầu của A phải bị từ chối. Không tạo đơn chỉ chứa hai ghế còn lại.

### **BF-12.2 — Hai yêu cầu thanh toán cùng một đơn**


Bất biến cần bảo vệ: tối đa một lần thanh toán đang xử lý tại cùng thời điểm và tối đa một giao dịch SUCCESS cho mỗi đơn.

### **BF-12.3 — Hủy đơn đồng thời với thanh toán**

| Thao tác được xác lập trước             | Kết quả hợp lệ                                        |
| --------------------------------------- | ----------------------------------------------------- |
| Hủy đơn                                 | CANCELLED, giải phóng ghế, không tiếp nhận thanh toán |
| Bắt đầu thanh toán                      | PAYMENT_PROCESSING, từ chối hủy                       |
| Chưa xác định thao tác nào được xác lập | Không được công bố kết quả mâu thuẫn                  |

### **BF-12.4 — Hết hạn đồng thời với thanh toán**

| Điều kiện                                        | Kết quả hợp lệ                                        |
| ------------------------------------------------ | ----------------------------------------------------- |
| Thanh toán được tiếp nhận hợp lệ trước ExpiresAt | Tiếp tục bảo vệ ghế                                   |
| Chưa tiếp nhận thanh toán khi đến ExpiresAt      | Hết hạn nếu không có lần thanh toán có thể thành công |
| Yêu cầu thanh toán mới tại hoặc sau ExpiresAt    | Từ chối                                               |
| Thanh toán trước hạn trả SUCCESS sau hạn         | Xác nhận đơn                                          |

### **BF-12.5 — Sửa hoặc hủy suất đồng thời với tạo đơn**

| Thao tác được xác lập trước           | Kết quả hợp lệ                                       |
| ------------------------------------- | ---------------------------------------------------- |
| Tạo đơn thành công                    | Không cho phép sửa suất; ADMIN vẫn được hủy theo CR-01      |
| Hủy suất thành công                   | Không tạo đơn cho suất đã hủy                        |
| Cập nhật suất thành công              | Yêu cầu đặt vé phải được xác minh theo thông tin mới |
| Không thể xác minh thông tin hiện tại | Không tạo đơn                                        |

### BF-12.5a — Hủy suất và thanh toán đồng thời

## Quy tắc liên kết hủy suất và thanh toán (Approved: SIM-01-R2, SIM-02, CR-01–03)

ADMIN được sửa suất chưa bắt đầu, chưa hủy và chưa từng có đơn; được hủy suất chưa bắt đầu, chưa hủy kể cả đã có đơn. Không nhận đơn hoặc attempt mới sau khi Booking chặn suất. Hủy đơn cá nhân vẫn chỉ dành cho chủ sở hữu đủ điều kiện. Hủy suất là nghiệp vụ quản trị riêng.

Khi suất bị hủy: PENDING_PAYMENT → CANCELLED và giải phóng ghế; PAYMENT_PROCESSING giữ ghế và đối chiếu; FAILED → CANCELLED và giải phóng; SUCCESS → CONFIRMED, BOOKED và đúng một mã vé lịch sử không có hiệu lực. CONFIRMED giữ nguyên lịch sử và ghế BOOKED, vé mất hiệu lực; CANCELLED/EXPIRED giữ nguyên. ADMIN xem danh sách đơn CONFIRMED thuộc suất hủy, số tiền và thông tin khách hàng để hoàn tiền bên ngoài; không theo dõi đã hoàn tiền, không Refund API/Transaction/Service. Không thay đổi SUCCESS. Không hiển thị vé của suất đang bị chặn hủy là có hiệu lực.

Booking Acceptance ghi bền vững attempt và bảo vệ ghế theo Decision Time under Lock: quyết định trước deadline, transaction commit thành công, có thể commit sau deadline. Recovery được replay đúng attempt và context bất biến kể cả sau deadline hoặc khi suất bị hủy; không phải lần thanh toán mới. Payment Acceptance tạo đúng một transaction PENDING, Payment Recovery Worker hoàn tất SUCCESS/FAILED. NOT_FOUND hoặc timeout không phải FAILED; Booking query/replay cùng attempt, không giải phóng ghế hoặc tạo attempt mới khi UNKNOWN. Chỉ thử lại bằng attempt mới sau FAILED xác định nếu đơn và suất còn đủ điều kiện. Không dùng Safe Abort cho payment trong luồng replay này; không loại bỏ fencing/safe abort của coordination Cinema–Booking.

### **BF-12.6 — Nhận lặp kết quả thanh toán**

Khi hệ thống nhận nhiều lần cùng một kết quả SUCCESS hợp lệ, kết quả nghiệp vụ cuối cùng vẫn phải là một đơn CONFIRMED, một giao dịch thành công và một mã vé.

Các luồng BF-12 xác định yêu cầu về concurrency và idempotency ở cấp nghiệp vụ. Cơ chế kỹ thuật xem Architecture v1.1: local transaction, explicit locking, không XA/2PC.


**Trình tự chính:** Kiểm soát các thao tác đồng thời theo BF-12.1–12.6 bên dưới; không áp đặt cơ chế kỹ thuật.

## **BF-13 — Tra cứu lịch sử và vé điện tử**

| Thuộc tính     | Nội dung                                      |
| -------------- | --------------------------------------------- |
| Actor          | CUSTOMER, ADMIN                               |
| Use Case       | UC-BS-04–06, UC-PS-03, UC-PS-05               |
| Tiền điều kiện | Đã xác thực                                   |
| Kết quả        | Hiển thị thông tin cá nhân được phép truy cập |
| Business Rules | BR-US-07–08, BR-TKT-01–08                     |



**Trình tự chính:** Xác thực → danh sách đơn cá nhân → chi tiết theo quyền → vé nếu CONFIRMED → giao dịch liên quan; lịch sử thanh toán riêng S.

## **BF-14 — Giám sát đơn và giao dịch**

| Thuộc tính     | Nội dung                                   |
| -------------- | ------------------------------------------ |
| Actor          | ADMIN                                      |
| Use Case       | UC-BS-07–08, UC-PS-04, UC-PS-06            |
| Tiền điều kiện | Có quyền ADMIN                             |
| Kết quả        | Theo dõi được dữ liệu đặt vé và thanh toán |
| Business Rules | BR-US-08–09, BR-PAY-24, BR-SYS-08          |


### **Quyền giám sát**

| Hành động                         | ADMIN |
| --------------------------------- | ----- |
| Xem toàn bộ đơn                   | Có    |
| Xem toàn bộ giao dịch             | Có    |
| Xem thông tin vé phục vụ giám sát | Có    |
| Lọc đơn theo trạng thái (S)       | Có    |
| Xem doanh thu mô phỏng (C)        | Có    |
| Ép xác nhận đơn                   | Không |
| Ép giải phóng ghế                 | Không |
| Sửa kết quả giao dịch             | Không |
| Hoàn tiền                         | Không |

Quyền ADMIN không cho phép bỏ qua các bất biến nghiệp vụ.


**Trình tự chính:** ADMIN xác thực → danh sách toàn bộ đơn/giao dịch → chi tiết/giám sát → lọc S, doanh thu C; không ép xác nhận/giải phóng.

## 9. State Transition Models

```mermaid
stateDiagram-v2
[*] --> PENDING_PAYMENT
PENDING_PAYMENT --> PAYMENT_PROCESSING: tiếp nhận hợp lệ
PENDING_PAYMENT --> CANCELLED: hủy hợp lệ
PENDING_PAYMENT --> EXPIRED: hết hạn an toàn
PAYMENT_PROCESSING --> CANCELLED: FAILED và suất hủy/chặn hủy
PAYMENT_PROCESSING --> PENDING_PAYMENT: FAILED còn hạn và suất hợp lệ
PAYMENT_PROCESSING --> EXPIRED: FAILED hết hạn và suất không hủy
PAYMENT_PROCESSING --> PAYMENT_PROCESSING: chưa xác minh
PAYMENT_PROCESSING --> CONFIRMED: SUCCESS hợp lệ
```

```mermaid
stateDiagram-v2
AVAILABLE --> HELD: tạo đơn
HELD --> BOOKED: xác nhận
HELD --> AVAILABLE: hủy hoặc hết hạn hợp lệ
```

```mermaid
stateDiagram-v2
[*] --> PENDING
PENDING --> SUCCESS
PENDING --> FAILED
```

```mermaid
stateDiagram-v2
[*] --> DRAFT
DRAFT --> PUBLISHED: công bố hợp lệ
DRAFT --> CANCELLED: hủy hợp lệ
PUBLISHED --> CANCELLED: hủy hợp lệ
```

UNKNOWN không phải trạng thái giao dịch. Thử lại tạo giao dịch mới. BOOKED và các trạng thái kết thúc không đảo ngược.

## **10.4. Bảng đồng bộ trạng thái**

| Sự kiện                                  | Booking            | Seat          | Payment               |
| ---------------------------------------- | ------------------ | ------------- | --------------------- |
| Tạo đơn                                  | PENDING_PAYMENT    | HELD          | Chưa có               |
| Tiếp nhận thanh toán                     | PAYMENT_PROCESSING | HELD          | Chưa tạo hoặc PENDING |
| Thanh toán thành công, chưa xác nhận đơn | PAYMENT_PROCESSING | HELD          | SUCCESS               |
| Xác nhận đơn                             | CONFIRMED          | BOOKED        | SUCCESS               |
| Thanh toán thất bại, còn hạn, suất hợp lệ | PENDING_PAYMENT    | HELD          | FAILED                |
| Thanh toán thất bại, hết hạn, suất không hủy/chặn hủy | EXPIRED            | Đã giải phóng | FAILED                |
| Hủy đơn hợp lệ                           | CANCELLED          | Đã giải phóng | Không có SUCCESS      |
| Hết hạn chưa thanh toán                  | EXPIRED            | Đã giải phóng | Không có SUCCESS      |
| Chưa rõ kết quả                          | PAYMENT_PROCESSING | HELD          | Chưa xác minh         |

| FAILED khi suất hủy/chặn hủy | CANCELLED | Đã giải phóng | FAILED |
| SUCCESS khi suất hủy/chặn hủy | CONFIRMED, vé vô hiệu | BOOKED | SUCCESS |

Bảng trên mô tả trạng thái của lần thanh toán liên quan. Một đơn có thể đồng thời lưu lịch sử nhiều giao dịch FAILED trước đó.

## 10. Non-functional Requirements — Approved

## **3.1. Môi trường kiểm thử tham chiếu**

Trước khi xác định các chỉ tiêu hiệu năng, cần thống nhất điều kiện đo lường.

| Thông số                  | Giá trị tham chiếu                                 |
| ------------------------- | ----------------------------------------------- |
| Môi trường                | Local Development / Demo                        |
| CPU                       | Từ 4 nhân logic                                 |
| RAM                       | Từ 8 GB                                         |
| Số phòng chiếu            | 3                                               |
| Số ghế mỗi phòng          | 40–80                                           |
| Số phim                   | 15                                              |
| Số suất chiếu             | 30                                              |
| Số tài khoản kiểm thử     | 50                                              |
| Tải kiểm thử thông thường | 20 người dùng ảo đồng thời                      |
| Tải kiểm thử xung đột     | 50 yêu cầu đồng thời                            |
| Thời gian kiểm thử tải    | 60 giây sau giai đoạn làm nóng                  |
| Thanh toán                | Mô phỏng, không phụ thuộc cổng thanh toán ngoài |

Đây là **môi trường kiểm thử tham chiếu**, không phải giới hạn số lượng dữ liệu hay số người dùng của hệ thống.

Cấu hình phần cứng thực tế sẽ được ghi nhận khi kiểm thử.

### NFR-PERF
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-PERF-01 | Phản hồi truy vấn thông thường | P95 ≤ 1 giây | M |
| NFR-PERF-02 | Phản hồi tạo đơn đặt vé | P95 ≤ 2 giây | M |
| NFR-PERF-03 | Phản hồi thanh toán mô phỏng trong điều kiện bình thường | P95 ≤ 3 giây | M |
| NFR-PERF-04 | Đáp ứng tải thông thường | 20 người dùng ảo đồng thời, tỷ lệ lỗi kỹ thuật dưới 1% | M |
| NFR-PERF-05 | Đáp ứng tải kiểm thử đồng thời | 50 yêu cầu cạnh tranh ghế, không vi phạm bất biến nghiệp vụ | M |
| NFR-PERF-06 | Phân trang danh sách có khả năng tăng kích thước | Có thể truy xuất dữ liệu theo từng trang | S |

### NFR-SEC
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-SEC-01 | Bảo vệ mật khẩu | Không lưu mật khẩu dạng plaintext; sử dụng hàm băm mật khẩu phù hợp | M |
| NFR-SEC-02 | Xác thực yêu cầu được bảo vệ | Yêu cầu chưa xác thực bị từ chối | M |
| NFR-SEC-03 | Phân quyền theo vai trò | CUSTOMER không thực hiện được chức năng quản trị | M |
| NFR-SEC-04 | Kiểm soát quyền sở hữu tài nguyên | Không truy cập trái phép đơn, vé hoặc giao dịch của người khác | M |
| NFR-SEC-05 | Kiểm tra dữ liệu phía server | Dữ liệu sai định dạng hoặc vi phạm giới hạn bị từ chối | M |
| NFR-SEC-06 | Bảo vệ tính toàn vẹn dữ liệu nghiệp vụ | Không tin cậy giá vé, tổng tiền, vai trò và kết quả xác nhận do client tự cung cấp | M |
| NFR-SEC-07 | Bảo vệ thông tin nhạy cảm | Không tiết lộ mật khẩu, thông tin xác thực, secret hoặc stack trace nội bộ | M |
| NFR-SEC-08 | Bảo vệ cấu hình và thông tin bí mật | Không đưa thông tin xác thực thực tế vào mã nguồn công khai | M |

### NFR-REL
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-REL-01 | Bảo toàn dữ liệu đã ghi nhận thành công | Dữ liệu nghiệp vụ đã lưu không bị mất khi service khởi động lại thông thường | M |
| NFR-REL-02 | Tính nguyên vẹn của thao tác nghiệp vụ | Không tạo đơn, giữ ghế hoặc tạo phòng dở dang | M |
| NFR-REL-03 | Xử lý sự kiện lặp an toàn | Nhận lặp kết quả thanh toán không tạo thêm vé hoặc xác nhận trùng | M |
| NFR-REL-04 | Khả năng tiếp tục nghiệp vụ chưa hoàn thành | Có thể phục hồi việc đối chiếu thanh toán sau khi service khởi động lại | M |
| NFR-REL-05 | Bảo toàn dữ liệu lịch sử | Thay đổi thông tin phim hoặc dữ liệu quản trị hợp lệ không làm mất thông tin vé đã phát hành | M |

### NFR-AVL
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-AVL-01 | Cô lập lỗi giữa các service | Service gặp lỗi không làm các chức năng không phụ thuộc vào nó ngừng hoạt động | M |
| NFR-AVL-02 | Giới hạn thời gian chờ service phụ thuộc | Không chờ phản hồi vô thời hạn; phản hồi lỗi hoặc trạng thái phù hợp | M |
| NFR-AVL-03 | Circuit Breaker hoạt động thực tế | Quan sát được quá trình ngắt lời gọi lỗi và phục hồi lời gọi | M |
| NFR-AVL-04 | Fallback an toàn về nghiệp vụ | Không trả kết quả thành công giả hoặc dữ liệu khả dụng không có căn cứ | M |
| NFR-AVL-05 | Phục hồi sau sự cố tạm thời | Có thể tiếp tục chức năng khi service phụ thuộc hoạt động trở lại | M |
| NFR-AVL-06 | Phục hồi thanh toán chưa rõ | Bắt đầu hoặc tiếp tục đối chiếu trong vòng 60 giây kể từ khi điều kiện đối chiếu khả dụng trở lại | M |

### NFR-CON
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-CON-01 | Chống giữ và đặt trùng ghế | Một ghế của một suất chỉ thuộc tối đa một đơn đang giữ hoặc đã xác nhận tại một thời điểm | M |
| NFR-CON-02 | Tính nguyên vẹn khi đặt nhiều ghế | Hoặc giữ thành công toàn bộ ghế yêu cầu, hoặc không giữ ghế nào cho yêu cầu đó | M |
| NFR-CON-03 | Chống thanh toán trùng | Tối đa một giao dịch đang xử lý và một giao dịch SUCCESS cho mỗi đơn | M |
| NFR-CON-04 | Nhất quán Booking–Seat–Payment–Ticket | Không xác nhận đơn hoặc phát hành vé khi chưa có SUCCESS hợp lệ | M |
| NFR-CON-05 | Xử lý hết hạn và thanh toán đồng thời | Không giải phóng ghế khi lần thanh toán hợp lệ vẫn có khả năng thành công | M |
| NFR-CON-06 | Xử lý hủy và thanh toán đồng thời | Hủy đơn cá nhân không thể thành công đồng thời với thanh toán hợp lệ; hủy suất quản trị được phép, xử lý kết quả theo CR-01 | M |
| NFR-CON-07 | Nhất quán Cinema–Booking | Không tạo đơn dựa trên suất đã hủy hoặc dữ liệu suất không còn hợp lệ | M |
| NFR-CON-08 | Bảo đảm quy tắc thời gian | Không nhận đơn hoặc thanh toán mới vượt thời hạn; giải phóng ghế đủ điều kiện trong vòng 30 giây sau khi đến hạn trong điều kiện bình thường | M |

### NFR-MNT
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-MNT-01 | Phân chia trách nhiệm rõ ràng | Bốn service có trách nhiệm nghiệp vụ riêng, không triển khai trùng lặp quyền sở hữu dữ liệu | M |
| NFR-MNT-02 | Giảm phụ thuộc giữa các service | Service không truy cập trực tiếp vùng dữ liệu thuộc quyền sở hữu của service khác | M |
| NFR-MNT-03 | Mã nguồn có cấu trúc nhất quán | Có quy ước tổ chức mã nguồn, đặt tên và phân chia trách nhiệm | M |
| NFR-MNT-04 | Cấu hình có thể thay đổi | Thay đổi cấu hình môi trường không yêu cầu sửa logic nghiệp vụ | M |
| NFR-MNT-05 | Tài liệu hóa giao diện service | Có tài liệu mô tả API phục vụ tích hợp và bảo trì | S |

### NFR-USA
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-USA-01 | Điều hướng nghiệp vụ rõ ràng | Người dùng có thể hoàn thành luồng đặt vé từ chọn phim đến nhận vé | M |
| NFR-USA-02 | Hiển thị trạng thái ghế dễ phân biệt | AVAILABLE, HELD, BOOKED và ghế đang chọn được phân biệt rõ | M |
| NFR-USA-03 | Hiển thị thông tin đặt vé đầy đủ | Có phim, suất, phòng, ghế, giá, tổng tiền và thời hạn giữ ghế | M |
| NFR-USA-04 | Phản hồi thao tác dễ hiểu | Có thông báo phù hợp khi thành công, thất bại hoặc đang xử lý | M |
| NFR-USA-05 | Tương thích kích thước màn hình | Các chức năng chính sử dụng được trên trình duyệt desktop và màn hình di động | S |

### NFR-OBS
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-OBS-01 | Ghi log hoạt động quan trọng | Có thể xác định service, thời điểm, sự kiện và kết quả xử lý | M |
| NFR-OBS-02 | Truy xuất lỗi nghiệp vụ liên dịch vụ | Có thể liên kết log bằng mã đơn, mã giao dịch hoặc mã tham chiếu phù hợp | M |
| NFR-OBS-03 | Kiểm tra tình trạng service | Có thể xác định service đang hoạt động hay không khả dụng | M |
| NFR-OBS-04 | Quan sát Circuit Breaker | Có thể nhận biết trạng thái CLOSED, OPEN, HALF_OPEN trong kịch bản demo | M |
| NFR-OBS-05 | Theo dõi chỉ số hoạt động | Có thể theo dõi số yêu cầu, lỗi và thời gian phản hồi | S |

### NFR-DEP
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-DEP-01 | Khởi chạy độc lập | Bốn service nghiệp vụ có thể được khởi chạy và dừng riêng biệt | M |
| NFR-DEP-02 | Triển khai có thể tái lập | Có hướng dẫn cấu hình, khởi tạo dữ liệu và chạy hệ thống từ mã nguồn | M |
| NFR-DEP-03 | Đóng gói bằng container | Có thể triển khai hệ thống bằng Docker hoặc cấu hình container tương ứng | S |
| NFR-DEP-04 | Tự động hóa build và test | Có quy trình CI tự động kiểm tra mã nguồn | C |

### NFR-TST
| ID | Yêu cầu | Tiêu chí nghiệm thu | Ưu tiên |
| --- | --- | --- | --- |
| NFR-TST-01 | Kiểm thử logic nghiệp vụ | Các Business Rules quan trọng có trường hợp kiểm thử tương ứng | M |
| NFR-TST-02 | Kiểm thử tích hợp | Kiểm chứng được các luồng phối hợp giữa Cinema, Booking và Payment | M |
| NFR-TST-03 | Kiểm thử End-to-End | Thực hiện thành công luồng đặt vé hoàn chỉnh thông qua hệ thống | M |
| NFR-TST-04 | Kiểm thử đồng thời và chịu lỗi | Có kịch bản đặt trùng ghế, thanh toán trùng, mất phản hồi và phục hồi service | M |
| NFR-TST-05 | Khả năng tái lập kết quả kiểm thử | Có dữ liệu đầu vào, điều kiện kiểm thử và kết quả mong đợi rõ ràng | M |

## **3.3. Chỉ tiêu thời gian phản hồi**

Mục tiêu P95 trong môi trường kiểm thử bình thường

Tra cứu phim, suất chiếu, ghế

**≤ 1 giây**

Tạo đơn đặt vé

**≤ 2 giây**

Thanh toán mô phỏng

**≤ 3 giây**

0s1s2s3s

P95 (95th Percentile) là giá trị mà ít nhất 95% số mẫu thời gian phản hồi không vượt quá.

Thời gian phản hồi được đo từ phía client kiểm thử, thông qua API Gateway, đến khi nhận được phản hồi hoàn chỉnh. Không tính thời gian người dùng nhập dữ liệu hoặc lựa chọn ghế.

Các chỉ tiêu trên không áp dụng cho thời gian hoàn tất đối chiếu thanh toán UNKNOWN trong điều kiện service gặp sự cố.

## **3.4. Phân biệt lỗi kỹ thuật và từ chối nghiệp vụ**

| Tình huống                                      | Tính vào lỗi kỹ thuật? |
| ----------------------------------------------- | ---------------------- |
| Ghế đã được người khác giữ                      | Không                  |
| Người dùng chọn quá 6 ghế                       | Không                  |
| Thanh toán mô phỏng FAILED                      | Không                  |
| Người dùng không có quyền truy cập              | Không                  |
| Lỗi server ngoài dự kiến                        | Có                     |
| Request timeout ngoài kịch bản kiểm thử sự cố   | Có                     |
| Không xử lý được yêu cầu hợp lệ do lỗi hệ thống | Có                     |

Việc từ chối đúng quy tắc nghiệp vụ không được xem là thất bại về hiệu năng hoặc độ tin cậy.

## **7.4. Phân biệt thời hạn nghiệp vụ và độ trễ xử lý**

| Thông số                                   | Giá trị        | Ý nghĩa                |
| ------------------------------------------ | -------------- | ---------------------- |
| Thời hạn giữ ghế                           | 300 giây       | Business Rule đã duyệt |
| Ngừng nhận đơn trước giờ chiếu             | 300 giây       | Business Rule đã duyệt |
| Độ trễ giải phóng ghế đủ điều kiện         | Tối đa 30 giây | NFR đề xuất            |
| Độ trễ tiếp tục đối chiếu khi đủ điều kiện | Tối đa 60 giây | NFR đề xuất            |

Ví dụ, đơn được tạo lúc 18:00:00 và hết hạn lúc 18:05:00. Từ 18:05:00, hệ thống không được tiếp nhận thanh toán mới cho đơn đó. Nếu đủ điều kiện giải phóng ghế, thao tác phải hoàn thành chậm nhất lúc 18:05:30 trong điều kiện bình thường.

Khoảng 30 giây không phải thời gian gia hạn đơn.

### NFRP-01–10 — Approved
| ------- | ----------------------------------------- | ----------------------------------------------------------------------------------- |
| NFRP-01 | Môi trường kiểm thử tham chiếu            | 4 nhân logic, 8 GB RAM trở lên                                                      |
| NFRP-02 | Thời gian phản hồi tra cứu                | P95 ≤ 1 giây                                                                        |
| NFRP-03 | Thời gian phản hồi tạo đơn                | P95 ≤ 2 giây                                                                        |
| NFRP-04 | Thời gian phản hồi thanh toán bình thường | P95 ≤ 3 giây                                                                        |
| NFRP-05 | Tải kiểm thử thông thường                 | 20 người dùng ảo, 60 giây, lỗi kỹ thuật dưới 1%                                     |
| NFRP-06 | Kiểm thử cạnh tranh tài nguyên            | 50 yêu cầu đồng thời                                                                |
| NFRP-07 | Độ trễ giải phóng ghế đủ điều kiện        | Tối đa 30 giây                                                                      |
| NFRP-08 | Độ trễ tiếp tục đối chiếu thanh toán      | Tối đa 60 giây khi đủ điều kiện                                                     |
| NFRP-09 | Tương thích màn hình di động              | Should Have                                                                         |
| NFRP-10 | Giới hạn phạm vi hạ tầng                  | Không bắt buộc Kubernetes, HA Cluster, SLA thương mại, monitoring stack chuyên dụng |

## 11. Requirements Traceability Matrix — baseline và bổ sung truy xuất

Các bảng truy xuất đã duyệt giữ nguyên mã; các liên kết chi tiết bổ sung là phân tích truy xuất, không phải yêu cầu mới.

## **4.1. User Service**

| Scope ID | Functional Requirement | Use Case                          | Ưu tiên |
| -------- | ---------------------- | --------------------------------- | ------- |
| US-01    | FR-US-01               | UC-US-01                          | M       |
| US-02    | FR-US-02               | UC-US-02                          | M       |
| US-03    | FR-US-03               | UC-US-02 và các UC cần xác thực   | M       |
| US-04    | FR-US-04               | UC-US-02 và các UC cần phân quyền | M       |
| US-05    | FR-US-05               | UC-US-03                          | M       |
| US-06    | FR-US-06               | UC-US-04                          | S       |
| US-07    | FR-US-07               | UC-US-05                          | M       |
| US-08    | FR-US-08               | UC-US-06                          | S       |
| US-09    | FR-US-09               | UC-US-07                          | S       |
| US-10    | FR-US-10               | UC-US-08                          | C       |
| US-11–12 | Không triển khai       | —                                 | W       |

**Kết quả:** 10/10 yêu cầu thuộc phạm vi triển khai có FR tương ứng.

## **4.2. Cinema Service**

| Scope ID | Functional Requirement | Use Case     | Ưu tiên |
| -------- | ---------------------- | ------------ | ------- |
| CS-01    | FR-CS-01               | UC-CS-05     | M       |
| CS-02    | FR-CS-02               | UC-CS-06     | M       |
| CS-03    | FR-CS-03               | UC-CS-07     | M       |
| CS-04    | FR-CS-04               | UC-CS-01     | M       |
| CS-05    | FR-CS-05               | UC-CS-02     | M       |
| CS-06    | FR-CS-06               | UC-CS-03     | M       |
| CS-07    | FR-CS-07               | UC-CS-08     | M       |
| CS-08    | FR-CS-08               | UC-CS-01     | M       |
| CS-09    | FR-CS-09               | UC-CS-04     | S       |
| CS-10    | FR-CS-10               | UC-CS-09     | C       |
| CS-11    | Không triển khai       | —            | W       |
| CS-12    | FR-CS-12               | UC-CS-10     | M       |
| CS-13    | FR-CS-13               | UC-CS-11     | M       |
| CS-14    | FR-CS-14               | UC-CS-12     | M       |
| CS-15    | FR-CS-15               | UC-CS-10     | M       |
| CS-16    | FR-CS-16               | UC-CS-13     | M       |
| CS-17    | FR-CS-17               | UC-CS-14     | S       |
| CS-18–20 | Không triển khai       | —            | W       |
| CS-21    | FR-CS-21               | UC-CS-15     | M       |
| CS-22    | FR-CS-22               | UC-CS-16     | M       |
| CS-23    | FR-CS-23               | UC-CS-17     | M       |
| CS-24    | FR-CS-24               | UC-CS-18     | M       |
| CS-25    | FR-CS-25               | UC-CS-15, 16 | M       |
| CS-26    | FR-CS-26               | UC-CS-15, 16 | M       |
| CS-27    | FR-CS-27               | UC-CS-19     | M       |
| CS-28    | FR-CS-28               | UC-CS-20     | S       |
| CS-29    | FR-CS-29               | UC-CS-21     | C       |
| CS-30–31 | Không triển khai       | —            | W       |

**Kết quả:** 25/25 yêu cầu thuộc phạm vi triển khai có FR tương ứng.

## **4.3. Booking Service**

| Scope ID | Functional Requirement | Use Case / Behavior    | Ưu tiên |
| -------- | ---------------------- | ---------------------- | ------- |
| BS-01    | FR-BS-01               | UC-BS-01               | M       |
| BS-02    | FR-BS-02               | UC-BS-02               | M       |
| BS-03    | FR-BS-03               | UC-BS-02               | M       |
| BS-04    | FR-BS-04               | UC-BS-02               | M       |
| BS-05    | FR-BS-05               | UC-BS-02               | M       |
| BS-06    | FR-BS-06               | UC-BS-02               | M       |
| BS-07    | FR-BS-07               | UC-BS-02               | M       |
| BS-08    | FR-BS-08               | UC-BS-02               | M       |
| BS-09    | FR-BS-09               | BH-01, BH-04           | M       |
| BS-10    | FR-BS-10               | UC-BS-03               | M       |
| BS-11    | FR-BS-11               | BH-02                  | M       |
| BS-12    | FR-BS-12               | UC-BS-03, BH-02, BH-03 | M       |
| BS-13    | FR-BS-13               | UC-BS-04               | M       |
| BS-14    | FR-BS-14               | UC-BS-05               | M       |
| BS-15    | FR-BS-15               | UC-BS-06, BH-01        | M       |
| BS-16    | FR-BS-16               | UC-BS-07               | M       |
| BS-17    | FR-BS-17               | UC-BS-08               | S       |
| BS-18    | Không triển khai       | —                      | W       |
| BS-19    | FR-BS-19               | UC-BS-09               | C       |
| BS-20–22 | Không triển khai       | —                      | W       |

**Kết quả:** 18/18 yêu cầu thuộc phạm vi triển khai có FR tương ứng.

Các hành vi tự động BH-01–04 không bị bỏ sót chỉ vì chúng không phải Use Case do người dùng trực tiếp khởi tạo.

## **4.4. Payment Service**

| Scope ID | Functional Requirement | Use Case / Behavior    | Ưu tiên |
| -------- | ---------------------- | ---------------------- | ------- |
| PS-01    | FR-PS-01               | UC-PS-01               | M       |
| PS-02    | FR-PS-02               | UC-PS-01               | M       |
| PS-03    | FR-PS-03               | UC-PS-01               | M       |
| PS-04    | FR-PS-04               | UC-PS-01               | M       |
| PS-05    | FR-PS-05               | UC-PS-01               | M       |
| PS-06    | FR-PS-06               | UC-PS-01               | M       |
| PS-07    | FR-PS-07               | UC-PS-01, BH-04        | M       |
| PS-08    | FR-PS-08               | UC-PS-01, BH-01, BH-04 | M       |
| PS-09    | FR-PS-09               | UC-PS-01, BH-01, BH-04 | M       |
| PS-10    | FR-PS-10               | UC-PS-02               | M       |
| PS-11    | FR-PS-11               | UC-PS-03               | M       |
| PS-12    | FR-PS-12               | UC-PS-04               | M       |
| PS-13    | FR-PS-13               | UC-PS-05               | S       |
| PS-14    | FR-PS-14               | UC-PS-06               | C       |
| PS-15–17 | Không triển khai       | —                      | W       |

**Kết quả:** 14/14 yêu cầu thuộc phạm vi triển khai có FR tương ứng.

## **4.5. System-level Functional Requirements**

| FR ID     | Nội dung                                 | Nguồn yêu cầu         |
| --------- | ---------------------------------------- | --------------------- |
| FR-SYS-01 | Khởi tạo ADMIN                           | DEC-17                |
| FR-SYS-02 | Đối chiếu kết quả thanh toán             | TR-09, BC-12, BC-19   |
| FR-SYS-03 | Bảo toàn nghiệp vụ khi phụ thuộc gặp lỗi | TR-04, TR-09, TR-10   |
| FR-SYS-04 | Thông báo lỗi phù hợp                    | TR-10                 |
| FR-SYS-05 | Customer Portal                          | TR-12, Scope mục 7    |
| FR-SYS-06 | Admin Portal                             | TR-12, DEC-18, DEC-20 |
| FR-SYS-07 | Dashboard bổ sung                        | DEC-16, Scope mục 7   |

Bảy FR cấp hệ thống có nguồn gốc từ phạm vi kỹ thuật, quyết định nghiệp vụ và phạm vi giao diện đã được xác nhận. Không phải bảy chức năng nghiệp vụ mở rộng ngoài phạm vi.

## **5.1. Ma trận phân quyền tổng hợp**

| Nhóm chức năng               | Guest | CUSTOMER | ADMIN |
| ---------------------------- | ----- | -------- | ----- |
| Đăng ký                      | ✓     | —        | —     |
| Đăng nhập                    | ✓     | —        | —     |
| Tra cứu phim, suất chiếu     | ✓     | ✓        | ✓     |
| Hồ sơ cá nhân                | —     | ✓        | ✓     |
| Xem tình trạng ghế           | —     | ✓        | ✓     |
| Tạo đơn cá nhân              | —     | ✓        | ✓     |
| Thanh toán đơn cá nhân       | —     | ✓        | ✓     |
| Thử lại thanh toán hợp lệ    | —     | ✓        | ✓     |
| Hủy đơn cá nhân đủ điều kiện | —     | ✓        | ✓     |
| Xem lịch sử, vé cá nhân      | —     | ✓        | ✓     |
| Quản lý người dùng           | —     | —        | ✓     |
| Quản lý phim, thể loại       | —     | —        | ✓     |
| Quản lý phòng, suất chiếu    | —     | —        | ✓     |
| Giám sát toàn bộ đơn         | —     | —        | ✓     |
| Giám sát toàn bộ giao dịch   | —     | —        | ✓     |
| Dashboard (C)                | —     | —        | ✓     |

# **6. Business Constraints Traceability Matrix**

Ma trận dưới đây truy xuất toàn bộ 20 ràng buộc nghiệp vụ ban đầu đến các yêu cầu chức năng và phi chức năng liên quan.

| Constraint | Nội dung                        | FR / Quyết định liên quan | NFR liên quan          |
| ---------- | ------------------------------- | ------------------------- | ---------------------- |
| BC-01      | Một rạp                         | DEC-06                    | NFR-MNT-01             |
| BC-02      | Nhiều phòng                     | FR-CS-12–16               | NFR-MNT-01             |
| BC-03      | Hai vai trò                     | FR-US-03, 04              | NFR-SEC-02–04          |
| BC-04      | Một phim và phòng mỗi suất      | FR-CS-21, 22              | NFR-CON-07             |
| BC-05      | Không chồng lấn suất            | FR-CS-25                  | NFR-TST-01, 04         |
| BC-06      | Chỉ ghế thường                  | FR-CS-15                  | NFR-TST-01             |
| BC-07      | Giá cố định theo suất           | FR-CS-26, FR-BS-07        | NFR-SEC-06             |
| BC-08      | Một suất mỗi đơn                | FR-BS-03, 08              | NFR-REL-02             |
| BC-09      | 1–6 ghế                         | FR-BS-02                  | NFR-CON-02             |
| BC-10      | Giữ ghế 5 phút                  | FR-BS-06, 11              | NFR-CON-05, 08         |
| BC-11      | Không đặt trùng                 | FR-BS-04, 05              | NFR-CON-01             |
| BC-12      | Chỉ xác nhận khi SUCCESS hợp lệ | FR-BS-09, FR-PS-08        | NFR-CON-04             |
| BC-13      | Hủy đơn chưa thanh toán hợp lệ  | FR-BS-10                  | NFR-CON-06             |
| BC-14      | Giải phóng ghế đúng điều kiện   | FR-BS-11, 12              | NFR-CON-05, 08         |
| BC-15      | Khách không tự hủy vé đã thanh toán | FR-BS-10                  | NFR-CON-06             |
| BC-16      | Không hoàn tiền trong hệ thống; tra cứu đơn cần hoàn tiền ngoài hệ thống | DEC-14, PS-16 (W)         | NFR-TST-01             |
| BC-17      | Không đổi ghế sau thanh toán    | BS-20 (W)                 | NFR-CON-04             |
| BC-18      | Thanh toán mô phỏng             | FR-PS-05, 06              | NFR-TST-02             |
| BC-19      | Một SUCCESS mỗi đơn             | FR-PS-09                  | NFR-CON-03             |
| BC-20      | Chỉ phát hành vé sau xác nhận   | FR-BS-09, 15              | NFR-REL-03, NFR-CON-04 |

**Kết quả:** 20/20 Business Constraints ban đầu có liên kết truy xuất ở cấp phạm vi và yêu cầu.

# **8. Technical Requirements Traceability Matrix**

Đối chiếu toàn bộ 16 Technical Requirements từ Scope Baseline với các yêu cầu giai đoạn 3.

| ID    | Yêu cầu kỹ thuật       | FR/NFR liên quan         | Giai đoạn xử lý chính |
| ----- | ---------------------- | ------------------------ | --------------------- |
| TR-01 | Java Spring Boot       | DEC-03                   | 4, 7                  |
| TR-02 | Bốn service độc lập    | NFR-MNT-01, DEP-01       | 4                     |
| TR-03 | API Gateway            | DEC-05, NFR-PERF-01–03   | 4                     |
| TR-04 | Circuit Breaker        | NFR-AVL-03, OBS-04       | 4                     |
| TR-05 | Giao tiếp liên dịch vụ | NFR-TST-02               | 4, 6                  |
| TR-06 | Sở hữu dữ liệu riêng   | NFR-MNT-01, 02           | 4, 5                  |
| TR-07 | Xác thực/phân quyền    | FR-US-03, 04; NFR-SEC    | 4, 6                  |
| TR-08 | Kiểm soát đồng thời    | NFR-CON-01–03, 05–07     | 4, 5                  |
| TR-09 | Nhất quán nghiệp vụ    | FR-SYS-02, 03; NFR-CON   | 4, 5                  |
| TR-10 | Xử lý lỗi              | FR-SYS-04; NFR-AVL, OBS  | 4, 6                  |
| TR-11 | Kiểm thử               | NFR-TST-01–05            | 7, 8                  |
| TR-12 | Giao diện web          | FR-SYS-05, 06; NFR-USA   | 4, 7                  |
| TR-13 | Git/GitHub             | Yêu cầu quản lý mã nguồn | 7                     |
| TR-14 | Tài liệu API           | NFR-MNT-05               | 6                     |
| TR-15 | Docker                 | NFR-DEP-03               | 4, 7                  |
| TR-16 | CI build/test          | NFR-DEP-04               | 7                     |

TR-01, TR-03 và TR-13 vẫn phải được giữ dưới dạng ràng buộc kỹ thuật chính thức, ngay cả khi không có một NFR độc lập diễn đạt lại toàn bộ nội dung của chúng.

Không cần tạo thêm NFR chỉ để đạt quan hệ một-một giữa TR và NFR.

## **9.2. Truy xuất các luồng ngoại lệ**

| Tình huống                  | FR               | NFR            | Kết quả nghiệp vụ                  |
| --------------------------- | ---------------- | -------------- | ---------------------------------- |
| Ghế đã được giữ             | FR-BS-04, 05     | CON-01         | Từ chối đặt ghế                    |
| Chọn quá 6 ghế              | FR-BS-02         | SEC-05         | Từ chối tạo đơn                    |
| Cinema không khả dụng       | FR-BS-03, SYS-03 | AVL-01, 04     | Không tạo đơn thiếu căn cứ         |
| Thanh toán FAILED           | FR-PS-06, 10     | CON-04         | Không phát hành vé                 |
| Thanh toán chưa rõ          | FR-SYS-02        | CON-05         | Tiếp tục bảo vệ ghế                |
| Hết hạn đủ điều kiện        | FR-BS-11, 12     | CON-08         | Giải phóng ghế                     |
| Hủy đơn hợp lệ              | FR-BS-10, 12     | CON-06         | Hủy và giải phóng ghế              |
| SUCCESS nhưng chưa xác nhận | FR-BS-09, SYS-02 | REL-04, AVL-06 | Đối chiếu và xác nhận              |
| Nhận lặp SUCCESS            | FR-BS-09, PS-09  | REL-03         | Không phát hành vé trùng           |
| SUCCESS đến sau giờ chiếu   | GAP-05, FR-BS-09 | CON-04, 05     | Xác nhận nếu đủ điều kiện đã duyệt |

Trong bảng này, các mã NFR được viết rút gọn để thuận tiện trình bày.

# **10. MVP Acceptance Traceability Matrix**

Đối chiếu 23 tiêu chí nghiệm thu MVP trong Scope Baseline với các yêu cầu đã phân tích.

Các mã AC-MVP-01–23 dưới đây được đề xuất để định danh những tiêu chí đã tồn tại, không bổ sung tiêu chí nghiệm thu mới.

| ID        | Tiêu chí nghiệm thu                       | Yêu cầu truy xuất          |
| --------- | ----------------------------------------- | -------------------------- |
| AC-MVP-01 | Bốn service chạy độc lập                  | TR-02, NFR-DEP-01          |
| AC-MVP-02 | Client truy cập qua Gateway               | TR-03                      |
| AC-MVP-03 | Giao tiếp thực tế liên dịch vụ            | TR-05, NFR-TST-02          |
| AC-MVP-04 | Circuit Breaker và phục hồi               | NFR-AVL-03, 05             |
| AC-MVP-05 | Đăng ký, đăng nhập, phân quyền            | FR-US-01–04                |
| AC-MVP-06 | Quản lý phim, thể loại, phòng             | FR-CS-01–07, 12–16         |
| AC-MVP-07 | Quản lý suất chiếu, hủy có đơn, vô hiệu vé và danh sách hoàn tiền                        | FR-CS-21–27                |
| AC-MVP-08 | Từ chối suất chồng lấn                    | FR-CS-25                   |
| AC-MVP-09 | Xem tình trạng ghế                        | FR-BS-01                   |
| AC-MVP-10 | Đặt 1–6 ghế                               | FR-BS-02–08                |
| AC-MVP-11 | Từ chối vượt 6 ghế                        | FR-BS-02                   |
| AC-MVP-12 | Không đặt trùng đồng thời                 | FR-BS-05, NFR-CON-01       |
| AC-MVP-13 | Giữ ghế 5 phút                            | FR-BS-06                   |
| AC-MVP-14 | Giải phóng ghế đúng điều kiện             | FR-BS-11, 12               |
| AC-MVP-15 | SUCCESS xác nhận và phát hành vé          | FR-BS-09, 15; FR-PS-05     |
| AC-MVP-16 | FAILED không xác nhận sai                 | FR-PS-06, NFR-CON-04       |
| AC-MVP-17 | Thử lại hợp lệ                            | FR-PS-10                   |
| AC-MVP-18 | Không thanh toán trùng                    | FR-PS-09, NFR-CON-03       |
| AC-MVP-19 | Xử lý thanh toán chưa rõ                  | FR-SYS-02, 03              |
| AC-MVP-20 | Xem lịch sử và chi tiết đơn               | FR-BS-13, 14               |
| AC-MVP-21 | ADMIN giám sát đơn/giao dịch              | FR-BS-16, FR-PS-12         |
| AC-MVP-22 | Hai portal hoạt động                      | FR-SYS-05, 06              |
| AC-MVP-23 | Mã nguồn, tài liệu, hướng dẫn và kiểm thử | TR-11, 13; NFR-DEP-02; DEL |

**Độ bao phủ ánh xạ: 23/23 tiêu chí MVP.**

Trạng thái kiểm thử của toàn bộ tiêu chí vẫn là `Not Executed`. Chưa có hệ thống triển khai để xác nhận Pass hoặc Fail.

# **11. Requirements Verification Strategy**

Tại giai đoạn phân tích yêu cầu, mỗi yêu cầu cần xác định được phương pháp kiểm chứng phù hợp.

Chưa cần xây dựng Test Case chi tiết hoặc lựa chọn thư viện kiểm thử.

| Phương pháp             | Ý nghĩa                                    | Đối tượng áp dụng                  |
| ----------------------- | ------------------------------------------ | ---------------------------------- |
| Inspection              | Rà soát tài liệu, mã nguồn hoặc cấu hình   | Kiến trúc, bảo mật, sở hữu dữ liệu |
| Demonstration           | Trình diễn chức năng hoạt động             | Portal, đặt vé, Circuit Breaker    |
| Functional Testing      | Kiểm tra đầu vào và kết quả nghiệp vụ      | FR, BR                             |
| Integration Testing     | Kiểm tra phối hợp giữa các service         | Booking–Cinema–Payment             |
| Concurrency Testing     | Kiểm tra nhiều yêu cầu đồng thời           | Ghế, giao dịch, lịch chiếu         |
| Fault Injection Testing | Chủ động tạo lỗi trong môi trường kiểm thử | Timeout, mất phản hồi, phục hồi    |
| Performance Testing     | Đo tải và thời gian phản hồi               | NFR-PERF                           |
| Analysis                | Phân tích tính đúng đắn và nhất quán       | Business Invariants                |

## **11.1. Ma trận phương pháp kiểm chứng NFR**

| Nhóm     | Phương pháp chính                        |
| -------- | ---------------------------------------- |
| NFR-PERF | Performance Testing                      |
| NFR-SEC  | Inspection, Functional Testing           |
| NFR-REL  | Integration Testing, Fault Injection     |
| NFR-AVL  | Demonstration, Fault Injection           |
| NFR-CON  | Concurrency Testing, Integration Testing |
| NFR-MNT  | Inspection                               |
| NFR-USA  | Demonstration, Functional Testing        |
| NFR-OBS  | Inspection, Demonstration                |
| NFR-DEP  | Demonstration                            |
| NFR-TST  | Inspection, Test Execution               |

# **12. Ma trận truy xuất Business Flows**

Đây là ma trận truy xuất sơ bộ giữa Business Flows và các nhóm yêu cầu. Ma trận đầy đủ đến từng FR, UC, BR sẽ được hoàn thiện tại bước 3.8.

| Flow  | Use Case / hành vi hệ thống      | Business Rules chính   |
| ----- | -------------------------------- | ---------------------- |
| BF-01 | UC-US-01–02                      | BR-US                  |
| BF-02 | UC-CS-05–08                      | BR-MOV                 |
| BF-03 | UC-CS-10–14                      | BR-ROOM                |
| BF-04 | UC-CS-15–17                      | BR-SHOW                |
| BF-05 | UC-CS-01–04, 18–19               | BR-MOV, BR-SHOW        |
| BF-06 | UC-BS-01–02                      | BR-BK, BR-SHOW         |
| BF-07 | UC-PS-01, UC-BS-06, xác nhận đơn | BR-PAY, BR-BK, BR-TKT  |
| BF-08 | UC-PS-01–02                      | BR-PAY, BR-BK          |
| BF-09 | UC-BS-03                         | BR-BK, BR-US           |
| BF-10 | Hết hạn và giải phóng ghế        | BR-BK, BR-PAY          |
| BF-11 | Đối chiếu và phục hồi            | BR-PAY, BR-SYS         |
| BF-12 | Kiểm soát đồng thời              | BR-BK, BR-PAY, BR-SHOW |
| BF-13 | UC-BS-04–06, UC-PS-03, 05        | BR-US, BR-TKT          |
| BF-14 | UC-BS-07–08, UC-PS-04, 06        | BR-US, BR-SYS          |

# **14. Ma trận truy xuất sơ bộ**

| Nhóm NFR | Nguồn yêu cầu chính                 | Business Flows liên quan |
| -------- | ----------------------------------- | ------------------------ |
| NFR-PERF | TR-08, TR-10, FR tra cứu và đặt vé  | BF-05–08, BF-12          |
| NFR-SEC  | TR-07, BC-03, FR User               | BF-01, BF-06, BF-13–14   |
| NFR-REL  | TR-09, BC-12, BC-19–20              | BF-06–11                 |
| NFR-AVL  | TR-02–05, TR-10                     | BF-06–08, BF-11          |
| NFR-CON  | TR-08–09, BC-05, BC-09–14, BC-19–20 | BF-04, BF-06–12          |
| NFR-MNT  | TR-02, TR-06, TR-13–14              | Toàn hệ thống            |
| NFR-USA  | TR-12, phạm vi hai portal           | BF-01–10, BF-13–14       |
| NFR-OBS  | TR-04, TR-05, TR-10                 | BF-07–12                 |
| NFR-DEP  | TR-02, TR-13, TR-15–16              | Toàn hệ thống            |
| NFR-TST  | TR-11, tiêu chí nghiệm thu MVP      | BF-01–14                 |

Ma trận trên mới xác định liên kết theo nhóm. Requirements Traceability Matrix (RTM) chi tiết sẽ được xây dựng ở bước 3.8.

### RTM chi tiết 147 BR → FR → UC/BH

Liên kết BF ở cấp nhóm; không khẳng định mọi BF trong nhóm thực thi từng BR. Các BR phạm vi/loại trừ được kiểm chứng bằng inspection và test âm tương ứng.
| BR | FR chính | UC/BH liên quan qua FR | BF tham chiếu nhóm |
| --- | --- | --- | --- |
| BR-US-01 | FR-US-04 | UC-US-02 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-02 | FR-US-01 | UC-US-01 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-03 | FR-US-01, FR-US-04 | UC-US-01, UC-US-02 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-04 | FR-SYS-01 | Hành vi cấp hệ thống | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-05 | FR-US-03, FR-US-04 | UC-US-02 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-06 | FR-BS-01, FR-BS-08, FR-PS-01 | UC-BS-01, UC-BS-02, UC-PS-01 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-07 | FR-BS-10, FR-PS-01, FR-PS-10 | UC-BS-03, UC-PS-01, UC-PS-02 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-08 | FR-BS-14, FR-BS-16, FR-PS-11, FR-PS-12 | UC-BS-05, UC-BS-07, UC-PS-03, UC-PS-04 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-09 | FR-US-04 | UC-US-02 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-10 | FR-US-06 | UC-US-04 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-11 | FR-US-01 | UC-US-01 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-12 | FR-US-01, FR-US-09 | UC-US-01, UC-US-07 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-13 | FR-US-01, FR-US-06 | UC-US-01, UC-US-04 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-14 | FR-US-01, FR-US-06 | UC-US-01, UC-US-04 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-15 | FR-US-09 | UC-US-07 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-16 | FR-US-10 | UC-US-08 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-17 | FR-US-01, FR-US-02 | UC-US-01, UC-US-02 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-18 | FR-US-02, FR-US-03, FR-US-08 | UC-US-02, UC-US-06 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-19 | FR-US-08 | UC-US-06 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-20 | FR-US-08, FR-BS-13, FR-PS-11 | UC-BS-04, UC-PS-03, UC-US-06 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-US-21 | FR-US-08, FR-SYS-02 | UC-US-06 | BF-01, BF-06, BF-09, BF-13, BF-14 (nhóm liên quan) |
| BR-MOV-01 | FR-CS-01, FR-CS-02, FR-CS-03 | UC-CS-05, UC-CS-06, UC-CS-07 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-02 | FR-CS-01, FR-CS-02 | UC-CS-05, UC-CS-06 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-03 | FR-CS-01, FR-CS-02 | UC-CS-05, UC-CS-06 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-04 | FR-CS-01, FR-CS-02 | UC-CS-05, UC-CS-06 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-05 | FR-CS-01, FR-CS-02 | UC-CS-05, UC-CS-06 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-06 | FR-CS-01, FR-CS-02 | UC-CS-05, UC-CS-06 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-07 | FR-CS-07 | UC-CS-08 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-08 | FR-CS-07 | UC-CS-08 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-09 | FR-CS-02, FR-CS-25 | UC-CS-06, UC-CS-15, UC-CS-16 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-10 | FR-CS-03 | UC-CS-07 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-11 | FR-CS-03, FR-BS-14 | UC-BS-05, UC-CS-07 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-12 | FR-CS-03, FR-CS-04 | UC-CS-01, UC-CS-07 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-13 | FR-CS-08 | UC-CS-01 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-14 | FR-CS-08 | UC-CS-01 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-15 | FR-CS-08, FR-CS-04 | UC-CS-01 | BF-02, BF-05 (nhóm liên quan) |
| BR-MOV-16 | FR-CS-08, FR-CS-04 | UC-CS-01 | BF-02, BF-05 (nhóm liên quan) |
| BR-ROOM-01 | FR-CS-12, FR-CS-14 | UC-CS-10, UC-CS-12 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-02 | FR-CS-12, FR-CS-13 | UC-CS-10, UC-CS-11 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-03 | FR-CS-12, FR-CS-13 | UC-CS-10, UC-CS-11 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-04 | FR-CS-12, FR-CS-15 | UC-CS-10 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-05 | FR-CS-15 | UC-CS-10 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-06 | FR-CS-15 | UC-CS-10 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-07 | FR-CS-15 | UC-CS-10 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-08 | FR-CS-12, FR-CS-15 | UC-CS-10 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-09 | FR-CS-13 | UC-CS-11 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-10 | FR-BS-01 | UC-BS-01 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-11 | FR-CS-15 | UC-CS-10 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-12 | FR-CS-17, FR-CS-21 | UC-CS-14, UC-CS-15 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-ROOM-13 | FR-CS-17 | UC-CS-14 | BF-03, BF-04, BF-06 (nhóm liên quan) |
| BR-SHOW-01 | FR-CS-21 | UC-CS-15 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-02 | FR-CS-21, FR-CS-22, FR-CS-23 | UC-CS-15, UC-CS-16, UC-CS-17 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-03 | FR-CS-21 | UC-CS-15 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-04 | FR-CS-21, FR-CS-25 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-05 | FR-CS-25 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-06 | FR-CS-25 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-07 | FR-CS-26 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-08 | FR-CS-26 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-09 | FR-CS-22 | UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-10 | FR-CS-23 | UC-CS-17 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-11 | FR-CS-23, FR-BS-03 | UC-BS-02, UC-CS-17 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-12 | FR-CS-21 | UC-CS-15 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-13 | FR-CS-21, FR-CS-27 | UC-CS-15, UC-CS-19 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-14 | FR-CS-22, FR-CS-23 | UC-CS-16, UC-CS-17 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-15 | FR-CS-25 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-16 | FR-CS-21, FR-CS-24, FR-BS-03 | UC-BS-02, UC-CS-15, UC-CS-18 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-17 | FR-CS-21, FR-CS-25, FR-CS-26 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-18 | FR-CS-24, FR-CS-27 | UC-CS-18, UC-CS-19 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-19 | FR-CS-23, FR-BS-03 | UC-BS-02, UC-CS-17 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-20 | FR-CS-25 | UC-CS-15, UC-CS-16 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-21 | FR-BS-03 | UC-BS-02 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-22 | FR-PS-02 | UC-PS-01 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-SHOW-23 | FR-PS-02 | UC-PS-01 | BF-04, BF-05, BF-06, BF-07, BF-12 (nhóm liên quan) |
| BR-BK-01 | FR-BS-03, FR-BS-08 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-02 | FR-BS-02 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-03 | FR-BS-04 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-04 | FR-BS-04 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-05 | FR-BS-04, FR-BS-05 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-06 | FR-BS-05 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-07 | FR-BS-08 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-08 | FR-BS-08, FR-US-03 | UC-BS-02, UC-US-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-09 | FR-BS-07 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-10 | FR-BS-07 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-11 | FR-BS-01, FR-BS-03, FR-BS-04 | UC-BS-01, UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-12 | FR-BS-06 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-13 | FR-PS-10 | UC-PS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-14 | FR-BS-11, FR-PS-02 | BH-02, BH-04, UC-PS-01 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-15 | FR-BS-12 | BH-02, BH-03, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-16 | FR-BS-12 | BH-02, BH-03, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-17 | FR-BS-12 | BH-02, BH-03, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-18 | FR-BS-06, FR-BS-11, FR-PS-02 | BH-02, BH-04, UC-BS-02, UC-PS-01 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-19 | FR-BS-08 | UC-BS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-20 | FR-PS-01, FR-PS-02, FR-BS-09 | BH-01, BH-04, UC-PS-01 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-21 | FR-BS-09 | BH-01, BH-04 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-22 | FR-PS-06, FR-PS-10 | UC-PS-01, UC-PS-02 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-23 | FR-BS-11, FR-BS-12, FR-PS-06 | BH-02, BH-03, BH-04, UC-BS-03, UC-PS-01 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-24 | FR-BS-12, FR-SYS-02 | BH-02, BH-03, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-25 | FR-BS-09, FR-BS-10, FR-BS-11 | BH-01, BH-02, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-26 | FR-BS-10 | UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-27 | FR-BS-10 | UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-28 | FR-BS-10, FR-BS-12 | BH-02, BH-03, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-29 | FR-BS-10 | UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-30 | FR-BS-10, FR-BS-12 | BH-02, BH-03, BH-04, UC-BS-03 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-BK-31 | FR-BS-15 | BH-01, UC-BS-06 | BF-06, BF-07, BF-08, BF-09, BF-10, BF-11, BF-12 (nhóm liên quan) |
| BR-PAY-01 | FR-PS-05, FR-PS-06 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-02 | FR-PS-01, FR-PS-02 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-03 | FR-PS-02 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-04 | FR-PS-03 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-05 | FR-PS-04 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-06 | FR-PS-05, FR-PS-06 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-07 | FR-PS-10 | UC-PS-02 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-08 | FR-PS-09 | BH-01, BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-09 | FR-PS-10 | UC-PS-02 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-10 | FR-PS-10 | UC-PS-02 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-11 | FR-PS-01 | UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-12 | FR-PS-09, FR-PS-10 | BH-01, BH-04, UC-PS-01, UC-PS-02 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-13 | FR-PS-04, FR-PS-07 | BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-14 | FR-PS-05, FR-PS-07 | BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-15 | FR-PS-06, FR-PS-07 | BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-16 | FR-PS-07 | BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-17 | FR-PS-04, FR-PS-10 | UC-PS-01, UC-PS-02 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-18 | FR-PS-07 | BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-19 | FR-BS-09, FR-PS-08 | BH-01, BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-20 | FR-SYS-02, FR-PS-08 | BH-01, BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-21 | FR-PS-07, FR-SYS-03 | BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-22 | FR-SYS-02 | Hành vi cấp hệ thống | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-23 | FR-BS-12, FR-SYS-02 | BH-02, BH-03, BH-04, UC-BS-03 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-24 | FR-BS-16, FR-PS-12 | UC-BS-07, UC-PS-04 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-25 | FR-BS-09, FR-PS-08 | BH-01, BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-26 | FR-BS-09, FR-BS-15, FR-PS-09 | BH-01, BH-04, UC-BS-06, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-PAY-27 | FR-PS-02, FR-PS-03, FR-PS-08, FR-BS-09 | BH-01, BH-04, UC-PS-01 | BF-07, BF-08, BF-09, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-TKT-01 | FR-BS-09, FR-BS-15 | BH-01, BH-04, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-02 | FR-BS-15 | BH-01, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-03 | FR-BS-15 | BH-01, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-04 | FR-BS-09, FR-BS-15 | BH-01, BH-04, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-05 | FR-BS-15 | BH-01, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-06 | FR-BS-14, FR-BS-15 | BH-01, UC-BS-05, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-07 | FR-BS-15 | BH-01, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-TKT-08 | FR-BS-15 | BH-01, UC-BS-06 | BF-07, BF-13, BF-14 (nhóm liên quan) |
| BR-SYS-01 | FR-SYS-03 | Hành vi cấp hệ thống | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-02 | FR-PS-07, FR-SYS-03 | BH-04, UC-PS-01 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-03 | FR-BS-01, FR-SYS-03 | UC-BS-01 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-04 | FR-BS-09, FR-BS-15, FR-PS-09 | BH-01, BH-04, UC-BS-06, UC-PS-01 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-05 | FR-BS-13, FR-BS-14, FR-PS-11 | UC-BS-04, UC-BS-05, UC-PS-03 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-06 | FR-US-04, FR-SYS-03 | UC-US-02 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-07 | FR-BS-05, FR-PS-09, FR-CS-25 | BH-01, BH-04, UC-BS-02, UC-CS-15, UC-CS-16, UC-PS-01 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |
| BR-SYS-08 | FR-PS-14, FR-SYS-07 | UC-PS-06 | BF-01, BF-04, BF-06, BF-07, BF-10, BF-11, BF-12, BF-14 (nhóm liên quan) |

### RTM 12 INV
| INV | FR | NFR | BF |
| --- | --- | --- | --- |
| INV-01 | FR-BS-05 | NFR-CON-01 | BF-06, BF-12 |
| INV-02 | FR-BS-02 | NFR-SEC-05 | BF-06 |
| INV-03 | FR-BS-03, FR-BS-08 | NFR-SEC-04 | BF-06 |
| INV-04 | FR-PS-09 | NFR-CON-03 | BF-07, BF-12 |
| INV-05 | FR-BS-09 | NFR-CON-04 | BF-07, BF-11 |
| INV-06 | FR-BS-15 | NFR-REL-03 | BF-07 |
| INV-07 | FR-BS-09, FR-BS-15 | NFR-CON-04 | BF-07, BF-08 |
| INV-08 | FR-BS-09 | NFR-CON-04 | BF-07 |
| INV-09 | FR-BS-12, FR-SYS-02 | NFR-CON-05 | BF-10, BF-11 |
| INV-10 | FR-CS-25 | NFR-TST-04 | BF-04, BF-12 |
| INV-11 | FR-BS-07, FR-PS-03 | NFR-SEC-06 | BF-06, BF-07 |
| INV-12 | FR-US-04 | NFR-SEC-03, NFR-SEC-04 | BF-01, BF-09, BF-13, BF-14 |

### Kiểm kê từng UC và FR liên kết
| UC | FR liên quan |
| --- | --- |
| UC-BS-01 | FR-BS-01 |
| UC-BS-02 | FR-BS-02, FR-BS-03, FR-BS-04, FR-BS-05, FR-BS-06, FR-BS-07, FR-BS-08 |
| UC-BS-03 | FR-BS-10, FR-BS-12 |
| UC-BS-04 | FR-BS-13 |
| UC-BS-05 | FR-BS-14 |
| UC-BS-06 | FR-BS-15 |
| UC-BS-07 | FR-BS-16 |
| UC-BS-08 | FR-BS-17 |
| UC-BS-09 | FR-BS-19 |
| UC-CS-01 | FR-CS-04, FR-CS-08 |
| UC-CS-02 | FR-CS-05 |
| UC-CS-03 | FR-CS-06 |
| UC-CS-04 | FR-CS-09 |
| UC-CS-05 | FR-CS-01 |
| UC-CS-06 | FR-CS-02 |
| UC-CS-07 | FR-CS-03 |
| UC-CS-08 | FR-CS-07 |
| UC-CS-09 | FR-CS-10 |
| UC-CS-10 | FR-CS-12, FR-CS-15 |
| UC-CS-11 | FR-CS-13 |
| UC-CS-12 | FR-CS-14 |
| UC-CS-13 | FR-CS-16 |
| UC-CS-14 | FR-CS-17 |
| UC-CS-15 | FR-CS-21, FR-CS-25, FR-CS-26 |
| UC-CS-16 | FR-CS-22, FR-CS-25, FR-CS-26 |
| UC-CS-17 | FR-CS-23 |
| UC-CS-18 | FR-CS-24 |
| UC-CS-19 | FR-CS-27 |
| UC-CS-20 | FR-CS-28 |
| UC-CS-21 | FR-CS-29 |
| UC-PS-01 | FR-PS-01, FR-PS-02, FR-PS-03, FR-PS-04, FR-PS-05, FR-PS-06, FR-PS-07, FR-PS-08, FR-PS-09 |
| UC-PS-02 | FR-PS-10 |
| UC-PS-03 | FR-PS-11 |
| UC-PS-04 | FR-PS-12 |
| UC-PS-05 | FR-PS-13 |
| UC-PS-06 | FR-PS-14 |
| UC-US-01 | FR-US-01 |
| UC-US-02 | FR-US-02, FR-US-03, FR-US-04 |
| UC-US-03 | FR-US-05 |
| UC-US-04 | FR-US-06 |
| UC-US-05 | FR-US-07 |
| UC-US-06 | FR-US-08 |
| UC-US-07 | FR-US-09 |
| UC-US-08 | FR-US-10 |

## 12. Revision Register và Risk Register
## **12.3. Những điểm cần chuẩn hóa trong tài liệu chính thức**

| Mã đề xuất rà soát | Vấn đề                                           | Hướng xử lý                                      |
| ------------------ | ------------------------------------------------ | ------------------------------------------------ |
| REV-01             | Scope v1.0 chưa có quyền đặt vé ADMIN            | Cập nhật Scope v1.1                              |
| REV-02             | Scope v1.0 chưa mô tả đầy đủ thanh toán UNKNOWN  | Bổ sung tham chiếu đến SRS                       |
| REV-03             | Sai số thống kê NFR trong biểu đồ cũ             | Dùng 51 M, 5 S, 1 C                              |
| REV-04             | Dashboard không nằm trong 44 UC                  | Giữ FR-SYS-07 ở mức C                            |
| REV-05             | Một số nghiệp vụ tự động không phải UC trực tiếp | Giữ BH-01–04                                     |
| REV-06             | Mã nghiệm thu MVP chưa được định danh            | Sử dụng AC-MVP-01–23                             |
| REV-07             | NFR có nội dung trùng với FR/BR                  | Duy trì liên kết, không tính thành chức năng mới |
| REV-08             | Thiếu đối chiếu chi tiết từng BR, BI và BF       | Khôi phục toàn văn đã duyệt trước khi đóng RTM   |

Các mã REV được tôi đề xuất để quản lý kết quả rà soát. Chúng không thay thế mã DEC, BR, BI hoặc BF đã tồn tại.

# **14. Risk Register — Danh mục rủi ro chuyển giao**

Các mã RISK dưới đây là đề xuất quản lý rủi ro cho những vấn đề đã được nhận diện trong quá trình phân tích.

| ID      | Rủi ro                                     | Mức độ           | Hướng xử lý                         |
| ------- | ------------------------------------------ | ---------------- | ----------------------------------- |
| RISK-01 | Giữ/đặt trùng ghế                          | Cao              | Thiết kế và kiểm thử concurrency    |
| RISK-02 | SUCCESS nhưng đơn chưa xác nhận            | Cao              | Thiết kế cơ chế đối chiếu, phục hồi |
| RISK-03 | Hết hạn đồng thời với thanh toán           | Cao              | Bảo đảm chuyển trạng thái hợp lệ    |
| RISK-04 | Hủy đơn đồng thời với thanh toán           | Cao              | Kiểm soát tính nhất quán            |
| RISK-05 | Service phụ thuộc gặp lỗi                  | Cao              | Circuit Breaker và fallback an toàn |
| RISK-06 | Thay đổi suất trong lúc tạo đơn            | Cao              | Bảo đảm nhất quán Cinema–Booking    |
| RISK-07 | Bốn service vượt định hướng 2–3 của đề bài | Trung bình–cao   | Xác nhận với giảng viên             |
| RISK-08 | Khối lượng phát triển frontend             | Trung bình       | Ưu tiên MVP                         |
| RISK-09 | Chưa xác định nhân lực và thời gian        | Chưa đánh giá đủ | Xác nhận nguồn lực                  |
| RISK-10 | Không đạt chỉ tiêu hiệu năng đề xuất       | Trung bình       | Benchmark và đánh giá thực tế       |
| RISK-11 | Tài liệu không đồng bộ giữa các giai đoạn  | Cao              | Quản lý phiên bản và RTM            |

## 13. Open Issues và Architecture Handover

GAP-01–03: cơ chế đối chiếu kéo dài, nhất quán Cinema–Booking, phục hồi SUCCESS chưa xác nhận — giai đoạn 4–5. GAP-04: đã đồng bộ tại mục 7. GAP-05: Approved, xem mục 7. GAP-06: nguồn lực, thời hạn, giảng viên chấp thuận 4 service vẫn TBD.

## **16.2. Các vấn đề chưa xác định**

| Mã         | Nội dung                                | Hướng xử lý                           |
| ---------- | --------------------------------------- | ------------------------------------- |
| NFR-TBD-01 | Cấu hình máy phát triển và demo thực tế | Xác nhận trước khi kiểm thử hiệu năng |
| NFR-TBD-02 | Timeout và ngưỡng Circuit Breaker       | Giai đoạn 4                           |
| NFR-TBD-03 | Cơ chế bảo đảm nhất quán liên dịch vụ   | Giai đoạn 4                           |
| NFR-TBD-04 | Cơ chế phục hồi thanh toán kéo dài      | Giai đoạn 4                           |
| NFR-TBD-05 | Công cụ đo hiệu năng và kiểm thử        | Giai đoạn 4–7                         |
| NFR-TBD-06 | Số thành viên và thời gian thực hiện    | Người dùng xác nhận                   |
| NFR-TBD-07 | Giảng viên chấp thuận bốn service       | Người dùng xác nhận                   |


## **15.2. Nội dung chưa xác định**

| Nội dung                                 | Giai đoạn giải quyết |
| ---------------------------------------- | -------------------- |
| Technology Stack chi tiết                | 4                    |
| Service Architecture và Dependency Graph | 4                    |
| Giao tiếp đồng bộ/bất đồng bộ            | 4                    |
| Authentication Architecture              | 4                    |
| API Gateway routing                      | 4                    |
| Circuit Breaker configuration            | 4                    |
| Cơ chế nhất quán liên dịch vụ            | 4–5                  |
| Cơ chế đối chiếu và phục hồi thanh toán  | 4–5                  |
| Database Schema, ERD                     | 5                    |
| API Contract                             | 6                    |
| Phiên bản thư viện và dependencies       | 7                    |
| Test Cases chi tiết                      | 7–8                  |
| Số thành viên và thời hạn                | Người dùng xác nhận  |
| Giảng viên chấp thuận bốn service        | Người dùng xác nhận  |

Những nội dung trên không cần được thiết kế ngay trong giai đoạn 3. Tuy nhiên, vấn đề nguồn lực và giới hạn số service có thể ảnh hưởng trực tiếp đến tính khả thi của dự án.

## 14. Kiểm tra phát hành

Kiểm kê tự động mã định danh và liên kết FR của 147 BR; đối chiếu các điều kiện trọng yếu theo quyết định đã duyệt. RTM bổ sung là ánh xạ phân tích, không phải kết quả kiểm thử hoặc chứng nhận độc lập từng câu. Các sơ đồ xuất không còn cấu trúc gốc được chuyển thành mô tả logic và Mermaid cho vòng đời. Các liên kết BF ở cấp nhóm được ghi rõ. Mọi AC-MVP chưa thực thi (Not Executed). Không tuyên bố đạt NFR trước khi kiểm thử.

Thuật ngữ: FR — Functional Requirement; BR — Business Rule; INV — Business Invariant; BF — Business Flow; BH — Business Behavior; NFR — Non-functional Requirement; RTM — Requirements Traceability Matrix; AC — Acceptance Criterion; TBD — chưa xác định; UNKNOWN — chưa xác minh kết quả; P95 — phân vị 95 của thời gian phản hồi.

## RTM bổ sung (CR-01–03)

| Quyết định | UC / FR | BR / INV | Nghiệm thu |
|---|---|---|---|---|
| CR-01 | UC-CS-17, FR-CS-23, FR-BS-09/12/15 | BR-SHOW-10/14, BR-BK-21–30, BR-TKT-01, INV-07 | AC-MVP-07/15/21: hủy có đơn, vé vô hiệu, danh sách đúng |
| CR-02 | UC-CS-16/17, FR-CS-22/23, FR-SYS-03 | BR-SHOW-09–11, BF-12.5 | AC-MVP-07: hủy vs tạo đơn/pay, restart |
| CR-03 | FR-PS-04/07/10, FR-SYS-02 | BR-PAY-05/19/23, INV-09 | AC-MVP-19: NOT_FOUND, replay, duplicate, SUCCESS muộn |

## Quy tắc hủy sát giờ chiếu

**RG-02 (Approved):** Booking phải quyết định chặn suất dưới lock trước StartTime và transaction phải commit thành công; commit có thể hoàn tất sau StartTime. Recovery tiếp tục thao tác đã xác lập kể cả sau StartTime. Nếu decision time tại hoặc sau StartTime, không tiếp nhận hủy mới; nếu chưa rõ kết quả, đối chiếu cùng operation ID, không suy diễn hoặc tự mở khóa vì timeout.


## Amendment DB-2026-11-26 — Approved
Decision Time under Lock (Approved tại 5.7): đối với Booking Payment Acceptance mới và RG-02, đọc thời gian database sau khi lấy đủ lock và kiểm tra cuối cùng; decision time phải nhỏ hơn deadline áp dụng (với payment: ExpiresAt và StartTime; với RG-02: StartTime). Quyết định chỉ có hiệu lực nếu transaction commit thành công; commit có thể hoàn tất sau deadline. Rollback không xác lập quyết định. Kết quả commit chưa rõ phải đối chiếu cùng ID; không suy diễn từ timeout. Replay thao tác đã xác lập không phải tiếp nhận mới. Không thay đổi cutoff tạo đơn.

DBD-140 (Approved tại 5.10): từ chối thay đổi thời lượng phim nếu còn bất kỳ suất chưa hủy và chưa kết thúc; giữ nguyên lịch sử suất đã kết thúc, không tính lại hàng loạt. Kiểm tra dưới movie lock, phối hợp với tạo/sửa suất.

Quy tắc này ưu tiên hơn cách diễn đạt cũ mâu thuẫn trong tài liệu. Đây là đồng bộ có mục tiêu, chưa phải semantic audit toàn bộ. Xem 05_database_design.md.
