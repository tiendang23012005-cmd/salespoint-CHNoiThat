package vn.edu.qnu.furniture.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/** Kiem thu quan ly tai khoan (FR-13). */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-accounts;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AccountServiceTests {

    @Autowired
    private AccountService accountService;

    private AccountForm newForm() {
        String name = "tk" + UUID.randomUUID().toString().substring(0, 8);
        AccountForm form = new AccountForm();
        form.setUsername(name);
        form.setFullName("Lê Văn Thử");
        form.setEmail(name + "@qnu.local");
        form.setPassword("Test@123");
        return form;
    }

    @Test
    void createsChangesRoleDeactivatesAndRestores() {
        AccountForm form = newForm();
        String id = accountService.createAccount(form).getId().toString();

        form.setRole(Roles.MANAGER_NAME);
        form.setPassword("");
        accountService.updateAccount(id, form, "manager");
        assertThat(accountService.getForm(id).getRole()).isEqualTo(Roles.MANAGER_NAME);

        accountService.deactivate(id, "manager");
        assertThat(accountService.findByUsername(form.getUsername()).orElseThrow().isEnabled()).isFalse();

        accountService.restore(id);
        assertThat(accountService.findByUsername(form.getUsername()).orElseThrow().isEnabled()).isTrue();
    }

    @Test
    void rejectsDuplicateUsername() {
        AccountForm form = newForm();
        accountService.createAccount(form);
        assertThatThrownBy(() -> accountService.createAccount(form))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void managerCannotDeleteOrDemoteSelf() {
        String id = accountService.findByUsername("manager").orElseThrow().getId().toString();
        assertThatThrownBy(() -> accountService.deactivate(id, "manager"))
                .isInstanceOf(IllegalArgumentException.class);
        AccountForm form = accountService.getForm(id);
        form.setRole(Roles.EMPLOYEE_NAME);
        assertThatThrownBy(() -> accountService.updateAccount(id, form, "manager"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
