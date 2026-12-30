# Phân công tính năng SmartMart

Nhóm đối chiếu phân công Scrum với lịch sử Git đến mốc `2ad51d9`. Bảng theo sprint ghi người phụ trách
nghiệp vụ. KDoc trong từng tệp ghi những người tham gia xây dựng hoặc tích hợp phần mã tương ứng.
Các mã commit ngắn bên dưới dùng để tra cứu lịch sử gốc của nhóm.

| Thành viên | Vai trò | Phạm vi chính |
| --- | --- | --- |
| Nguyễn Tấn Phao | Scrum Master, backend | Danh sách sản phẩm, giỏ, địa chỉ và tích hợp |
| Nguyễn Thanh Nhân | Backend | Tìm kiếm, chi tiết sản phẩm, voucher và quản trị đơn |
| Phạm Hồng Phong | Android | Danh sách, bộ lọc, tài khoản và thanh toán |
| Lê Tuấn Thành | Android, tích hợp | Chi tiết sản phẩm, giỏ, đơn khách và quản trị |
| Y Kyly Mlô | Kiểm thử, tự động hóa | Kiểm thử sản phẩm, xác thực và xử lý đơn khách trên backend |

## Sprint 1 – Duyệt sản phẩm

| Nghiệp vụ | Backend | Android | Kiểm thử |
| --- | --- | --- | --- |
| SWA-35 Danh sách | Nguyễn Tấn Phao, SWA-143 | Phạm Hồng Phong, SWA-144 | Y Kyly Mlô, SWA-145 |
| SWA-17 Tìm kiếm, lọc | Nguyễn Thanh Nhân, SWA-149 | Phạm Hồng Phong, SWA-150 | Y Kyly Mlô, SWA-151 |
| SWA-36 Chi tiết | Nguyễn Thanh Nhân, SWA-146 | Lê Tuấn Thành, SWA-147 | Y Kyly Mlô, SWA-148 |

- Trên backend, Nguyễn Tấn Phao phụ trách danh sách và kiểm thử qua PR #2, #6.
  PR #1 chứa phần tìm kiếm và chi tiết của Nguyễn Thanh Nhân. PR #3 có phần tích hợp API chính của Phao
  tại `3ef4902`. Hai controller cùng nằm trong `modules/catalog/controller`.
- Trên Android, Phạm Hồng Phong làm danh sách và lọc qua PR #5. `ProductApiService` giữ cả hai cách đọc dữ liệu.
  Lê Tuấn Thành phụ trách SWA-147 ở `8f1d851` và `f225923` trên nhánh riêng.
  Màn hình chi tiết tại mốc tích hợp có đóng góp của Nguyễn Tấn Phao và Phạm Hồng Phong.
- Y Kyly Mlô viết `ProductApiTest` và bài kiểm thử danh sách trong PR #7, nay là `ProductListE2eTest`.
  Kịch bản `autotest/SmartMartTest.kt` được tích hợp qua PR #12 và nằm trong `SmartMartSmokeTest`.
  Phạm Hồng Phong phụ trách `ProductFilterTest` và `ProductListScreenTest`.

## Sprint 2 – Tài khoản và giỏ hàng

| Phạm vi | Người thực hiện | Mã và kiểm thử |
| --- | --- | --- |
| SWA-9, SWA-10 Đăng ký, đăng nhập | Y Kyly Mlô | `modules/auth`, `config`, `AuthServiceTest` |
| SWA-11, SWA-13 Đăng xuất, hồ sơ | Y Kyly Mlô, Nguyễn Tấn Phao | `modules/auth`, `modules/user` |
| SWA-9, SWA-10, SWA-11, SWA-13 Android | Phạm Hồng Phong | `auth`, `profile`, `SmartMartUnitTest`, `SmartMartUiTest` |
| SWA-18, SWA-19 Thêm, xem giỏ | Nguyễn Tấn Phao | `CartController`, `CartService`, `CartIntegrationTest` |
| SWA-20, SWA-21 Cập nhật, xóa | Nguyễn Tấn Phao | `CartServiceTest`, `CustomerCartScreen` |

Y Kyly Mlô xử lý BUG-01 và chuyển truy vấn sản phẩm sang JPA. Phạm Hồng Phong xử lý BUG-03.
Nguyễn Tấn Phao tích hợp phiên đăng nhập, ảnh sản phẩm, danh mục và giỏ trong các thay đổi đến PR #13.

Các nhánh riêng cũng ghi nhận Nguyễn Thanh Nhân thực hiện SWA-167, SWA-170, SWA-173, SWA-176
và kiểm thử giỏ (`f1bcb77`, `e7abc29`, `5841765`). Lê Tuấn Thành làm giỏ trên Android,
điều hướng và thử lại tìm kiếm cho BUG-02 (`274ab33`, `052b092`, `6cdefe7`).
Các bản triển khai riêng này nằm ngoài mốc tích hợp dùng cho cây mã hiện tại.

## Sprint 3 – Thanh toán và đơn hàng

| Nghiệp vụ | Backend | Android |
| --- | --- | --- |
| SWA-24 Tạo đơn | Y Kyly Mlô, Nguyễn Tấn Phao | Phạm Hồng Phong, SWA-181 và SWA-182 |
| Sổ địa chỉ | Nguyễn Tấn Phao, Y Kyly Mlô | Nguyễn Tấn Phao |
| SWA-71 Áp dụng voucher | Nguyễn Thanh Nhân, SWA-184 | Phạm Hồng Phong, SWA-185 |
| SWA-72 Kiểm tra voucher | Nguyễn Thanh Nhân, SWA-187 | Phạm Hồng Phong, SWA-188 |
| SWA-29 Trạng thái đơn | Y Kyly Mlô | Lê Tuấn Thành |
| SWA-31 Lịch sử mua hàng | Y Kyly Mlô | Lê Tuấn Thành |
| SWA-32 Chi tiết đơn đã mua | Y Kyly Mlô | Lê Tuấn Thành |
| SWA-54 Danh sách quản trị | Nguyễn Thanh Nhân, SWA-199 | Lê Tuấn Thành |
| SWA-55 Chi tiết quản trị | Nguyễn Thanh Nhân, SWA-202 | Lê Tuấn Thành |
| SWA-56 Xác nhận | Nguyễn Thanh Nhân, SWA-205 | Lê Tuấn Thành |
| SWA-57 Hủy và hoàn kho | Nguyễn Thanh Nhân, SWA-208 | Lê Tuấn Thành |

Y Kyly Mlô xây dựng dữ liệu địa chỉ, tạo và tra cứu đơn khách (`7c87b49`, `ba51916`).
Nguyễn Tấn Phao tích hợp sổ địa chỉ, lưu chi tiết, truy vấn quản trị và kiểm thử dịch vụ ở `214a52a`.
Phạm Hồng Phong thực hiện màn hình, ViewModel và kiểm thử thanh toán ở `e940c04`.

Nguyễn Thanh Nhân bổ sung voucher và quản trị đơn tại `7a7a671`. Các lớp kiểm thử giữ mã Jira trong KDoc.

| Mã | Lớp kiểm thử backend | Mã | Lớp kiểm thử backend |
| --- | --- | --- | --- |
| SWA-184 | `ApplyVoucherTest` | SWA-187 | `ValidateVoucherTest` |
| SWA-199 | `AdminOrderListTest` | SWA-202 | `AdminOrderDetailTest` |
| SWA-205 | `ConfirmOrderTest` | SWA-208 | `CancelOrderTest` |

Lê Tuấn Thành xây dựng luồng khách (`371af81`, `68f6a65`), quản trị (`57567d4`), dữ liệu thử
và [bảy bộ kiểm thử với 82 trường hợp](evidence/sprint3-thanh/) ở `dcd3327`.
Các bài kiểm tra tích hợp bổ sung tập trung vào hợp đồng sản phẩm, JSON thanh toán và hai đơn liên tiếp.

## Tra cứu mã nguồn

- [Tính năng Android](../android/app/src/main/java/com/example/smartmart/feature/),
  [kiểm thử đơn vị](../android/app/src/test/java/com/example/smartmart/) và
  [kiểm thử thiết bị](../android/app/src/androidTest/java/com/example/smartmart/).
- [Nghiệp vụ backend](../backend/src/main/kotlin/com/smartmart/smartmart_backend/modules/) và
  [kiểm thử backend](../backend/src/test/kotlin/com/smartmart/smartmart_backend/).
- [Kiến trúc](ARCHITECTURE.md) mô tả quan hệ giữa các tính năng và hai hợp đồng sản phẩm.
