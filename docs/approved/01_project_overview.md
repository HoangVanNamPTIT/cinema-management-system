# Consolidated source

Các phần dưới đây giữ nội dung nguồn, chỉ cập nhật tham chiếu tên tệp. Danh sách upload cũ là lịch sử; dùng inventory trong 00_project_status.md. Bằng chứng JSON/Python và manifest nằm trong CMS_source_archive.zip.


---

# Phần 1 — 01_project_overview.md (nguồn gốc)

# Project Overview — Giai đoạn 1

> **Trạng thái chuyển giao: Approved with Conditions.** Người dùng chốt giai đoạn 4 có điều kiện. Release Gate đầy đủ chưa đạt; nội dung chưa audit không được coi là đặc tả đã kiểm chứng. Các quyết định SIM-01-R2, SIM-02, SIM-03-R1, SIM-04, SIM-05, CR-01–03 và RG-02 đã duyệt có ưu tiên đối với quy định cũ mâu thuẫn. Nếu phát hiện mâu thuẫn ảnh hưởng thiết kế, báo cáo và xử lý trước phần việc bị ảnh hưởng; không tự thay đổi nghiệp vụ. Xem 00_project_status.md.

**Trạng thái: Đã được người dùng phê duyệt.**

## 1. Tổng quan

- Tên tiếng Việt: Hệ thống quản lý rạp chiếu phim theo kiến trúc Microservice.
- Tên tiếng Anh: Microservices-Based Cinema Management System.
- Môn học: Phát triển phần mềm hướng dịch vụ.
- Mục tiêu: bài tập lớn có tính ứng dụng, độ khó vừa phải, ưu tiên hoàn thiện, demo, kiểm thử và báo cáo; mục tiêu điểm từ 7 trở lên, không phải cam kết điểm.
- Bài toán: quản lý tài khoản, phim và hoạt động chiếu phim, đặt vé theo ghế cụ thể, thanh toán mô phỏng.

## 2. Quyết định đã phê duyệt

| Mã | Quyết định |
|---|---|
| DEC-01 | Đề tài quản lý rạp chiếu phim |
| DEC-02 | Kiến trúc Microservice |
| DEC-03 | Java Spring Boot |
| DEC-04 | Bốn Microservice nghiệp vụ |
| DEC-05 | API Gateway và Circuit Breaker |
| DEC-06 | Một rạp có nhiều phòng chiếu |
| DEC-07 | Đặt vé theo ghế cụ thể |
| DEC-08 | Thanh toán mô phỏng |

## 3. Phân chia nghiệp vụ

| Service | Trách nhiệm |
|---|---|
| User Service | Tài khoản, xác thực, phân quyền |
| Cinema Service | Phim, phòng chiếu, suất chiếu, giá vé |
| Booking Service | Đặt vé, tình trạng đặt ghế theo suất chiếu, xác nhận vé |
| Payment Service | Giao dịch và kết quả thanh toán mô phỏng |
| API Gateway | Điểm truy cập thống nhất; không tính vào bốn service nghiệp vụ |

Circuit Breaker là pattern, không phải service độc lập. Vị trí áp dụng và giao tiếp xem tài liệu kiến trúc giai đoạn 4.

## 4. Luồng nghiệp vụ tổng quát

Khách hàng đăng nhập, tìm phim, chọn suất chiếu và ghế, tạo đơn, thanh toán mô phỏng. Thanh toán thành công hợp lệ dẫn đến xác nhận đơn và vé; thất bại cho phép thử lại nếu đơn còn hợp lệ hoặc hủy theo quy định. Quản trị viên quản lý tài nguyên rạp và theo dõi hoạt động đặt vé, thanh toán.

Các vấn đề kỹ thuật trọng tâm: tương tác liên dịch vụ thực tế thay vì các CRUD rời rạc, chống đặt trùng ghế, quản lý trạng thái đơn và thanh toán, xử lý lỗi service phụ thuộc.

## 5. Giới hạn và chuyển giao

Định hướng 4 service thay thế phương án 3 service (gộp Booking/Payment) từng được đề xuất. Không triển khai thanh toán tiền thật. Các lựa chọn chi tiết giai đoạn 2 nằm trong `02_project_scope.md`; trạng thái hiện hành nằm trong `00_project_status.md`. Các quyết định kiến trúc đã được phê duyệt tại giai đoạn 4; trạng thái phát hành xem Project Status. Cơ sở dữ liệu, API và phiên bản thư viện cụ thể chưa chốt.
