# Ứng dụng quản lý cửa hàng đồ nội thất (Salespoint)

Đồ án học phần Phát triển phần mềm hướng đối tượng (OOSD) – Nhóm 3 – Đề tài 22.

## Thành viên
| Họ tên | MSSV | Khối việc |
|---|---|---|
| Đặng Văn Tiến (trưởng nhóm) | 4651050268 | Phân tích, thiết kế UML, báo cáo, Git |
| Nguyễn Tấn Phao | 4651050195 | Bán hàng và đơn hàng, Chương 5 |
| Trần Văn Mạnh | 4651050157 | Tài khoản, sản phẩm, tồn kho, kiểm thử, tài liệu |

## Công nghệ
- Java 21 (Temurin), Maven 3.10.2
- Spring Boot 3.5.6
- Salespoint Framework 10.1.0 (`de.tudresden.inf.st:salespoint-framework`)
- Thymeleaf, PlantUML

## Cấu trúc thư mục
- `src/` mã nguồn (Phao tạo khung Maven)
- `docs/uml/` sơ đồ PlantUML (`.puml`)
- `docs/report/` báo cáo
- `docs/class-glossary.md` **Từ điển lớp**: nguồn duy nhất cho tên lớp, thuộc tính, enum

## Quy ước Git
- Nhánh: `main` (code chạy ổn), `develop`, `feature/tien-docs`, `feature/phao-sales`, `feature/manh-accounts-tests`
- Không push thẳng `main`. Gộp vào `develop` bằng Pull Request, Tiến duyệt.
- Commit có tiền tố: `feat:`, `fix:`, `docs:`, `test:`, `chore:`
- Không commit mật khẩu thật, khóa bí mật, thư mục `target/`.

## Hướng dẫn cài đặt và chạy
(Mạnh bổ sung: yêu cầu JDK 21, Maven, lệnh chạy, tài khoản và dữ liệu mẫu, cách chạy test)
