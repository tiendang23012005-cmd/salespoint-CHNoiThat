# Từ điển lớp (Nhóm 3, Đề tài 22: Cửa hàng đồ nội thất nhỏ)

Người giữ file: Tiến. Trạng thái: **CHỐT Lượt 0 (24/12/2026) — đồng bộ theo `Ke_hoach_phan_cong_Nhom3_v2`, `ĐỒ ÁN KẾT THÚC HỌC PHAN` và `Phieu_Danh_Gia`**.

## 0. Cách dùng

- Code và kiểm thử **phải dùng đúng tên** trong file này (lớp, thuộc tính, enum, package).
- Cần đổi tên hoặc thêm lớp: báo Tiến; Tiến cập nhật file này và các file `.puml` trong **cùng ngày**.
- Chữ **[CẦN ĐỐI CHIẾU]** nghĩa là tên lớp/API Salespoint 10.1.0 chưa được import trong code Lượt 0 — cần kiểm tra lại trong `salespoint-framework-10.1.0.jar` trước khi cài đặt Lượt 1–5.
- Bộ sơ đồ PlantUML đi kèm trong `docs/uml/`:
  - `usecase.puml` (Use Case Diagram tổng quát, đã bổ sung `UC-11` đăng ký tài khoản & `UC-12` hồ sơ cá nhân)
  - `analysis-class.puml` (Analysis Class Diagram)
  - `seq-sales.puml` (Sequence Diagram mức phân tích – luồng bán hàng 9 bước)
  - `seq-stock-import.puml` (Sequence Diagram mức phân tích – luồng nhập hàng)
  - `order-state.puml` (State Diagram – trạng thái đơn hàng `BR-10`)
  - `design-class.puml` (Design Class Diagram – Lượt 0 đến Lượt 5 & mẫu thiết kế)
  - `architecture.puml` (Sơ đồ kiến trúc phân tầng)

## 1. Lớp thực thể (khớp Analysis Class Diagram)

Cột Nguồn: **SP** là dùng lại của Salespoint (không tự viết lại), **TV** là nhóm tự viết.

| Lớp | Nguồn | Trách nhiệm | Thuộc tính chính | Người code | Liên quan |
|---|---|---|---|---|---|
| `UserAccount` | SP (User Accounts) | Tài khoản đăng nhập của quản lý hoặc nhân viên; mật khẩu do Salespoint mã hóa | `userAccountIdentifier`, `username`, `firstname`, `lastname`, `email`, `enabled`, `roles` | Tiến (Lượt 0, dùng lại SP) | FR-01, FR-02, FR mới (đăng ký), NFR-02 |
| `Role` | SP | Vai trò gán cho tài khoản. Chỉ dùng hai vai trò ở mục 3 | `name` | Tiến (Lượt 0, dùng lại SP) | FR-02, BR-09 |
| `Product` | SP (Catalog) | Sản phẩm tổng quát: mã, tên, giá, danh mục | `productIdentifier`, `name`, `price`, `categories` | Mạnh (Lượt 1) | FR-03, FR-04 |
| `FurnitureProduct` | TV, kế thừa `Product` | Sản phẩm nội thất, thêm thuộc tính đặc thù; kiểm tra ràng buộc dữ liệu (BR-11) | Xem mục 2 | Mạnh (Lượt 1) | FR-04, BR-11, BR-12, EX-04 |
| `InventoryItem` | SP (Inventory), tên lớp thật là `UniqueInventoryItem` **[CẦN ĐỐI CHIẾU]** | Số lượng tồn của một sản phẩm | `product`, `quantity` | Mạnh tạo dữ liệu mẫu & tồn 0 khi thêm SP (Lượt 1); Phao nhập/trừ kho (Lượt 2, 4) | FR-05, FR-11, BR-05, BR-07 |
| `StockReceipt` | TV | Phiếu nhập hàng: một lần nhập một sản phẩm, để tra cứu và kiểm tra lại | `id`, `product`, `quantity`, `receivedAt`, `receivedBy` | Phao (Lượt 2) | FR-06, BR-13 |
| `Cart` | SP (Orders), lưu theo phiên | Giỏ hàng của nhân viên đang lập đơn, chưa phải đơn hàng | `items`, `price` (tổng) | Mạnh (Lượt 3) | FR-07, FR-08, BR-01, BR-02 |
| `CartItem` | SP | Một dòng trong giỏ: sản phẩm và số lượng | `productName`, `quantity`, `price` | Mạnh (Lượt 3) | FR-07, BR-01 |
| `Order` | SP (Orders) | Đơn hàng đã ghi nhận; tổng tiền tính từ các dòng hàng | `orderIdentifier`, `dateCreated`, `orderStatus`, `userAccount`, `total` | Phao ghi đơn (Lượt 4), Mạnh tra cứu (Lượt 5) | FR-09, FR-10, FR-12, BR-04, BR-10 |
| `OrderLine` | SP **[CẦN ĐỐI CHIẾU]** | Dòng hàng: sao chép tên và đơn giá lúc bán | `productIdentifier`, `productName`, `quantity`, `price` | Phao ghi đơn (Lượt 4), Mạnh tra cứu (Lượt 5) | FR-10, BR-08 |
| `OrderStatus` | SP (enum có sẵn) **[CẦN ĐỐI CHIẾU]** | Trạng thái đơn hàng | `OPEN`, `PAID`, `COMPLETED`, `CANCELLED` | Phao (Lượt 4) | BR-10 |

*Ghi chú tên:* Trong báo cáo Chương 3 dùng tên phân tích `InventoryItem` cho dễ đọc; trong code và Chương 4 dùng tên lớp thật của Salespoint (`UniqueInventoryItem`).

## 2. Thuộc tính của `FurnitureProduct`

Các thuộc tính kế thừa từ `Product`: `productIdentifier` (mã sản phẩm, duy nhất, BR-12), `name`, `price`, `categories`.

| Thuộc tính | Kiểu Java | Ràng buộc | Ghi chú |
|---|---|---|---|
| `furnitureCategory` | `FurnitureCategory` | bắt buộc | Đồng thời đưa nhãn danh mục vào `categories` của Salespoint |
| `material` | `String` | không rỗng (BR-11) | Ví dụ: gỗ sồi, MDF, kim loại, vải bọc, thủy tinh |
| `lengthCm` | `int` | `> 0` (BR-11) | Dài (cm), dùng cho EX-04 |
| `widthCm` | `int` | `> 0` (BR-11) | Rộng (cm), dùng cho EX-04 |
| `heightCm` | `int` | `> 0` (BR-11) | Cao (cm), dùng cho EX-04 |
| `color` | `String` | không rỗng (BR-11) | |
| `businessStatus` | `BusinessStatus` | mặc định `ACTIVE` | Xóa mềm, không xóa dòng dữ liệu (GĐ-09) |
| `assembly` | `AssemblyType` | bắt buộc (BR-11) | Chỉ để hiển thị tư vấn (GĐ-08) |

Giá bán: tiền VNĐ, số nguyên dương, đã bao gồm thuế (GĐ-07). Salespoint dùng kiểu `MonetaryAmount` **[CẦN ĐỐI CHIẾU]**: Mạnh và Phao thống nhất một hàm tạo tiền VNĐ và dùng chung.

## 3. Enum và vai trò

| Enum | Giá trị | Nhãn hiển thị |
|---|---|---|
| `FurnitureCategory` (TV – đã tạo ở Lượt 0) | `CHAIR`, `TABLE`, `SHELF`, `LAMP` | Ghế, Bàn, Kệ, Đèn trang trí |
| `BusinessStatus` (TV – đã tạo ở Lượt 0) | `ACTIVE`, `DISCONTINUED` | Đang kinh doanh, Ngừng kinh doanh |
| `AssemblyType` (TV – đã tạo ở Lượt 0) | `PRE_ASSEMBLED`, `SELF_ASSEMBLY` | Lắp sẵn, Cần lắp ráp |
| `OrderStatus` (SP) **[CẦN ĐỐI CHIẾU]** | `OPEN`, `PAID`, `COMPLETED`, `CANCELLED` | Đang lập, Đã thanh toán, Hoàn tất, Đã hủy |

- Vai trò đã khai báo trong `vn.edu.qnu.furniture.accounts.Roles` (Lượt 0):
  - `MANAGER_NAME = "MANAGER"`, `MANAGER = Role.of("MANAGER")` (Quản lý cửa hàng)
  - `EMPLOYEE_NAME = "EMPLOYEE"`, `EMPLOYEE = Role.of("EMPLOYEE")` (Nhân viên bán hàng)
- Chuyển trạng thái hợp lệ (BR-10, mục 2.5.2 báo cáo): `OPEN -> PAID`, `PAID -> COMPLETED`, `OPEN -> CANCELLED`. `COMPLETED` và `CANCELLED` là trạng thái cuối (GĐ-12).

## 4. Quan hệ chính (bội số)

- `FurnitureProduct` kế thừa `Product`.
- `InventoryItem` (`0..1`) trỏ tới (`1`) `FurnitureProduct`: mỗi sản phẩm tối đa một bản ghi tồn kho.
- `StockReceipt` (`0..*`) trỏ tới (`1`) `FurnitureProduct` và (`1`) `UserAccount` (người nhập).
- `Cart` (`1`) chứa (`0..*`) `CartItem`; mỗi `CartItem` chọn (`1`) `FurnitureProduct`.
- `Cart` được chuyển thành `Order` khi xác nhận bán.
- `Order` (`1`) chứa (`1..*`) `OrderLine`; mỗi `Order` do (`1`) `UserAccount` lập, có (`1`) `OrderStatus`.
- `OrderLine` tham chiếu `FurnitureProduct` nhưng **giữ bản sao tên và đơn giá lúc bán** (BR-08).
- `UserAccount` có (`1..*`) `Role`.

## 5. Lớp điều khiển, dịch vụ và giao diện

Nghiệp vụ nằm trong `service`, `controller` chỉ điều phối (NFR-05).

| Lớp | Package | Người & Lượt | Nhiệm vụ |
|---|---|---|---|
| `Roles`, `RegistrationForm`, `AccountService`, `SecurityConfig`, `RoleBasedAuthSuccessHandler` | `accounts` | Tiến (Lượt 0 – xong) | Vai trò, biểu mẫu đăng ký (mặc định `EMPLOYEE`), cấu hình bảo mật máy chủ (FR-01, FR-02, BR-09, NFR-02), điều hướng theo vai trò |
| `DataInitializer` | `config` | Tiến (Lượt 0: 2 tài khoản mẫu), Mạnh (Lượt 1: 15–20 SP + tồn kho) | Khởi tạo dữ liệu mẫu an toàn khi khởi động lại H2 (NFR-08) |
| `ProductService` | `catalog` | Mạnh (Lượt 1), Phao bổ sung bộ lọc EX-04 (Lượt 4b) | Xem, tìm theo tên/mã; thêm, sửa, ngừng/mở lại kinh doanh; kiểm tra BR-11, BR-12; tạo tồn kho 0 khi thêm SP mới; lọc sản phẩm theo khoảng dài, rộng, cao bằng Strategy |
| `ProductFilterStrategy` (`LengthFilterStrategy`, `WidthFilterStrategy`, `HeightFilterStrategy`) | `catalog` | Phao (Lượt 4b – EX-04) | Áp dụng mẫu **Strategy** lọc theo khoảng dài, rộng, cao (chỉ thêm mã mới, không sửa logic sẵn có của Mạnh) |
| `StockReceiptRepository` | `inventory` | Phao (Lượt 2) | Spring Data JPA lưu/truy vấn `StockReceipt` |
| `StockService` | `inventory` | Phao (Lượt 2) | Xem tồn kho, ghi nhận nhập hàng (`StockReceipt`), cộng tồn kho `UniqueInventory`, BR-13 |
| `CartService` | `sales` | Mạnh (Lượt 3) | Thêm, sửa, xóa dòng, xóa giỏ; kiểm tra BR-01, BR-02; tính thành tiền & tổng tiền máy chủ (BR-04) |
| `SalesService` | `sales` | Tiến tạo chữ ký (Lượt 0), Phao cài đặt (Lượt 4) | Mẫu **Facade**: `checkout(Cart, UserAccount)` (BR-03..BR-08, BR-10), phát `OrderCompletedEvent`; sử dụng cơ chế hoàn tất đơn hàng của Salespoint để tự động cập nhật tồn kho |
| `OrderCompletedEvent`, `OrderCompletedListener` | `sales` | Phao (Lượt 4) | Mẫu **Observer** dùng cơ chế sự kiện của Spring (`ApplicationEventPublisher` + `@EventListener`) |
| `OrderQueryService` | `sales` | Mạnh (Lượt 5) | Tra cứu đơn theo quyền (BR-09, GĐ-12), chặn xem đơn người khác bằng URL trực tiếp, lọc theo khoảng ngày (EX-01) |
| `HomeController`, `LoginController`, `DashboardController`, `GlobalUserModelAdvice`, `FeaturePlaceholderController` | `web` | Tiến (Lượt 0 – xong) | Điều hướng trang chủ, đăng nhập/đăng ký/hồ sơ, dashboard, thông tin người dùng layout, route giữ chỗ Lượt 1–5 và trang lỗi 403 |
| `ProductController` | `web` | Mạnh (Lượt 1), Phao nối bộ lọc EX-04 (Lượt 4b) | Điều phối `/products`, `/products/manage`; nhận điều kiện lọc kích thước từ giao diện và chuyển cho `ProductService` |
| `StockController` | `web` | Phao (Lượt 2) | Tách `/inventory`, `/inventory/import` |
| `CartController` | `web` | Mạnh (Lượt 3) | Tách `/cart`, nút "Xác nhận bán hàng" nối sang `SalesService.checkout(...)` |
| `CheckoutController` | `web` | Phao (Lượt 4) | Tách `/checkout`, màn hình xác nhận thanh toán mô phỏng và trang kết quả đơn vừa tạo |
| `OrderController` | `web` | Mạnh (Lượt 5) | Tách `/orders`, `/orders/all`, nối các thẻ dashboard về trang thật |

## 6. Package và quy ước đặt tên

- Package gốc: `vn.edu.qnu.furniture` (các package con: `accounts`, `config`, `catalog`, `inventory`, `sales`, `web`).
- Tên lớp: tiếng Anh, `PascalCase`. Thuộc tính, phương thức: `camelCase`. Hằng số, giá trị enum: `UPPER_SNAKE_CASE`.
- Giao diện, thông báo lỗi, hướng dẫn: tiếng Việt.
- Phương thức nghiệp vụ quan trọng có chú thích ngắn nêu mã `BR` liên quan.
- Mã sản phẩm: chuỗi duy nhất, gợi ý `CH-001` (ghế), `TB-001` (bàn), `KE-001` (kệ), `DN-001` (đèn).

## 7. Đối chiếu Salespoint Framework 10.1.0

**Đã xác nhận qua build/chạy Lượt 0 (24/12/2026):**
- Maven coordinates: `<groupId>de.tudresden.inf.st</groupId>`, `<artifactId>salespoint-framework</artifactId>`, `<version>10.1.0</version>`, repository `https://www.st.inf.tu-dresden.de/SalesPoint/repository` (không dùng `org.salespointframework`).
- Các lớp/API đã import và chạy được trong khung Lượt 0:
  - `org.salespointframework.EnableSalespoint`
  - `org.salespointframework.core.DataInitializer`
  - `org.salespointframework.order.Cart`
  - `org.salespointframework.order.Order`
  - `org.salespointframework.useraccount.Role`
  - `org.salespointframework.useraccount.UserAccount`
  - `org.salespointframework.useraccount.UserAccountManagement`
  - `org.salespointframework.useraccount.Password.UnencryptedPassword`

**Còn cần kiểm tra trực tiếp trong `salespoint-framework-10.1.0.jar` (trước khi code Lượt 1–4):**
1. Package & chữ ký chính xác của: `Product`, `Catalog`, `UniqueInventory`, `UniqueInventoryItem`, `CartItem`, `OrderLine`, `OrderManagement`, `OrderStatus`.
2. Giá trị enum thật của `OrderStatus` trong 10.1.0.
3. Cách tạo tiền VNĐ (`MonetaryAmount`) và số nguyên (`Quantity`).
4. Chú thích JPA cần có khi `FurnitureProduct` kế thừa `Product`.
5. Cách đồng bộ nhãn danh mục vào `categories` của `Product`.
6. Cách truy vấn `Order` theo `UserAccount` (BR-09, FR-12) và theo khoảng thời gian (EX-01).

## 8. Mẫu thiết kế đã chốt (khớp mục 3.4 kế hoạch & phiếu A1.4)

| Mẫu thiết kế | Vấn đề thiết kế cần giải quyết | Lý do chọn mẫu | Các lớp tham gia & trách nhiệm | Vị trí áp dụng trong code |
|---|---|---|---|---|
| **Facade** *(chốt áp dụng – Lượt 0/4)* | Luồng xác nhận bán phải phối hợp nhiều bước dễ lỗi (kiểm tra giỏ/trạng thái/tồn kho, tạo `Order`/`OrderLine`, trừ kho, chuyển trạng thái, phát sự kiện). | Che sự phức tạp sau một lời gọi duy nhất, giữ controller mỏng (NFR-05) và gom giao dịch `@Transactional` tại một điểm (BR-07). | `SalesService` đóng vai Facade điều phối `OrderManagement`, `UniqueInventory`, `ApplicationEventPublisher`. | `vn.edu.qnu.furniture.sales.SalesService.checkout(...)` |
| **Strategy** *(chốt áp dụng – Lượt 4b, Phao)* | Chức năng mở rộng EX-04 cần lọc sản phẩm linh hoạt theo các tiêu chí độc lập (dài, rộng, cao) và dễ thêm tiêu chí mới mà không sửa logic lọc sẵn có. | Đóng gói từng tiêu chí lọc vào lớp riêng cùng interface; dễ kiểm thử từng tiêu chí và tuân thủ nguyên tắc đóng–mở. | `ProductFilterStrategy` (interface); `LengthFilterStrategy`, `WidthFilterStrategy`, `HeightFilterStrategy` (concrete strategies); `ProductService` (context, sử dụng các strategy); `ProductController` (nhận điều kiện lọc từ giao diện). | `vn.edu.qnu.furniture.catalog` và `vn.edu.qnu.furniture.web.ProductController` (EX-04, Lượt 4b) |
| **Observer** *(chốt áp dụng – Lượt 4, Phao)* | Khi đơn hàng hoàn tất, có thể phát sinh các tác vụ phụ (ghi log bán hàng, mở rộng cảnh báo tồn thấp sau này) không thuộc trách nhiệm cốt lõi của giao dịch bán hàng. | Tận dụng cơ chế sự kiện sẵn có của Spring, giảm phụ thuộc chặt giữa `SalesService` và các bộ xử lý hậu kỳ. | `SalesService` (publisher qua `ApplicationEventPublisher`), `OrderCompletedEvent` (event payload), `OrderCompletedListener` (subscriber dùng `@EventListener`). | `vn.edu.qnu.furniture.sales` (Lượt 4) |

*Ghi chú về các mẫu không ép áp dụng (đúng đề mục 8.4 & kế hoạch mục 3.4):*
- **Command, Composite:** không áp dụng vì phạm vi hiện tại không có yêu cầu undo/redo thao tác nghiệp vụ phức tạp hay cây sản phẩm combo/bộ nội thất; không ép thêm lớp thừa.
- **Proxy (Spring AOP sẵn có):** `@Transactional` (BR-07) và `@PreAuthorize` (BR-09) được Spring tự tạo proxy lúc chạy; nhóm **không** tự viết lại lớp Proxy, chỉ giải thích cơ chế trong Chương 4.

## 9. Hợp đồng bàn giao Lượt 0 → Lượt 1–5

### 9.1. Chữ ký bắt buộc `SalesService.checkout(...)`
- **File:** `src/main/java/vn/edu/qnu/furniture/sales/SalesService.java`
- **Chữ ký:**
  ```java
  @Transactional
  public Order checkout(Cart cart, UserAccount seller)
  ```
- **Ràng buộc đầu vào (Phao kiểm tra ở Lượt 4):** `cart != null` và không rỗng; `seller != null`; mọi sản phẩm còn `ACTIVE` (BR-02); giá bán & số lượng hợp lệ (BR-01, BR-03); tồn kho từng dòng `>=` số lượng mua (BR-05).
- **Khi không hợp lệ:** ném `IllegalArgumentException` / `IllegalStateException` với thông báo tiếng Việt nêu rõ tên sản phẩm và số tồn còn lại (BR-06) để Spring rollback toàn bộ giao dịch (BR-07). **Không** trả `null`, **không** nuốt ngoại lệ.
- **Khi thành công:** tạo `Order` (`OPEN`) + `OrderLine` (sao chép tên, đơn giá lúc bán – BR-08), chuyển `OPEN -> PAID`, gọi cơ chế hoàn tất đơn hàng của Salespoint (`completeOrder`) để chuyển `PAID -> COMPLETED` và tự động phát sinh sự kiện trừ tồn kho (BR-07, BR-10); không tự trừ kho thủ công lần thứ hai; xóa sạch `cart`, phát `OrderCompletedEvent` (Observer), trả `Order`.

### 9.2. Điểm nối các lượt kế tiếp
- **Lượt 1 (Mạnh – 25–26/12):** `FurnitureProduct`, `ProductService`, `ProductController`, bổ sung seed 15–20 SP (đủ 4 danh mục, có SP ngừng bán & SP tồn thấp) vào `DataInitializer`, tạo tồn kho 0 khi thêm SP mới.
- **Lượt 2 (Phao – 27/12):** `StockReceipt`, `StockReceiptRepository`, `StockService`, `StockController` (tách `/inventory`, `/inventory/import`).
- **Lượt 3 (Mạnh – 27–28/12):** `CartService`, `CartController` (tách `/cart`), nút "Xác nhận bán hàng" gọi `SalesService.checkout(cart, seller)`.
- **Lượt 4 (Phao – 29–30/12):** cài đặt `SalesService.checkout(...)`, `OrderCompletedEvent`, `OrderCompletedListener`, `CheckoutController` (tách `/checkout`), màn hình xác nhận thanh toán mô phỏng và trang kết quả đơn vừa tạo.
- **Lượt 4b (Phao – 31/12):** EX-04 bằng mẫu **Strategy** (`ProductFilterStrategy`, `LengthFilterStrategy`, `WidthFilterStrategy`, `HeightFilterStrategy`), kết hợp được với tìm theo tên.
- **Lượt 5 (Mạnh – 31/12–01/01):** `OrderQueryService`, `OrderController` (tách `/orders`, `/orders/all`), kiểm tra chủ sở hữu đơn hàng (chặn `EMPLOYEE` gõ URL xem đơn người khác), EX-01 lọc khoảng ngày, nối thẻ dashboard về trang thật.

*Cập nhật giả định cần đồng bộ vào báo cáo Chương 2 (mục 3.6 kế hoạch):*
- Bổ sung yêu cầu **FR mới (Đăng ký tài khoản nhân viên)**: người dùng mới đăng ký qua `/register` luôn được gán vai trò `EMPLOYEE` phía máy chủ; tài khoản `MANAGER` tạo sẵn.
- Sửa **GĐ-11**: không còn ghi "không có chức năng đăng ký"; ghi rõ "tài khoản quản lý tạo sẵn; nhân viên có thể tự đăng ký qua `/register`; chưa có chức năng đổi/quên mật khẩu".

## 10. Lịch sử thay đổi

| Ngày | Người sửa | Nội dung |
|---|---|---|
| 19/12/2026 | Tiến | Bản nháp đầu tiên |
| 24/12/2026 | Tiến | Đồng bộ cột Người code theo kế hoạch Lượt 0–5, xác nhận `groupId` Maven `de.tudresden.inf.st` |
| 24/12/2026 | Tiến | Chốt Lượt 0: thêm mục 8 (mẫu thiết kế `Facade`, `Strategy` Lượt 4b, `Observer` Lượt 4), mục 9 (hợp đồng chi tiết Lượt 0–5 & ghi chú `GĐ-11`/FR đăng ký), đồng bộ 7 sơ đồ `.puml` trong `docs/uml/` |
| 01/01/2027 | Phao | Cập nhật tài liệu theo triển khai EX-04 bằng Strategy; bổ sung vai trò điều phối lọc của `ProductController`; cập nhật cơ chế hoàn tất đơn hàng và tự động trừ kho của Salespoint trong Lượt 4. |
