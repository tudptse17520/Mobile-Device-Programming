# UTH Todo

**Bài thực hành Tuần 08–10 · Lập trình Thiết bị Di động**

UTH Todo (UTH SmartTasks) là ứng dụng Android quản lý công việc học tập và sinh hoạt. Bản này hoàn thiện kiến trúc MVVM bằng Kotlin, Jetpack Compose và ViewModel. Chế độ khách dùng dữ liệu mẫu hoặc API TryApps. Tài khoản Google lưu và đồng bộ công việc qua Cloud Firestore.

[Thiết kế UTH Todo V2 trên Figma](https://www.figma.com/design/ItFPuy9lA4O0vzoeGlAQtl/UTH-Mobile--Copy-?node-id=0-1&m=dev) · [Prototype, luồng và API trên TryApps](https://share.tryapps.store/p/teach/thiet-bi-di-dong/)

## Chạy nhanh

1. Giải nén source và mở thư mục `UTHSmartTasks` trong Android Studio.
2. Cài Android SDK 37 nếu IDE yêu cầu, đồng bộ Gradle rồi chạy cấu hình `app` trên máy ảo hoặc thiết bị Android 7.0 trở lên.
3. Qua các màn giới thiệu và chọn **Dùng thử không cần tài khoản**. Chế độ này chạy được với dữ liệu mẫu ngay khi chưa đặt cấu hình Firebase hoặc token.

Để build và chạy unit test từ thư mục dự án trên Windows, dùng Gradle Wrapper:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

## Tính năng

| Màn hình | Có thể thử |
|---|---|
| Trang chủ | Xem công việc hôm nay, tiến độ hoàn thành và số việc còn lại theo nhóm. |
| Danh sách | Tìm theo tên, lọc Học tập hoặc Cuộc sống, xem việc cần làm và đã xong. |
| Thêm mới và Chi tiết | Tạo, sửa, xóa và đánh dấu hoàn thành. Chọn hạn, mức ưu tiên, nhắc việc và quản lý việc nhỏ. |
| Thông báo | Xem lời nhắc, việc quá hạn và đánh dấu đã đọc. Mục **Demo thông báo MVVM** trong Cài đặt chuyển từ danh sách mẫu sang màn trống sau 10 giây. |
| Cài đặt và Hồ sơ | Đổi giao diện, màu và cỡ chữ. Đăng nhập Google, cập nhật tên, đồng bộ và đăng xuất khi có cấu hình Firebase. |

## Kiến trúc MVVM (Tuần 08–09)

- **View** hiển thị trạng thái của màn hình bằng Compose và chuyển thao tác người dùng qua callback. Skeleton xuất hiện ở Trang chủ, Danh sách và Thông báo khi đang tải mà chưa có dữ liệu.
- **ViewModel** quản lý trạng thái form, bộ lọc, thống kê, thông báo và hồ sơ. `TaskViewModel` là nơi bắt đầu tìm hiểu luồng công việc từ UI đến dữ liệu.
- **Model và dữ liệu** dùng `TaskSources` để chọn nguồn theo phiên. Chế độ khách dùng dữ liệu mẫu hoặc TryApps qua Retrofit và lưu cục bộ bằng Room. Tài khoản Google đồng bộ qua Firestore theo UID.

## Lưu trữ cục bộ (Tuần 10)

- **Preferences DataStore** lưu chế độ sáng/tối, màu chủ đạo và cỡ chữ. App tự chuyển ba giá trị này từ SharedPreferences khi nâng cấp.
- **SharedPreferences** lưu tùy chọn nhắc việc, âm thanh, tổng kết và trạng thái đã đọc.
- **Room** lưu công việc và việc nhỏ của khách qua các lần mở app. Chế độ dữ liệu mẫu chỉ khởi tạo danh sách một lần. Chế độ TryApps giữ danh sách đã tải và các thay đổi đã được API chấp nhận.

Xem các bước thử trong [bài Tuần 10](../../Tuan-10/).

## API TryApps

Thêm `mockApiToken=YOUR_MOCK_API_TOKEN` vào `local.properties` ở thư mục gốc dự án, rồi build lại để chế độ khách gọi API. Dùng token do lớp cấp. Base URL là `https://share.tryapps.store/mock/teach/`.

| Method | Đường dẫn | Thao tác |
|---|---|---|
| GET | `tasks` | Lấy danh sách |
| GET | `tasks/{id}` | Lấy chi tiết |
| POST | `tasks` | Tạo công việc |
| PATCH | `tasks/{id}` | Sửa trường đã đổi, trạng thái hoàn thành hoặc việc nhỏ |
| DELETE | `tasks/{id}` | Xóa công việc |

TryApps dùng phản hồi mẫu. App giữ các thay đổi CRUD đã được API chấp nhận trong Room và áp dụng chúng khi tải lại danh sách. Nếu mất mạng, có thể xem dữ liệu đã tải. Thao tác ghi TryApps vẫn cần kết nối. Để đồng bộ giữa các thiết bị, dùng tài khoản Google với Firestore.

## Firebase và nhắc việc

- **Đăng nhập và đồng bộ** cần `app/google-services.json` của ứng dụng Android đăng ký với package `com.example.uthsmarttasks`. Bật Google Sign-In, thêm fingerprint của khóa ký APK và áp dụng [`firestore.rules`](./firestore.rules) cho cơ sở dữ liệu `(default)`. Dữ liệu nằm tại `users/{uid}/tasks/{taskId}`.
- **Nhắc việc trên Android** cần bật **Nhắc việc**, cấp quyền thông báo và bật **Nhắc tôi** khi đặt hạn trong tương lai. App đặt lịch trước hạn 15 phút trong ngày đến hạn. Mục **Nhắc đúng giờ** mở quyền báo thức trên thiết bị hỗ trợ. **Tổng kết cuối ngày** đặt lịch lúc 21:00.
- **Firebase bổ sung** gồm Crashlytics để nhận báo cáo lỗi, FCM để thử push từ Firebase Console và Storage Emulator để thử ảnh đại diện. Trong bản debug, lấy mã thử FCM tại **Cài đặt → Thông báo Android → Mã FCM kiểm thử**.

Để thử ảnh đại diện trên Android Emulator, khởi động Storage Emulator từ thư mục dự án rồi chọn ảnh trong Hồ sơ:

```powershell
npx firebase-tools emulators:start --only storage --project uth-smart-tasks-821b9
```

`google-services.json` và `local.properties` được cấu hình trên máy chạy dự án.
