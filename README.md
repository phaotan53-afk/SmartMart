# SmartMart

Ứng dụng mua sắm của nhóm SmartMart, Trường Đại học Quy Nhơn. Khách hàng có thể tìm sản phẩm, quản lý giỏ hàng,
chọn địa chỉ, áp dụng voucher và theo dõi đơn. Nhân viên kho xem danh sách sản phẩm. Quản trị viên tra cứu,
xác nhận hoặc hủy đơn và hoàn lại số lượng tồn kho.

## Bắt đầu

Dùng nhánh `SmartMart`. Mở [android](android/) trong Android Studio và [backend](backend/) trong IntelliJ IDEA.
Mỗi dự án có Gradle Wrapper riêng. Các lệnh dưới đây chạy bằng PowerShell 7 từ thư mục gốc của kho.

| Thành phần | Yêu cầu |
| --- | --- |
| Backend | Kotlin, Spring Boot 4.1.2 và JDK 21 cho Java toolchain |
| Gradle | JDK 25 cho daemon của cả hai dự án |
| Android | SDK Platform 37, máy ảo API 30 trở lên, đã kiểm thử trên API 36 |
| Dữ liệu | SQL Server với cơ sở dữ liệu `SmartMart` riêng cho phát triển và kiểm thử |

1. Làm theo [hướng dẫn cài đặt](docs/guides/README.md) để tạo 20 bảng và nạp hai đợt dữ liệu mẫu.
2. Trong cùng cửa sổ PowerShell, đặt `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` và `JWT_SECRET` theo hướng dẫn.
3. Chạy kiểm thử backend. Khi kiểm thử thành công, khởi động máy chủ.

```powershell
Set-Location backend
.\gradlew.bat clean test
if ($LASTEXITCODE -eq 0) { .\gradlew.bat bootRun }
```

Trong cửa sổ thứ hai, kiểm tra trường `status` của máy chủ trả về `UP` trước khi mở ứng dụng.

```powershell
Invoke-RestMethod 'http://127.0.0.1:8080/api/health'
Set-Location android
.\gradlew.bat clean testDebugUnitTest assembleDebug compileDebugAndroidTestKotlin
```

Khởi động máy ảo, chọn cấu hình `app` và nhấn **Run** trong Android Studio hoặc chạy `.\gradlew.bat installDebug`
tại `android/`. Ứng dụng kết nối máy chủ trên máy phát triển qua `http://10.0.2.2:8080/`.
Tệp APK nằm tại `android/app/build/outputs/apk/debug/app-debug.apk`.

Để hỏi giá hoặc tìm sản phẩm bằng **Trợ lý AI**, xem [hướng dẫn chạy dịch vụ RAG](docs/guides/README.md#trợ-lý-ai-trên-máy-ảo).
Dịch vụ Python dùng ChromaDB và Gemini qua cổng 8001. Các màn hình mua hàng vẫn dùng Spring Boot.

## Thử một đơn hàng

Chọn **Khách hàng**, đăng ký tài khoản thử và lưu một địa chỉ nhận hàng. Tìm `TEST002`, thêm hai hộp sữa vào giỏ
rồi áp dụng `WELCOME10`. Với dữ liệu mẫu, tiền hàng là 64.000 đ, giảm 6.400 đ, phí giao hàng 30.000 đ.
Tổng trước xác nhận là **87.600 đ**. Mở lịch sử mua hàng để đối chiếu số tiền và trạng thái đơn do máy chủ trả về.

Để chạy các bài kiểm thử trên máy ảo, chuẩn bị sản phẩm ngừng bán theo
[hướng dẫn kiểm thử thiết bị](docs/guides/README.md#kiểm-thử-trên-máy-ảo), giữ backend đang chạy rồi dùng
`.\gradlew.bat connectedDebugAndroidTest` tại `android/`.

## Tài liệu và mã nguồn

| Đường dẫn | Nội dung |
| --- | --- |
| [Kiến trúc](docs/ARCHITECTURE.md) | Luồng xử lý, phân quyền, hợp đồng API và cách tổ chức mã |
| [Phân công](docs/FEATURE_OWNERSHIP.md) | Thành viên, Jira và các bộ kiểm thử theo sprint |
| [Cơ sở dữ liệu](database/) | Lược đồ SQL Server, DBML, dữ liệu mẫu và bảng khóa |
| [Thiết kế](docs/architecture/) | Sơ đồ quan hệ và tài liệu thiết kế gốc |
| [Postman](tools/postman/) | Tài nguyên và biến dùng chung của workspace |
| [Minh chứng Sprint 3](docs/evidence/sprint3-thanh/) | Ảnh chụp và bộ kiểm thử đơn hàng tương ứng |
| [Đóng góp](CONTRIBUTING.md) | Cách tạo nhánh, kiểm tra và gửi thay đổi |
