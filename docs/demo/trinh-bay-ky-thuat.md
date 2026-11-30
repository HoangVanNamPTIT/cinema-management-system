# Trình bày đồ án Frame Cinema

## Chuẩn bị

Mở PowerShell ở thư mục gốc, khởi động Docker Desktop và chạy:

```powershell
. F:/cms-dev/cms-shell.ps1
docker compose --env-file .tmp/demo/demo.env -p cms-demo up -d --no-build --wait
powershell -NoProfile -ExecutionPolicy Bypass -File deploy/seed-demo.ps1
node deploy/demo-center.mjs
```

Mở [Technical Demo Center](http://127.0.0.1:8099), bấm **Làm mới trạng thái** và kiểm tra bảy dịch vụ đều là **healthy**. Mở [Frame Cinema](http://127.0.0.1:8088) ở tab khác. Dùng tài khoản demo trong tệp môi trường cục bộ. Với máy chưa có ảnh Docker, xem [hướng dẫn dựng và cấu hình](../../deploy/README.md).

| Kịch bản | Vấn đề và giải pháp | Thao tác và kết quả quan sát |
| --- | --- | --- |
| API Gateway | Trình duyệt cần một điểm truy cập. Gateway định tuyến theo API và kiểm tra quyền truy cập. | Bấm **API Gateway**. Xem danh sách phim trả 200, tài nguyên cần đăng nhập trả 401, phim không tồn tại trả 404, và lệnh cập nhật suất chiếu trả 403. Đối chiếu mã lỗi và mã tương quan trong bằng chứng. |
| Database per Service | Dịch vụ chỉ được truy cập dữ liệu thuộc sở hữu của mình. MySQL dùng tài khoản ứng dụng riêng theo schema. | Bấm **Database isolation**. Bốn tài khoản đọc được schema của mình và bị từ chối khi đọc ba schema còn lại. |
| Đặt ghế đồng thời | Hai khách có thể chọn cùng một ghế. Booking và Cinema phối hợp để chỉ một yêu cầu giữ được ghế. | Bấm **Concurrent booking**. Xem một yêu cầu thành công và một yêu cầu xung đột. Lần kiểm tra tiếp theo trả ghế không khả dụng. Probe hủy đơn đang chờ để trả ghế. |
| Idempotency | Khách có thể gửi lại yêu cầu sau lỗi mạng. Khóa idempotency liên kết yêu cầu lặp với đơn ban đầu. | Bấm **Idempotency**. So sánh ID đơn của HTTP 201 và HTTP 200. Probe hủy đơn đang chờ sau khi kiểm tra. |
| Phục hồi thanh toán | Người dùng có thể mất phản hồi dù hệ thống đã xử lý thanh toán. Giao diện đối chiếu trạng thái đơn hoặc gửi lại đúng yêu cầu. | Bấm **Payment recovery**. Edge bỏ một phản hồi thanh toán thành công. Bằng chứng hiển thị HTTP 200 bị bỏ và giao diện lấy được vé hợp lệ. Thanh toán mô phỏng đã xác nhận được lưu trong dữ liệu demo. |
| Hủy suất chiếu phân tán | Hủy suất phải đóng đặt vé và cập nhật đơn liên quan. Cinema điều phối hủy với Booking. | Bấm **Distributed cancellation**. Probe tạo suất riêng lúc 06:00 ngày mai, đặt một ghế, rồi hủy suất. Đơn chuyển sang CANCELLED và suất biến mất khỏi danh sách công khai. Bản ghi đã hủy được giữ lại. Nếu gián đoạn, dùng Admin Showtimes để hủy suất thử và kiểm tra lại trạng thái. |
| Circuit Breaker | Khi Cinema lỗi, Booking cần phản hồi nhanh và chỉ thử lại có kiểm soát. CB01 của Booking xuất số liệu qua Actuator nội bộ. | Chọn **Circuit Breaker của Booking** và chạy khi không có người khác dùng bản demo. Runner tạm dừng riêng Cinema trong Compose. Quan sát CLOSED → OPEN, HTTP 503 và bộ đếm từ chối tăng trong khi bộ đếm lỗi gọi xuống Cinema giữ nguyên. Runner tiếp tục Cinema và kiểm tra HALF_OPEN → CLOSED sau ba lượt lấy sơ đồ ghế thành công. |
| Phục hồi môi trường | Dịch vụ có thể dừng trong lúc chuẩn bị trình bày. Compose khởi động lại từ ảnh hiện có và giữ volume. | Bấm **Restore Compose services** và kiểm tra bảy trạng thái healthy. |

## Trình tự trình bày

1. Trên Frame Cinema, mở một phim, chọn suất, chọn ghế và thanh toán mô phỏng để hiển thị vé.
2. Mở Administration và đối chiếu đơn với bản ghi thanh toán.
3. Chọn từng kịch bản, trình bày vấn đề, giải pháp và luồng minh họa. Bấm **Chạy kịch bản** rồi đối chiếu kết quả kỳ vọng với bằng chứng thực tế trong mục **Kết quả trực tiếp**. Bảng trên dùng tên kỹ thuật để đối chiếu với mã nguồn. Kết quả trực tiếp chỉ xuất hiện sau khi chạy probe.
4. Chọn **Phục hồi dịch vụ Compose** và chạy nếu cần. Bấm **Làm mới trạng thái** để kiểm tra lại. Đóng runner bằng Ctrl+C trong cửa sổ đã khởi chạy. Compose tiếp tục phục vụ Frame Cinema.
