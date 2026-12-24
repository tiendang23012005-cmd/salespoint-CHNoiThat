# Từ điển lớp (Nhóm 3, Đề tài 22: Cửa hàng đồ nội thất nhỏ)

Người giữ file: Tiến. Trạng thái: **ĐÃ ĐỒNG BỘ Lượt 0 (24/12/2026) — cập nhật sau họp 21/12/2026 theo kế hoạch Lượt 1–5**.

## 0. Cách dùng

- Code và test **phải dùng đúng tên** trong file này (lớp, thuộc tính, enum, package).
- Cần đổi tên hoặc thêm lớp: báo Tiến, Tiến sửa file này và hai file `.puml` trong **cùng ngày**.
- Chữ **[CẦN ĐỐI CHIẾU]** nghĩa là tên lớp Salespoint 10.1.0 phải được Phao hoặc Mạnh kiểm tra lại trong tài liệu/JAR và báo Tiến nếu khác.
- Chữ **[CHƯA CHẮC]** nghĩa là điểm Tiến đề xuất, cần nhóm xác nhận lại (các mục đã áp dụng trong khung Lượt 0 giữ theo code hiện hành nếu nhóm không đổi).
- Sơ đồ tương ứng: `docs/uml/usecase.puml`, `docs/uml/analysis-class.puml`.

## 1. Lớp thực thể (khớp Analysis Class Diagram)

Cột Nguồn: **SP** là dùng lại của Salespoint (không tự viết lại), **TV** là nhóm tự viết.

| Lớp | Nguồn | Trách nhiệm | Thuộc tính chính | Người code | Liên quan |
|---|---|---|---|---|---|
| `UserAccount` | SP (User Accounts) | Tài khoản đăng nhập của quản lý hoặc nhân viên; mật khẩu do Salespoint mã hóa | username, firstname, lastname, enabled, roles | Tiến (Lượt 0, dùng lại SP) | FR-01, FR-02, NFR-02 |
| `Role` | SP | Vai trò gán cho tài khoản. Chỉ dùng hai vai trò ở mục 3 | name | Tiến (Lượt 0, dùng lại SP) | FR-02, BR-09 |
| `Product` | SP (Catalog) | Sản phẩm tổng quát: mã, tên, giá, danh mục | productIdentifier, name, price, categories | Mạnh (Lượt 1) | FR-03, FR-04 |
| `FurnitureProduct` | TV, kế thừa `Product` | Sản phẩm nội thất, thêm thuộc tính đặc thù; kiểm tra ràng buộc dữ liệu (BR-11) | Xem mục 2 | Mạnh (Lượt 1) | FR-04, BR-11, BR-12, EX-04 |
| `InventoryItem` | SP (Inventory), tên lớp thật là `UniqueInventoryItem` **[CẦN ĐỐI CHIẾU]** | Số lượng tồn của một sản phẩm | product, quantity | Mạnh tạo dữ liệu mẫu (Lượt 1), Phao xử lý nhập/trừ kho (Lượt 2, 4) | FR-05, FR-11, BR-05, BR-07 |
| `StockReceipt` | TV | Phiếu nhập hàng: một lần nhập một sản phẩm, để tra cứu và kiểm tra lại | id, product, quantity, receivedAt, receivedBy | Phao (Lượt 2) | FR-06, BR-13 |
| `Cart` | SP (Orders), lưu theo phiên | Giỏ hàng của nhân viên đang lập đơn, chưa phải đơn hàng | items, price (tổng) | Mạnh (Lượt 3) | FR-07, FR-08, BR-01, BR-02 |
| `CartItem` | SP | Một dòng trong giỏ: sản phẩm và số lượng | productName, quantity, price | Mạnh (Lượt 3) | FR-07, BR-01 |
| `Order` | SP (Orders) | Đơn hàng đã ghi nhận; tổng tiền tính từ các dòng hàng | orderIdentifier, dateCreated, orderStatus, userAccount, total | Phao ghi đơn (Lượt 4), Mạnh tra cứu (Lượt 5) | FR-09, FR-10, FR-12, BR-04, BR-10 |
| `OrderLine` | SP, **tên thật là `OrderLine`** **[CẦN ĐỐI CHIẾU]** | Dòng hàng: sao chép tên và đơn giá lúc bán | productIdentifier, productName, quantity, price | Phao ghi đơn (Lượt 4), Mạnh tra cứu (Lượt 5) | FR-10, BR-08 |
| `OrderStatus` | SP (enum có sẵn) | Trạng thái đơn hàng | OPEN, PAID, COMPLETED, CANCELLED | Phao (Lượt 4) | BR-10 |

Ghi chú tên: trong báo cáo (Chương 3) dùng tên phân tích `InventoryItem` cho dễ đọc. Trong code dùng đúng tên lớp Salespoint (`UniqueInventoryItem`). Tiến sẽ ghi chú ánh xạ này trong Chương 4.

## 2. Thuộc tính của `FurnitureProduct`

Các thuộc tính kế thừa từ `Product`: `productIdentifier` (mã sản phẩm, duy nhất, BR-12), `name`, `price`, `categories`.

| Thuộc tính | Kiểu Java | Ràng buộc | Ghi chú |
|---|---|---|---|
| `furnitureCategory` | `FurnitureCategory` | bắt buộc | Đồng thời đưa nhãn danh mục vào `categories` của Salespoint **[CHƯA CHẮC cách đồng bộ]** |
| `material` | `String` | không rỗng | Ví dụ: gỗ sồi, MDF, kim loại |
| `lengthCm` | `int` | lớn hơn 0 | Dài (cm), dùng cho EX-04 |
| `widthCm` | `int` | lớn hơn 0 | Rộng (cm), dùng cho EX-04 |
| `heightCm` | `int` | lớn hơn 0 | Cao (cm), dùng cho EX-04 |
| `color` | `String` | không rỗng | |
| `businessStatus` | `BusinessStatus` | mặc định `ACTIVE` | Xóa mềm, không xóa dòng dữ liệu (GĐ-09) |
| `assembly` | `AssemblyType` | bắt buộc | Chỉ để hiển thị (GĐ-08) |

Giá bán: tiền VNĐ, số nguyên, lớn hơn 0 (GĐ-07). Salespoint dùng kiểu tiền `MonetaryAmount` **[CẦN ĐỐI CHIẾU]**: Phao và Mạnh thống nhất một cách tạo tiền VNĐ và dùng chung.

## 3. Enum và vai trò

| Enum | Giá trị | Nhãn hiển thị |
|---|---|---|
| `FurnitureCategory` (TV) | `CHAIR`, `TABLE`, `SHELF`, `LAMP` | Ghế, Bàn, Kệ, Đèn trang trí |
| `BusinessStatus` (TV) | `ACTIVE`, `DISCONTINUED` | Đang kinh doanh, Ngừng kinh doanh |
| `AssemblyType` (TV) | `PRE_ASSEMBLED`, `SELF_ASSEMBLY` | Lắp sẵn, Cần lắp ráp |
| `OrderStatus` (SP) | `OPEN`, `PAID`, `COMPLETED`, `CANCELLED` | Đang lập, Đã thanh toán, Hoàn tất, Đã hủy **[CẦN ĐỐI CHIẾU]** |

Vai trò (giá trị `Role`): `MANAGER` (quản lý), `EMPLOYEE` (nhân viên bán hàng). Khai báo ở một hằng số dùng chung: lớp `Roles` ở package `accounts` (đã tạo trong khung Lượt 0).

Chuyển trạng thái hợp lệ (BR-10): OPEN sang PAID, PAID sang COMPLETED, OPEN sang CANCELLED. Không có chuyển nào khác.

## 4. Quan hệ chính (bội số)

- `FurnitureProduct` kế thừa `Product`.
- `InventoryItem` (0..1) trỏ tới (1) `FurnitureProduct`: mỗi sản phẩm tối đa một bản ghi tồn kho.
- `StockReceipt` (0..*) trỏ tới (1) `FurnitureProduct` và (1) `UserAccount` (người nhập).
- `Cart` (1) chứa (0..*) `CartItem`; mỗi `CartItem` chọn (1) `FurnitureProduct`.
- `Cart` được chuyển thành `Order` khi xác nhận bán.
- `Order` (1) chứa (1..*) `OrderLine`; mỗi `Order` do (1) `UserAccount` lập, có (1) `OrderStatus`.
- `OrderLine` tham chiếu `FurnitureProduct` nhưng **giữ bản sao tên và đơn giá** (BR-08).
- `UserAccount` có (1..*) `Role`.

## 5. Lớp điều khiển và giao diện (sơ bộ, hoàn thiện ở Chương 4)

Đây là tên để cả nhóm dùng thống nhất. Nghiệp vụ nằm trong service, controller chỉ điều phối (NFR-05). *(Đã đồng bộ theo khung Lượt 0 và kế hoạch Lượt 1–5 ngày 24/12/2026.)*

| Lớp | Package | Người | Nhiệm vụ |
|---|---|---|---|
| `ProductService` | catalog | Mạnh (Lượt 1) | Tìm kiếm, thêm, sửa, ngừng kinh doanh sản phẩm; kiểm tra BR-11, BR-12; lọc theo kích thước (EX-04) |
| `StockService` | inventory | Phao (Lượt 2) | Xem tồn kho, ghi nhận nhập hàng (tạo `StockReceipt`, cộng tồn kho), BR-13 |
| `CartService` | sales | Mạnh (Lượt 3) | Thêm, sửa, xóa dòng giỏ; kiểm tra BR-01, BR-02; tính tiền; gọi `SalesService.checkout(...)` |
| `SalesService` | sales | Tiến tạo chữ ký (Lượt 0), Phao cài đặt (Lượt 4) | Xác nhận bán: kiểm tra BR-03, BR-05, BR-06; tạo `Order`; trừ kho trong một giao dịch (BR-07); trạng thái đơn (BR-10) |
| `OrderQueryService` | sales | Mạnh (Lượt 5) | Tra cứu đơn theo phân quyền (BR-09); lọc theo thời gian (EX-01) |
| `SecurityConfig` | accounts | Tiến (Lượt 0) | Cấu hình bảo mật, phân quyền ở máy chủ (FR-02) |
| `DataInitializer` | config | Tiến seed tài khoản (Lượt 0), Mạnh seed sản phẩm/tồn kho (Lượt 1) | Tạo tài khoản mẫu và 15 đến 20 sản phẩm mẫu |
| `ProductController`, `StockController`, `CartController`, `OrderController`, `LoginController` | web | Tiến (`LoginController`, Lượt 0); Mạnh (`ProductController` Lượt 1, `CartController` Lượt 3, `OrderController` Lượt 5); Phao (`StockController` Lượt 2, luồng `/checkout` Lượt 4) | Nhận yêu cầu, gọi service, trả giao diện Thymeleaf |

Lớp phụ trợ đã có sẵn trong khung Lượt 0 (do Tiến tạo): `AccountService`, `RegistrationForm`, `RoleBasedAuthSuccessHandler` (`accounts`); `DashboardController`, `HomeController`, `GlobalUserModelAdvice`, `FeaturePlaceholderController` (`web`).

## 6. Package và quy ước đặt tên

- Package gốc: `vn.edu.qnu.furniture` (đã áp dụng trong khung Lượt 0). Các package con: `catalog`, `inventory`, `sales`, `accounts`, `config`, `web`.
- Tên lớp: tiếng Anh, PascalCase. Tên thuộc tính và phương thức: camelCase. Hằng số và giá trị enum: UPPER_SNAKE_CASE.
- Chữ hiển thị trên giao diện, thông báo lỗi: tiếng Việt.
- Phương thức service nghiệp vụ có chú thích ngắn nêu mã BR liên quan.
- Mã sản phẩm: chuỗi duy nhất, ví dụ `CH-001` (ghế), `TB-001` (bàn), `KE-001` (kệ), `DN-001` (đèn) **[CHƯA CHẮC định dạng mã]**.

## 7. Danh sách cần đối chiếu với tài liệu Salespoint 10.1.0

**Đã xác nhận (24/12/2026):** dependency Maven của Salespoint 10.1.0 dùng `<groupId>de.tudresden.inf.st</groupId>`, `<artifactId>salespoint-framework</artifactId>`, `<version>10.1.0</version>`, repository `https://www.st.inf.tu-dresden.de/SalesPoint/repository`. Không dùng `org.salespointframework`.

Phao và Mạnh kiểm tra các mục dưới đây khi làm Lượt 1–2 rồi báo Tiến:

1. Tên chính xác và package của: `Product`, `Catalog`, `UniqueInventory`, `UniqueInventoryItem`, `Cart`, `CartItem`, `Order`, `OrderLine`, `OrderManagement`, `OrderStatus`, `UserAccount`, `UserAccountManagement`, `Role`.
2. Các giá trị thật của `OrderStatus`.
3. Cách tạo tiền VNĐ (`MonetaryAmount`) và cách dùng `Quantity` với số nguyên.
4. Cách kế thừa `Product` bằng `FurnitureProduct` (chú thích JPA cần có).
5. Cách đưa nhãn danh mục vào `categories` của sản phẩm.
6. Cách tra cứu đơn theo người lập (để làm BR-09, FR-12) và theo khoảng thời gian (EX-01).

## 8. Lịch sử thay đổi

| Ngày | Người sửa | Nội dung |
|---|---|---|
| 19/12/2026 | Tiến | Bản nháp đầu tiên |
| 24/12/2026 | Tiến | Cập nhật sau họp 21/12, đồng bộ cột Người code theo kế hoạch Lượt 0–5, xác nhận groupId Maven `de.tudresden.inf.st`, khớp khung code Lượt 0 |
