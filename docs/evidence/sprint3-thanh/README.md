# Kiểm thử đơn hàng Android – Sprint 3

Lê Tuấn Thành bổ sung **82 trường hợp** trong bảy bộ kiểm thử đơn hàng.
[Ảnh tổng hợp](00_Tong_Hop_141_UnitTests_Sprint3.png) ghi nhận **141/141** bài đạt ở thời điểm chụp,
gồm 82 trường hợp mới và 59 trường hợp hồi quy. Các ảnh gốc giữ tên lớp theo Jira của Sprint 3.

| Minh chứng | Màn hình hoặc thao tác | Tên lớp hiện tại | Số bài |
| --- | --- | --- | ---: |
| [SWA-29](01_SWA-29_Xem_Trang_Thai_Don_Hang_UnitTest.png) | Trạng thái | `OrderStatusUnitTest` | 12 |
| [SWA-31](02_SWA-31_Xem_Lich_Su_Mua_Hang_UnitTest.png) | Lịch sử | `OrderHistoryUnitTest` | 12 |
| [SWA-32](03_SWA-32_Xem_Chi_Tiet_Don_Hang_Da_Mua_UnitTest.png) | Chi tiết | `OrderDetailUnitTest` | 12 |
| [SWA-54](04_SWA-54_Admin_Danh_Sach_Don_Hang_UnitTest.png) | Danh sách | `AdminOrderListUnitTest` | 12 |
| [SWA-55](05_SWA-55_Admin_Chi_Tiet_Don_Hang_UnitTest.png) | Chi tiết quản trị | `AdminOrderDetailUnitTest` | 10 |
| [SWA-56](06_SWA-56_Admin_Xac_Nhan_Don_Hang_UnitTest.png) | Xác nhận | `AdminConfirmOrderUnitTest` | 12 |
| [SWA-57](07_SWA-57_Admin_Huy_Don_Hang_Hoan_Kho_UnitTest.png) | Hủy và hoàn kho | `AdminCancelOrderUnitTest` | 12 |

## Chạy lại

Mở thư mục `android/`. Ba lớp [đơn khách](../../../android/app/src/test/java/com/example/smartmart/feature/order/)
và bốn lớp [đơn quản trị](../../../android/app/src/test/java/com/example/smartmart/feature/admin/order/)
dùng chung `testutil/OrderTestFixtures.kt`. Để chạy riêng bảy lớp, dùng PowerShell.

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.smartmart.feature.order.*" `
    --tests "com.example.smartmart.feature.admin.order.*"
```

Chạy `.\gradlew.bat testDebugUnitTest` để kiểm tra toàn bộ Android. Bộ hiện tại gồm **192 bài kiểm thử đơn vị**,
bao gồm các bài về thanh toán và hợp đồng JSON. Kết quả mỗi lần chạy nằm tại
`app/build/reports/tests/testDebugUnitTest/index.html`. Các bài chạy trên thiết bị được tính riêng.
