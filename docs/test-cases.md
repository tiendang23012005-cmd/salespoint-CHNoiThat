# Bảng kiểm thử thủ công – `salespoint-CHNoiThat` (Nhóm 3, Đề tài 22)

Theo mục 3.2 `Ke_hoach_phan_cong_Nhom3_v2`, mỗi lượt tự chạy bảng kiểm thử của lượt mình trước khi mở Pull Request vào `develop`; người kế tiếp chạy kiểm thử chéo và điền kết quả trước khi Tiến gộp vào `main`.

Quy ước cột: `Mã` | `Chức năng` | `Các bước` | `Dữ liệu vào` | `Kết quả mong đợi` | `Kết quả thực tế` | `Đạt hay không` | `Người chạy` | `Ngày`

---

## Lượt 0 – Khung ứng dụng, tài khoản & phân quyền (Tiến bàn giao, Mạnh kiểm thử sáng 25/12)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| TC-00-01 | Chuyển hướng khi chưa đăng nhập | Mở trình duyệt ẩn danh, truy cập `/manager/dashboard` hoặc `/products` | Chưa đăng nhập | Tự động chuyển hướng về `/login` | | | | |
| TC-00-02 | Đăng nhập tài khoản MANAGER | Mở `/login`, nhập thông tin quản lý, bấm Đăng nhập | `manager` / `Manager@123` | Chuyển vào `/manager/dashboard`, menu hiện mục Quản lý, thấy số tài khoản H2 và thẻ chức năng có nhãn "Đang phát triển" | | | | |
| TC-00-03 | Đăng nhập tài khoản EMPLOYEE | Đăng xuất, mở `/login`, nhập thông tin nhân viên | `employee` / `Employee@123` | Chuyển vào `/employee/dashboard`, menu hiện mục Bán hàng (không hiện mục quản lý sản phẩm/nhập hàng/tất cả đơn) | | | | |
| TC-00-04 | Đăng nhập sai mật khẩu | Mở `/login`, nhập sai mật khẩu | `manager` / `sai123` | Ở lại `/login?error`, hiển thị thông báo lỗi tiếng Việt rõ ràng | | | | |
| TC-00-05 | Đăng ký tài khoản mới (FR mới, BR-09) | Mở `/register`, điền hợp lệ, bấm Đăng ký | `nvtest` / `Test User` / `nvtest@qnu.local` / `Test@123` / `Test@123` | Chuyển về `/login` kèm thông báo thành công; đăng nhập `nvtest` vào `/employee/dashboard` và `/account/profile` hiện vai trò `Nhân viên bán hàng` | | | | |
| TC-00-06 | Đăng ký kiểm tra lỗi dữ liệu | Thử trùng `username` hoặc mật khẩu xác nhận không khớp | `manager` (trùng), hoặc `Test@123` vs `Test@456` | Ở lại `/register`, hiển thị thông báo lỗi tiếng Việt, không tạo tài khoản mới | | | | |
| TC-00-07 | Đăng xuất (FR-01) | Đang đăng nhập, nhấn nút **Đăng xuất** trên thanh trên cùng | Phiên đăng nhập hợp lệ | Hủy phiên (`JSESSIONID`), chuyển về `/login?logout`; bấm Back hoặc vào `/dashboard` bị đẩy lại về `/login` | | | | |
| TC-00-08 | Chặn quyền 403 đối với EMPLOYEE (BR-09) | Đăng nhập `employee`, gõ lần lượt `/manager/dashboard`, `/products/manage`, `/inventory/import`, `/orders/all`, `/h2-console` | Phiên `EMPLOYEE` | Tất cả trả HTTP **403** và hiển thị trang từ chối truy cập tiếng Việt (`error/403.html`) | | | | |
| TC-00-09 | Chặn quyền 403 đối với MANAGER (BR-09, GĐ-12) | Đăng nhập `manager`, gõ lần lượt `/employee/dashboard`, `/cart`, `/checkout` | Phiên `MANAGER` | Tất cả trả HTTP **403** và hiển thị trang từ chối truy cập | | | | |
| TC-00-10 | Kiểm tra thẻ "Đang phát triển" trên Dashboard | Khi đăng nhập `manager` và `employee`, bấm thử các nút mở trang sản phẩm/tồn kho/giỏ/bán hàng/đơn hàng | Theo đúng quyền từng vai trò | Hiển thị trang thông báo "Đang phát triển" đúng tên lượt phụ trách, không văng lỗi 404/500 | | | | |
| TC-00-11 | Lưu bền H2 sau khi khởi động lại (NFR-08) | Tắt server, chạy lại `FurnitureApplication`, đăng nhập `nvtest` đã tạo ở TC-00-05 | `nvtest` / `Test@123` | Đăng nhập thành công; vẫn còn đúng 3 tài khoản (không bị tạo trùng `manager`/`employee`) | | | | |
| TC-00-12 | Mật khẩu không lưu văn bản thuần (NFR-02) | Đăng nhập `manager`, mở `/h2-console` (`jdbc:h2:file:./data/furniture-db;AUTO_SERVER=TRUE`, user `sa`), truy vấn bảng tài khoản Salespoint | Không mật khẩu DB | Cột password chứa chuỗi băm mã hóa (không thấy `Manager@123` hay `Employee@123` dạng rõ) | | | | |

---

## Lượt 1 – Sản phẩm & dữ liệu mẫu (Mạnh – tối thiểu 8 trường hợp FR-03, FR-04)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| TC-01-01 | Xem danh sách sản phẩm với vai trò EMPLOYEE (FR-03, BR-02) | Đăng nhập `employee`, mở `/products` | Phiên `EMPLOYEE`, không nhập từ khóa | Hiển thị 16 sản phẩm ở trạng thái `Đang kinh doanh` đủ 4 danh mục (Ghế, Bàn, Kệ, Đèn trang trí), kèm giá VNĐ, kích thước, tồn kho (có nhãn `Hết hàng (0)` với `TB-005` và `Tồn thấp` với `CH-004`/`TB-004`/`DN-004`); **không** hiện `CH-005` và `KE-004` (`Ngừng kinh doanh`) | Trả HTTP 200; hiển thị đúng 16 SP `ACTIVE` đủ 4 danh mục kèm giá VNĐ, kích thước, nhãn `Hết hàng (0)` (`TB-005`) và `Tồn thấp` (`CH-004`, `TB-004`, `DN-004`); ẩn hoàn toàn `CH-005` và `KE-004` | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-02 | Tìm kiếm sản phẩm theo tên hoặc mã (FR-03, BR-02) | Đang ở `/products` với `employee`, nhập lần lượt từ khóa tên và mã sản phẩm, bấm Tìm kiếm | Từ khóa `gỗ sồi`, sau đó `CH-001`, sau đó `CH-005` | Với `gỗ sồi` trả các SP đang kinh doanh có tên khớp; với `CH-001` trả đúng *Ghế ăn gỗ sồi Bắc Âu*; với `CH-005` (ngừng kinh doanh) trả danh sách rỗng | Từ khóa `gỗ sồi` trả `CH-001`, `TB-001`; `CH-001` trả đúng 1 SP *Ghế ăn gỗ sồi Bắc Âu*; `CH-005` trả 0 kết quả kèm thông báo *"Không tìm thấy sản phẩm nào phù hợp với điều kiện tìm kiếm."* | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-03 | Xem chi tiết sản phẩm & chặn xem SP ngừng bán (FR-03, BR-02) | Với `employee`, bấm **Chi tiết** của `CH-001`; sau đó copy URL `/products/{id}` của `CH-005` (từ phiên `manager`) và mở bằng phiên `employee` | `CH-001` (`ACTIVE`), `CH-005` (`DISCONTINUED`) | `CH-001` hiển thị đủ mã, danh mục, giá VNĐ, chất liệu, dài×rộng×cao (cm), màu sắc, hình thức lắp ráp, tồn kho; khi mở URL của `CH-005` hệ thống chuyển hướng về `/products` kèm thông báo *"Sản phẩm không tồn tại hoặc đã ngừng kinh doanh."* | Trang chi tiết `CH-001` hiện đủ mã, Ghế, `1.450.000 ₫`, Gỗ sồi tự nhiên, `52 × 48 × 82 cm`, Vàng gỗ tự nhiên, Lắp sẵn, tồn `15`; mở URL `CH-005` trả 302 chuyển hướng `/products` kèm flash lỗi đúng câu thông báo | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-04 | Xem tất cả sản phẩm với vai trò MANAGER (FR-03, FR-04) | Đăng nhập `manager`, mở `/products` và `/products/manage` | Phiên `MANAGER` | Hiển thị đủ 18 sản phẩm mẫu gồm cả `Đang kinh doanh` và `Ngừng kinh doanh` (`CH-005`, `KE-004`) kèm nhãn trạng thái rõ ràng; tại `/products/manage` có đủ nút Thêm mới, Sửa, Ngừng bán / Kinh doanh lại | Cả `/products` và `/products/manage` trả HTTP 200 với đủ 18 SP gồm `CH-005`, `KE-004` kèm nhãn `Đang kinh doanh`/`Ngừng kinh doanh`; `/products/manage` hiển thị đủ nút `+ Thêm sản phẩm mới`, `Sửa`, `Ngừng bán`, `Kinh doanh lại` | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-05 | Thêm sản phẩm mới hợp lệ & tự tạo tồn kho 0 (FR-04, BR-11, BR-12) | Tại `/products/manage`, bấm **+ Thêm sản phẩm mới**, điền đủ thông tin hợp lệ và bấm **Thêm sản phẩm** | Mã `CH-006`, Tên `Ghế ăn gỗ tần bì`, Danh mục `Ghế`, Giá `1650000`, Chất liệu `Gỗ tần bì`, Màu `Nâu nhạt`, Dài `50`, Rộng `48`, Cao `80`, Lắp ráp `Lắp sẵn` | Chuyển về `/products/manage` kèm thông báo thành công tiếng Việt; `CH-006` xuất hiện với trạng thái `Đang kinh doanh` và tồn kho bằng `0` (`Hết hàng (0)`) trong Salespoint `UniqueInventory` | Chuyển hướng 302 về `/products/manage` kèm thông báo thành công; `CH-006` lưu ở trạng thái `ACTIVE`, tự tạo `UniqueInventoryItem` với tồn kho `0` và hiển thị nhãn `Hết hàng (0)` | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-06 | Từ chối thêm sản phẩm trùng mã (FR-04, BR-12) | Tại `/products/manage/new`, nhập mã đã tồn tại (kể cả chữ thường `ch-001`), điền hợp lệ các trường còn lại, bấm **Thêm sản phẩm** | Mã `ch-001` (trùng `CH-001`) | Ở lại trang biểu mẫu, hiển thị lỗi tiếng Việt *"Mã sản phẩm 'CH-001' đã tồn tại trong hệ thống."*, không tạo bản ghi mới | Giữ nguyên trang biểu mẫu (HTTP 200), hiển thị thông báo lỗi trùng mã BR-12 *"Mã sản phẩm 'CH-001' đã tồn tại trong hệ thống."*, số lượng sản phẩm trong CSDL không đổi | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-07 | Kiểm tra hợp lệ dữ liệu sản phẩm (FR-04, BR-11) | Tại `/products/manage/new`, thử nhập giá `<= 0` (ví dụ `0` hoặc `-50000`), kích thước `<= 0` (ví dụ rộng `0`), hoặc để trống chất liệu/màu sắc, bấm **Thêm sản phẩm** | `priceVnd=0`, `widthCm=0`, `material=""`, `color=""` | Ở lại biểu mẫu, hiển thị rõ thông báo lỗi tiếng Việt dưới từng trường sai, không lưu sản phẩm vào CSDL | Giữ nguyên biểu mẫu (HTTP 200), báo lỗi validate tiếng Việt đúng 4 trường (`priceVnd`, `widthCm`, `material`, `color`), không lưu bản ghi mới vào CSDL | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-08 | Cập nhật thông tin sản phẩm & giữ cố định mã SP (FR-04, BR-11) | Tại `/products/manage`, bấm **Sửa** ở `CH-006`, kiểm tra ô Mã sản phẩm ở chế độ chỉ đọc; sửa tên, giá bán (`1790000`) và chiều cao (`84`), bấm **Lưu thay đổi** | Đổi tên, giá `1790000`, cao `84` cho `CH-006` | Chuyển về `/products/manage` kèm thông báo cập nhật thành công; dữ liệu mới hiển thị đúng ở danh sách và trang chi tiết, mã `CH-006` giữ nguyên không đổi | Ô `productCode` có thuộc tính `readonly`; sau khi lưu chuyển hướng `/products/manage` kèm flash thành công; tên mới, giá `1.790.000 ₫` và kích thước `50 × 48 × 84 cm` cập nhật đúng, mã `CH-006` giữ nguyên (kể cả khi thử đổi tham số POST) | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-09 | Ngừng kinh doanh (xóa mềm) và kinh doanh lại (FR-04, BR-02, GĐ-09) | Tại `/products/manage`, bấm **Ngừng bán** cho `CH-006`; kiểm tra bên phiên `employee` tại `/products`; quay lại `manager` bấm **Kinh doanh lại** | Sản phẩm `CH-006` | Sau khi ngừng bán: `CH-006` vẫn còn trong CSDL với nhãn `Ngừng kinh doanh` (không bị xóa cứng), biến mất khỏi danh sách của `employee`; sau khi bấm **Kinh doanh lại**, `CH-006` trở lại `Đang kinh doanh` và hiện lại cho `employee` | Sau **Ngừng bán**: `CH-006` vẫn tồn tại trong CSDL với trạng thái `DISCONTINUED` và bị ẩn khỏi `/products` của `employee`; sau **Kinh doanh lại**: trở về `ACTIVE` và hiển thị lại cho `employee` | Đạt | Trần Văn Mạnh | 25/12/2026 |
| TC-01-10 | Phân quyền server-side (403) & an toàn khi khởi động lại H2 (BR-09, NFR-08) | Đăng nhập `employee`, truy cập trực tiếp `/products/manage` và `/products/manage/new`; sau đó tắt hẳn server, chạy lại ứng dụng và đăng nhập `manager` mở `/products/manage` | Phiên `EMPLOYEE`; khởi động lại server H2 | `employee` bị chặn HTTP **403**; sau khi khởi động lại server, toàn bộ sản phẩm mẫu (18 SP) và sản phẩm đã thêm (`CH-006`) vẫn còn nguyên vẹn, không bị tạo trùng | `employee` truy cập `/products/manage`, `/products/manage/new` (GET/POST) đều bị chặn **403 Forbidden**; kiểm thử khởi động lại ứng dụng 2 lần liên tiếp trên tệp H2 giữ nguyên đủ 19 SP (18 mẫu + `CH-006`) và tồn kho (`CH-001`=15, `CH-006`=0), không tạo trùng | Đạt | Trần Văn Mạnh | 25/12/2026 |

---

## Lượt 2 – Tồn kho & nhập hàng (Phao – tối thiểu 8 trường hợp FR-05, FR-06)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| TC-02-01 | Manager xem danh sách tồn kho | Đăng nhập Manager, truy cập `/inventory` | Tài khoản Manager | Hiển thị danh sách sản phẩm, tồn kho và dữ liệu stockMap | HTTP 200, model có products, stockMap; sản phẩm CH-001 hiển thị | Đạt | Phao | 27/12/2026 |
| TC-02-02 | Employee xem danh sách tồn kho | Đăng nhập Employee, truy cập `/inventory` | Tài khoản Employee | Employee xem được danh sách tồn kho | HTTP 200, model có products, stockMap; isManager = false | Đạt | Phao | 27/12/2026 |
| TC-02-03 | Manager xem trang nhập kho và lịch sử | Đăng nhập Manager, truy cập `/inventory/import` | Tài khoản Manager | Hiển thị form nhập kho và danh sách lịch sử nhập | HTTP 200, model có products, receipts | Đạt | Phao | 27/12/2026 |
| TC-02-04 | Employee không được nhập kho | Đăng nhập Employee, truy cập GET và POST `/inventory/import` | Employee, số lượng 5 | Từ chối cả truy cập trang nhập và gửi yêu cầu nhập kho | Cả hai yêu cầu trả HTTP 403 | Đạt | Phao | 27/12/2026 |
| TC-02-05 | Nhập kho thành công | Manager chọn sản phẩm CH-001, nhập số lượng 5 và gửi form | CH-001, quantity = 5 | Tồn kho tăng 5; lưu lịch sử gồm sản phẩm, số lượng, thời gian và người nhập | Tồn kho tăng đúng 5; có thêm một StockReceipt, người nhập là manager | Đạt | Phao | 27/12/2026 |
| TC-02-06 | Kiểm tra số lượng nhập không hợp lệ | Manager gửi form với số lượng rỗng, 0, âm, thập phân hoặc vượt giới hạn int | Rỗng, 0, -1, 1.5, 2147483648 | Từ chối dữ liệu; tồn kho và lịch sử nhập không thay đổi | Các yêu cầu bị từ chối; tồn kho và số bản ghi StockReceipt giữ nguyên | Đạt | Phao | 27/12/2026 |
| TC-02-07 | StockService từ chối số lượng không hợp lệ | Gọi importStock với số lượng 0 và -5 | CH-001, quantity = 0 hoặc -5 | Ném IllegalArgumentException; không thay đổi tồn kho và lịch sử | Cả hai trường hợp ném đúng ngoại lệ; dữ liệu không thay đổi | Đạt | Phao | 27/12/2026 |
| TC-02-08 | Từ chối sản phẩm không tồn tại | Gọi importStock với ProductIdentifier không tồn tại | UNKNOWN-PRODUCT-ID, quantity = 5 | Ném IllegalArgumentException; không lưu lịch sử nhập | Ném đúng ngoại lệ với thông báo sản phẩm không tồn tại; không phát sinh StockReceipt | Đạt | Phao | 27/12/2026 |
| TC-02-09 | Từ chối tài khoản người nhập không tồn tại | Gọi importStock với username không tồn tại | CH-001, quantity = 5, unknown-user | Ném IllegalArgumentException; không tăng tồn kho và không lưu lịch sử | Ném đúng ngoại lệ với thông báo không tìm thấy tài khoản; dữ liệu không thay đổi | Đạt | Phao | 27/12/2026 |

---

## Lượt 3 – Giỏ hàng & tính tiền (Mạnh – tối thiểu 8 trường hợp FR-07, FR-08; bắt buộc: tính tổng giỏ, số lượng hợp lệ)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| *(Mạnh bổ sung)* | | | | | | | | |

---

## Lượt 4 – Xác nhận bán hàng & trừ kho (Phao – tối thiểu 10 trường hợp FR-09..FR-11; bắt buộc: thiếu tồn, giảm tồn khi thành công, giữ nguyên tồn khi lỗi, tổng tiền khớp giỏ)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| *(Phao bổ sung)* | | | | | | | | |

---

## Lượt 4b – Lọc sản phẩm theo kích thước EX-04 (Phao – tối thiểu 6 trường hợp)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| *(Phao bổ sung)* | | | | | | | | |

---

## Lượt 5 – Tra cứu đơn hàng & lọc ngày EX-01 (Mạnh – tối thiểu 8 trường hợp FR-12, EX-01; bắt buộc: chặn quyền xem đơn người khác & chức năng quản lý)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| *(Mạnh bổ sung)* | | | | | | | | |
