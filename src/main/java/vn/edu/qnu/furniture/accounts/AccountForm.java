package vn.edu.qnu.furniture.accounts;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Bieu mau them/sua tai khoan do quan ly thao tac (FR-13).
 * Khi sua, mat khau de trong nghia la giu nguyen.
 */
public class AccountForm {

    @NotBlank(message = "Tên đăng nhập không được để trống.")
    @Size(min = 4, max = 50, message = "Tên đăng nhập phải từ 4 đến 50 ký tự.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Tên đăng nhập chỉ gồm chữ, số, dấu chấm, gạch dưới hoặc gạch ngang.")
    private String username;

    @NotBlank(message = "Họ và tên không được để trống.")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự.")
    private String fullName;

    @NotBlank(message = "Email không được để trống.")
    @Email(message = "Email không đúng định dạng.")
    @Size(max = 120, message = "Email tối đa 120 ký tự.")
    private String email;

    @Pattern(regexp = "^$|.{6,64}", message = "Mật khẩu phải từ 6 đến 64 ký tự.")
    private String password;

    @NotBlank(message = "Vui lòng chọn vai trò.")
    @Pattern(regexp = "MANAGER|EMPLOYEE", message = "Vai trò không hợp lệ.")
    private String role = Roles.EMPLOYEE_NAME;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
