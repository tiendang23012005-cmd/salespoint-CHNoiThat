
# HƯỚNG DẪN CÀI ĐẶT VÀ SỬ DỤNG
## Hệ thống quản lý cửa hàng đồ nội thất nhỏ

## 1. Giới thiệu

Tài liệu này hướng dẫn cài đặt, khởi chạy và sử dụng ứng dụng quản lý cửa hàng đồ nội thất nhỏ (`salespoint-CHNoiThat`).

Hệ thống có hai vai trò người dùng:

- **MANAGER:** Quản lý cửa hàng, phụ trách quản lý sản phẩm, nhập kho và theo dõi hoạt động bán hàng.
- **EMPLOYEE:** Nhân viên bán hàng, phụ trách xem sản phẩm, quản lý giỏ hàng, thực hiện bán hàng và tra cứu đơn hàng trong phạm vi được phép.

## 2. Yêu cầu cài đặt

### 2.1. Phần mềm cần thiết

| Phần mềm | Phiên bản |
|---|---|
| Java JDK | 21 |
| Apache Maven | 3.10.x hoặc tương thích |
| Eclipse IDE | Phiên bản có hỗ trợ Maven (nếu sử dụng Eclipse) |
| Trình duyệt | Chrome, Edge, Firefox hoặc trình duyệt hiện đại tương đương |
| Git | Phiên bản phù hợp (nếu tải mã nguồn bằng Git) |

### 2.2. Kiểm tra môi trường

Mở PowerShell hoặc Terminal và chạy:

```powershell
java -version
mvn -version
```

Đảm bảo:

- Java hiển thị phiên bản 21.
- Maven hoạt động bình thường và sử dụng JDK 21.

## 3. Tải và cài đặt dự án

### 3.1. Tải mã nguồn bằng Git

Mở PowerShell tại thư mục muốn lưu dự án và chạy:

```powershell
git clone https://github.com/tiendang23012005-cmd/salespoint-CHNoiThat.git
```

Di chuyển vào thư mục dự án:

```powershell
cd salespoint-CHNoiThat
```

Nếu không sử dụng Git, có thể tải repository dưới dạng ZIP và giải nén vào một thư mục trên máy tính.

Nên đặt dự án trong thư mục có đường dẫn ngắn, không chứa ký tự đặc biệt hoặc dấu tiếng Việt, ví dụ:

`D:\salespoint-CHNoiThat`

### 3.2. Mở dự án bằng Eclipse

1. Khởi động Eclipse.
2. Chọn **File → Import...**.
3. Chọn **Maven → Existing Maven Projects**.
4. Nhấn **Next**.
5. Tại mục Root Directory, chọn thư mục `salespoint-CHNoiThat`.
6. Đảm bảo Eclipse nhận diện được file `pom.xml`.
7. Nhấn **Finish**.

### 3.3. Cấu hình JDK 21 trong Eclipse

Nếu Eclipse chưa nhận đúng JDK:

1. Chuột phải vào dự án.
2. Chọn **Properties**.
3. Chọn **Java Build Path → Libraries**.
4. Chọn **JRE System Library** → **Edit...**.
5. Chọn JDK 21.
6. Chọn **Java Compiler**.
7. Đặt mức biên dịch là `21`.
8. Nhấn **Apply and Close**.

### 3.4. Cập nhật Maven

Chuột phải vào dự án:

1. Chọn **Maven → Update Project...**.
2. Đánh dấu **Force Update of Snapshots/Releases** nếu cần tải lại thư viện.
3. Nhấn **OK**.
4. Chờ Eclipse tải và đồng bộ các dependency.

Dự án sử dụng Salespoint Framework 10.1.0 từ repository:

`https://www.st.inf.tu-dresden.de/SalesPoint/repository`

Máy tính cần có kết nối Internet trong quá trình Maven tải các thư viện chưa có trong máy.

## 4. Khởi chạy ứng dụng

### 4.1. Chạy bằng Maven

Mở PowerShell tại thư mục chứa `pom.xml`.

Chạy kiểm thử và biên dịch:

```powershell
mvn clean test
```

Sau khi quá trình kiểm thử hoàn tất, khởi chạy:

```powershell
mvn spring-boot:run
```

Giữ cửa sổ Terminal hoạt động trong khi sử dụng ứng dụng.

### 4.2. Chạy bằng Eclipse

1. Mở file:

   `src/main/java/vn/edu/qnu/furniture/FurnitureApplication.java`

2. Chuột phải vào file.
3. Chọn **Run As → Java Application** hoặc **Spring Boot App** nếu đã cài Spring Tools.
4. Theo dõi cửa sổ Console.
5. Khi ứng dụng khởi động thành công, mở trình duyệt.

### 4.3. Truy cập hệ thống

Địa chỉ ứng dụng:

`http://localhost:8080`

Trang đăng nhập:

`http://localhost:8080/login`

Nếu không truy cập được, kiểm tra:

- Ứng dụng đã khởi động thành công chưa.
- Cổng 8080 có đang bị chương trình khác sử dụng không.
- Console có xuất hiện lỗi khởi động không.

## 5. Tài khoản đăng nhập mẫu

Ứng dụng tự động tạo hai tài khoản mẫu khi khởi động lần đầu.

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản lý (MANAGER) | `manager` | `Manager@123` |
| Nhân viên (EMPLOYEE) | `employee` | `Employee@123` |

### Lưu ý

- Tài khoản mẫu được khởi tạo bởi `DataInitializer`.
- Hệ thống kiểm tra sự tồn tại của tài khoản trước khi tạo nên không tạo trùng khi khởi động lại.
- Không cần tạo tài khoản mới để trải nghiệm các chức năng demo.
- Không xóa thư mục `data` nếu muốn giữ lại dữ liệu đã phát sinh trong những lần sử dụng trước.

## 6. Hướng dẫn sử dụng dành cho MANAGER

### 6.1. Đăng nhập

1. Mở `http://localhost:8080/login`.
2. Nhập tên đăng nhập: `manager`.
3. Nhập mật khẩu: `Manager@123`.
4. Nhấn nút **Đăng nhập**.
5. Hệ thống chuyển đến Dashboard quản lý tại `/manager/dashboard`.

### 6.2. Xem Dashboard quản lý

Dashboard quản lý hiển thị các số liệu tổng quan như:

- Tổng số tài khoản.
- Tổng số sản phẩm.
- Tổng số đơn hàng.

Người quản lý có thể sử dụng thanh điều hướng để chuyển đến các chức năng quản lý.

### 6.3. Xem danh sách và tìm kiếm sản phẩm

1. Chọn mục **Sản phẩm** trên thanh điều hướng.
2. Hệ thống hiển thị danh sách sản phẩm.
3. Có thể tìm kiếm bằng từ khóa.
4. Chọn danh mục sản phẩm nếu muốn thu hẹp kết quả.
5. Có thể lọc sản phẩm theo kích thước:
   - Chiều dài (cm).
   - Chiều rộng (cm).
   - Chiều cao (cm).
6. Nhấn nút tìm kiếm hoặc áp dụng bộ lọc trên giao diện.
7. Có thể kết hợp nhiều điều kiện lọc để tìm sản phẩm phù hợp.
8. Chọn sản phẩm để xem thông tin chi tiết.

### 6.4. Quản lý sản phẩm

Truy cập chức năng quản lý sản phẩm tại:

`http://localhost:8080/products/manage`

Người quản lý có thể:

**Thêm sản phẩm mới**

1. Mở trang quản lý sản phẩm.
2. Chọn chức năng thêm sản phẩm.
3. Nhập các thông tin được yêu cầu, chẳng hạn:
   - Mã sản phẩm.
   - Tên sản phẩm.
   - Giá bán.
   - Danh mục.
   - Chất liệu.
   - Chiều dài, chiều rộng và chiều cao.
   - Màu sắc.
   - Loại lắp ráp.
4. Kiểm tra thông tin.
5. Xác nhận thêm sản phẩm.

Sản phẩm mới được tạo với số lượng tồn kho ban đầu bằng 0. Muốn bán sản phẩm, cần thực hiện nhập kho khi có hàng.

**Chỉnh sửa sản phẩm**

1. Tìm sản phẩm cần chỉnh sửa trong danh sách quản lý.
2. Chọn chức năng chỉnh sửa.
3. Thay đổi thông tin cần thiết.
4. Lưu thay đổi.

**Ngừng kinh doanh sản phẩm**

1. Tìm sản phẩm cần ngừng kinh doanh.
2. Chọn chức năng ngừng kinh doanh.
3. Xác nhận thao tác nếu giao diện yêu cầu.

Sản phẩm chuyển sang trạng thái ngừng kinh doanh và không được phép bán.

**Mở kinh doanh lại**

1. Tìm sản phẩm đang ngừng kinh doanh.
2. Chọn chức năng mở kinh doanh lại.
3. Xác nhận thao tác nếu giao diện yêu cầu.

### 6.5. Xem tồn kho

Truy cập:

`http://localhost:8080/inventory`

Trang tồn kho hiển thị danh sách sản phẩm và số lượng hiện có trong kho.

Người quản lý có thể sử dụng chức năng này để theo dõi tình trạng hàng hóa, phát hiện sản phẩm sắp hết hoặc đã hết hàng.

### 6.6. Nhập thêm hàng

Truy cập:

`http://localhost:8080/inventory/import`

Thực hiện theo các bước:

1. Mở trang **Nhập kho**.
2. Chọn sản phẩm cần nhập thêm.
3. Nhập số lượng hàng cần nhập.
4. Đảm bảo số lượng là số nguyên dương lớn hơn 0.
5. Xác nhận nhập kho.
6. Kiểm tra thông báo kết quả.
7. Quay lại danh sách tồn kho để kiểm tra số lượng mới.

**Ví dụ:**

Sản phẩm đang có 5 chiếc trong kho. Người quản lý nhập thêm 10 chiếc.

Số lượng tồn kho sau khi nhập:

`5 + 10 = 15 chiếc`

### 6.7. Xem lịch sử nhập kho

Tại trang nhập kho, phần lịch sử nhập kho hiển thị các lần nhập hàng đã được ghi nhận.

Thông tin lịch sử được sử dụng để theo dõi hoạt động nhập hàng và người thực hiện.

### 6.8. Xem toàn bộ đơn hàng

Truy cập:

`http://localhost:8080/orders/all`

Người quản lý có thể:

1. Xem danh sách đơn hàng.
2. Lọc đơn hàng theo ngày bắt đầu và ngày kết thúc.
3. Chọn một đơn hàng để xem chi tiết.
4. Kiểm tra thông tin đơn hàng và các sản phẩm đã bán.

Định dạng ngày lọc:

`yyyy-MM-dd`

Ví dụ: `2027-01-02`.

## 7. Hướng dẫn sử dụng dành cho EMPLOYEE

### 7.1. Đăng nhập

1. Mở `http://localhost:8080/login`.
2. Nhập tên đăng nhập: `employee`.
3. Nhập mật khẩu: `Employee@123`.
4. Nhấn **Đăng nhập**.
5. Hệ thống chuyển đến Dashboard nhân viên tại `/employee/dashboard`.

### 7.2. Xem Dashboard nhân viên

Dashboard nhân viên hiển thị thông tin tổng quan phù hợp với nhân viên bán hàng, bao gồm:

- Số lượng sản phẩm đang kinh doanh.
- Số đơn hàng của nhân viên đang đăng nhập.

### 7.3. Xem và tìm kiếm sản phẩm

1. Chọn mục **Sản phẩm**.
2. Xem danh sách sản phẩm đang kinh doanh.
3. Nhập từ khóa để tìm kiếm sản phẩm.
4. Chọn danh mục sản phẩm.
5. Sử dụng bộ lọc kích thước nếu cần:
   - Chiều dài.
   - Chiều rộng.
   - Chiều cao.
6. Chọn sản phẩm để xem chi tiết.

Nhân viên chỉ được xem sản phẩm đang kinh doanh, không được truy cập chức năng thêm, sửa hoặc thay đổi trạng thái kinh doanh.

### 7.4. Xem tồn kho

Truy cập:

`http://localhost:8080/inventory`

Nhân viên có thể xem số lượng tồn kho của các sản phẩm để kiểm tra khả năng đáp ứng đơn hàng.

Nhân viên không được thực hiện nhập kho.

### 7.5. Thêm sản phẩm vào giỏ hàng

1. Mở danh sách sản phẩm.
2. Chọn sản phẩm cần bán.
3. Xem thông tin chi tiết và số lượng tồn kho.
4. Nhập số lượng muốn bán.
5. Nhấn nút thêm vào giỏ hàng.
6. Hệ thống kiểm tra thông tin sản phẩm và số lượng trước khi thêm.

Số lượng thêm vào giỏ phải là số nguyên dương lớn hơn 0.

### 7.6. Xem và chỉnh sửa giỏ hàng

Truy cập:

`http://localhost:8080/cart`

Tại trang giỏ hàng, nhân viên có thể:

- Xem các sản phẩm đã chọn.
- Xem số lượng từng sản phẩm.
- Xem tổng số lượng sản phẩm.
- Xem tổng tiền.
- Cập nhật số lượng.
- Xóa một sản phẩm khỏi giỏ.
- Xóa toàn bộ giỏ hàng.

Trước khi thanh toán, cần kiểm tra lại số lượng và thông tin các sản phẩm.

### 7.7. Xác nhận bán hàng và thanh toán

Truy cập trang xác nhận thanh toán:

`http://localhost:8080/checkout`

Quy trình thực hiện:

1. Thêm các sản phẩm cần bán vào giỏ hàng.
2. Mở trang giỏ hàng.
3. Kiểm tra danh sách sản phẩm, số lượng và tổng tiền.
4. Chuyển đến trang xác nhận thanh toán.
5. Kiểm tra lại thông tin đơn hàng.
6. Nhấn nút xác nhận bán hàng/thanh toán trên giao diện.
7. Hệ thống thực hiện kiểm tra dữ liệu và xử lý đơn hàng.
8. Nếu thành công, hệ thống hiển thị thông báo thanh toán thành công và mã đơn hàng.

Hệ thống thực hiện thanh toán mô phỏng, không kết nối cổng thanh toán ngân hàng thực tế.

**Các điều kiện được kiểm tra trước khi hoàn tất bán hàng:**

- Giỏ hàng không được để trống.
- Tài khoản nhân viên phải hợp lệ.
- Sản phẩm phải tồn tại trong hệ thống.
- Sản phẩm phải đang ở trạng thái kinh doanh.
- Giá bán phải là số nguyên dương theo đơn vị VNĐ.
- Số lượng phải là số nguyên dương.
- Số lượng bán không được vượt quá tồn kho.

Nếu có dữ liệu không hợp lệ hoặc không đủ hàng, hệ thống hiển thị thông báo lỗi và không hoàn tất đơn hàng.

Khi đơn hàng hoàn tất:

- Đơn hàng được lưu trong hệ thống.
- Tồn kho được cập nhật theo số lượng đã bán.
- Giỏ hàng được xóa sau khi xử lý thành công.
- Sự kiện hoàn tất đơn hàng được phát ra để các thành phần liên quan xử lý.

### 7.8. Tra cứu đơn hàng

Truy cập:

`http://localhost:8080/orders`

Nhân viên có thể:

1. Xem danh sách đơn hàng thuộc phạm vi được phép.
2. Lọc theo ngày bắt đầu và ngày kết thúc.
3. Chọn đơn hàng để xem chi tiết.

Nhân viên chỉ được xem đơn hàng của mình. Nếu cố gắng truy cập đơn hàng của người khác, hệ thống từ chối quyền truy cập.

## 8. Đăng xuất

Khi hoàn tất công việc:

1. Nhấn nút hoặc mục **Đăng xuất** trên giao diện.
2. Hệ thống kết thúc phiên đăng nhập.
3. Trình duyệt được chuyển về trang đăng nhập.

Không nên sử dụng chung phiên đăng nhập giữa nhiều nhân viên.

## 9. Quy tắc phân quyền và bảo mật

Hệ thống sử dụng Spring Security để kiểm soát quyền truy cập phía máy chủ.

| Chức năng / URL | MANAGER | EMPLOYEE |
|---|:---:|:---:|
| `/manager/dashboard` | Có | Không |
| `/employee/dashboard` | Không | Có |
| `/products` | Có | Có |
| `/products/manage` | Có | Không |
| `/inventory` | Có | Có |
| `/inventory/import` | Có | Không |
| `/cart` | Không | Có |
| `/checkout` | Không | Có |
| `/orders` | Có | Có, trong phạm vi đơn hàng được phép |
| `/orders/all` | Có | Không |
| `/h2-console` | Có | Không |

Khi người dùng chưa đăng nhập truy cập URL cần xác thực, hệ thống chuyển hướng đến trang đăng nhập.

Khi người dùng đã đăng nhập nhưng không có quyền truy cập, hệ thống từ chối truy cập và hiển thị trang lỗi 403.

## 10. Truy cập H2 Console

H2 Console hỗ trợ người quản lý kiểm tra dữ liệu trong cơ sở dữ liệu.

Địa chỉ:

`http://localhost:8080/h2-console`

Chỉ tài khoản MANAGER được truy cập.

Thông tin kết nối:

| Trường | Giá trị |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/furniture-db;AUTO_SERVER=TRUE` |
| User Name | `sa` |
| Password | Để trống |

Sau khi nhập thông tin, nhấn **Connect**.

**Lưu ý:** Không tự ý xóa hoặc chỉnh sửa dữ liệu trong H2 Console khi đang trình diễn hoặc kiểm thử ứng dụng.

## 11. Dữ liệu và khởi động lại ứng dụng

Cơ sở dữ liệu được lưu tại:

`data/furniture-db`

Dữ liệu được lưu bền vững qua các lần tắt và khởi động lại ứng dụng.

Để tắt ứng dụng khi chạy bằng Maven:

- Chuyển về cửa sổ Terminal đang chạy ứng dụng.
- Nhấn `Ctrl + C`.

Để tắt ứng dụng trong Eclipse:

- Chọn tiến trình đang chạy trong Console.
- Nhấn nút **Terminate**.

Không nên xóa thư mục `data` nếu muốn giữ lại dữ liệu đã tạo.

## 12. Xử lý một số lỗi thường gặp

### 12.1. Không chạy được lệnh `java`

Nguyên nhân có thể:

- Chưa cài JDK.
- Chưa cấu hình biến môi trường `JAVA_HOME` hoặc `PATH`.

Cách xử lý:

1. Kiểm tra đã cài JDK 21 chưa.
2. Cấu hình `JAVA_HOME` trỏ đến thư mục JDK.
3. Thêm `%JAVA_HOME%\bin` vào `PATH`.
4. Mở cửa sổ Terminal mới và chạy lại `java -version`.

### 12.2. Không chạy được lệnh `mvn`

Nguyên nhân có thể:

- Chưa cài Apache Maven.
- Chưa cấu hình Maven vào biến môi trường `PATH`.

Cách xử lý:

1. Kiểm tra thư mục cài đặt Maven.
2. Cấu hình `MAVEN_HOME` nếu cần.
3. Thêm thư mục `bin` của Maven vào `PATH`.
4. Mở Terminal mới và chạy `mvn -version`.

### 12.3. Maven không tải được Salespoint Framework

Kiểm tra:

- Máy tính có kết nối Internet không.
- Repository Salespoint có được khai báo trong `pom.xml` không.
- Maven có đang sử dụng đúng dependency `de.tudresden.inf.st:salespoint-framework:10.1.0` không.

Có thể cập nhật lại dependency bằng:

```powershell
mvn -U clean test
```

### 12.4. Không truy cập được ứng dụng tại cổng 8080

Kiểm tra ứng dụng đã khởi động thành công chưa.

Nếu cổng 8080 đang được chương trình khác sử dụng:

- Dừng chương trình đang chiếm cổng; hoặc
- Thay đổi cấu hình `server.port` trong `application.properties`.

Sau đó khởi động lại ứng dụng.

### 12.5. Đăng nhập không thành công

Kiểm tra:

- Tên đăng nhập có chính xác không.
- Mật khẩu có đúng chữ hoa, chữ thường không.
- Đã sử dụng đúng tài khoản theo vai trò chưa.
- Ứng dụng đã khởi tạo dữ liệu mẫu thành công chưa.

Nếu tài khoản mẫu đã được tạo trước đó, việc khởi động lại ứng dụng không tự động đặt lại mật khẩu.

### 12.6. Không thấy dữ liệu mẫu

Kiểm tra:

- Ứng dụng đã khởi động hoàn tất chưa.
- Console có lỗi trong quá trình khởi tạo dữ liệu không.
- Đường dẫn cơ sở dữ liệu H2 có đúng không.
- Có đang chạy ứng dụng với thư mục làm việc khác làm thay đổi vị trí tệp dữ liệu tương đối không.

## 13. Tài liệu liên quan

Các tài liệu kỹ thuật của dự án:

| Tài liệu | Đường dẫn |
|---|---|
| README | `README.md` |
| Từ điển lớp | `docs/class-glossary.md` |
| Hướng dẫn cài đặt và sử dụng | `docs/huong-dan-su-dung.md` |
| Bảng kiểm thử | `docs/test-cases.md` |
| Sơ đồ UML | `docs/uml/` |

---

**Nhóm 3 – Đề tài 22: Quản lý cửa hàng đồ nội thất nhỏ**  
Học phần Phát triển phần mềm hướng đối tượng – CNTT46E.
