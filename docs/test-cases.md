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
| *(Mạnh bổ sung)* | | | | | | | | |

---

## Lượt 2 – Tồn kho & nhập hàng (Phao – tối thiểu 8 trường hợp FR-05, FR-06)

| Mã | Chức năng | Các bước | Dữ liệu vào | Kết quả mong đợi | Kết quả thực tế | Đạt hay không | Người chạy | Ngày |
|---|---|---|---|---|---|---|---|---|
| *(Phao bổ sung)* | | | | | | | | |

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
