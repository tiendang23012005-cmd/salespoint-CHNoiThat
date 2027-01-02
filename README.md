# Quản lý cửa hàng đồ nội thất nhỏ (`salespoint-CHNoiThat`) – Lượt 0 (v2)

Đồ án học phần **Phát triển phần mềm hướng đối tượng** – Lớp **CNTT46E** – Mã học phần **261105016506**  
Nhóm 3 – Đề tài 22: Quản lý cửa hàng đồ nội thất nhỏ | GVHD: TS. Phạm Văn Việt | Bảo vệ: 13h00 ngày 06/01/2027

## 1. Công nghệ cố định
- **Java:** 21 (Eclipse Temurin JDK 21)
- **Spring Boot:** 3.5.6
- **Salespoint Framework:** 10.1.0 (repo: `https://www.st.inf.tu-dresden.de/SalesPoint/repository`)
  - *Lưu ý Maven:* dùng đúng `<groupId>de.tudresden.inf.st</groupId>`, `<artifactId>salespoint-framework</artifactId>`, `<version>10.1.0</version>` (không dùng `org.salespointframework`).
- **Maven:** 3.10.2
- **Cơ sở dữ liệu:** H2 Database dạng tệp (`./data/furniture-db`)
- **Giao diện:** Thymeleaf + Spring Security 6 Extras (tiếng Việt, CSS thuần chạy offline)

## 2. Tài khoản mẫu (tự khởi tạo lần chạy đầu, an toàn khi khởi động lại)
| Vai trò | Tên đăng nhập | Mật khẩu demo | Dashboard |
|---|---|---|---|
| Quản lý cửa hàng (`MANAGER`) | `manager` | `Manager@123` | `/manager/dashboard` |
| Nhân viên bán hàng (`EMPLOYEE`) | `employee` | `Employee@123` | `/employee/dashboard` |

Không có chức năng tự đăng ký. Quản lý thêm, sửa, xóa (vô hiệu hóa), khôi phục và đổi vai trò tài khoản tại `/manager/accounts` (`FR-13`).

## 3. Hướng dẫn import & chạy trên Eclipse
1. Clone kho Git (hoặc giải nén ZIP) vào thư mục không dấu tiếng Việt (ví dụ `D:\salespoint-CHNoiThat`).
2. Mở **Eclipse** → **File** → **Import...** → **Maven** → **Existing Maven Projects** → chọn thư mục `salespoint-CHNoiThat` (chứa `pom.xml`) → **Finish**.
3. Cấu hình JDK 21 (nếu cần): chuột phải project → **Properties** → **Java Build Path** → **Libraries** → **JRE System Library** → **Edit...** → chọn **JDK 21**; đặt **Java Compiler** = `21`.
4. Chuột phải project → **Maven** → **Update Project...** (`Alt + F5`) → tích **Force Update of Snapshots/Releases** → **OK**.
5. Chạy ứng dụng:
   - Chuột phải `FurnitureApplication.java` → **Run As** → **Java Application** (hoặc **Spring Boot App**), **hoặc**
   - Chạy trong terminal tại thư mục dự án: `mvn spring-boot:run`.
6. Truy cập trình duyệt: `http://localhost:8080`
   - Đăng nhập: `http://localhost:8080/login`
   - Quản lý tài khoản (chỉ `MANAGER`): `http://localhost:8080/manager/accounts`
   - H2 Console (chỉ `MANAGER`): `http://localhost:8080/h2-console`  
     JDBC URL: `jdbc:h2:file:./data/furniture-db;AUTO_SERVER=TRUE` | User: `sa` | Password: *(trống)*

## 4. Đồng bộ với `docs/class-glossary.md`, `docs/uml/` & kế hoạch Lượt 0–5
Package gốc: `vn.edu.qnu.furniture`

| Package | Lớp có trong Lượt 0 | Kế hoạch bàn giao (theo `Ke_hoach_phan_cong_Nhom3_v2`) |
|---|---|---|
| `accounts` | `Roles`, `AccountForm`, `AccountService`, `SecurityConfig`, `RoleBasedAuthSuccessHandler` | Khớp mục 3 & 5 của `docs/class-glossary.md` (dùng `UserAccount`, `UserAccountManagement`, `Role` của Salespoint). |
| `config` | `DataInitializer` *(implements `org.salespointframework.core.DataInitializer`)* | Lượt 0: 2 tài khoản mẫu. Lượt 1 (Mạnh): bổ sung seed 15–20 sản phẩm + tồn kho. |
| `catalog` | `FurnitureCategory`, `BusinessStatus`, `AssemblyType` | Lượt 1 (Mạnh): `FurnitureProduct`, `ProductService`. Lượt 4b (Phao): EX-04 mẫu **Strategy** (`ProductFilterStrategy`, `LengthFilterStrategy`, `WidthFilterStrategy`, `HeightFilterStrategy`). |
| `inventory` | `package-info.java` | Lượt 2 (Phao): `StockReceipt`, `StockReceiptRepository`, `StockService` trên nền `UniqueInventory`/`UniqueInventoryItem`. |
| `sales` | `SalesService` với chữ ký `public Order checkout(Cart cart, UserAccount seller)` | Lượt 3 (Mạnh): `CartService`. Lượt 4 (Phao): cài đặt thân hàm `checkout(...)` (**Facade**) + **Observer** (`OrderCompletedEvent`, `OrderCompletedListener`). Lượt 5 (Mạnh): `OrderQueryService`. |
| `web` | `LoginController`, `DashboardController`, `GlobalUserModelAdvice`, `HomeController`, `FeaturePlaceholderController` | Các lượt 1–5 tách dần route từ `FeaturePlaceholderController` sang `ProductController`, `StockController`, `CartController`, `CheckoutController`, `OrderController`. |

Tài liệu đi kèm:
- Từ điển lớp & mẫu thiết kế: `docs/class-glossary.md`
- Sơ đồ UML (PlantUML): `docs/uml/` (`usecase.puml`, `analysis-class.puml`, `seq-sales.puml`, `seq-stock-import.puml`, `order-state.puml`, `design-class.puml`, `architecture.puml` + ảnh `.png` xuất từ PlantUML)
- Bảng kiểm thử thủ công: `docs/test-cases.md`

## 5. Kịch bản kiểm tra quyền URL mẫu (BR-09)
- **`employee`:** vào `/manager/dashboard`, `/products/manage`, `/inventory/import`, `/orders/all`, `/h2-console` → bị chặn **403**.
- **`manager`:** vào `/employee/dashboard`, `/cart`, `/checkout` → bị chặn **403**.
- **Chưa đăng nhập:** vào URL bảo vệ → chuyển hướng về `/login`.

## 6. Lưu ý Git & CSDL H2 khi làm việc nhóm
- **Tắt hẳn server trong Eclipse** trước khi đổi nhánh hoặc `git pull` để H2 nhả khóa file trong `data/`.
- **Không commit** `target/`, `data/*.mv.db`, `data/*.trace.db`, `data/*.lock.db`, `.classpath`, `.project`, `.settings/` (đã cấu hình trong `.gitignore`).
- Mọi thay đổi lớp/tên/mẫu thiết kế phải báo Tiến cập nhật `docs/class-glossary.md` và `docs/uml/*.puml` cùng ngày.
