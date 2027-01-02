
# Quản lý cửa hàng đồ nội thất nhỏ (salespoint-CHNoiThat)

Đồ án học phần **Phát triển phần mềm hướng đối tượng**  
- **Lớp:** CNTT46E
- **Mã học phần:** 261105016506
- **Nhóm:** 3
- **Đề tài:** 22 – Quản lý cửa hàng đồ nội thất nhỏ
- **Giảng viên hướng dẫn:** TS. Phạm Văn Việt

## 1. Giới thiệu dự án

` salespoint-CHNoiThat ` là ứng dụng web hỗ trợ quản lý hoạt động của một cửa hàng đồ nội thất quy mô nhỏ. Hệ thống cung cấp các chức năng quản lý sản phẩm, theo dõi tồn kho, nhập hàng, bán hàng và tra cứu lịch sử đơn hàng.

Ứng dụng được xây dựng bằng Java, Spring Boot và Salespoint Framework. Giao diện sử dụng Thymeleaf, hỗ trợ tiếng Việt và phân quyền truy cập theo hai vai trò:

- **MANAGER:** Quản lý cửa hàng.
- **EMPLOYEE:** Nhân viên bán hàng.

### Các chức năng chính

| Nhóm chức năng | Mô tả |
|---|---|
| Đăng nhập và phân quyền | Xác thực người dùng, điều hướng theo vai trò MANAGER và EMPLOYEE. |
| Dashboard | Hiển thị số liệu tổng quan phù hợp với từng vai trò. |
| Quản lý sản phẩm | Thêm, chỉnh sửa, tìm kiếm, lọc và thay đổi trạng thái kinh doanh của sản phẩm. |
| Tìm kiếm và lọc | Tìm theo từ khóa, danh mục và khoảng kích thước dài, rộng, cao. |
| Quản lý tồn kho | Xem số lượng tồn kho hiện tại của sản phẩm. |
| Nhập kho | Ghi nhận số lượng nhập thêm và lưu lịch sử nhập kho. |
| Giỏ hàng | Thêm sản phẩm, cập nhật số lượng, xóa sản phẩm và xem tổng tiền. |
| Thanh toán | Kiểm tra dữ liệu giỏ hàng, xác nhận bán hàng và thanh toán mô phỏng. |
| Quản lý đơn hàng | Tra cứu danh sách, lọc theo ngày và xem chi tiết đơn hàng. |

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ / Phiên bản |
|---|---|
| Ngôn ngữ lập trình | Java 21 |
| JDK | Eclipse Temurin JDK 21 |
| Framework | Spring Boot 3.5.6 |
| Quản lý phụ thuộc | Apache Maven 3.10.x |
| Salespoint Framework | 10.1.0 |
| Giao diện | Thymeleaf, HTML, CSS |
| Bảo mật | Spring Security 6 |
| Cơ sở dữ liệu | H2 Database dạng tệp |
| ORM | Spring Data JPA / Hibernate |
| Kiểm thử | JUnit, Spring Boot Test, Spring Security Test |

**Lưu ý về Salespoint Framework:**

Dự án sử dụng Maven dependency với tọa độ chính xác:

- Group ID: `de.tudresden.inf.st`
- Artifact ID: `salespoint-framework`
- Version: `10.1.0`

Kho Maven của Salespoint:

`https://www.st.inf.tu-dresden.de/SalesPoint/repository`

## 3. Yêu cầu môi trường

Trước khi cài đặt, máy tính cần có:

- JDK 21.
- Apache Maven 3.10.x hoặc phiên bản tương thích.
- Git để tải mã nguồn (nếu sử dụng Git).
- Trình duyệt web hiện đại.
- Eclipse IDE có hỗ trợ Maven (nếu muốn chạy bằng Eclipse).

Kiểm tra Java:

```bash
java -version
```

Kiểm tra Maven:

```bash
mvn -version
```

Đảm bảo Maven đang sử dụng Java 21.

## 4. Tải mã nguồn

Clone repository:

```bash
git clone https://github.com/tiendang23012005-cmd/salespoint-CHNoiThat.git
```

Di chuyển vào thư mục dự án:

```bash
cd salespoint-CHNoiThat
```

Có thể tải repository dưới dạng ZIP và giải nén nếu không sử dụng Git.

## 5. Cài đặt và chạy ứng dụng

### 5.1. Chạy bằng Maven

Mở Terminal hoặc PowerShell tại thư mục gốc dự án, nơi chứa file `pom.xml`.

Kiểm tra môi trường:

```bash
java -version
mvn -version
```

Tải các thư viện cần thiết và biên dịch, kiểm thử:

```bash
mvn clean test
```

Khởi chạy ứng dụng:

```bash
mvn spring-boot:run
```

Khi ứng dụng khởi động thành công, truy cập:

`http://localhost:8080`

### 5.2. Chạy bằng Eclipse

1. Mở Eclipse IDE.
2. Chọn **File → Import...**.
3. Chọn **Maven → Existing Maven Projects**.
4. Chọn thư mục `salespoint-CHNoiThat` có chứa file `pom.xml`.
5. Nhấn **Finish**.
6. Kiểm tra JDK của dự án:
   - Chuột phải vào dự án → **Properties**.
   - Chọn **Java Build Path → Libraries**.
   - Chọn JDK 21 cho **JRE System Library**.
   - Trong **Java Compiler**, đặt mức biên dịch là `21`.
7. Cập nhật Maven:
   - Chuột phải dự án → **Maven → Update Project...**.
   - Có thể chọn **Force Update of Snapshots/Releases**.
   - Nhấn **OK**.
8. Mở lớp `FurnitureApplication.java` tại:

   `src/main/java/vn/edu/qnu/furniture/FurnitureApplication.java`

9. Chuột phải vào file → **Run As → Java Application** hoặc **Spring Boot App** nếu Eclipse đã cài Spring Tools.

Khi ứng dụng chạy thành công, mở trình duyệt tại:

`http://localhost:8080`

## 6. Tài khoản demo

Ứng dụng tự khởi tạo hai tài khoản mẫu khi chạy lần đầu.

| Vai trò | Tên đăng nhập | Mật khẩu | Trang Dashboard |
|---|---|---|---|
| Quản lý cửa hàng (MANAGER) | `manager` | `Manager@123` | `/manager/dashboard` |
| Nhân viên bán hàng (EMPLOYEE) | `employee` | `Employee@123` | `/employee/dashboard` |

**Lưu ý:**

- Tài khoản mẫu được tạo tự động bởi `DataInitializer`.
- Hệ thống kiểm tra tài khoản đã tồn tại trước khi tạo nên không tạo trùng khi khởi động lại.
- Đây là tài khoản phục vụ chạy thử và trình diễn đồ án.
- Không sử dụng mật khẩu demo cho môi trường triển khai thực tế.

## 7. Phân quyền người dùng

### MANAGER – Quản lý cửa hàng

Có thể:

- Xem Dashboard quản lý.
- Xem danh sách và chi tiết sản phẩm.
- Tìm kiếm, lọc sản phẩm theo danh mục và kích thước.
- Thêm sản phẩm mới.
- Chỉnh sửa thông tin sản phẩm.
- Chuyển sản phẩm sang trạng thái ngừng kinh doanh hoặc mở kinh doanh lại.
- Xem danh sách tồn kho.
- Nhập thêm hàng vào kho.
- Xem lịch sử nhập kho.
- Xem toàn bộ đơn hàng và chi tiết đơn hàng.
- Truy cập H2 Console.

### EMPLOYEE – Nhân viên bán hàng

Có thể:

- Xem Dashboard nhân viên.
- Xem danh sách và chi tiết sản phẩm đang kinh doanh.
- Tìm kiếm, lọc sản phẩm theo danh mục và kích thước.
- Xem số lượng tồn kho.
- Thêm sản phẩm vào giỏ hàng.
- Cập nhật số lượng hoặc xóa sản phẩm khỏi giỏ.
- Xác nhận bán hàng và thanh toán mô phỏng.
- Xem danh sách đơn hàng thuộc phạm vi được phép và chi tiết đơn hàng của mình.

Nhân viên không được truy cập các chức năng quản lý sản phẩm, nhập kho hoặc xem toàn bộ đơn hàng.

## 8. Cơ sở dữ liệu

Dự án sử dụng H2 Database dạng tệp.

Cấu hình trong `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/furniture-db;AUTO_SERVER=TRUE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
```

Dữ liệu được lưu tại thư mục:

`data/furniture-db`

Ứng dụng tự tạo và cập nhật cấu trúc dữ liệu khi khởi động theo cấu hình JPA.

### Dữ liệu mẫu

Khi chạy lần đầu, `DataInitializer` khởi tạo:

- 2 tài khoản mẫu: MANAGER và EMPLOYEE.
- 18 sản phẩm nội thất.
- 4 danh mục: Ghế, Bàn, Kệ và Đèn trang trí.
- Số lượng tồn kho ban đầu cho các sản phẩm mẫu.

Dữ liệu được giữ lại khi khởi động lại ứng dụng.

**Lưu ý:** Không xóa thư mục `data` nếu muốn giữ lại tài khoản, sản phẩm, tồn kho và dữ liệu đơn hàng đã phát sinh.

### H2 Console

Địa chỉ:

`http://localhost:8080/h2-console`

Chỉ tài khoản MANAGER được phép truy cập.

Thông tin kết nối:

| Trường | Giá trị |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/furniture-db;AUTO_SERVER=TRUE` |
| User Name | `sa` |
| Password | Để trống |

## 9. Tài liệu dự án

Các tài liệu kỹ thuật được lưu trong thư mục `docs/`.

| Tài liệu | Đường dẫn | Nội dung |
|---|---|---|
| Từ điển lớp | `docs/class-glossary.md` | Mô tả các lớp, vai trò và quan hệ trong hệ thống. |
| Hướng dẫn cài đặt và sử dụng | `docs/huong-dan-su-dung.md` | Hướng dẫn chạy ứng dụng và thao tác theo từng vai trò. |
| Bảng kiểm thử | `docs/test-cases.md` | Các trường hợp kiểm thử chức năng và phân quyền. |
| Sơ đồ Use Case | `docs/uml/usecase.puml` | Sơ đồ các chức năng của hệ thống. |
| Sơ đồ lớp phân tích | `docs/uml/analysis-class.puml` | Mô hình lớp phân tích. |
| Sơ đồ lớp thiết kế | `docs/uml/design-class.puml` | Mô hình lớp thiết kế. |
| Sơ đồ tuần tự bán hàng | `docs/uml/seq-sales.puml` | Quy trình xử lý bán hàng. |
| Sơ đồ tuần tự nhập kho | `docs/uml/seq-stock-import.puml` | Quy trình nhập kho. |
| Sơ đồ trạng thái đơn hàng | `docs/uml/order-state.puml` | Các trạng thái của đơn hàng. |
| Sơ đồ kiến trúc | `docs/uml/architecture.puml` | Kiến trúc tổng thể hệ thống. |

Các sơ đồ UML có ảnh PNG tương ứng trong cùng thư mục để tiện xem trực tiếp.

## 10. Kiểm thử

Chạy toàn bộ kiểm thử bằng Maven:

```bash
mvn clean test
```

Maven sẽ biên dịch mã nguồn và thực thi các bài kiểm thử được cấu hình trong dự án.

Có thể xem báo cáo kiểm thử tại:

`target/surefire-reports/`

Bảng kiểm thử thủ công được lưu tại:

`docs/test-cases.md`

## 11. Một số lưu ý khi sử dụng

- Mặc định ứng dụng chạy tại cổng `8080`.
- Nếu cổng `8080` đang được sử dụng, cần dừng ứng dụng khác hoặc điều chỉnh `server.port` trong `application.properties`.
- Khi thay đổi mã nguồn trong Eclipse, có thể sử dụng **Maven → Update Project** để đồng bộ thư viện.
- Nên dừng hẳn ứng dụng trước khi đổi nhánh Git hoặc đồng bộ mã nguồn để tránh xung đột truy cập tệp cơ sở dữ liệu H2.
- Không đưa dữ liệu cơ sở dữ liệu đang chạy, thư mục build hoặc thông tin nhạy cảm lên Git.

## 12. Nhóm thực hiện

**Nhóm 3 – Đề tài 22: Quản lý cửa hàng đồ nội thất nhỏ**

Đồ án học phần Phát triển phần mềm hướng đối tượng – CNTT46E.
