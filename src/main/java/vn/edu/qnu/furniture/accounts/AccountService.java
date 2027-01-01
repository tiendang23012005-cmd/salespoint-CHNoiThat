package vn.edu.qnu.furniture.accounts;

import java.util.Optional;

import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dich vu nghiep vu tai khoan su dung UserAccountManagement cua Salespoint (FR-01, FR-02, NFR-02, BR-09).
 */
@Service
public class AccountService {

    /**
     * DTO hien thi thong tin tai khoan an toan khi spring.jpa.open-in-view=false.
     */
    public record AccountSummary(String username,
                                 String displayName,
                                 String email,
                                 String roleLabel,
                                 boolean enabled) {
    }

    private final UserAccountManagement userAccountManagement;

    public AccountService(UserAccountManagement userAccountManagement) {
        this.userAccountManagement = userAccountManagement;
    }

    /**
     * Dang ky tai khoan moi voi vai tro mac dinh EMPLOYEE phia may chu (BR-09).
     */
    @Transactional
    public UserAccount registerEmployee(RegistrationForm form) {
        String username = form.getUsername().trim();
        String fullName = form.getFullName().trim();
        String email = form.getEmail().trim();

        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }

        if (userAccountManagement.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Tên đăng nhập '" + username + "' đã tồn tại.");
        }

        UserAccount account = userAccountManagement.create(
                username,
                UnencryptedPassword.of(form.getPassword()),
                Roles.EMPLOYEE
        );
        applyFullName(account, fullName);
        account.setEmail(email);

        return userAccountManagement.save(account);
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return userAccountManagement.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public Optional<AccountSummary> getSummaryByUsername(String username) {
        return findByUsername(username).map(account -> new AccountSummary(
                account.getUsername(),
                getDisplayName(account),
                account.getEmail(),
                getRoleDisplayName(account),
                account.isEnabled()
        ));
    }

    @Transactional(readOnly = true)
    public String getDisplayNameByUsername(String username) {
        return findByUsername(username).map(this::getDisplayName).orElse(username == null ? "" : username);
    }

    /**
     * Tra cuu tai khoan theo UserAccountIdentifier (phuc vu tra cuu nguoi lap don hang FR-12).
     */
    @Transactional(readOnly = true)
    public Optional<UserAccount> findById(UserAccountIdentifier id) {
        if (id == null) {
            return Optional.empty();
        }
        return userAccountManagement.get(id);
    }

    /**
     * Lay ten hien thi cua tai khoan theo UserAccountIdentifier (an toan voi open-in-view=false).
     */
    @Transactional(readOnly = true)
    public String getDisplayNameById(UserAccountIdentifier id) {
        return findById(id).map(this::getDisplayName).orElse("Không xác định");
    }

    @Transactional(readOnly = true)
    public String getUsernameById(UserAccountIdentifier id) {
        return findById(id).map(UserAccount::getUsername).orElse("");
    }

    @Transactional(readOnly = true)
    public long countAllAccounts() {
        return userAccountManagement.findAll().stream().count();
    }

    public String getDisplayName(UserAccount account) {
        String last = account.getLastname() == null ? "" : account.getLastname().trim();
        String first = account.getFirstname() == null ? "" : account.getFirstname().trim();
        String combined = (last + " " + first).trim();
        return combined.isEmpty() ? account.getUsername() : combined;
    }

    public String getRoleDisplayName(UserAccount account) {
        if (account.hasRole(Roles.MANAGER)) {
            return "Quản lý cửa hàng";
        }
        if (account.hasRole(Roles.EMPLOYEE)) {
            return "Nhân viên bán hàng";
        }
        return "Người dùng";
    }

    private void applyFullName(UserAccount account, String fullName) {
        int lastSpace = fullName.lastIndexOf(' ');
        if (lastSpace > 0) {
            account.setLastname(fullName.substring(0, lastSpace).trim());
            account.setFirstname(fullName.substring(lastSpace + 1).trim());
        } else {
            account.setLastname("");
            account.setFirstname(fullName);
        }
    }
}
