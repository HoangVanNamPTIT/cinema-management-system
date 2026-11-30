# Cinema Management System

Cinema Management System (CMS) là dự án quản lý rạp chiếu phim theo kiến trúc microservices.

## Trạng thái

Giai đoạn 7 đã hoàn tất lập kế hoạch có điều kiện (Planning Completed with Conditions). Công việc triển khai đang ở phần nền tảng Maven của INC01. Giai đoạn 8 chưa bắt đầu. Xem [Project Status](docs/approved/00_project_status.md) để biết trạng thái hiện hành.

## Kiến trúc dự kiến

Monorepo dự kiến gồm một React SPA và năm ứng dụng Java triển khai độc lập. API Gateway dùng mô hình reactive. Bốn dịch vụ User, Cinema, Booking và Payment dùng mô hình MVC, mỗi dịch vụ sở hữu cơ sở dữ liệu riêng. Xem [thiết kế kiến trúc](docs/approved/04_system_architecture.md) và [tài liệu bàn giao](docs/approved/07_codex_implementation_handoff.md).

## Cấu trúc tài liệu

| Đường dẫn | Nội dung |
| --- | --- |
| [AGENTS.md](AGENTS.md) | Quy tắc làm việc trong repository |
| [docs/approved/](docs/approved/) | Tài liệu thiết kế, kế hoạch và trạng thái đã phê duyệt |
| [docs/contracts/](docs/contracts/) | Hợp đồng OpenAPI của bốn dịch vụ |
| [docs/handoff/](docs/handoff/) | Tài liệu PILOT-01 và mẫu bàn giao, báo cáo |
| [docs/evidence/](docs/evidence/) | Nơi lưu bằng chứng xác minh khi có |

## Môi trường phát triển

Dùng Java 21 và Maven Wrapper 3.3.4, với Maven 3.9.16 được ghim trong Wrapper. Trên máy đã chuẩn bị môi trường CMS tại ổ F:, nạp cấu hình cho phiên PowerShell hiện tại rồi xác minh Maven reactor:

```powershell
. F:\cms-dev\cms-shell.ps1
Set-Location backend
.\mvnw.cmd -B -ntp verify
```

Maven reactor gồm năm mô-đun. Mỗi mô-đun có cấu hình riêng trong `src/main/resources/application.yml`. Cổng mặc định lần lượt là Gateway 8080, User 8081, Cinema 8082, Booking 8083 và Payment 8084. Có thể đặt `SERVER_PORT` riêng cho từng tiến trình. [.env.example](.env.example) liệt kê các biến cấu hình. Spring Boot nhận biến từ môi trường của tiến trình.

Các mô-đun hiện có cấu hình và phụ thuộc Maven. Điểm khởi động, cấu hình cơ sở dữ liệu và triển khai tích hợp thuộc các phần bàn giao tiếp theo. Giữ MySQL80 hiện có. Khi chạy kiểm tra với MySQL trong container, dùng mạng container hoặc cổng host tạm thời để tránh cổng 3306 hiện có.
