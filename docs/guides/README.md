# Hướng dẫn cài đặt SmartMart

## Môi trường

Cài JDK 21 và 25, Android SDK Platform 37, Android SDK Platform-Tools và một máy ảo Android từ API 30.
Đặt `JAVA_HOME` tới JDK 21. Gradle chọn JDK 25 cho daemon theo `gradle/gradle-daemon-jvm.properties`.
Nếu Gradle chưa nhận một trong hai JDK, kiểm tra bằng `.\gradlew.bat -q javaToolchains` trong thư mục dự án.
Đặt `ANDROID_HOME` tới Android SDK hoặc để Android Studio thiết lập `android/local.properties` trên máy.

[Mô tả môi trường ban đầu](SmartMart_Setup_Guide.docx) được giữ để đối chiếu.
Các lệnh dưới đây dùng PowerShell 7, `sqlcmd` và một SQL Server riêng trên máy phát triển.

## Tạo dữ liệu thử

Dùng một instance SQL Server trống dành cho dự án, bật TCP/IP và xác định cổng thực tế.
Ví dụ dưới đây dùng cổng 1433 và tài khoản Windows có quyền tạo cơ sở dữ liệu.
Nếu instance đã có `SmartMart`, chọn một instance thử khác. Tệp seed có lệnh `USE SmartMart`.

Tại thư mục gốc, chạy lần lượt các lệnh sau. Tùy chọn `-f 65001` giúp đọc đúng chuỗi tiếng Việt.
Tùy chọn `-C` chỉ dành cho máy phát triển dùng chứng chỉ cục bộ.

```powershell
chcp 65001
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8
$server = 'localhost,1433'
sqlcmd -S $server -E -C -b -Q 'CREATE DATABASE SmartMart'
if ($LASTEXITCODE) { throw 'Hãy kiểm tra instance và tên cơ sở dữ liệu.' }
sqlcmd -S $server -E -C -b -d SmartMart -f 65001 -i .\database\schema\Create_20_Tables_SQLServer.sql
if ($LASTEXITCODE) { throw 'Tạo bảng thất bại.' }
sqlcmd -S $server -E -C -b -d SmartMart -f 65001 -i .\database\seed\Seed_Data.sql
if ($LASTEXITCODE) { throw 'Nạp dữ liệu thất bại.' }
```

Có thể dùng SSMS để chạy [lược đồ](../../database/schema/Create_20_Tables_SQLServer.sql) và
[toàn bộ tệp seed](../../database/seed/Seed_Data.sql) theo đúng thứ tự. Chọn `SmartMart` trước khi chạy.
Đợt thứ hai trong tệp seed nạp tồn kho và đơn hàng mẫu. Kiểm tra kết quả trên cơ sở dữ liệu vừa tạo.

```sql
SELECT COUNT(*) AS SoBang FROM sys.tables WHERE is_ms_shipped = 0;
SELECT p.SKU, p.ProductName, p.Price, i.QuantityOnHand
FROM dbo.Products AS p
JOIN dbo.Inventory AS i ON i.ProductID = p.ProductID
WHERE p.IsActive = 1
ORDER BY p.SKU;
```

Kết quả gồm 20 bảng và tám sản phẩm từ `TEST001` đến `TEST008` có tồn kho.
Các giá trị mật khẩu trong dữ liệu mẫu chỉ dùng để minh họa. Hãy đăng ký tài khoản mới trên ứng dụng.

## Cấu hình backend

Ví dụ này dùng tài khoản SQL Server đã được cấp quyền đọc và ghi trên cơ sở dữ liệu thử.
Thông tin đăng nhập chỉ tồn tại trong môi trường của phiên PowerShell và các tiến trình con.
Tạo khóa thử một lần cho mỗi phiên. Đổi khóa sẽ làm các token đã ký bằng khóa trước hết hiệu lực.

```powershell
$env:DB_URL = 'jdbc:sqlserver://localhost:1433;databaseName=SmartMart;encrypt=true;trustServerCertificate=true'
$env:DB_USERNAME = Read-Host 'Tài khoản SQL thử nghiệm'
$env:DB_PASSWORD = Read-Host 'Mật khẩu SQL' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

Nếu chạy từ IntelliJ IDEA, cấp cùng bốn biến cho cấu hình chạy cục bộ. Giữ thông tin kết nối ngoài Git.
`JWT_EXPIRATION` là thời hạn phiên tính theo mili giây, mặc định 86.400.000.
Thiết lập tin cậy chứng chỉ trong ví dụ chỉ áp dụng cho máy thử cục bộ.

Thực hiện [các lệnh build và chạy máy chủ](../../README.md#bắt-đầu) trong cùng phiên.
Kiểm thử tích hợp dùng SQL Server thật, kiểm tra cấu trúc bảng và hoàn tác giao dịch sau từng ca.
Dùng dữ liệu thử riêng vì các cột tự tăng vẫn có thể nhảy số sau khi hoàn tác.

## Kiểm thử trên máy ảo

1. Bật máy chủ ở cổng 8080. Kiểm tra `GET /api/health` và `GET /api/products` trên máy phát triển.
2. Dùng máy ảo sạch, kiểm tra thiết bị bằng `adb devices`. Trên máy ảo, `10.0.2.2` trỏ đến máy phát triển.
3. Giữ `TEST001` và `TEST002` đang bán. Bài kiểm thử sản phẩm ngừng bán cần thêm một SKU riêng.
   Chạy đoạn SQL sau **chỉ trên cơ sở dữ liệu thử vừa tạo** và ghi lại `ProductID` được trả về.

```sql
IF DB_NAME() <> N'SmartMart' THROW 50001, N'Sai cơ sở dữ liệu thử', 1;
INSERT INTO dbo.Products (CategoryID, SKU, ProductName, Price, IsActive)
OUTPUT INSERTED.ProductID
SELECT TOP (1) CategoryID, 'TEST-INACTIVE', N'Sản phẩm thử ngừng bán', 4500, 0
FROM dbo.Categories
ORDER BY CategoryID;
```

Chạy lệnh tại `android/`. Chỉ dùng một thiết bị thử đang kết nối để kết quả dễ đối chiếu.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

`ProductListE2eTest` dùng `TEST-INACTIVE` theo mặc định. Nếu đã có SKU ngừng bán khác, bỏ qua bước thêm dòng
và truyền `"-Pandroid.testInstrumentationRunnerArguments.inactiveSku=SKU_THU"` cho Gradle với mã tương ứng.
Khi hoàn tất, chỉ xóa dòng do chính bạn thêm. Thay `0` bằng `ProductID` nhận được ở bước trên.

```sql
DECLARE @TestId BIGINT = 0;
DELETE FROM dbo.Products
WHERE ProductID = @TestId AND SKU = 'TEST-INACTIVE' AND IsActive = 0
  AND ProductName = N'Sản phẩm thử ngừng bán';
```

Kết quả nằm trong `backend/build/reports/tests/test/`, `android/app/build/reports/tests/testDebugUnitTest/`
và `android/app/build/reports/androidTests/connected/`. Nếu tìm kiếm không trả dữ liệu, kiểm tra cổng máy chủ,
trạng thái sản phẩm và cả hai đợt seed trước khi chạy lại.

## Trợ lý AI trên máy ảo

Từ thư mục gốc, dùng Python 3.12 và một thư mục riêng cho môi trường ảo, mô hình và chỉ mục.
Dịch vụ đọc danh mục SQL Server khi chạy `ingest.py`. Dùng tài khoản chỉ cần quyền đọc
`Products` và `Categories` trên cơ sở dữ liệu phát triển.

```powershell
$runtime = Join-Path $HOME 'SmartMart-runtime'
$env:CHROMA_PATH = Join-Path $runtime 'chroma_db'
$env:HF_HOME = Join-Path $runtime 'models'
py -3.12 -m venv "$runtime\venv"
$python = "$runtime\venv\Scripts\python.exe"
Set-Location rag-service
& $python -m pip install -r requirements.txt
& $python -m unittest discover -v
```

Trình kiểm thử dùng dữ liệu giả lập và không cần khóa. Trong cùng cửa sổ PowerShell, nạp chỉ mục
từ SQL Server rồi khởi động FastAPI. Lần nạp đầu tiên cần mạng để tải mô hình đa ngôn ngữ.
Nếu đã cấu hình `DB_USERNAME` và `DB_PASSWORD` cho backend, có thể dùng lại hai biến này.

```powershell
$env:DB_SERVER = 'localhost,1433'
$env:DB_NAME = 'SmartMart'
if (!$env:DB_USERNAME) { $env:DB_USERNAME = Read-Host 'Tên đăng nhập SQL' }
if (!$env:DB_PASSWORD) { $env:DB_PASSWORD = Read-Host 'Mật khẩu SQL' -MaskInput }
& $python ingest.py
if ($LASTEXITCODE -ne 0) { throw 'Kiểm tra kết nối SQL và mô hình trước khi mở dịch vụ.' }
if (!$env:GEMINI_API_KEY) { $env:GEMINI_API_KEY = Read-Host 'Khóa Gemini' -MaskInput }
& $python -m uvicorn main:app --host 127.0.0.1 --port 8001
```

Sau khi thay đổi giá, danh mục hoặc trạng thái kinh doanh, dừng FastAPI và chạy lại bước nạp.
Mỗi lần nạp thành công sẽ loại khỏi chỉ mục những sản phẩm không còn bán.
Chỉ dùng một thư mục `CHROMA_PATH` cho mỗi cơ sở dữ liệu. Đặt `GEMINI_MODEL` nếu cần chọn
một mô hình khác được cấp quyền. Giữ khóa trong môi trường của tiến trình Python.

Mở **Khách hàng → Trợ lý AI**, hỏi giá sữa tươi 1 lít và đối chiếu với `TEST002` trong danh mục.
Kiểm tra phản hồi của `POST /api/rag/chat` có câu trả lời và danh sách nguồn.
`GET /` chỉ cho biết dịch vụ đã khởi động. Câu hỏi và thông tin sản phẩm truy xuất được sẽ gửi
đến Gemini. Tránh nhập thông tin cá nhân. Nếu khách chưa đăng nhập, nút **Thêm vào giỏ**
đưa khách tới màn hình đăng nhập. Khách bấm lại sau khi quay về hội thoại để xác nhận thêm hàng.

Khi kiểm thử với backend chạy trên cổng riêng, truyền cùng tùy chọn Gradle cho cả ứng dụng và
bộ kiểm thử, ví dụ `.\gradlew.bat -PsmartmartPort=18080 connectedDebugAndroidTest` tại `android/`.
Bỏ tùy chọn này để dùng cổng 8080 mặc định.
