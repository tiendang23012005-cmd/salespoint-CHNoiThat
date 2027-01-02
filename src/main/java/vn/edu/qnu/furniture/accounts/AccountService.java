package vn.edu.qnu.furniture.accounts;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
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
     * Mot dong trong danh sach tai khoan.
     */
    public record AccountRow(String id,
                             String username,
                             String displayName,
                             String email,
                             String roleLabel,
                             boolean enabled) {
    }

    @Transactional(readOnly = true)
    public List<AccountRow> listAccounts() {
        return userAccountManagement.findAll().stream()
                .map(account -> new AccountRow(
                        account.getId().toString(),
                        account.getUsername(),
                        getDisplayName(account),
                        account.getEmail(),
                        getRoleDisplayName(account),
                        account.isEnabled()))
                .sorted(Comparator.comparing(AccountRow::username))
                .toList();
    }

    /** Lay du lieu tai khoan de do vao bieu mau sua. */
    @Transactional(readOnly = true)
    public AccountForm getForm(String id) {
        UserAccount account = require(id);
        AccountForm form = new AccountForm();
        form.setUsername(account.getUsername());
        form.setFullName(getDisplayName(account));
        form.setEmail(account.getEmail());
        form.setRole(account.hasRole(Roles.MANAGER) ? Roles.MANAGER_NAME : Roles.EMPLOYEE_NAME);
        return form;
    }

    /** Quan ly tao tai khoan; mat khau duoc Salespoint ma hoa (FR-13, NFR-02). */
    @Transactional
    public UserAccount createAccount(AccountForm form) {
        String username = form.getUsername().trim();
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống.");
        }
        if (userAccountManagement.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Tên đăng nhập '" + username + "' đã tồn tại.");
        }
        String email = requireFreeEmail(form.getEmail(), null);

        UserAccount account = userAccountManagement.create(
                username,
                UnencryptedPassword.of(form.getPassword()),
                email,
                toRole(form.getRole()));
        applyFullName(account, form.getFullName().trim());
        return userAccountManagement.save(account);
    }

    /**
     * Sua ho ten, email, vai tro va (neu co nhap) mat khau. Ten dang nhap khong doi.
     * BR-14: quan ly khong duoc tu ha quyen; BR-15: luon con it nhat mot quan ly hoat dong.
     */
    @Transactional
    public void updateAccount(String id, AccountForm form, String actorUsername) {
        UserAccount account = require(id);
        Role newRole = toRole(form.getRole());

        if (account.hasRole(Roles.MANAGER) && !newRole.equals(Roles.MANAGER)) {
            if (account.getUsername().equals(actorUsername)) {
                throw new IllegalArgumentException("Bạn không thể tự hạ quyền của chính mình.");
            }
            requireAnotherManager(account);
        }

        String email = requireFreeEmail(form.getEmail(), account);

        account.remove(Roles.MANAGER);
        account.remove(Roles.EMPLOYEE);
        account.add(newRole);
        account.setEmail(email);
        applyFullName(account, form.getFullName().trim());
        UserAccount saved = userAccountManagement.save(account);

        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            userAccountManagement.changePassword(saved, UnencryptedPassword.of(form.getPassword()));
        }
    }

    /**
     * Xoa mem: vo hieu hoa tai khoan. Khong xoa ban ghi vi don hang va phieu nhap con tham chieu.
     */
    @Transactional
    public void deactivate(String id, String actorUsername) {
        UserAccount account = require(id);
        if (account.getUsername().equals(actorUsername)) {
            throw new IllegalArgumentException("Bạn không thể xóa tài khoản đang đăng nhập.");
        }
        if (account.hasRole(Roles.MANAGER)) {
            requireAnotherManager(account);
        }
        userAccountManagement.disable(account.getId());
    }

    /** Khoi phuc tai khoan da xoa mem. */
    @Transactional
    public void restore(String id) {
        // Khong dung UserAccountManagement.enable(): ham nay khong luu doi tuong da detach.
        UserAccount account = require(id);
        account.setEnabled(true);
        userAccountManagement.save(account);
    }

    /** Kiem tra phien dang nhap con khop voi trang thai va vai tro hien tai. */
    @Transactional(readOnly = true)
    public boolean isSessionStillValid(String username, Set<String> roleNames) {
        return findByUsername(username)
                .filter(UserAccount::isEnabled)
                .filter(account -> account.hasRole(Roles.MANAGER) == roleNames.contains(Roles.MANAGER_NAME))
                .filter(account -> account.hasRole(Roles.EMPLOYEE) == roleNames.contains(Roles.EMPLOYEE_NAME))
                .isPresent();
    }

    private UserAccount require(String id) {
        return userAccountManagement.get(UserAccountIdentifier.of(id))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
    }

    private void requireAnotherManager(UserAccount account) {
        boolean hasOther = userAccountManagement.findAll().stream()
                .anyMatch(other -> other.isEnabled()
                        && other.hasRole(Roles.MANAGER)
                        && !other.getId().equals(account.getId()));
        if (!hasOther) {
            throw new IllegalArgumentException("Hệ thống phải còn ít nhất một quản lý đang hoạt động.");
        }
    }

    private String requireFreeEmail(String rawEmail, UserAccount owner) {
        String email = rawEmail.trim();
        boolean taken = userAccountManagement.findAll().stream()
                .anyMatch(other -> email.equalsIgnoreCase(other.getEmail())
                        && (owner == null || !other.getId().equals(owner.getId())));
        if (taken) {
            throw new IllegalArgumentException("Email '" + email + "' đã được dùng.");
        }
        return email;
    }

    private Role toRole(String roleName) {
        return Roles.MANAGER_NAME.equals(roleName) ? Roles.MANAGER : Roles.EMPLOYEE;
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
