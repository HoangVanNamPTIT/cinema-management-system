# Cinema Management System

Cinema Management System (CMS) là dự án quản lý rạp chiếu phim theo kiến trúc microservices.

## Trạng thái

Giai đoạn 7 đã hoàn tất lập kế hoạch có điều kiện (Planning Completed with Conditions). Triển khai và giai đoạn 8 đang ở trạng thái Not Started. Repository hiện lưu bộ tài liệu bootstrap. Xem [Project Status](docs/approved/00_project_status.md) để biết trạng thái hiện hành.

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
