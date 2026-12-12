# Tuần 10 · Tuần cuối

Sau khi chuyển đổi kiến trúc ở [Tuần 08–09](../Tuan-08/), [UTH Todo](../Tuan-06/UTHSmartTasks/) bổ sung lưu trữ cục bộ. Chế độ khách lưu công việc trên thiết bị. Tài khoản Google tiếp tục đồng bộ công việc riêng qua Firestore.

| Công nghệ | Dữ liệu lưu trên thiết bị |
|---|---|
| SharedPreferences | Tùy chọn nhắc việc, âm thanh, tổng kết và trạng thái đã đọc. |
| Preferences DataStore | Giao diện sáng/tối, màu chủ đạo và cỡ chữ. Giá trị cũ được chuyển tự động từ SharedPreferences. |
| Room | Công việc và việc nhỏ của khách, danh sách đã tải từ TryApps và các thay đổi đã được API chấp nhận. |

## Cách thử

1. Mở app bằng chế độ khách với dữ liệu mẫu (chưa đặt token), đổi giao diện rồi tạo một công việc và thêm việc nhỏ.
2. Đóng hẳn app, mở lại và vào chế độ khách. Giao diện và công việc đã lưu vẫn còn.
3. Để thử TryApps, [cấu hình token](../Tuan-06/UTHSmartTasks/#api-tryapps), build lại rồi tải danh sách khi có mạng. Khi mở lại app lúc mất mạng, danh sách đã lưu vẫn xem được.

TryApps trả dữ liệu mẫu. Thao tác tạo, sửa và xóa cần kết nối. App lưu kết quả trên thiết bị sau khi API chấp nhận yêu cầu.
