package vn.edu.qnu.furniture.config;

import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.accounts.Roles;

/**
 * Khoi tao du lieu mau khi ung dung khoi dong (package config theo class-glossary.md muc 5).
 * Luot 0: khoi tao 2 tai khoan mau (MANAGER, EMPLOYEE), kiem tra ton tai truoc de an toan khi restart H2 (NFR-08).
 * Luot 1 (Manh): bo sung seed 15-20 san pham FurnitureProduct va ton kho UniqueInventoryItem.
 */
@Component
@Order(10)
public class DataInitializer implements org.salespointframework.core.DataInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);

    private final UserAccountManagement userAccountManagement;

    public DataInitializer(UserAccountManagement userAccountManagement) {
        this.userAccountManagement = userAccountManagement;
    }

    @Override
    @Transactional
    public void initialize() {
        seedAccount(
                "manager",
                "Manager@123",
                "Quản lý",
                "Cửa hàng",
                "manager@qnu-furniture.local",
                Roles.MANAGER
        );
        seedAccount(
                "employee",
                "Employee@123",
                "Nhân viên",
                "Bán hàng",
                "employee@qnu-furniture.local",
                Roles.EMPLOYEE
        );
    }

    private void seedAccount(String username,
                             String rawPassword,
                             String lastName,
                             String firstName,
                             String email,
                             Role role) {
        if (userAccountManagement.findByUsername(username).isPresent()) {
            return;
        }
        UserAccount account = userAccountManagement.create(
                username,
                UnencryptedPassword.of(rawPassword),
                role
        );
        account.setLastname(lastName);
        account.setFirstname(firstName);
        account.setEmail(email);
        userAccountManagement.save(account);
        LOG.info("Da khoi tao tai khoan mau '{}' voi vai tro {}", username, role.getName());
    }
}
