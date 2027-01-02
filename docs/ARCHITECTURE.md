# Kiến trúc SmartMart

SmartMart gồm một ứng dụng Android dùng Jetpack Compose, một dịch vụ Spring Boot và cơ sở dữ liệu SQL Server.
Ứng dụng gọi HTTP qua cổng 8080. Máy chủ kiểm tra quyền, tính tiền và ghi nhận thay đổi trong giao dịch.

```mermaid
flowchart LR
  App["MainActivity và SmartMartApp"] --> Nav["SmartMartNavHost"]
  App --> DI["AppContainer"]
  Nav --> UI["Màn hình và ViewModel"]
  DI --> Data["Repository và API client"]
  UI --> Domain["Mô hình và gateway"]
  Data --> Domain
  Data --> Core["core.network và core.local"]
  Data -->|HTTP 8080| API["Controller"]
  Data -->|HTTP 8001| RAG["FastAPI"]
  RAG --> Index["ChromaDB"]
  RAG --> Gemini["Gemini"]
  API --> Service["Service"]
  Service --> JPA["Repository JPA"]
  JPA --> SQL[("SQL Server")]
```

## Android

Mã nguồn nằm trong [com.example.smartmart](../android/app/src/main/java/com/example/smartmart/).
Dự án có một mô-đun Gradle `app`. Cấu trúc theo tính năng giúp tìm màn hình, dữ liệu và kiểm thử của cùng nghiệp vụ.

| Vị trí | Trách nhiệm |
| --- | --- |
| `MainActivity.kt`, `SmartMartApp.kt` | Thiết lập giao diện gốc, giữ `AppContainer` theo vòng đời Activity |
| `di/AppContainer.kt` | Khởi tạo Retrofit, các repository, gateway và `ViewModelProvider` |
| `navigation/SmartMartDestination.kt` | Khai báo các màn hình có thể điều hướng tới |
| `navigation/SmartMartNavHost.kt` | Điều phối chọn vai trò, tab, đăng nhập, quay lại và màn hình đơn hàng |
| `core/common` | Trạng thái giao diện, định dạng tiền, ngày và trạng thái đơn |
| `core/local`, `core/network` | Lưu token bằng DataStore, gắn token vào yêu cầu, đọc lỗi HTTP |
| `core/designsystem` | Màu, kiểu chữ, nút quay lại và thanh điều hướng dùng chung |

Mã khởi tạo và điều hướng kết nối các tính năng. Mã trong `core` dùng được độc lập với `feature`.
Trong từng tính năng, `domain` mô tả dữ liệu và giao diện truy cập, `data` thực hiện truy cập máy chủ,
`presentation` quản lý giao diện và trạng thái. Màn hình có thể nhận gateway trực tiếp hoặc qua ViewModel.

- `auth` và `profile` xử lý tài khoản, phiên đăng nhập và hồ sơ.
- `chatbot` dùng Retrofit riêng, không gắn JWT. FastAPI truy xuất nguồn từ ChromaDB và gửi
  ngữ cảnh kèm câu hỏi đến Gemini. Chỉ ứng dụng Android gọi API giỏ hàng sau khi khách chọn sản phẩm.
  Khi đăng xuất, ứng dụng hủy các yêu cầu đang chạy và xóa hội thoại trong bộ nhớ.
- `catalog` dùng chung sản phẩm, danh mục và bộ lọc. `warehouse` dùng lại dữ liệu sản phẩm của `catalog`.
- `cart` chuyển giỏ hiện tại cho `checkout`. Thanh toán lấy địa chỉ từ `address` qua `AddressGateway`.
- `order` hiển thị lịch sử, chi tiết và tiến trình. `admin/order` quản lý danh sách và thao tác trên đơn.

## Backend

[SmartmartBackendApplication](../backend/src/main/kotlin/com/smartmart/smartmart_backend/) đặt ở gói gốc
`com.smartmart.smartmart_backend`. Spring quét các thành phần, thực thể và repository bên dưới gói này.
Dự án tạo một ứng dụng Spring Boot. Mỗi thư mục trong `modules` quản lý một nhóm nghiệp vụ.

| Mô-đun | Phạm vi và tuyến chính |
| --- | --- |
| `auth`, `user` | Đăng ký, đăng nhập, đăng xuất tại `/api/auth` và hồ sơ tại `/api/users/me` |
| `address` | Quản lý địa chỉ và địa chỉ mặc định tại `/api/addresses` |
| `catalog` | Danh mục, sản phẩm và tìm kiếm tại `/api/categories`, `/api/products`, `/api/nhan/products` |
| `inventory` | Tồn kho và nhật ký nhập, xuất, hoàn hàng |
| `cart` | Giỏ hiện hành và các dòng sản phẩm tại `/api/cart` |
| `voucher` | Kiểm tra điều kiện tại `/api/vouchers/validate` và tính mức giảm tại `/api/vouchers/apply` |
| `order` | Đơn của khách tại `/api/orders` và thao tác quản trị tại `/api/admin/orders` |

`common` chứa `HealthController`, `ApiResponse` và bộ xử lý ngoại lệ chung. `config` phụ trách JWT và phân quyền.
Các tuyến đăng ký, đăng nhập, sức khỏe máy chủ, danh mục và sản phẩm cho phép truy cập công khai.
Đăng xuất và xem hồ sơ cần đăng nhập. Giỏ hàng, địa chỉ, voucher và đơn khách yêu cầu vai trò `CUSTOMER`.
Các tuyến dưới `/api/admin` yêu cầu `ADMIN`. Ứng dụng gửi JWT trong tiêu đề `Authorization` của các yêu cầu có phiên.

### Hai hợp đồng sản phẩm

Cả hai nhóm cùng đọc bảng `Products`. JPQL dùng hai tên thực thể `Product` và `ProductNhan`.
Các tuyến `GET` giữ bộ tham số và kiểu phản hồi riêng.

| Đặc điểm | `/api/products` | `/api/nhan/products` |
| --- | --- | --- |
| Tuyến con | Gốc, `/search`, `/{id}` | `/search`, `/{id}` |
| Tìm kiếm | Tên hoặc SKU, chỉ hàng đang bán | Tên, bao gồm hàng đã ngừng bán |
| Bộ lọc chung | `tuKhoa`, `maDanhMuc` | `tuKhoa`, `maDanhMuc` |
| Khoảng giá | `giaToiThieu`, `giaToiDa` | `giaMin`, `giaMax` |
| Phân trang từ 0 | `trang`, `kichThuoc` | `page`, `size` |
| Dữ liệu | `productId`, `productName`, `price` | `maSanPham`, `tenSanPham`, `giaBan` |

Android dùng `ProductApiService` với `HttpURLConnection` cho `/api/products`.
`getProducts` đọc thông tin đầy đủ cho kho. `getProductList` đọc sáu trường theo giao diện danh sách rút gọn,
dùng proxy mặc định và chuyển lỗi HTTP thành `IOException`. Tìm kiếm phân trang và chi tiết dùng kết nối trực tiếp
như luồng kho. Thời gian chờ kết nối và đọc đều là 10 giây. Các nhóm API khác dùng Retrofit và Gson.

### Từ giỏ hàng đến đơn đã lưu

1. `CheckoutViewModel` kiểm tra giỏ, chọn địa chỉ mặc định hoặc địa chỉ đầu tiên, rồi kiểm tra voucher nếu có.
   `total` trong báo giá là tiền hàng đã giảm. `grandTotal` cộng thêm 30.000 đ phí giao hàng.
2. `POST /api/orders` nhận `shippingAddressId`, `paymentMethod`, ghi chú và mã hoặc ID voucher nếu có.
   Tên, điện thoại và địa chỉ dùng để kiểm tra trên thiết bị được đánh dấu `@Transient`.
3. `OrderService` kiểm tra chủ sở hữu địa chỉ, giỏ hàng, sản phẩm và tồn kho. Khi có voucher, dịch vụ khóa
   dòng voucher và kiểm tra lại điều kiện. Số tiền cuối cùng bằng tiền hàng trừ giảm giá cộng phí giao hàng.
4. Trong cùng giao dịch, dịch vụ lưu đơn, các dòng hàng, lượt dùng voucher nếu có, biến động kho, thanh toán
   và lịch sử trạng thái, rồi xóa các dòng giỏ. Mỗi khoản thanh toán chờ xử lý có `TransactionRef` riêng theo mã
   định danh đơn để thỏa ràng buộc duy nhất của SQL Server.
5. Khách theo dõi đơn qua `/api/orders/{orderId}/status`. Quản trị viên chỉ xác nhận hoặc hủy đơn `PENDING`.
   Xác nhận chuyển đơn sang `CONFIRMED`. Hủy chuyển đơn sang `CANCELLED` và ghi giao dịch hoàn kho `RETURN`.

## Kiểm chứng

- `ProductVisibilityIntegrationTest` đối chiếu sản phẩm ngừng bán giữa hai hợp đồng trên SQL Server.
- `OrderPaymentIntegrationTest` đặt hai đơn liên tiếp, kiểm tra số tiền, giỏ hàng và mã tham chiếu thanh toán.
- `ProductApiServiceTest` kiểm tra URL, cách đọc dữ liệu và xử lý lỗi của hai luồng danh sách.
- `CheckoutContractTest` kiểm tra JSON của yêu cầu tạo đơn. `CheckoutUiTest` kiểm tra địa chỉ và tổng thanh toán.
- [Hướng dẫn chạy](guides/README.md) và [phân công tính năng](FEATURE_OWNERSHIP.md) liên kết các bộ kiểm thử với Jira.
