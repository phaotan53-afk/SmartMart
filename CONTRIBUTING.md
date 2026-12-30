# Đóng góp cho SmartMart

Mỗi thay đổi gắn với một nhiệm vụ Jira. Thành viên tạo nhánh riêng từ nhánh tích hợp đã được nhóm thống nhất.
Lấy địa chỉ kho và tên nhánh từ GitHub trước khi bắt đầu.

## Chuẩn bị môi trường

- Mở thư mục `android/` trong Android Studio và `backend/` trong IntelliJ IDEA.
- Dùng Gradle Wrapper của từng dự án. Xem [hướng dẫn cài đặt](docs/guides/README.md) để chuẩn bị SQL Server.
- Đặt các thông tin kết nối và khóa ký JWT trong biến môi trường. Không đưa thông tin đăng nhập,
  tệp cấu hình của máy cá nhân hoặc kết quả biên dịch vào Git.

## Làm việc trên nhánh riêng

Ví dụ với nhiệm vụ tìm kiếm sản phẩm trên PowerShell, thay `<nhanh-tich-hop>` bằng nhánh đã thống nhất.

```powershell
git fetch origin
git switch -c feature/SWA-17-product-search origin/<nhanh-tich-hop>
git status
```

Dùng tiền tố `feature/` cho chức năng, `fix/` cho bản sửa lỗi và `test/` cho kiểm thử.
Nếu chỉ đổi chữ hoa và chữ thường trên Windows, dùng `git mv` qua một tên trung gian.

## Kiểm tra và gửi thay đổi

1. Đối chiếu [quy ước mã nguồn](docs/standards/CODING_CONVENTIONS.md) và
   [danh sách kiểm tra](docs/standards/CODE_QUALITY_CHECKLIST.md).
2. Chạy các bài kiểm thử của phần đã thay đổi theo [hướng dẫn](docs/standards/TESTING_GUIDELINES.md).
3. Kiểm tra từng tệp bằng `git diff`, chọn tệp với `git add` và xem lại `git diff --cached`.
4. Viết commit ngắn, mô tả rõ phạm vi thay đổi. Ví dụ `fix(catalog): preserve search filters on retry`.
5. Đẩy nhánh công việc lên kho của nhóm và tạo pull request kèm mã Jira, mục tiêu, cách kiểm thử
   và kết quả. Mời thành viên phụ trách rà soát trước khi hợp nhất.

Nhánh `main` dành cho phiên bản đã kiểm tra. Không đẩy trực tiếp vào `main`.
