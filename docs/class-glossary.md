# Từ điển lớp (Tiến giữ và cập nhật)

> Code **phải dùng đúng** tên trong file này. Cần đổi tên hoặc thêm lớp: báo Tiến, Tiến cập nhật file này và `.puml` trong cùng ngày.
> Trạng thái: NHÁP (chốt đóng băng ở họp 21/12/2026).

## 1. Lớp và nguồn gốc

| Lớp (PascalCase) | Mô tả / trách nhiệm | Nguồn: Salespoint hay tự viết | Người code |
|---|---|---|---|
| (vd) FurnitureProduct | Sản phẩm nội thất, thêm chất liệu, kích thước, màu, lắp ráp | Mở rộng Product của Salespoint | Mạnh |
| (vd) SalesService | Xác nhận bán hàng, kiểm tra tồn kho, tạo đơn | Tự viết | Phao |
| ... | ... | ... | ... |

## 2. Thuộc tính sản phẩm nội thất

| Thuộc tính | Kiểu | Ràng buộc |
|---|---|---|
| material | | |
| lengthCm, widthCm, heightCm | int | > 0 |
| color | | |
| businessStatus | enum (ACTIVE, DISCONTINUED) | Không xóa sản phẩm đã có trong đơn |
| assembly | enum (PRE_ASSEMBLED, SELF_ASSEMBLY) | Chỉ hiển thị, không tính phí |

## 3. Enum và trạng thái đơn hàng
(Ghi các trạng thái và chuyển trạng thái hợp lệ, khớp sơ đồ trạng thái)

## 4. Vai trò người dùng
(vd: MANAGER, EMPLOYEE)

## 5. Package
(vd: catalog, inventory, sales, accounts, web)
