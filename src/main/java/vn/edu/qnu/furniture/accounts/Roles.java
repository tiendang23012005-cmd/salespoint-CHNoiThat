package vn.edu.qnu.furniture.accounts;

import org.salespointframework.useraccount.Role;

/**
 * Hang so vai tro dung chung theo docs/class-glossary.md (muc 3).
 * Khong them tien to ROLE_ vi Salespoint tu dong gan khi tao GrantedAuthority.
 */
public final class Roles {

    public static final String MANAGER_NAME = "MANAGER";
    public static final String EMPLOYEE_NAME = "EMPLOYEE";

    public static final Role MANAGER = Role.of(MANAGER_NAME);
    public static final Role EMPLOYEE = Role.of(EMPLOYEE_NAME);

    private Roles() {
    }
}
